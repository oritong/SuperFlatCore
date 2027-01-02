package com.oritong.superflatcore.recipe;

import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.CoilWorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeCapabilityHolder;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifierList;
import com.oritong.superflatcore.machine.MachineSoulActivityRules;

import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

public final class SFRecipeModifiers {
    public static final double MIN_COIL_EUT_MULTIPLIER =
            com.oritong.superflatcore.machine.ThermalMachinesRules.MIN_COIL_EUT_MULTIPLIER;
    public static final RecipeModifier MULTIPLERECIPE = new MultipleRecipeMarkerModifier();
    public static final RecipeModifier PROPORTIONAL_INPUT = new ProportionalInputModifier();
    /** Safe heating-coil EU/t discount floored at 0.2x for high-tier coils. */
    public static final RecipeModifier COIL_EUT_DISCOUNT = new SafeCoilEutDiscountModifier();
    /**
     * Gives the deep chemical distortion machine four parallel recipes for every
     * complete 100 K its coil is above the recipe temperature.
     */
    public static final RecipeModifier COIL_TEMPERATURE_PARALLEL = new CoilTemperatureParallelModifier();
    public static final RecipeModifier MACHINE_SOUL_ACTIVITY =
            new MachineSoulActivityModifier(MachineSoulActivityRules.UNBOUNDED);

    private SFRecipeModifiers() {}

    public static double safeCoilEutMultiplier(int coilTier) {
        return com.oritong.superflatcore.machine.ThermalMachinesRules.safeCoilEutMultiplier(coilTier);
    }

    public static RecipeModifier machineSoulActivityWithMaxTicks(long maxTicks) {
        return maxTicks <= 0L ? MACHINE_SOUL_ACTIVITY : new MachineSoulActivityModifier(maxTicks);
    }

    public static RecipeModifier machineSoulActivityWithMaxValue(double maxActivity) {
        return machineSoulActivityWithMaxTicks(MachineSoulActivityRules.activityToTicks(maxActivity));
    }

    public static boolean hasMultipleRecipeModifier(MachineDefinition definition) {
        return definition != null && contains(definition.getRecipeModifier());
    }

    public static boolean hasMachineSoulActivityModifier(@Nullable MachineDefinition definition) {
        return definition != null && containsModifier(
                definition.getRecipeModifier(),
                child -> child == MACHINE_SOUL_ACTIVITY || child instanceof MachineSoulActivityModifier);
    }

    public static long resolveMaxMachineSoulActivityTicks(@Nullable MachineDefinition definition) {
        return definition == null ? MachineSoulActivityRules.UNBOUNDED : findMinPositiveMaxTicks(definition.getRecipeModifier());
    }

    public static boolean contains(RecipeModifier modifier) {
        return containsModifier(modifier, child -> child == MULTIPLERECIPE || child instanceof MultipleRecipeMarkerModifier);
    }

    private static boolean containsModifier(@Nullable RecipeModifier modifier, Predicate<RecipeModifier> target) {
        if (modifier == null) {
            return false;
        }
        if (target.test(modifier)) {
            return true;
        }
        if (modifier instanceof RecipeModifierList list) {
            for (RecipeModifier child : list.getModifiers()) {
                if (containsModifier(child, target)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static long findMinPositiveMaxTicks(@Nullable RecipeModifier modifier) {
        if (modifier == null) {
            return MachineSoulActivityRules.UNBOUNDED;
        }
        if (modifier instanceof MachineSoulActivityModifier msa) {
            return Math.max(0L, msa.maxTicks);
        }
        if (modifier instanceof RecipeModifierList list) {
            long minCap = MachineSoulActivityRules.UNBOUNDED;
            for (RecipeModifier child : list.getModifiers()) {
                long cap = findMinPositiveMaxTicks(child);
                if (cap > 0L && (minCap <= 0L || cap < minCap)) {
                    minCap = cap;
                }
            }
            return minCap;
        }
        return MachineSoulActivityRules.UNBOUNDED;
    }

    private static final class MultipleRecipeMarkerModifier implements RecipeModifier {
        @Override
        public ModifierFunction getModifier(MetaMachine machine, GTRecipe recipe) {
            return ModifierFunction.IDENTITY;
        }

        @Override
        public String toString() {
            return "GTRecipeModifiers.MULTIPLERECIPE";
        }
    }

    private static final class ProportionalInputModifier implements RecipeModifier {
        @Override
        public ModifierFunction getModifier(MetaMachine machine, GTRecipe recipe) {
            if (machine instanceof IRecipeCapabilityHolder holder) {
                return modifiedRecipe -> ProportionalInputLogic.applyModifier(holder, modifiedRecipe);
            }
            return ProportionalInputLogic::tagRecipe;
        }

        @Override
        public String toString() {
            return "GTRecipeModifiers.PROPORTIONAL_INPUT";
        }
    }

    private static final class CoilTemperatureParallelModifier implements RecipeModifier {
        @Override
        public ModifierFunction getModifier(MetaMachine machine, GTRecipe recipe) {
            if (!(machine instanceof CoilWorkableElectricMultiblockMachine coilMachine)
                    || !recipe.data.contains("ebf_temp")) {
                return ModifierFunction.IDENTITY;
            }

            int temperatureDifference = coilMachine.getCoilType().getCoilTemperature()
                    - recipe.data.getInt("ebf_temp");
            int parallels = Math.max(1, (temperatureDifference / 100) * 4);
            return ModifierFunction.builder().parallels(parallels).build();
        }

        @Override
        public String toString() {
            return "SFRecipeModifiers.COIL_TEMPERATURE_PARALLEL";
        }
    }

    private static final class SafeCoilEutDiscountModifier implements RecipeModifier {
        @Override
        public ModifierFunction getModifier(MetaMachine machine, GTRecipe recipe) {
            if (!(machine instanceof CoilWorkableElectricMultiblockMachine coilMachine)) {
                return ModifierFunction.IDENTITY;
            }
            return ModifierFunction.builder()
                    .eutMultiplier(safeCoilEutMultiplier(coilMachine.getCoilTier()))
                    .build();
        }

        @Override
        public String toString() {
            return "SFRecipeModifiers.COIL_EUT_DISCOUNT";
        }
    }

    private static final class MachineSoulActivityModifier implements RecipeModifier {
        private final long maxTicks;

        private MachineSoulActivityModifier(long maxTicks) {
            this.maxTicks = Math.max(0L, maxTicks);
        }

        @Override
        public ModifierFunction getModifier(MetaMachine machine, GTRecipe recipe) {
            return ModifierFunction.IDENTITY;
        }

        @Override
        public String toString() {
            return maxTicks > 0L
                    ? "SFRecipeModifiers.MACHINE_SOUL_ACTIVITY(" + maxTicks + ")"
                    : "SFRecipeModifiers.MACHINE_SOUL_ACTIVITY";
        }
    }
}
