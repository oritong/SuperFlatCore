package com.oritong.superflatcore.machine;

import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;

/**
 * Pure pattern and mana-requirement rules for {@link GlimmerSoakingMachine}.
 */
public final class GlimmerSoakingRules {
    public static final String MANA_DATA_KEY = "superflatcore:mana";
    public static final int MAX_PARALLEL = Integer.MAX_VALUE;

    public static final String[][] PATTERN_AISLES = {
            { "HDDDH", "GAAAG", "CBBBC", "CBBBC", "GAAAG", "CC CC" },
            { "DFFFD", "AEEEA", "B K B", "B I B", "A J A", "CAAAC" },
            { "DFMFD", "AEEEA", "BI IB", "BK JB", "AI LA", " ANA " },
            { "DFFFD", "AEEEA", "B J B", "B L B", "A K A", "CAAAC" },
            { "HDDDH", "GA@AG", "CBBBC", "CBBBC", "GAAAG", "CC CC" }
    };

    private GlimmerSoakingRules() {}

    public static long resolveRequiredMana(@Nullable CompoundTag data) {
        if (data == null || !data.contains(MANA_DATA_KEY)) {
            return 0L;
        }
        return Math.max(0L, data.getLong(MANA_DATA_KEY));
    }

    public static int calculateMaxParallel(int itemParallel, long storedMana, long requiredManaPerRun) {
        if (itemParallel <= 0) {
            return 0;
        }
        if (requiredManaPerRun <= 0L) {
            return itemParallel;
        }
        if (storedMana < requiredManaPerRun) {
            return 0;
        }
        return (int) Math.min(itemParallel, storedMana / requiredManaPerRun);
    }

    public static long saturatedMultiply(long left, long right) {
        if (left <= 0L || right <= 0L) {
            return 0L;
        }
        return left > Long.MAX_VALUE / right ? Long.MAX_VALUE : left * right;
    }
}
