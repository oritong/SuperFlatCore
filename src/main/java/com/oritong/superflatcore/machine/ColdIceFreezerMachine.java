package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.IParallelHatch;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Migrated Cold Ice Freezer multiblock machine ({@code superflatcore:cold_ice_freezer}). */
public class ColdIceFreezerMachine extends WorkableElectricMultiblockMachine {
    public ColdIceFreezerMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    public int getIceFuelPerSecond() {
        int clampedTier = Math.max(0, Math.min(GTValues.VA.length - 1, getTier()));
        return ThermalMachinesRules.calculateFluidPerSecond(
                ThermalMachinesRules.COLD_ICE_FREEZER_FUEL_COEFF, GTValues.VA[clampedTier]);
    }

    public static ModifierFunction recipeModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof ColdIceFreezerMachine freezer)) {
            return ModifierFunction.NULL;
        }
        int hatchParallel = freezer.getParallelHatch().map(IParallelHatch::getCurrentParallel).orElse(0);
        int maxParallel = ThermalMachinesRules.resolveMaxParallel(hatchParallel);
        int parallels = ParallelLogic.getParallelAmount(machine, recipe, maxParallel);
        if (parallels <= 0) {
            return ModifierFunction.NULL;
        }
        return ModifierFunction.builder()
                .modifyAllContents(ContentModifier.multiplier(parallels))
                .eutMultiplier(parallels * ThermalMachinesRules.EUT_MULTIPLIER)
                .durationMultiplier(ThermalMachinesRules.DURATION_MULTIPLIER)
                .parallels(parallels)
                .build();
    }

    @Override
    public boolean beforeWorking(@Nullable GTRecipe recipe) {
        if (!super.beforeWorking(recipe)) {
            return false;
        }
        int needed = getIceFuelPerSecond();
        if (!drainIceFluid(needed, true)) {
            if (recipe != null) {
                RecipeLogic.putFailureReason(this, recipe,
                        Component.translatable("superflatcore.multiblock.cold_ice_freezer.missing_ice"));
            }
            return false;
        }
        return true;
    }

    @Override
    public boolean onWorking() {
        if (!super.onWorking()) {
            return false;
        }
        if (getProgress() % 20 == 0) {
            int needed = getIceFuelPerSecond();
            return drainIceFluid(needed, true) && drainIceFluid(needed, false);
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private boolean drainIceFluid(int amount, boolean simulate) {
        if (amount <= 0 || !GTMaterials.Ice.hasFluid()) {
            return amount <= 0;
        }
        Fluid ice = GTMaterials.Ice.getFluid();
        int remaining = amount;
        for (IRecipeHandler<?> rawHandler : getCapabilitiesFlat(IO.IN, FluidRecipeCapability.CAP)) {
            if (remaining <= 0) {
                break;
            }
            var handler = (IRecipeHandler<FluidIngredient>) rawHandler;
            List<FluidIngredient> ingredients = new ArrayList<>(1);
            ingredients.add(FluidIngredient.of(ice, remaining));
            List<FluidIngredient> leftover = handler.handleRecipeInner(IO.IN, null, ingredients, simulate);
            if (leftover == null || leftover.isEmpty()) {
                remaining = 0;
            } else {
                int notDrained = 0;
                for (FluidIngredient rem : leftover) {
                    notDrained += Math.max(0, rem.getAmount());
                }
                remaining = Math.min(remaining, notDrained);
            }
        }
        return remaining == 0;
    }
}
