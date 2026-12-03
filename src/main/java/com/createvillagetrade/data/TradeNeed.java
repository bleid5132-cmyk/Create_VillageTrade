package com.createvillagetrade.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public class TradeNeed {
    public final ResourceLocation professionId;
    public final ResourceLocation itemId;
    public final int baseAmount;
    public final double emeraldPerItem;

    public int targetAmount;
    public int filledAmount;
    public double fractionalEmeralds;
    public long expireDay = -1;

    /** Этап 6.2: день, когда именно этот товар сменится (у каждого свой, 7-31 день). */
    public long changeDay = -1;

    public TradeNeed(ResourceLocation professionId, ResourceLocation itemId, int baseAmount, double emeraldPerItem, int targetAmount) {
        this.professionId = professionId;
        this.itemId = itemId;
        this.baseAmount = baseAmount;
        this.emeraldPerItem = emeraldPerItem;
        this.targetAmount = targetAmount;
    }

    public double getFillRatio() {
        if (targetAmount <= 0) return 1.0;
        return Math.min(1.0, (double) filledAmount / targetAmount);
    }

    public double getPriceMultiplier() {
        double r = getFillRatio();
        if (r <= 0.5) return 1.0;
        return 1.0 - (r - 0.5) / 0.5 * 0.75;
    }

    public double getCurrentPricePerItem() {
        return emeraldPerItem * getPriceMultiplier();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("profession", professionId.toString());
        tag.putString("item", itemId.toString());
        tag.putInt("baseAmount", baseAmount);
        tag.putDouble("emeraldPerItem", emeraldPerItem);
        tag.putInt("target", targetAmount);
        tag.putInt("filled", filledAmount);
        tag.putDouble("fractional", fractionalEmeralds);
        tag.putLong("expireDay", expireDay);
        tag.putLong("changeDay", changeDay);
        return tag;
    }

    public static TradeNeed load(CompoundTag tag) {
        TradeNeed n = new TradeNeed(
                ResourceLocation.parse(tag.getString("profession")),
                ResourceLocation.parse(tag.getString("item")),
                tag.getInt("baseAmount"),
                tag.getDouble("emeraldPerItem"),
                tag.getInt("target"));
        n.filledAmount = tag.getInt("filled");
        n.fractionalEmeralds = tag.getDouble("fractional");
        n.expireDay = tag.contains("expireDay") ? tag.getLong("expireDay") : -1;
        n.changeDay = tag.contains("changeDay") ? tag.getLong("changeDay") : -1;
        return n;
    }
}
