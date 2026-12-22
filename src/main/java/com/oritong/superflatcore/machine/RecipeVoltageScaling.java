package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;

import java.util.ArrayList;
import java.util.function.LongUnaryOperator;

/** Shared voltage-scaling helper for multiblock energy modifiers. */
final class RecipeVoltageScaling {
    private RecipeVoltageScaling() {}

    static GTRecipe scaleEnergyInputs(GTRecipe original, LongUnaryOperator voltageScaler) {
        GTRecipe adjusted = original.copy();
        var energyInputs = adjusted.tickInputs.get(EURecipeCapability.CAP);
        if (energyInputs != null) {
            var scaled = new ArrayList<Content>(energyInputs.size());
            for (Content input : energyInputs) {
                var energy = EURecipeCapability.CAP.of(input.content);
                scaled.add(new Content(energy.withVoltage(voltageScaler.applyAsLong(energy.voltage())),
                        input.chance, input.maxChance, input.tierChanceBoost));
            }
            adjusted.tickInputs.put(EURecipeCapability.CAP, scaled);
        }
        return adjusted;
    }
}
