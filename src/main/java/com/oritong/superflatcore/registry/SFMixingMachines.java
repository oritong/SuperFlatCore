package com.oritong.superflatcore.registry;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.oritong.superflatcore.machine.MechanicalMixingTankMachine;
import com.oritong.superflatcore.machine.MechanicalMixingTankRules;
import com.simibubi.create.AllBlocks;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

/**
 * Registers the Mechanical Mixing Tank multiblock machine.
 */
public final class SFMixingMachines {
    public static MultiblockMachineDefinition MECHANICAL_MIXING_TANK;

    private SFMixingMachines() {}

    public static void registerMachines(GTCEuAPI.RegisterEvent<ResourceLocation, MachineDefinition> event) {
        if (MECHANICAL_MIXING_TANK != null) {
            return;
        }
        MECHANICAL_MIXING_TANK = SFRegistrate.REGISTRATE
                .multiblock("mechanical_mixing_tank", MechanicalMixingTankMachine::new)
                .langValue("Mechanical Mixing Tank")
                .rotationState(RotationState.NON_Y_AXIS)
                .recipeType(GTRecipeTypes.MIXER_RECIPES)
                .recipeModifiers(
                        MechanicalMixingTankMachine::energyModifier,
                        MechanicalMixingTankMachine::parallelModifier,
                        GTRecipeModifiers.OC_NON_PERFECT_SUBTICK,
                        MechanicalMixingTankMachine::durationModifier)
                .alwaysTryModifyRecipe(true)
                .appearanceBlock(GTBlocks.CASING_STAINLESS_CLEAN)
                .pattern(SFMixingMachines::buildPattern)
                .workableCasingModel(
                        GTCEu.id("block/casings/solid/machine_casing_clean_stainless_steel"),
                        GTCEu.id("block/multiblock/gcym/large_mixer"))
                .register();
    }

    public static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (MECHANICAL_MIXING_TANK != null && GTCEu.id("item").equals(event.getTabKey().location())) {
            event.accept(MECHANICAL_MIXING_TANK.asStack());
        }
    }

    private static BlockPattern buildPattern(MultiblockMachineDefinition definition) {
        FactoryBlockPattern builder = FactoryBlockPattern.start();
        for (String[] aisle : MechanicalMixingTankRules.PATTERN_AISLES) {
            builder.aisle(aisle);
        }
        return builder
                .where('A', Predicates.blocks(GTBlocks.CASING_STAINLESS_CLEAN.get())
                        .or(Predicates.autoAbilities(definition.getRecipeTypes()))
                        .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1)))
                .where('B', Predicates.controller(Predicates.blocks(definition.get())))
                .where('C', Predicates.frames(GTMaterials.StainlessSteel))
                .where('D', Predicates.blocks(AllBlocks.MECHANICAL_MIXER.get()))
                .where('E', Predicates.blocks(GTBlocks.CASING_STAINLESS_STEEL_GEARBOX.get()))
                .build();
    }
}
