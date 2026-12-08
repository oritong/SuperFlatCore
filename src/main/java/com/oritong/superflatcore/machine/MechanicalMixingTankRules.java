package com.oritong.superflatcore.machine;

import java.util.Locale;

/**
 * Pure math, scaling, and pattern rules for {@link MechanicalMixingTankMachine}.
 */
public final class MechanicalMixingTankRules {
    public static final int MAX_PARALLELS = 16;
    public static final double MAX_RUNNING_DURATION_SECONDS = 120.0D;
    public static final long MAX_RUNNING_DURATION_TICKS =
            RunningDurationRules.secondsToTicks(MAX_RUNNING_DURATION_SECONDS);
    public static final double BASE_DURATION_MULTIPLIER = 0.9D;
    public static final double MAX_DURATION_MULTIPLIER = 2.7D;
    public static final long VOLTAGE_NUMERATOR = 7L;
    public static final long VOLTAGE_DENOMINATOR = 10L;

    public static final String DURATION_MULTIPLIER_KEY =
            "superflatcore.multiblock.mechanical_mixing_tank.duration_multiplier";

    public static final String[][] PATTERN_AISLES = {
            {
                    "AAA",
                    "AAA",
                    "AAA",
                    "AAA",
                    " C "
            },
            {
                    "AAA",
                    "A A",
                    "A A",
                    "ADA",
                    "CEC"
            },
            {
                    "AAA",
                    "ABA",
                    "AAA",
                    "AAA",
                    " C "
            }
    };

    private MechanicalMixingTankRules() {}

    /** Applies the machine's 0.7x EU/t discount with half-up rounding, keeping positive voltage >= 1. */
    public static long scaleBaseVoltage(long voltage) {
        if (voltage <= 0L) {
            return voltage;
        }
        return Math.max(1L, (voltage / VOLTAGE_DENOMINATOR) * VOLTAGE_NUMERATOR
                + ((voltage % VOLTAGE_DENOMINATOR) * VOLTAGE_NUMERATOR + 5L) / VOLTAGE_DENOMINATOR);
    }

    /**
     * Computes the duration multiplier from continuous running duration:
     * 0.9x at 0s, increasing linearly to 2.7x at 120s (2400 ticks).
     */
    public static double calculateDurationMultiplier(long runningDurationTicks) {
        double progress = RunningDurationRules.progressRatio(runningDurationTicks, MAX_RUNNING_DURATION_TICKS);
        return BASE_DURATION_MULTIPLIER * (1.0D + 2.0D * progress);
    }

    /** Scales recipe duration by the current running-duration multiplier, rounding to >= 1 tick. */
    public static int scaleDuration(int durationTicks, long runningDurationTicks) {
        if (durationTicks <= 0) {
            return 1;
        }
        long scaled = Math.round(durationTicks * calculateDurationMultiplier(runningDurationTicks));
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, scaled));
    }

    public static String formatDurationMultiplier(long runningDurationTicks) {
        return String.format(Locale.ROOT, "%.2fx", calculateDurationMultiplier(runningDurationTicks));
    }
}
