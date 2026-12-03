package com.createvillagetrade;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue DAILY_EMERALD_LIMIT;
    public static final ModConfigSpec.DoubleValue DAILY_CONSUMPTION_PERCENT;
    public static final ModConfigSpec.DoubleValue PROSPERITY_PER_EMERALD;

    /** Этап 7.1: торговый причал. */
    public static final ModConfigSpec.IntValue DOCK_RADIUS;
    public static final ModConfigSpec.DoubleValue CARAVAN_BONUS;
    public static final ModConfigSpec.DoubleValue SHIP_BONUS;
    public static final ModConfigSpec.DoubleValue SHIP_LIMIT_FACTOR;

    /** Этап 7.13: торговый терминал и обозы. */
    public static final ModConfigSpec.IntValue DISPATCH_INTERVAL;
    public static final ModConfigSpec.IntValue DISPATCH_MAX_ITEMS;
    public static final ModConfigSpec.DoubleValue CART_SPEED;
    public static final ModConfigSpec.IntValue CART_PARK_TICKS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        DAILY_EMERALD_LIMIT = builder
                .comment("Максимум изумрудов за один игровой день на деревню")
                .defineInRange("dailyEmeraldLimit", 64, 0, 1000000);

        DAILY_CONSUMPTION_PERCENT = builder
                .comment("Доля потребности, потребляемая за день (0.25 = 25%)")
                .defineInRange("dailyConsumptionPercent", 0.25, 0.0, 1.0);

        PROSPERITY_PER_EMERALD = builder
                .comment("Сколько очков процветания даёт 1 выданный изумруд")
                .defineInRange("prosperityPerEmerald", 2.0, 0.0, 1000.0);

        builder.comment("--- Торговый причал (этап 7.1) ---").push("dock");

        DOCK_RADIUS = builder
                .comment("Радиус, в котором причал ищет транспорт с грузом")
                .defineInRange("radius", 8, 2, 32);

        CARAVAN_BONUS = builder
                .comment("Надбавка к цене за доставку караваном/вагонеткой (0.10 = +10%)")
                .defineInRange("caravanBonus", 0.10, 0.0, 2.0);

        SHIP_BONUS = builder
                .comment("Надбавка к цене за доставку кораблём (0.25 = +25%)")
                .defineInRange("shipBonus", 0.25, 0.0, 2.0);

        SHIP_LIMIT_FACTOR = builder
                .comment("Множитель суточного лимита для морских поставок (1.5 = +50%)")
                .defineInRange("shipLimitFactor", 1.5, 1.0, 4.0);

        builder.pop();

        builder.comment("--- Торговый терминал и обозы (этап 7.13) ---").push("dispatch");

        DISPATCH_INTERVAL = builder
                .comment("Как часто терминал снаряжает обоз, в тиках (600 = 30 сек)")
                .defineInRange("intervalTicks", 600, 20, 24000);

        DISPATCH_MAX_ITEMS = builder
                .comment("Сколько предметов уходит в один обоз")
                .defineInRange("maxItems", 32, 1, 512);

        CART_SPEED = builder
                .comment("Скорость обоза, блоков за тик (0.35 ≈ 7 блоков/сек)")
                .defineInRange("cartSpeed", 0.35, 0.02, 4.0);

        CART_PARK_TICKS = builder
                .comment("Сколько тиков тележка ждёт разгрузки у деревни")
                .defineInRange("parkTicks", 100, 20, 6000);

        builder.pop();

        SPEC = builder.build();
    }
}
