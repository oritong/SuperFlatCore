package com.oritong.superflatcore.machine;

/**
 * Internal bridge implemented by {@link com.oritong.superflatcore.mixin.RecipeLogicMixin} to store
 * and tick per-machine running duration.
 */
public interface IRunningDurationLogic {
    long superflatcore$getRunningDurationTicks();

    void superflatcore$setRunningDurationTicks(long ticks);

    void superflatcore$updateRunningDurationSubscription();
}
