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
import com.gregtechceu.gtceu.common.data.GCYMBlocks;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.oritong.superflatcore.machine.IsothermalPrecisionExtruderMachine;
import com.oritong.superflatcore.machine.IsothermalPrecisionExtruderRules;
import com.oritong.superflatcore.recipe.SFRecipeModifiers;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Registers the Isothermal Precision Extruder multiblock machine.
 */
public final class SFIsothermalExtruderMachines {
    public static MultiblockMachineDefinition ISOTHERMAL_PRECISION_EXTRUDER;

    private SFIsothermalExtruderMachines() {}

    public static void registerMachines(GTCEuAPI.RegisterEvent<ResourceLocation, MachineDefinition> event) {
        if (ISOTHERMAL_PRECISION_EXTRUDER != null) {
            return;
        }
        ISOTHERMAL_PRECISION_EXTRUDER = SFRegistrate.REGISTRATE
                .multiblock("isothermal_precision_extruder", IsothermalPrecisionExtruderMachine::new)
                .langValue("Warp Multiphase Extrusion Factory")
                .rotationState(RotationState.NON_Y_AXIS)
                .recipeType(GTRecipeTypes.EXTRUDER_RECIPES)
                .recipeModifiers(
                        SFRecipeModifiers.MULTIPLERECIPE,
                        IsothermalPrecisionExtruderMachine::glassInputModifier,
                        IsothermalPrecisionExtruderMachine::energyModifier,
                        GTRecipeModifiers.PARALLEL_HATCH,
                        IsothermalPrecisionExtruderMachine::durationModifier,
                        GTRecipeModifiers.OC_NON_PERFECT_SUBTICK,
                        GTRecipeModifiers.BATCH_MODE)
                .alwaysTryModifyRecipe(true)
                .appearanceBlock(GCYMBlocks.CASING_REACTION_SAFE)
                .pattern(SFIsothermalExtruderMachines::buildPattern)
                .workableCasingModel(
                        GTCEu.id("block/casings/gcym/reaction_safe_mixing_casing"),
                        GTCEu.id("block/multiblock/gcym/large_extruder"))
                .register();
    }

    public static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (ISOTHERMAL_PRECISION_EXTRUDER != null && GTCEu.id("item").equals(event.getTabKey().location())) {
            event.accept(ISOTHERMAL_PRECISION_EXTRUDER.asStack());
        }
    }

    private static BlockPattern buildPattern(MultiblockMachineDefinition definition) {
        Block teleporterFrame = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("mekanism", "teleporter_frame"));
        if (teleporterFrame == null) {
            throw new IllegalStateException("Required block mekanism:teleporter_frame is not registered");
        }
        FactoryBlockPattern builder = FactoryBlockPattern.start();
        for (String[] aisle : IsothermalPrecisionExtruderRules.PATTERN_AISLES) {
            builder.aisle(aisle);
        }
        return builder
                .where('@', Predicates.controller(Predicates.blocks(definition.get())))
                .where('A', Predicates.blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                .where('B', Predicates.blocks(GCYMBlocks.CASING_STRESS_PROOF.get()))
                .where('C', Predicates.blocks(GCYMBlocks.CASING_REACTION_SAFE.get()))
                .where('D', Predicates.blocks(GCYMBlocks.CASING_HIGH_TEMPERATURE_SMELTING.get()))
                .where('E', Predicates.frames(GTMaterials.Steel))
                .where('F', Predicates.blocks(teleporterFrame))
                .where('G', Predicates.heatingCoils())
                .where('H', Predicates.blocks(GCYMBlocks.CASING_SHOCK_PROOF.get()))
                .where('I', Predicates.blocks(GCYMBlocks.CASING_REACTION_SAFE.get())
                        .or(Predicates.abilities(PartAbility.IMPORT_ITEMS).setPreviewCount(1))
                        .or(Predicates.abilities(PartAbility.IMPORT_FLUIDS).setMaxGlobalLimited(1).setPreviewCount(1)))
                .where('J', Predicates.frames(GTMaterials.HastelloyX))
                .where('L', Predicates.blocks(GTBlocks.CASING_TUNGSTENSTEEL_GEARBOX.get()))
                .where('M', Predicates.blocks(GTBlocks.COMPUTER_CASING.get())
                        .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                        .or(Predicates.abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1))
                        .or(Predicates.abilities(PartAbility.MUFFLER).setExactLimit(1))
                        .or(Predicates.abilities(PartAbility.INPUT_ENERGY)
                                .setMinGlobalLimited(1).setMaxGlobalLimited(2).setPreviewCount(1)))
                .where('N', Predicates.blocks(GTBlocks.CASING_TEMPERED_GLASS.get()))
                .where('O', Predicates.blocks(GCYMBlocks.CASING_REACTION_SAFE.get())
                        .or(Predicates.abilities(PartAbility.EXPORT_ITEMS).setPreviewCount(1)))
                .where('P', Predicates.blocks(GTBlocks.CASING_TUNGSTENSTEEL_PIPE.get()))
                .where('Q', Predicates.blocks(GTBlocks.CASING_EXTREME_ENGINE_INTAKE.get()))
                .where('R', Predicates.blocks(GCYMBlocks.SLICING_BLADES.get()))
                .where('S', Predicates.blocks(GTBlocks.CASING_GRATE.get()))
                .where('T', Predicates.blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get()))
                .where(' ', Predicates.any())
                .build();
    }
}
