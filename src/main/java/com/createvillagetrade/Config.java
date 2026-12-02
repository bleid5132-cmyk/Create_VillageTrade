package com.createvillagetrade;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue DAILY_EMERALD_LIMIT;
    public static final ModConfigSpec.DoubleValue DAILY_CONSUMPTION_PERCENT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        DAILY_EMERALD_LIMIT = builder
                .comment("Максимум изумрудов за один игровой день на деревню")
                .defineInRange("dailyEmeraldLimit", 64, 0, 1000000);

        DAILY_CONSUMPTION_PERCENT = builder
                .comment("Доля потребности, потребляемая за день (0.25 = 25%)")
                .defineInRange("dailyConsumptionPercent", 0.25, 0.0, 1.0);

        SPEC = builder.build();
    }
}
