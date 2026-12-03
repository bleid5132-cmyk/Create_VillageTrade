package com.createvillagetrade;

import com.createvillagetrade.data.ProsperityLevel;
import com.createvillagetrade.data.TradeNeed;
import com.createvillagetrade.data.VillageData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public class RegistryMenu extends AbstractContainerMenu {
    public static final int MAX_NEEDS = 4;
    public static final int FIELDS = 7;

    /** Этап 6.1: блок слотов процветания идёт после потребностей. */
    public static final int PROSPERITY_INDEX = 1 + MAX_NEEDS * FIELDS;
    public static final int PROSPERITY_FIELDS = 3;
    public static final int DATA_SIZE = PROSPERITY_INDEX + PROSPERITY_FIELDS;

    private final ContainerData data;

    public RegistryMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainerData(DATA_SIZE));
    }

    public RegistryMenu(int id, Inventory inv, VillageData village, long currentDay) {
        this(id, inv, makeData(village, currentDay));
    }

    private RegistryMenu(int id, Inventory inv, ContainerData data) {
        super(ModContent.REGISTRY_MENU.get(), id);
        this.data = data;
        addDataSlots(data);
    }

    private static ContainerData makeData(VillageData village, long currentDay) {
        SimpleContainerData d = new SimpleContainerData(DATA_SIZE);
        if (village == null) { d.set(0, 0); return d; }
        int count = Math.min(MAX_NEEDS, village.getNeeds().size());
        d.set(0, count);
        int i = 0;
        for (TradeNeed n : village.getNeeds()) {
            if (i >= count) break;
            int base = 1 + i * FIELDS;
            int itemId = BuiltInRegistries.ITEM.getId(BuiltInRegistries.ITEM.get(n.itemId));
            int profId = BuiltInRegistries.VILLAGER_PROFESSION.getId(BuiltInRegistries.VILLAGER_PROFESSION.get(n.professionId));
            boolean grace = n.expireDay >= 0;
            long changeDay = n.changeDay >= 0 ? n.changeDay : village.nextChangeDay;
            long days = grace ? (n.expireDay - currentDay) : (changeDay - currentDay);
            if (days < 0) days = 0;
            d.set(base, itemId);
            d.set(base + 1, n.filledAmount);
            d.set(base + 2, n.targetAmount);
            d.set(base + 3, (int) Math.round(n.getCurrentPricePerItem() * 1000.0));
            d.set(base + 4, profId);
            d.set(base + 5, (int) days);
            d.set(base + 6, grace ? 1 : 0);
            i++;
        }

        ProsperityLevel level = ProsperityLevel.fromPoints(village.prosperity);
        d.set(PROSPERITY_INDEX, village.prosperity);
        d.set(PROSPERITY_INDEX + 1, level.ordinal());
        d.set(PROSPERITY_INDEX + 2, level.getNextThreshold());
        return d;
    }

    @Override
    public boolean stillValid(Player player) { return true; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    public int lines() { return data.get(0); }
    public int value(int i) { return data.get(i); }

    /** Этап 6.1. */
    public int prosperity() { return data.get(PROSPERITY_INDEX); }
    public ProsperityLevel prosperityLevel() { return ProsperityLevel.byOrdinal(data.get(PROSPERITY_INDEX + 1)); }
    public int prosperityThreshold() { return data.get(PROSPERITY_INDEX + 2); }
}
