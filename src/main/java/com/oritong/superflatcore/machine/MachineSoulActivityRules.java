package com.oritong.superflatcore.machine;

import java.util.Locale;

/**
 * Pure tick-based accumulation and decay rules for the GregTech Machine Soul Activity mechanic.
 *
 * <p>While actively working, an opted-in machine gains {@value #DEFAULT_GAIN_PER_TICK} tick per
 * server tick ({@value #TICKS_PER_ACTIVITY_UNIT} ticks = {@code 1.0} activity). Whenever it is
 * not working (idle, waiting, suspended, or unformed), it decays by
 * {@value #DEFAULT_DECAY_PER_TICK} ticks per server tick down to {@code 0}.</p>
 */
public final class MachineSoulActivityRules {
    public static final long DEFAULT_GAIN_PER_TICK = 1L;
    public static final long DEFAULT_DECAY_PER_TICK = 5L;
    public static final long UNBOUNDED = 0L;
    public static final int TICKS_PER_ACTIVITY_UNIT = 20;

    private MachineSoulActivityRules() {}

    /** Advances activity by one tick using the default +1 / -5 rates. */
    public static long stepTick(long currentTicks, boolean working, long maxTicks) {
        return stepTick(currentTicks, working, DEFAULT_GAIN_PER_TICK, DEFAULT_DECAY_PER_TICK, maxTicks);
    }

    /** Advances activity by one tick using custom positive gain/decay rates. */
    public static long stepTick(long currentTicks, boolean working, long gainPerTick, long decayPerTick, long maxTicks) {
        long clamped = Math.max(0L, currentTicks);
        if (working) {
            long safeGain = Math.max(0L, gainPerTick);
            long next = clamped <= Long.MAX_VALUE - safeGain ? clamped + safeGain : Long.MAX_VALUE;
            return clampTicks(next, maxTicks);
        }
        long safeDecay = Math.max(0L, decayPerTick);
        long decayed = Math.max(0L, clamped - safeDecay);
        return clampTicks(decayed, maxTicks);
    }

    /** Clamps {@code ticks} to {@code [0, maxTicks]} when {@code maxTicks > 0}, or {@code >= 0} otherwise. */
    public static long clampTicks(long ticks, long maxTicks) {
        long nonNegative = Math.max(0L, ticks);
        return maxTicks > 0L ? Math.min(nonNegative, maxTicks) : nonNegative;
    }

    public static double ticksToActivity(long ticks) {
        return Math.max(0L, ticks) / (double) TICKS_PER_ACTIVITY_UNIT;
    }

    public static long activityToTicks(double activity) {
        if (!Double.isFinite(activity) || activity <= 0.0D) {
            return 0L;
        }
        double raw = activity * TICKS_PER_ACTIVITY_UNIT;
        return raw >= (double) Long.MAX_VALUE ? Long.MAX_VALUE : Math.round(raw);
    }

    /** Returns normalized {@code [0, 1]} progress against a positive {@code maxTicks} cap. */
    public static double progressRatio(long ticks, long maxTicks) {
        long nonNegative = Math.max(0L, ticks);
        if (maxTicks <= 0L) {
            return nonNegative > 0L ? 1.0D : 0.0D;
        }
        return Math.min(1.0D, nonNegative / (double) maxTicks);
    }

    public static String formatActivityText(long ticks) {
        return String.format(Locale.ROOT, "%.1f", ticksToActivity(ticks));
    }
}
