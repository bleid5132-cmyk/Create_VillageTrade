package com.createvillagetrade;

import com.createvillagetrade.data.ProsperityLevel;
import com.createvillagetrade.data.TradeNeed;
import com.createvillagetrade.data.VillageData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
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

    /** Клиентская заглушка — значения приходят пакетами от сервера. */
    public RegistryMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainerData(DATA_SIZE));
    }

    /** Серверное окно: данные читаются из VillageData в реальном времени. */
    public RegistryMenu(int id, Inventory inv, VillageData village, ServerLevel level) {
        this(id, inv, village == null ? new SimpleContainerData(DATA_SIZE) : new LiveData(village, level));
    }

    private RegistryMenu(int id, Inventory inv, ContainerData data) {
        super(ModContent.REGISTRY_MENU.get(), id);
        this.data = data;
        addDataSlots(data);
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

    /**
     * Живые данные: каждый опрос отдаёт актуальное состояние деревни,
     * поэтому AbstractContainerMenu.broadcastChanges() рассылает изменения
     * клиенту каждый тик — окно обновляется без перезахода.
     */
    private static final class LiveData implements ContainerData {
        private final VillageData village;
        private final ServerLevel level;
        private int[] cache;
        private long cacheTick = Long.MIN_VALUE;

        LiveData(VillageData village, ServerLevel level) {
            this.village = village;
            this.level = level;
        }

        @Override
        public int getCount() { return DATA_SIZE; }

        @Override
        public int get(int index) {
            long now = level.getGameTime();
            if (cache == null || cacheTick != now) {
                cache = build();
                cacheTick = now;
            }
            if (index < 0 || index >= cache.length) return 0;
            return cache[index];
        }

        @Override
        public void set(int index, int value) {
            // сервер отдаёт значения из VillageData, запись не нужна
        }

        private int[] build() {
            int[] d = new int[DATA_SIZE];
            long day = level.getDayTime() / 24000L;
            int count = Math.min(MAX_NEEDS, village.getNeeds().size());
            d[0] = count;
            int i = 0;
            for (TradeNeed n : village.getNeeds()) {
                if (i >= count) break;
                int base = 1 + i * FIELDS;
                boolean grace = n.expireDay >= 0;
                long changeDay = n.changeDay >= 0 ? n.changeDay : village.nextChangeDay;
                long days = grace ? (n.expireDay - day) : (changeDay - day);
                if (days < 0) days = 0;
                d[base] = BuiltInRegistries.ITEM.getId(BuiltInRegistries.ITEM.get(n.itemId));
                d[base + 1] = n.filledAmount;
                d[base + 2] = n.targetAmount;
                d[base + 3] = (int) Math.round(n.getCurrentPricePerItem() * 1000.0);
                d[base + 4] = BuiltInRegistries.VILLAGER_PROFESSION.getId(BuiltInRegistries.VILLAGER_PROFESSION.get(n.professionId));
                d[base + 5] = (int) days;
                d[base + 6] = grace ? 1 : 0;
                i++;
            }

            ProsperityLevel levelEnum = ProsperityLevel.fromPoints(village.prosperity);
            d[PROSPERITY_INDEX] = village.prosperity;
            d[PROSPERITY_INDEX + 1] = levelEnum.ordinal();
            d[PROSPERITY_INDEX + 2] = levelEnum.getNextThreshold();
            return d;
        }
    }
}
