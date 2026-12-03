package com.createvillagetrade.block;

import com.createvillagetrade.ModContent;
import com.createvillagetrade.data.VillageData;
import com.createvillagetrade.data.VillageWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Этап 7.13: торговый терминал (точка А).
 * Копит в себе товары и периодически снаряжает обоз к ближайшей деревне (точка Б).
 */
public class DispatchPointBlockEntity extends BlockEntity {
    public static final int SLOTS = 27;

    private BlockPos boundVillage = null;
    private int shipTimer = 0;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };

    public DispatchPointBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.DISPATCH_POINT_BE.get(), pos, state);
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
    }

    public VillageData findVillage(ServerLevel level) {
        VillageWorldData data = VillageWorldData.get(level);
        if (boundVillage != null) {
            VillageData v = data.getVillages().get(boundVillage);
            if (v != null) return v;
            boundVillage = null;
        }
        VillageData best = null;
        double bestDist = 256 * 256;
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

    public static void serverTick(Level level, BlockPos pos, BlockState state, DispatchPointBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (++be.shipTimer < com.createvillagetrade.Config.DISPATCH_INTERVAL.get()) return;
        be.shipTimer = 0;
        be.tryShip(sl, null);
    }

    /** Собрать груз под потребности деревни и отправить обоз. */
    public boolean tryShip(ServerLevel level, Player feedback) {
        VillageData v = findVillage(level);
        if (v == null) {
            if (feedback != null) {
                feedback.displayClientMessage(Component.translatable("create_villagetrade.msg.dispatch_no_village"), false);
            }
            return false;
        }

        int limit = com.createvillagetrade.Config.DISPATCH_MAX_ITEMS.get();
        List<ItemStack> cargo = new ArrayList<>();

        for (int slot = 0; slot < SLOTS && limit > 0; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            int space = 0;
            for (var n : v.getNeeds()) {
                if (n.itemId.equals(itemId)) {
                    space = Math.max(space, n.targetAmount - n.filledAmount);
                }
            }
            if (space <= 0) continue;
            int take = Math.min(Math.min(stack.getCount(), space), limit);
            if (take <= 0) continue;
            ItemStack moved = stack.copy();
            moved.setCount(take);
            cargo.add(moved);
            stack.shrink(take);
            limit -= take;
        }

        if (cargo.isEmpty()) {
            if (feedback != null) {
                feedback.displayClientMessage(Component.translatable("create_villagetrade.msg.dispatch_nothing"), false);
            }
            return false;
        }

        boolean sent = com.createvillagetrade.logistics.ShipmentManager.launch(level, worldPosition, v.getBellPos(), cargo);
        if (sent && feedback != null) {
            final int count = cargo.stream().mapToInt(ItemStack::getCount).sum();
            feedback.displayClientMessage(Component.translatable("create_villagetrade.msg.dispatch_sent", count), false);
        }
        setChanged();
        return sent;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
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
        if (tag.contains("inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        }
        if (tag.getBoolean("hasBound")) {
            boundVillage = new BlockPos(tag.getInt("bX"), tag.getInt("bY"), tag.getInt("bZ"));
        }
    }
}
