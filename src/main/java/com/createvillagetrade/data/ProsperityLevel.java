package com.createvillagetrade.data;

import net.minecraft.network.chat.Component;

/**
 * Этап 6.1/6.3: уровень процветания деревни и его эффекты.
 * 0-99    — бедная
 * 100-299 — растущая
 * 300+    — процветающая
 */
public enum ProsperityLevel {
    POOR("poor", 0, 100),
    GROWING("growing", 100, 300),
    PROSPEROUS("prosperous", 300, -1);

    private final String key;
    private final int minPoints;
    private final int nextThreshold;

    ProsperityLevel(String key, int minPoints, int nextThreshold) {
        this.key = key;
        this.minPoints = minPoints;
        this.nextThreshold = nextThreshold;
    }

    public int getMinPoints() { return minPoints; }

    /** Порог следующего уровня или -1, если уровень максимальный. */
    public int getNextThreshold() { return nextThreshold; }

    public boolean isMax() { return nextThreshold < 0; }

    public String getTranslationKey() { return "create_villagetrade.prosperity." + key; }

    public Component displayName() { return Component.translatable(getTranslationKey()); }

    /** Сколько очков осталось до следующего уровня (0 для максимального). */
    public int pointsToNext(int points) {
        if (isMax()) return 0;
        return Math.max(0, nextThreshold - points);
    }

    /** "120/300" либо "350 (макс.)" для максимального уровня. */
    public Component progressText(int points) {
        if (isMax()) return Component.translatable("create_villagetrade.prosperity.max", points);
        return Component.literal(points + "/" + nextThreshold);
    }

    // ------------------------------------------------------------------
    // Этап 6.3: эффекты уровня
    // ------------------------------------------------------------------

    /** Сколько дополнительных активных потребностей доступно в деревне. */
    public int needBonus() {
        switch (this) {
            case GROWING: return 1;
            case PROSPEROUS: return 2;
            default: return 0;
        }
    }

    /** Множитель цены за единицу товара (щедрость деревни). */
    public double priceFactor() {
        switch (this) {
            case GROWING: return 1.10;
            case PROSPEROUS: return 1.25;
            default: return 1.0;
        }
    }

    /** Множитель суточного лимита изумрудов. */
    public double limitFactor() {
        switch (this) {
            case GROWING: return 1.25;
            case PROSPEROUS: return 1.50;
            default: return 1.0;
        }
    }

    /** Множитель опыта жителей за поставки. */
    public double xpFactor() {
        switch (this) {
            case GROWING: return 1.25;
            case PROSPEROUS: return 1.50;
            default: return 1.0;
        }
    }

    public int needBonusPercentFree() { return needBonus(); }

    public int priceBonusPercent() { return (int) Math.round((priceFactor() - 1.0) * 100.0); }

    public int limitBonusPercent() { return (int) Math.round((limitFactor() - 1.0) * 100.0); }

    public int xpBonusPercent() { return (int) Math.round((xpFactor() - 1.0) * 100.0); }

    /** Строка с бонусами уровня для окна реестра и команды. */
    public Component bonusText() {
        if (needBonus() == 0 && priceBonusPercent() == 0) {
            return Component.translatable("create_villagetrade.prosperity.bonus.none");
        }
        return Component.translatable("create_villagetrade.prosperity.bonus",
                "+" + needBonus(),
                "+" + priceBonusPercent() + "%",
                "+" + limitBonusPercent() + "%",
                "+" + xpBonusPercent() + "%");
    }

    public static ProsperityLevel fromPoints(int points) {
        if (points >= PROSPEROUS.minPoints) return PROSPEROUS;
        if (points >= GROWING.minPoints) return GROWING;
        return POOR;
    }

    public static ProsperityLevel byOrdinal(int ordinal) {
        ProsperityLevel[] all = values();
        if (ordinal < 0 || ordinal >= all.length) return POOR;
        return all[ordinal];
    }
}
