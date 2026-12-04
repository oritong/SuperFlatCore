package com.oritong.superflatcore.mixin;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import com.gregtechceu.gtceu.common.data.GTItems;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Pseudo
@Mixin(targets = {
        "appeng.helpers.patternprovider.PatternProviderLogic",
        "net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogic"
}, remap = false)
public abstract class AE2PatternProviderBlockingMixin {
    @Shadow @Final private Set<AEKey> patternInputs;

    @Inject(method = "updatePatterns", at = @At("TAIL"), remap = false)
    private void superflatcore$ignoreConfiguredCircuit(CallbackInfo ci) {
        // Like GTLCore, exclude configuration circuits from the blocking check.
        // AE2 drops secondary data (including circuit configuration) for this set.
        patternInputs.remove(AEItemKey.of(GTItems.PROGRAMMED_CIRCUIT.get()));
    }
}
