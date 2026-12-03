package com.createvillagetrade.data;

import net.minecraft.network.chat.Component;

/**
 * Этап 6.1: уровень процветания деревни.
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
