package com.createvillagetrade.data;

import net.minecraft.world.item.Item;

public record TradeGood(Item item, int baseAmount, double emeraldPerItem) {
}
