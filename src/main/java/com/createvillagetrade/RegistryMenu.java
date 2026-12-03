package com.createvillagetrade;

import com.createvillagetrade.data.ProsperityLevel;
import com.createvillagetrade.data.TradeNeed;
import com.createvillagetrade.data.VillageData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * Меню торгового реестра. Значения data-слотов можно пересчитать из VillageData
 * в любой момент через refreshAndSync() — это и даёт обновление в реальном времени.
 */
public class RegistryMenu extends AbstractContainerMenu {
    public static final int MAX_NEEDS = 4;
    public static final int FIELDS = 7;

    /** Этап 6.1: блок слотов процветания идёт после потребностей. */
    public static final int PROSPERITY_INDEX = 1 + MAX_NEEDS * FIELDS;
    public static final int PROSPERITY_FIELDS = 3;
    public static final int DATA_SIZE = PROSPERITY_INDEX + PROSPERITY_FIELDS;

    private final SimpleContainerData data;

    /** Только на сервере: деревня и мир, из которых пересчитываются данные. */
    private final VillageData village;
    private final ServerLevel level;

    /** Клиентская заглушка — значения приходят пакетами от сервера. */
    public RegistryMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainerData(DATA_SIZE), null, null);
    }

    /** Серверное окно: данные берутся из VillageData. */
    public RegistryMenu(int id, Inventory inv, VillageData village, ServerLevel level) {
        this(id, inv, new SimpleContainerData(DATA_SIZE), village, level);
        refreshData();
    }

    private RegistryMenu(int id, Inventory inv, SimpleContainerData data, VillageData village, ServerLevel level) {
        super(ModContent.REGISTRY_MENU.get(), id);
        this.data = data;
        this.village = village;
        this.level = level;
        addDataSlots(data);
    }

    /** Пересчитать данные из деревни и сразу разослать изменившиеся слоты клиенту. */
    public void refreshAndSync() {
        refreshData();
        broadcastChanges();
    }

    private void refreshData() {
        if (village == null || level == null) return;
        long day = level.getDayTime() / 24000L;
        int count = Math.min(MAX_NEEDS, village.getNeeds().size());
        data.set(0, count);

        for (int i = 0; i < MAX_NEEDS; i++) {
            int base = 1 + i * FIELDS;
            if (i < count) {
                TradeNeed n = village.getNeeds().get(i);
                boolean grace = n.expireDay >= 0;
                long changeDay = n.changeDay >= 0 ? n.changeDay : village.nextChangeDay;
                long days = grace ? (n.expireDay - day) : (changeDay - day);
                if (days < 0) days = 0;
                data.set(base, BuiltInRegistries.ITEM.getId(BuiltInRegistries.ITEM.get(n.itemId)));
                data.set(base + 1, n.filledAmount);
                data.set(base + 2, n.targetAmount);
                data.set(base + 3, (int) Math.round(n.getCurrentPricePerItem() * 1000.0));
                data.set(base + 4, BuiltInRegistries.VILLAGER_PROFESSION.getId(BuiltInRegistries.VILLAGER_PROFESSION.get(n.professionId)));
                data.set(base + 5, (int) days);
                data.set(base + 6, grace ? 1 : 0);
            } else {
                for (int k = 0; k < FIELDS; k++) data.set(base + k, 0);
            }
        }

        ProsperityLevel lvl = ProsperityLevel.fromPoints(village.prosperity);
        data.set(PROSPERITY_INDEX, village.prosperity);
        data.set(PROSPERITY_INDEX + 1, lvl.ordinal());
        data.set(PROSPERITY_INDEX + 2, lvl.getNextThreshold());
    }

    /** Есть ли у меню живые данные (серверная сторона). */
    public boolean isLive() { return village != null && level != null; }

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
