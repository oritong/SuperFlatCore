package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.gregtechceu.gtceu.common.machine.multiblock.part.MufflerPartMachine;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import com.oritong.superflatcore.recipe.ComponentAssemblyRecipeRules;
import com.oritong.superflatcore.recipe.ComponentAssemblyRecipes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class SteelComponentAssemblyLineMachine extends WorkableElectricMultiblockMachine {
    public static final int MAX_PARALLELS = 32;
    private static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            SteelComponentAssemblyLineMachine.class, WorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER);

    public SteelComponentAssemblyLineMachine(IMachineBlockEntity holder) {
        super(holder);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    private MufflerPartMachine getMuffler() {
        for (var part : getParts()) {
            if (part instanceof MufflerPartMachine muffler) {
                return muffler;
            }
        }
        return null;
    }

    @Override
    protected GTRecipe getRealRecipe(GTRecipe recipe) {
        // Assembler recipes can make MV or higher components at LV EU/t; gate by the outputs themselves.
        Component failure = getMufflerFailure(recipe);
        if (failure != null) {
            RecipeLogic.putFailureReason(this, recipe, failure);
            return null;
        }
        return super.getRealRecipe(recipe);
    }

    public static ModifierFunction energyModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof SteelComponentAssemblyLineMachine)) {
            return ModifierFunction.NULL;
        }
        return original -> {
            // Discount only the runtime copy, before overclocking and parallel power checks.
            // The registered recipe retains the assembler's full EU/t for recipe viewers and sync.
            GTRecipe adjusted = original.copy();
            var energyInputs = adjusted.tickInputs.get(EURecipeCapability.CAP);
            if (energyInputs != null) {
                var scaled = new ArrayList<Content>(energyInputs.size());
                for (Content input : energyInputs) {
                    var energy = EURecipeCapability.CAP.of(input.content);
                    scaled.add(new Content(energy.withVoltage(
                            ComponentAssemblyRecipeRules.scaleMachineVoltage(energy.voltage())),
                            input.chance, input.maxChance, input.tierChanceBoost));
                }
                adjusted.tickInputs.put(EURecipeCapability.CAP, scaled);
            }
            return adjusted;
        };
    }

    public static ModifierFunction parallelModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof SteelComponentAssemblyLineMachine line)) {
            return ModifierFunction.NULL;
        }
        int parallels = ParallelLogic.getParallelAmountWithoutEU(machine, recipe, MAX_PARALLELS);
        if (parallels <= 0) {
            return ModifierFunction.NULL;
        }
        long recipeEUt = recipe.getInputEUt().getTotalEU();
        if (recipeEUt > 0) {
            // The component-tier gate is independent of the combined power drawn by parallel operations.
            long availableEUt = line.getParallelSupplyVoltage();
            if (availableEUt < recipeEUt) {
                return ModifierFunction.cancel(
                        Component.translatable("gtceu.recipe_modifier.insufficient_voltage"));
            }
            parallels = (int) Math.min(parallels, availableEUt / recipeEUt);
        }
        return ModifierFunction.builder()
                .modifyAllContents(ContentModifier.multiplier(parallels))
                .eutMultiplier(parallels)
                .parallels(parallels)
                .build();
    }

    public static ModifierFunction durationModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof SteelComponentAssemblyLineMachine)) {
            return ModifierFunction.NULL;
        }
        return ModifierFunction.builder()
                .durationMultiplier(2)
                .build();
    }

    private long getParallelSupplyVoltage() {
        return super.getOverclockVoltage();
    }

    private Component getMufflerFailure() {
        MufflerPartMachine muffler = getMuffler();
        if (muffler == null || !muffler.isFrontFaceFree()) {
            return Component.translatable("gtceu.multiblock.universal.muffler_obstructed");
        }
        var inventory = muffler.getInventory();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty() || stack.getCount() < Math.min(stack.getMaxStackSize(), inventory.getSlotLimit(slot))) {
                return null;
            }
        }
        return Component.translatable("superflatcore.multiblock.muffler_full");
    }

    private Component getMufflerFailure(GTRecipe recipe) {
        Component failure = getMufflerFailure();
        if (failure != null || recipe == null) {
            return failure;
        }
        MufflerPartMachine muffler = getMuffler();
        int requiredTier = ComponentAssemblyRecipes.getRequiredComponentTier(recipe);
        if (!ComponentAssemblyRecipeRules.isMufflerTierSufficient(muffler.getTier(), requiredTier)) {
            return Component.translatable("superflatcore.multiblock.insufficient_component_muffler_tier",
                    GTValues.VNF[requiredTier]);
        }
        return null;
    }

    @Override
    public boolean beforeWorking(GTRecipe recipe) {
        Component failure = getMufflerFailure(recipe);
        if (failure != null) {
            // The hatch may change between recipe search and setup; keep the reason in the idle failure list.
            RecipeLogic.putFailureReason(this, recipe, failure);
            return false;
        }
        return super.beforeWorking(recipe);
    }

    @Override
    public boolean keepSubscribing() {
        // Muffler recovery slots are not recipe inputs and do not notify the controller when emptied.
        return isFormed();
    }

    @Override
    protected RecipeLogic createRecipeLogic(Object... args) {
        // Ordinary recipe matching deliberately combines all buses without assembly-line ordering.
        return new RecipeLogic(this) {
            @Override
            public void handleRecipeWorking() {
                Component failure = getMufflerFailure(lastRecipe);
                if (failure != null) {
                    // Pause before tick IO: retain the batch and progress, and consume no EU while full.
                    setWaiting(failure);
                    return;
                }
                super.handleRecipeWorking();
            }
        };
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        if (isFormed()) {
            textList.add(Component.translatable("superflatcore.multiblock.fixed_parallel", MAX_PARALLELS));
        }
    }
}
