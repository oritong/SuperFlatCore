package com.oritong.superflatcore.mixin;

import appeng.api.stacks.AEKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "appeng.api.stacks.VariantCounter", remap = false)
public abstract class AE2StockCounterMixin {
    @Shadow public abstract long get(AEKey key);
    @Shadow public abstract void set(AEKey key, long amount);

    @Inject(method = "add", at = @At("HEAD"), cancellable = true, remap = false)
    private void superflatcore$capPositiveOverflow(AEKey key, long amount, CallbackInfo ci) {
        // Multiple infinity cells (or infinity plus finite stock) must stay visible.
        // Preserve signed deltas used by crafting calculations and storage updates.
        if (amount > 0 && get(key) > Long.MAX_VALUE - amount) {
            set(key, Long.MAX_VALUE);
            ci.cancel();
        }
    }
}
