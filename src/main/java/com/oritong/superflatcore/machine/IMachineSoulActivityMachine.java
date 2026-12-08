package com.oritong.superflatcore.machine;

/**
 * Marker and customization interface for GregTech machines that opt into tracking Machine Soul Activity.
 *
 * <p>Machines gain {@value MachineSoulActivityRules#DEFAULT_GAIN_PER_TICK} tick per working tick by
 * default and lose {@value MachineSoulActivityRules#DEFAULT_DECAY_PER_TICK} ticks per non-working
 * tick down to {@code 0}.</p>
 */
public interface IMachineSoulActivityMachine {
    /** Whether Machine Soul Activity tracking is currently enabled for this machine. */
    default boolean isMachineSoulActivityEnabled() {
        return true;
    }

    /**
     * Optional maximum Machine Soul Activity cap in ticks; {@code <= 0} disables capping (default).
     */
    default long getMaxMachineSoulActivityTicks() {
        return MachineSoulActivityRules.UNBOUNDED;
    }

    /** Per-tick increase while actively working. */
    default long getMachineSoulActivityGainPerTick() {
        return MachineSoulActivityRules.DEFAULT_GAIN_PER_TICK;
    }

    /** Per-tick decay while not working (idle, waiting, suspended, or unformed). */
    default long getMachineSoulActivityDecayPerTick() {
        return MachineSoulActivityRules.DEFAULT_DECAY_PER_TICK;
    }

    /** Whether default controller panel / Jade tooltips should display Machine Soul Activity. */
    default boolean shouldDisplayMachineSoulActivity() {
        return true;
    }

    default long getMachineSoulActivityTicks() {
        return MachineSoulActivityAccess.getActivityTicks(this);
    }

    default double getMachineSoulActivity() {
        return MachineSoulActivityAccess.getActivity(this);
    }
}
