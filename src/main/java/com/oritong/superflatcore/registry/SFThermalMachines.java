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
import com.gregtechceu.gtceu.common.data.GCYMRecipeTypes;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.oritong.superflatcore.machine.BlazeThermalMultiblockMachine;
import com.oritong.superflatcore.machine.ColdIceFreezerMachine;
import com.oritong.superflatcore.machine.ThermalMachinesRules;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

import static com.gregtechceu.gtceu.api.pattern.Predicates.abilities;
import static com.gregtechceu.gtceu.api.pattern.Predicates.autoAbilities;
import static com.gregtechceu.gtceu.api.pattern.Predicates.blocks;
import static com.gregtechceu.gtceu.api.pattern.Predicates.controller;
import static com.gregtechceu.gtceu.api.pattern.Predicates.frames;

/** Registers migrated Blaze Blast Furnace, Blaze Blast Smelter, and Cold Ice Freezer multiblocks. */
public final class SFThermalMachines {
    private static final ResourceLocation BLAZE_CASING_ID = new ResourceLocation("kubejs", "blaze_casing");
    private static final ResourceLocation COLD_ICE_CASING_ID = new ResourceLocation("kubejs", "cold_ice_casing");
    private static final ResourceLocation MAR_M_200_FRAME_ID = new ResourceLocation("gtceu", "mar_m_200_steel_frame");
    private static final ResourceLocation BLAZE_CASING_TEX = new ResourceLocation("kubejs", "block/blaze_casing");
    private static final ResourceLocation COLD_ICE_CASING_TEX = new ResourceLocation("kubejs", "block/cold_ice_casing");

    public static MultiblockMachineDefinition BLAZE_BLAST_FURNACE;
    public static MultiblockMachineDefinition BLAZE_BLAST_SMELTER;
    public static MultiblockMachineDefinition COLD_ICE_FREEZER;

    private SFThermalMachines() {}

    public static void registerMachines(GTCEuAPI.RegisterEvent<ResourceLocation, MachineDefinition> event) {
        if (BLAZE_BLAST_FURNACE == null) {
            BLAZE_BLAST_FURNACE = SFRegistrate.REGISTRATE
                    .multiblock("blaze_blast_furnace",
                            holder -> new BlazeThermalMultiblockMachine(holder, ThermalMachinesRules.BLAZE_FURNACE_FUEL_COEFF))
                    .langValue("Blaze Blast Furnace")
                    .rotationState(RotationState.ALL)
                    .recipeType(GTRecipeTypes.BLAST_RECIPES)
                    .recipeModifiers(
                            BlazeThermalMultiblockMachine::recipeModifier,
                            GTRecipeModifiers.OC_PERFECT_SUBTICK,
                            GTRecipeModifiers.BATCH_MODE)
                    .appearanceBlock(() -> SFBlockLookup.requireBlock(BLAZE_CASING_ID))
                    .pattern(SFThermalMachines::buildBlazeFurnacePattern)
                    .workableCasingModel(BLAZE_CASING_TEX, GTCEu.id("block/multiblock/blast_furnace"))
                    .register();
        }
        if (BLAZE_BLAST_SMELTER == null) {
            BLAZE_BLAST_SMELTER = SFRegistrate.REGISTRATE
                    .multiblock("blaze_blast_smelter",
                            holder -> new BlazeThermalMultiblockMachine(holder, ThermalMachinesRules.BLAZE_SMELTER_FUEL_COEFF))
                    .langValue("Blaze Blast Smelter")
                    .rotationState(RotationState.ALL)
                    .recipeType(GCYMRecipeTypes.ALLOY_BLAST_RECIPES)
                    .recipeModifiers(
                            BlazeThermalMultiblockMachine::recipeModifier,
                            GTRecipeModifiers.OC_PERFECT_SUBTICK,
                            GTRecipeModifiers.BATCH_MODE)
                    .appearanceBlock(() -> SFBlockLookup.requireBlock(BLAZE_CASING_ID))
                    .pattern(SFThermalMachines::buildBlazeSmelterPattern)
                    .workableCasingModel(BLAZE_CASING_TEX, GTCEu.id("block/multiblock/blast_furnace"))
                    .register();
        }
        if (COLD_ICE_FREEZER == null) {
            COLD_ICE_FREEZER = SFRegistrate.REGISTRATE
                    .multiblock("cold_ice_freezer", ColdIceFreezerMachine::new)
                    .langValue("Cold Ice Freezer")
                    .rotationState(RotationState.ALL)
                    .recipeType(GTRecipeTypes.VACUUM_RECIPES)
                    .recipeModifiers(
                            ColdIceFreezerMachine::recipeModifier,
                            GTRecipeModifiers.OC_PERFECT_SUBTICK,
                            GTRecipeModifiers.BATCH_MODE)
                    .appearanceBlock(() -> SFBlockLookup.requireBlock(COLD_ICE_CASING_ID))
                    .pattern(SFThermalMachines::buildColdIceFreezerPattern)
                    .workableCasingModel(COLD_ICE_CASING_TEX, GTCEu.id("block/multiblock/vacuum_freezer"))
                    .register();
        }
    }

    public static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (!GTCEu.id("item").equals(event.getTabKey().location())) {
            return;
        }
        if (BLAZE_BLAST_FURNACE != null) {
            event.accept(BLAZE_BLAST_FURNACE.asStack());
        }
        if (BLAZE_BLAST_SMELTER != null) {
            event.accept(BLAZE_BLAST_SMELTER.asStack());
        }
        if (COLD_ICE_FREEZER != null) {
            event.accept(COLD_ICE_FREEZER.asStack());
        }
    }

    private static BlockPattern buildBlazeFurnacePattern(MultiblockMachineDefinition definition) {
        Block blazeCasing = SFBlockLookup.requireBlock(BLAZE_CASING_ID);
        Block marM200Frame = SFBlockLookup.requireBlock(MAR_M_200_FRAME_ID);
        FactoryBlockPattern builder = FactoryBlockPattern.start();
        for (String[] aisle : ThermalMachinesRules.BLAZE_BLAST_FURNACE_AISLES) {
            builder.aisle(aisle);
        }
        return builder
                .where('B', controller(blocks(definition.get())))
                .where('A', blocks(blazeCasing)
                        .or(autoAbilities(definition.getRecipeTypes()))
                        .or(abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                        .or(abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1))
                        .or(abilities(PartAbility.INPUT_LASER).setMaxGlobalLimited(1)))
                .where('C', blocks(marM200Frame))
                .where('E', abilities(PartAbility.MUFFLER).setExactLimit(4))
                .where('D', Predicates.heatingCoils())
                .build();
    }

    private static BlockPattern buildBlazeSmelterPattern(MultiblockMachineDefinition definition) {
        Block blazeCasing = SFBlockLookup.requireBlock(BLAZE_CASING_ID);
        FactoryBlockPattern builder = FactoryBlockPattern.start();
        for (String[] aisle : ThermalMachinesRules.BLAZE_BLAST_SMELTER_AISLES) {
            builder.aisle(aisle);
        }
        return builder
                .where('K', controller(blocks(definition.get())))
                .where('A', blocks(blazeCasing)
                        .or(autoAbilities(definition.getRecipeTypes()))
                        .or(abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                        .or(abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1))
                        .or(abilities(PartAbility.INPUT_LASER).setMaxGlobalLimited(1)))
                .where('F', Predicates.heatingCoils())
                .where('B', frames(GTMaterials.NaquadahAlloy))
                .where('I', abilities(PartAbility.MUFFLER).setExactLimit(5))
                .where('C', blocks(GCYMBlocks.HEAT_VENT.get()))
                .where('E', blocks(GCYMBlocks.CASING_ATOMIC.get()))
                .build();
    }

    private static BlockPattern buildColdIceFreezerPattern(MultiblockMachineDefinition definition) {
        Block coldIceCasing = SFBlockLookup.requireBlock(COLD_ICE_CASING_ID);
        Block marM200Frame = SFBlockLookup.requireBlock(MAR_M_200_FRAME_ID);
        FactoryBlockPattern builder = FactoryBlockPattern.start();
        for (String[] aisle : ThermalMachinesRules.COLD_ICE_FREEZER_AISLES) {
            builder.aisle(aisle);
        }
        return builder
                .where('B', controller(blocks(definition.get())))
                .where('A', blocks(coldIceCasing)
                        .or(autoAbilities(definition.getRecipeTypes()))
                        .or(abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                        .or(abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1))
                        .or(abilities(PartAbility.INPUT_LASER).setMaxGlobalLimited(1)))
                .where('F', blocks(coldIceCasing))
                .where('I', abilities(PartAbility.MUFFLER).setExactLimit(2))
                .where('C', blocks(marM200Frame))
                .where('D', blocks(GCYMBlocks.HEAT_VENT.get()))
                .where('E', blocks(GTBlocks.HERMETIC_CASING_LuV.get()))
                .where('G', blocks(GTBlocks.CASING_TEMPERED_GLASS.get()))
                .where('H', blocks(GTBlocks.CASING_TUNGSTENSTEEL_PIPE.get()))
                .build();
    }
}
