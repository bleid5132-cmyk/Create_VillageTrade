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

    private VillageData findVillage(ServerLevel level) {
        VillageData best = null;
        double bestDist = 48 * 48;
        for (VillageData v : VillageWorldData.get(level).getVillages().values()) {
            double d = v.getBellPos().distSqr(worldPosition);
            if (d <= bestDist) { bestDist = d; best = v; }
        }
        return best;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TradingPostBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        be.process(sl);
    }

    private void process(ServerLevel level) {
        VillageData v = findVillage(level);
        if (v == null) return;
        if (v.emeraldsPaidToday >= Config.DAILY_EMERALD_LIMIT.get()) return;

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

            // списываем ровно 'taken' предметов
            ItemStack remaining = stack.copy();
            remaining.shrink(taken);
            inventory.setStackInSlot(slot, remaining.isEmpty() ? ItemStack.EMPTY : remaining);

            if (payout > 0) addEmeralds(payout);

            if (v.emeraldsPaidToday >= Config.DAILY_EMERALD_LIMIT.get()) break;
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
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        }
    }
}
