package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import dev.arbor.gtnn.common.machine.multiblock.ChemicalPlantMachine;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChemicalPlantMachine.class, remap = false)
public abstract class GTNNChemicalPlantRecipeMixin extends WorkableElectricMultiblockMachine {
    @Shadow private int voltageTier;

    protected GTNNChemicalPlantRecipeMixin(IMachineBlockEntity holder) { super(holder); }

    @Inject(method = "getRealRecipe", at = @At("HEAD"))
    private void superflatcore$explainVoltageRejection(GTRecipe recipe, CallbackInfoReturnable<GTRecipe> cir) {
        int requiredTier = RecipeHelper.getRecipeEUtTier(recipe);
        if (voltageTier < 9 && requiredTier > voltageTier) {
            // GTNN returns null here before the usual recipe checks can report a reason.
            RecipeLogic.putFailureReason(getRecipeLogic(), recipe, Component.translatable(
                    "superflatcore.multiblock.chemical_plant.voltage_tier",
                    GTValues.VNF[voltageTier], GTValues.VNF[requiredTier]));
        }
    }

    @Inject(method = "addDisplayText", at = @At("TAIL"))
    private void superflatcore$displayVoltageRejection(List<Component> text, CallbackInfo ci) {
        if (!isFormed() || !getRecipeLogic().isIdle()) return;
        getRecipeLogic().getFailureReasons().stream()
                .filter(reason -> reason != null && reason.getContents() instanceof TranslatableContents contents
                        && contents.getKey().equals("superflatcore.multiblock.chemical_plant.voltage_tier"))
                .findFirst().ifPresent(reason -> text.add(reason.copy().withStyle(ChatFormatting.RED)));
    }
}
