package com.oritong.superflatcore.mixin.diamondcore.bettergtae;

import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.oritong.superflatcore.compat.diamondcore.bettergtae.BetterGtaePatternHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ialdaiaxiariyay.bettergtae.common.machine.multiblock.electric.LargeMolecularAssembler;
import top.ialdaiaxiariyay.bettergtae.common.machine.multiblock.part.CraftingPatternPartMachine;

@Mixin(value = LargeMolecularAssembler.class, remap = false)
public abstract class LargeMolecularAssemblerMixin {
    @Shadow
    private CraftingPatternPartMachine craftingPatternPartMachine;

    @Inject(method = "getGTRecipe", at = @At("HEAD"), cancellable = true, remap = false)
    private void oritongsdiamondcore$getMaxParallelPatternRecipe(CallbackInfoReturnable<GTRecipe> cir) {
        cir.setReturnValue(BetterGtaePatternHelper.buildAssemblerRecipe(
                (WorkableElectricMultiblockMachine) (Object) this, this.craftingPatternPartMachine));
    }
}
