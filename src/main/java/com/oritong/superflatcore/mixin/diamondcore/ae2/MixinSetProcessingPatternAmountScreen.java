package com.oritong.superflatcore.mixin.diamondcore.ae2;

import appeng.api.stacks.GenericStack;
import appeng.client.gui.me.items.SetProcessingPatternAmountScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SetProcessingPatternAmountScreen.class)
public abstract class MixinSetProcessingPatternAmountScreen {
    @Shadow(remap = false)
    @Final
    private GenericStack currentStack;

    @Inject(method = "getMaxAmount", at = @At("HEAD"), cancellable = true, remap = false)
    private void superflatcore$expandMaxAmount(CallbackInfoReturnable<Long> cir) {
        cir.setReturnValue((long) Integer.MAX_VALUE * this.currentStack.what().getAmountPerUnit());
    }
}
