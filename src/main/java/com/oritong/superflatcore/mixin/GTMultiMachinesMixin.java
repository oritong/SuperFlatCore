package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifierList;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Allows GregTech's Oil Cracker multiblock to install and use a parallel hatch. */
@Mixin(value = GTMultiMachines.class, remap = false)
public abstract class GTMultiMachinesMixin {
    @Inject(method = "init", at = @At("RETURN"), remap = false)
    private static void superflatcore$allowParallelHatchOnCracker(CallbackInfo ci) {
        MultiblockMachineDefinition cracker = GTMultiMachines.CRACKER;
        cracker.setRecipeModifier(new RecipeModifierList(
                GTRecipeModifiers.PARALLEL_HATCH,
                GTRecipeModifiers::crackerOverclock,
                GTRecipeModifiers.BATCH_MODE));
        cracker.setPatternFactory(() -> FactoryBlockPattern.start()
                .aisle("HCHCH", "HCHCH", "HCHCH")
                .aisle("HCHCH", "H###H", "HCHCH")
                .aisle("HCHCH", "HCOCH", "HCHCH")
                .where('O', Predicates.controller(Predicates.blocks(cracker.get())))
                .where('H', Predicates.blocks(GTBlocks.CASING_STAINLESS_CLEAN.get()).setMinGlobalLimited(12)
                        .or(Predicates.autoAbilities(cracker.getRecipeTypes()))
                        .or(Predicates.autoAbilities(true, true, true)))
                .where('#', Predicates.air())
                .where('C', Predicates.heatingCoils())
                .build());
    }
}
