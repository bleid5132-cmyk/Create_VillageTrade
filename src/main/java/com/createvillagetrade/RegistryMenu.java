package com.createvillagetrade;

import com.createvillagetrade.data.ProsperityLevel;
import com.createvillagetrade.data.TradeNeed;
import com.createvillagetrade.data.VillageData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * Меню торгового реестра. Данные лежат в SimpleContainerData и обновляются
 * методом refresh() (сервер вызывает его каждый тик) — штатная синхронизация
 * data-слотов доставляет изменения клиенту, поэтому окно обновляется в реальном времени.
 */
public class RegistryMenu extends AbstractContainerMenu {
    public static final int MAX_NEEDS = 4;
    public static final int FIELDS = 7;

    /** Этап 6.1: блок слотов процветания идёт после потребностей. */
    public static final int PROSPERITY_INDEX = 1 + MAX_NEEDS * FIELDS;
    public static final int PROSPERITY_FIELDS = 3;
    public static final int DATA_SIZE = PROSPERITY_INDEX + PROSPERITY_FIELDS;

    private final SimpleContainerData data;

    /** Деревня, к которой привязано окно (только на сервере). */
    private VillageData village;

    /** Клиентская заглушка — значения приходят пакетами от сервера. */
    public RegistryMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainerData(DATA_SIZE));
    }

    public RegistryMenu(int id, Inventory inv, VillageData village, long currentDay) {
        this(id, inv, new SimpleContainerData(DATA_SIZE));
        this.village = village;
        refresh(currentDay);
    }

    private RegistryMenu(int id, Inventory inv, SimpleContainerData data) {
        super(ModContent.REGISTRY_MENU.get(), id);
        this.data = data;
        addDataSlots(data);
    }

    /** Пересчитать значения окна из VillageData. */
    public void refresh(long currentDay) {
        if (village == null) return;

        int count = Math.min(MAX_NEEDS, village.getNeeds().size());
        data.set(0, count);

        int i = 0;
        for (TradeNeed n : village.getNeeds()) {
            if (i >= count) break;
            int base = 1 + i * FIELDS;
            boolean grace = n.expireDay >= 0;
            long changeDay = n.changeDay >= 0 ? n.changeDay : village.nextChangeDay;
            long days = grace ? (n.expireDay - currentDay) : (changeDay - currentDay);
            if (days < 0) days = 0;
            data.set(base, BuiltInRegistries.ITEM.getId(BuiltInRegistries.ITEM.get(n.itemId)));
            data.set(base + 1, n.filledAmount);
            data.set(base + 2, n.targetAmount);
            data.set(base + 3, (int) Math.round(n.getCurrentPricePerItem() * 1000.0));
            data.set(base + 4, BuiltInRegistries.VILLAGER_PROFESSION.getId(BuiltInRegistries.VILLAGER_PROFESSION.get(n.professionId)));
            data.set(base + 5, (int) days);
            data.set(base + 6, grace ? 1 : 0);
            i++;
        }

        for (int k = i; k < MAX_NEEDS; k++) {
            int base = 1 + k * FIELDS;
            for (int f = 0; f < FIELDS; f++) data.set(base + f, 0);
        }

        ProsperityLevel level = ProsperityLevel.fromPoints(village.prosperity);
        data.set(PROSPERITY_INDEX, village.prosperity);
        data.set(PROSPERITY_INDEX + 1, level.ordinal());
        data.set(PROSPERITY_INDEX + 2, level.getNextThreshold());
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
