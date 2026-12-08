package com.oritong.superflatcore.integration.kjs;

import com.gregtechceu.gtceu.api.recipe.OverclockingLogic;
import com.gregtechceu.gtceu.api.data.medicalcondition.MedicalCondition;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifierList;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.oritong.superflatcore.machine.RunningDurationAccess;
import com.oritong.superflatcore.recipe.SFRecipeModifiers;

import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

public final class GTRecipeModifiersBridge {
    public static final Function<OverclockingLogic, RecipeModifier> ELECTRIC_OVERCLOCK = GTRecipeModifiers.ELECTRIC_OVERCLOCK;
    public static final RecipeModifier OC_PERFECT = GTRecipeModifiers.OC_PERFECT;
    public static final RecipeModifier OC_NON_PERFECT = GTRecipeModifiers.OC_NON_PERFECT;
    public static final RecipeModifier OC_PERFECT_SUBTICK = GTRecipeModifiers.OC_PERFECT_SUBTICK;
    public static final RecipeModifier OC_NON_PERFECT_SUBTICK = GTRecipeModifiers.OC_NON_PERFECT_SUBTICK;
    public static final BiFunction<MedicalCondition, Integer, RecipeModifier> ENVIRONMENT_REQUIREMENT =
            GTRecipeModifiers.ENVIRONMENT_REQUIREMENT;
    public static final RecipeModifier DEFAULT_ENVIRONMENT_REQUIREMENT = GTRecipeModifiers.DEFAULT_ENVIRONMENT_REQUIREMENT;
    public static final RecipeModifier PARALLEL_HATCH = GTRecipeModifiers.PARALLEL_HATCH;
    public static final RecipeModifier BATCH_MODE = GTRecipeModifiers.BATCH_MODE;
    public static final RecipeModifier MULTIPLERECIPE = SFRecipeModifiers.MULTIPLERECIPE;
    public static final RecipeModifier PROPORTIONAL_INPUT = SFRecipeModifiers.PROPORTIONAL_INPUT;
    public static final RecipeModifier RUNNING_DURATION = SFRecipeModifiers.RUNNING_DURATION;

    private GTRecipeModifiersBridge() {}

    public static RecipeModifierList list(RecipeModifier... modifiers) {
        return new RecipeModifierList(modifiers);
    }

    public static ModifierFunction hatchParallel(MetaMachine machine, GTRecipe recipe) {
        return GTRecipeModifiers.hatchParallel(machine, recipe);
    }

    public static ModifierFunction batchMode(MetaMachine machine, GTRecipe recipe) {
        return GTRecipeModifiers.batchMode(machine, recipe);
    }

    public static ModifierFunction crackerOverclock(MetaMachine machine, GTRecipe recipe) {
        return GTRecipeModifiers.crackerOverclock(machine, recipe);
    }

    public static ModifierFunction ebfOverclock(MetaMachine machine, GTRecipe recipe) {
        return GTRecipeModifiers.ebfOverclock(machine, recipe);
    }

    public static ModifierFunction pyrolyseOvenOverclock(MetaMachine machine, GTRecipe recipe) {
        return GTRecipeModifiers.pyrolyseOvenOverclock(machine, recipe);
    }

    public static ModifierFunction multiSmelterParallel(MetaMachine machine, GTRecipe recipe) {
        return GTRecipeModifiers.multiSmelterParallel(machine, recipe);
    }

    public static RecipeModifier runningDuration() {
        return SFRecipeModifiers.RUNNING_DURATION;
    }

    public static RecipeModifier runningDurationWithMaxTicks(long maxTicks) {
        return SFRecipeModifiers.runningDurationWithMaxTicks(maxTicks);
    }

    public static RecipeModifier runningDurationWithMaxSeconds(double maxSeconds) {
        return SFRecipeModifiers.runningDurationWithMaxSeconds(maxSeconds);
    }

    public static boolean isRunningDurationEnabled(MetaMachine machine) {
        return RunningDurationAccess.isEnabled(machine);
    }

    public static long getRunningDurationTicks(MetaMachine machine) {
        return RunningDurationAccess.getRunningDurationTicks(machine);
    }

    public static double getRunningDurationSeconds(MetaMachine machine) {
        return RunningDurationAccess.getRunningDurationSeconds(machine);
    }

    public static double getRunningDurationProgress(MetaMachine machine, long maxTicks) {
        return RunningDurationAccess.getRunningDurationProgress(machine, maxTicks);
    }

    public static void setRunningDurationTicks(MetaMachine machine, long ticks) {
        RunningDurationAccess.setRunningDurationTicks(machine, ticks);
    }

    public static void addRunningDurationTicks(MetaMachine machine, long deltaTicks) {
        RunningDurationAccess.addRunningDurationTicks(machine, deltaTicks);
    }

    public static void resetRunningDuration(MetaMachine machine) {
        RunningDurationAccess.resetRunningDuration(machine);
    }

    public static void appendRunningDurationDisplay(MetaMachine machine, List<Component> textList) {
        RunningDurationAccess.appendDisplayText(machine, textList);
    }
}
