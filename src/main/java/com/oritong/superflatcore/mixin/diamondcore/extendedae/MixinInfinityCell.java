package com.oritong.superflatcore.mixin.diamondcore.extendedae;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import com.glodblock.github.extendedae.common.items.InfinityCell;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InfinityCell.class)
public abstract class MixinInfinityCell {
    @Inject(method = "getAsIntMax", at = @At("HEAD"), cancellable = true, remap = false)
    private static void superflatcore$expandMaxCount(AEKey key, CallbackInfoReturnable<Long> cir) {
        cir.setReturnValue(key instanceof AEFluidKey
                ? Long.MAX_VALUE / AEFluidKey.AMOUNT_BUCKET * AEFluidKey.AMOUNT_BUCKET
                : Long.MAX_VALUE);
    }
}
