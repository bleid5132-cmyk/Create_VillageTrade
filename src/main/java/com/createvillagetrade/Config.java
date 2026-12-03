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

        SPEC = builder.build();
    }
}
