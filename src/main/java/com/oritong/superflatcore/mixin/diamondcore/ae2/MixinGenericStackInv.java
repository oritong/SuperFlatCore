package com.oritong.superflatcore.mixin.diamondcore.ae2;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.helpers.externalstorage.GenericStackInv;
import com.oritong.superflatcore.config.SFConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GenericStackInv.class)
public abstract class MixinGenericStackInv {
    @Inject(method = "getMaxAmount", at = @At("HEAD"), cancellable = true, remap = false)
    private void getMaxAmountInj(AEKey key, CallbackInfoReturnable<Long> cir) {
        if (SFConfig.INT_SIZED_ME_INTERFACE.get() && key instanceof AEItemKey) {
            cir.setReturnValue((long) Integer.MAX_VALUE);
        }
    }
}
