package com.createvillagetrade.block;

import com.createvillagetrade.Config;
import com.createvillagetrade.ModContent;
import com.createvillagetrade.data.DeliveryKind;
import com.createvillagetrade.data.TradeNeed;
import com.createvillagetrade.data.VillageData;
import com.createvillagetrade.data.VillageDataManager;
import com.createvillagetrade.data.VillageWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;

/**
 * Этап 7.1: торговый причал.
 * Сам выгружает нужные деревне товары с транспорта, который остановился рядом:
 * лодка с сундуком, вагонетка с сундуком, вьючное животное, а с Create Deep Seas —
 * ещё и любое его судно (определяем по id сущности, без зависимости от мода).
 */
public class DeliveryPointBlockEntity extends BlockEntity {
    private static final int EMERALD_SLOTS = 9;
    private static final int SCAN_INTERVAL = 10;
    private static final double STOP_SPEED_SQR = 0.02;
    /** Сколько тиков после появления судна причал считается открытым портом. */
    private static final int BERTH_TICKS = 1200;

    private BlockPos boundVillage = null;
    private int scanTimer = 0;
    private int berthTicks = 0;

    /** Касса причала: вставить снаружи нельзя, забрать можно. */
    private final ItemStackHandler emeralds = new ItemStackHandler(EMERALD_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return false; }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
    };

    public DeliveryPointBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.DELIVERY_POINT_BE.get(), pos, state);
    }

    public ItemStackHandler getEmeralds() {
        return emeralds;
    }

    public boolean isBerthOpen() { return berthTicks > 0; }

    public VillageData findVillage(ServerLevel level) {
        VillageWorldData data = VillageWorldData.get(level);
        if (boundVillage != null) {
            VillageData v = data.getVillages().get(boundVillage);
            if (v != null) return v;
            boundVillage = null;
        }
        VillageData best = null;
        double bestDist = 96 * 96;
        for (VillageData v : data.getVillages().values()) {
            double d = v.getBellPos().distSqr(worldPosition);
            if (d <= bestDist) { bestDist = d; best = v; }
        }
        if (best != null) {
            boundVillage = best.getBellPos();
            setChanged();
        }
        return best;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DeliveryPointBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        be.tick(sl);
    }

    private void tick(ServerLevel level) {
        if (berthTicks > 0) berthTicks--;
        if (++scanTimer < SCAN_INTERVAL) return;
        scanTimer = 0;

        AABB box = new AABB(worldPosition).inflate(Config.DOCK_RADIUS.get());
        List<Entity> nearby = level.getEntitiesOfClass(Entity.class, box);

        boolean shipDocked = false;
        for (Entity e : nearby) {
            if (isShip(e)) { shipDocked = true; break; }
        }
        if (shipDocked) berthTicks = BERTH_TICKS;

        VillageData v = findVillage(level);
        if (v == null) return;

        int paid = 0;
        DeliveryKind usedKind = null;
        for (Entity e : nearby) {
            if (!(e instanceof Container cargo)) continue;
            if (e.getDeltaMovement().lengthSqr() > STOP_SPEED_SQR) continue;
            DeliveryKind kind = isShip(e) || berthTicks > 0 ? DeliveryKind.SHIP : DeliveryKind.CARAVAN;
            int payout = unload(level, v, cargo, kind);
            if (payout > 0) { paid += payout; usedKind = kind; }
        }

        if (paid > 0) {
            addEmeralds(paid);
            feedback(level, paid, usedKind);
        }
    }

    private int unload(ServerLevel level, VillageData v, Container cargo, DeliveryKind kind) {
        int total = 0;
        for (int slot = 0; slot < cargo.getContainerSize(); slot++) {
            ItemStack stack = cargo.getItem(slot);
            if (stack.isEmpty()) continue;
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            TradeNeed need = null;
            for (TradeNeed n : v.getNeeds()) {
                if (n.itemId.equals(itemId)) { need = n; break; }
            }
            if (need == null) continue;
            int space = Math.max(0, need.targetAmount - need.filledAmount);
            int take = Math.min(stack.getCount(), space);
            if (take <= 0) continue;
            total += VillageDataManager.deliver(level, v, need, take, kind);
            cargo.removeItem(slot, take);
        }
        return total;
    }

    /** Суда: Create Deep Seas (create_submarine), High Seas и прочие лодки/баржи. */
    private static boolean isShip(Entity entity) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (id == null) return false;
        String ns = id.getNamespace();
        String path = id.getPath();
        if (ns.contains("submarine") || ns.contains("deep_seas") || ns.contains("deepseas")
                || ns.contains("high_seas") || ns.contains("highseas")) return true;
        return path.contains("submarine") || path.contains("ship") || path.contains("barge")
                || path.contains("vessel") || path.contains("sailboat") || path.contains("steamboat");
    }

    private void feedback(ServerLevel level, int paid, DeliveryKind kind) {
        Component kindName = kind == null ? Component.literal("?") : kind.displayName();
        Component msg = Component.translatable("create_villagetrade.msg.dock_accepted", paid, kindName);
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            if (p.level() == level && p.blockPosition().distSqr(worldPosition) <= 48 * 48) {
                p.displayClientMessage(msg, true);
            }
        }
    }

    private void addEmeralds(int count) {
        ItemStack rest = new ItemStack(Items.EMERALD, count);
        for (int slot = 0; slot < EMERALD_SLOTS && !rest.isEmpty(); slot++) {
            ItemStack existing = emeralds.getStackInSlot(slot);
            if (existing.isEmpty()) {
                emeralds.setStackInSlot(slot, rest.copy());
                rest = ItemStack.EMPTY;
            } else if (existing.is(Items.EMERALD) && existing.getCount() < existing.getMaxStackSize()) {
                int can = Math.min(existing.getMaxStackSize() - existing.getCount(), rest.getCount());
                existing.grow(can);
                rest.shrink(can);
            }
        }
        if (!rest.isEmpty() && level != null) {
            ItemEntity drop = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                    worldPosition.getZ() + 0.5, rest);
            level.addFreshEntity(drop);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("emeralds", emeralds.serializeNBT(registries));
        tag.putInt("berthTicks", berthTicks);
        if (boundVillage != null) {
            tag.putBoolean("hasBound", true);
            tag.putInt("bX", boundVillage.getX());
            tag.putInt("bY", boundVillage.getY());
            tag.putInt("bZ", boundVillage.getZ());
        } else {
            tag.putBoolean("hasBound", false);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("emeralds")) {
            emeralds.deserializeNBT(registries, tag.getCompound("emeralds"));
        }
        berthTicks = tag.getInt("berthTicks");
        if (tag.getBoolean("hasBound")) {
            boundVillage = new BlockPos(tag.getInt("bX"), tag.getInt("bY"), tag.getInt("bZ"));
        }
    }
}
