package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.capability.IControllable;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = MetaMachine.class, remap = false)
public abstract class SoftMalletInstantStopMixin {
    @Redirect(method = "onSoftMalletClick", at = @At(value = "INVOKE",
            target = "Lcom/gregtechceu/gtceu/api/capability/IControllable;setWorkingEnabled(Z)V"), remap = false)
    private void superflatcore$stopImmediately(IControllable controllable, boolean workingEnabled) {
        controllable.setWorkingEnabled(workingEnabled);
        if (workingEnabled) {
            return;
        }

        RecipeLogic recipeLogic;
        if (controllable instanceof IRecipeLogicMachine machine) {
            recipeLogic = machine.getRecipeLogic();
        } else if (controllable instanceof RecipeLogic logic) {
            recipeLogic = logic;
        } else {
            return;
        }

        // Suspend the current batch in place; resetting it would discard its consumed inputs.
        recipeLogic.setSuspendAfterFinish(false);
        recipeLogic.setStatus(RecipeLogic.Status.SUSPEND);
    }

    @ModifyConstant(method = "onSoftMalletClick",
            constant = @Constant(stringValue = "behaviour.soft_hammer.disabled_cycle"), remap = false)
    private String superflatcore$immediateStopMessage(String original) {
        return "behaviour.soft_hammer.disabled";
    }
}
