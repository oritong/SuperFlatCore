package com.oritong.superflatcore.machine;

/**
 * Internal bridge implemented by {@link com.oritong.superflatcore.mixin.RecipeLogicMixin} to store
 * and tick per-machine Machine Soul Activity.
 */
public interface IMachineSoulActivityLogic {
    long superflatcore$getMachineSoulActivityTicks();

    void superflatcore$setMachineSoulActivityTicks(long ticks);

    void superflatcore$updateMachineSoulActivitySubscription();
}
