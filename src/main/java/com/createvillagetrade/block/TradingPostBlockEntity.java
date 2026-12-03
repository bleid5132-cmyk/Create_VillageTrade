package com.createvillagetrade.block;

import com.createvillagetrade.Config;
import com.createvillagetrade.ModContent;
import com.createvillagetrade.data.TradeNeed;
import com.createvillagetrade.data.VillageData;
import com.createvillagetrade.data.VillageDataManager;
import com.createvillagetrade.data.VillageWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

public class TradingPostBlockEntity extends BlockEntity {
    public static final int INPUT_SLOTS = 9;
    public static final int OUTPUT_SLOTS = 9;
    public static final int TOTAL = INPUT_SLOTS + OUTPUT_SLOTS;

    private BlockPos boundVillage = null;

    private final ItemStackHandler inventory = new ItemStackHandler(TOTAL) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot >= INPUT_SLOTS) return false;
            return isNeededItem(stack);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot >= INPUT_SLOTS) return stack;
            return super.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < INPUT_SLOTS) return ItemStack.EMPTY;
            return super.extractItem(slot, amount, simulate);
        }
    };

    public TradingPostBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.TRADING_POST_BE.get(), pos, state);
    }

    public ItemStackHandler getItemHandler() {
        return inventory;
    }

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

    private boolean isNeededItem(ItemStack stack) {
        if (!(level instanceof ServerLevel sl)) return false;
        VillageData v = findVillage(sl);
        if (v == null) return false;
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (TradeNeed n : v.getNeeds()) {
            if (n.itemId.equals(itemId)) return true;
        }
        return false;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TradingPostBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        be.process(sl);
    }

    private void process(ServerLevel level) {
        VillageData v = findVillage(level);
        if (v == null) return;
        // 6.3: лимит с бонусом уровня процветания
        if (v.emeraldsPaidToday >= VillageDataManager.dailyLimit(v)) return;

        for (int slot = 0; slot < INPUT_SLOTS; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            TradeNeed need = null;
            for (TradeNeed n : v.getNeeds()) {
                if (n.itemId.equals(itemId)) { need = n; break; }
            }
            if (need == null) continue;

            int space = Math.max(0, need.targetAmount - need.filledAmount);
            if (space <= 0) continue;
            int taken = Math.min(stack.getCount(), space);
            if (taken <= 0) continue;

            int payout = VillageDataManager.deliver(level, v, need, taken);

            ItemStack remaining = stack.copy();
            remaining.shrink(taken);
            inventory.setStackInSlot(slot, remaining.isEmpty() ? ItemStack.EMPTY : remaining);

            if (payout > 0) addEmeralds(payout);

            if (v.emeraldsPaidToday >= VillageDataManager.dailyLimit(v)) break;
        }
    }

    private void addEmeralds(int count) {
        ItemStack emeralds = new ItemStack(Items.EMERALD, count);
        for (int slot = INPUT_SLOTS; slot < TOTAL && !emeralds.isEmpty(); slot++) {
            ItemStack existing = inventory.getStackInSlot(slot);
            if (existing.isEmpty()) {
                inventory.setStackInSlot(slot, emeralds.copy());
                emeralds = ItemStack.EMPTY;
            } else if (existing.is(Items.EMERALD) && existing.getCount() < existing.getMaxStackSize()) {
                int can = Math.min(existing.getMaxStackSize() - existing.getCount(), emeralds.getCount());
                existing.grow(can);
                emeralds.shrink(can);
            }
        }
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
