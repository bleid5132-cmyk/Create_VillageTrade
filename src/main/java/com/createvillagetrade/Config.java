package com.createvillagetrade;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue DAILY_EMERALD_LIMIT;
    public static final ModConfigSpec.DoubleValue DAILY_CONSUMPTION_PERCENT;
    public static final ModConfigSpec.DoubleValue PROSPERITY_PER_EMERALD;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        DAILY_EMERALD_LIMIT = builder
                .comment("Максимум изумрудов за один игровой день на деревню")
                .defineInRange("dailyEmeraldLimit", 64, 0, 1000000);

        DAILY_CONSUMPTION_PERCENT = builder
                .comment("Доля потребности, потребляемая за день (0.25 = 25%)")
                .defineInRange("dailyConsumptionPercent", 0.25, 0.0, 1.0);

        PROSPERITY_PER_EMERALD = builder
                .comment("Сколько очков процветания даёт 1 выданный изумруд (этап 6.1)")
                .defineInRange("prosperityPerEmerald", 2.0, 0.0, 1000.0);

        SPEC = builder.build();
    }
}
