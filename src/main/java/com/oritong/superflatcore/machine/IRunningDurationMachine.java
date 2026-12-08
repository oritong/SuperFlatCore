package com.oritong.superflatcore.machine;

/**
 * Marker/customization interface for GregTech machines that opt into tracking running duration.
 *
 * <p>Machines gain {@value RunningDurationRules#DEFAULT_GAIN_PER_TICK} tick per working tick by
 * default and lose {@value RunningDurationRules#DEFAULT_DECAY_PER_TICK} ticks per non-working tick
 * down to {@code 0}.</p>
 */
public interface IRunningDurationMachine {
    /** Whether running-duration tracking is currently enabled for this machine. */
    default boolean isRunningDurationEnabled() {
        return true;
    }

    /**
     * Optional maximum running duration cap in ticks; {@code <= 0} disables capping (default).
     */
    default long getMaxRunningDurationTicks() {
        return RunningDurationRules.UNBOUNDED;
    }

    /** Per-tick increase while actively working. */
    default long getRunningDurationGainPerTick() {
        return RunningDurationRules.DEFAULT_GAIN_PER_TICK;
    }

    /** Per-tick decay while not working (idle, waiting, suspended, or unformed). */
    default long getRunningDurationDecayPerTick() {
        return RunningDurationRules.DEFAULT_DECAY_PER_TICK;
    }

    /** Whether default controller panel / Jade tooltips should display the running duration line. */
    default boolean shouldDisplayRunningDuration() {
        return true;
    }

    default long getRunningDurationTicks() {
        return RunningDurationAccess.getRunningDurationTicks(this);
    }

    default double getRunningDurationSeconds() {
        return RunningDurationAccess.getRunningDurationSeconds(this);
    }
}
