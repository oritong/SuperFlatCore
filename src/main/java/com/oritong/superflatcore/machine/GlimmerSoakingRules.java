package com.oritong.superflatcore.machine;

import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;

/**
 * Pure pattern and mana-requirement rules for {@link GlimmerSoakingMachine}.
 */
public final class GlimmerSoakingRules {
    public static final String MANA_DATA_KEY = "superflatcore:mana";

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
}
