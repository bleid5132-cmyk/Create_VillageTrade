package com.createvillagetrade.data;

import com.createvillagetrade.Config;
import net.minecraft.network.chat.Component;

/**
 * Этап 7.1: способ доставки груза в деревню.
 * Разный транспорт → разная выгода.
 */
public enum DeliveryKind {
    NONE("none"),
    CARAVAN("caravan"),
    SHIP("ship");

    private final String key;

    DeliveryKind(String key) { this.key = key; }

    public String getTranslationKey() { return "create_villagetrade.delivery." + key; }

    public Component displayName() { return Component.translatable(getTranslationKey()); }

    /** Множитель цены: транспорт платит щедрее, чем ручная сдача. */
    public double priceFactor() {
        switch (this) {
            case CARAVAN: return 1.0 + Config.CARAVAN_BONUS.get();
            case SHIP: return 1.0 + Config.SHIP_BONUS.get();
            default: return 1.0;
        }
    }

    /** Множитель суточного лимита: морской «импорт» позволяет больше. */
    public double limitFactor() {
        return this == SHIP ? Config.SHIP_LIMIT_FACTOR.get() : 1.0;
    }

    public static DeliveryKind byOrdinal(int ordinal) {
        DeliveryKind[] all = values();
        if (ordinal < 0 || ordinal >= all.length) return NONE;
        return all[ordinal];
    }
}
