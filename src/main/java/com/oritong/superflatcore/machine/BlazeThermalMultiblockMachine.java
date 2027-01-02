package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.IParallelHatch;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.CoilWorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Shared implementation for migrated Blaze Blast Furnace and Blaze Blast Smelter multiblocks. */
public class BlazeThermalMultiblockMachine extends CoilWorkableElectricMultiblockMachine {
    private final double blazeFuelCoefficient;

    public BlazeThermalMultiblockMachine(IMachineBlockEntity holder, double blazeFuelCoefficient) {
        super(holder);
        this.blazeFuelCoefficient = blazeFuelCoefficient;
    }

    public int getHeatCapacity() {
        return ThermalMachinesRules.calculateHeatCapacity(getCoilType().getCoilTemperature(), getTier());
    }

    public int getBlazeFuelPerSecond() {
        int clampedTier = Math.max(0, Math.min(GTValues.VA.length - 1, getTier()));
        return ThermalMachinesRules.calculateFluidPerSecond(blazeFuelCoefficient, GTValues.VA[clampedTier]);
    }

    public static ModifierFunction recipeModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof BlazeThermalMultiblockMachine blazeMachine)) {
            return ModifierFunction.NULL;
        }
        if (recipe.data == null || !recipe.data.contains("ebf_temp")
                || recipe.data.getInt("ebf_temp") > blazeMachine.getHeatCapacity()) {
            return ModifierFunction.cancel(Component.translatable("gtceu.recipe_modifier.coil_temperature_too_low"));
        }
        int hatchParallel = blazeMachine.getParallelHatch().map(IParallelHatch::getCurrentParallel).orElse(0);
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
        int needed = getBlazeFuelPerSecond();
        if (!drainBlazeFluid(needed, true)) {
            if (recipe != null) {
                RecipeLogic.putFailureReason(this, recipe,
                        Component.translatable("superflatcore.multiblock.blaze_blast.missing_blaze"));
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
            int needed = getBlazeFuelPerSecond();
            return drainBlazeFluid(needed, true) && drainBlazeFluid(needed, false);
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private boolean drainBlazeFluid(int amount, boolean simulate) {
        if (amount <= 0 || !GTMaterials.Blaze.hasFluid()) {
            return amount <= 0;
        }
        Fluid blaze = GTMaterials.Blaze.getFluid();
        int remaining = amount;
        for (IRecipeHandler<?> rawHandler : getCapabilitiesFlat(IO.IN, FluidRecipeCapability.CAP)) {
            if (remaining <= 0) {
                break;
            }
            var handler = (IRecipeHandler<FluidIngredient>) rawHandler;
            List<FluidIngredient> ingredients = new ArrayList<>(1);
            ingredients.add(FluidIngredient.of(blaze, remaining));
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

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        if (isFormed()) {
            textList.add(Component.translatable(
                    "superflatcore.multiblock.blaze_blast.heat_capacity",
                    Component.literal(String.valueOf(getHeatCapacity())).withStyle(ChatFormatting.RED))
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
