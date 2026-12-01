package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.capability.IControllable;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;

import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = MetaMachine.class, remap = false)
public abstract class SoftMalletInstantStopMixin {
    @Redirect(method = "onSoftMalletClick", at = @At(value = "INVOKE",
            target = "Lcom/gregtechceu/gtceu/api/capability/IControllable;setWorkingEnabled(Z)V"), remap = false)
    private void superflatcore$stopImmediately(IControllable controllable, boolean workingEnabled,
                                              Player player, InteractionHand hand, Direction side,
                                              BlockHitResult hitResult) {
        controllable.setWorkingEnabled(workingEnabled);
        if (workingEnabled || player.isShiftKeyDown()) {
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
    private String superflatcore$immediateStopMessage(String original, Player player, InteractionHand hand,
                                                     Direction side, BlockHitResult hitResult) {
        return player.isShiftKeyDown() ? original : "behaviour.soft_hammer.disabled";
    }
}
