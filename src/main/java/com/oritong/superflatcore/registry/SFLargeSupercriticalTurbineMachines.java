package com.oritong.superflatcore.registry;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.block.IMachineBlock;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.MultiblockShapeInfo;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.lowdragmc.lowdraglib.utils.BlockInfo;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.machine.LargeSupercriticalSteamTurbineMachine;
import com.oritong.superflatcore.machine.LargeSupercriticalSteamTurbineRules;
import com.oritong.superflatcore.recipe.SFRecipeTypes;
import com.oritong.superflatcore.util.AbilityPredicateMetadata;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static com.gregtechceu.gtceu.api.pattern.Predicates.abilities;
import static com.gregtechceu.gtceu.api.pattern.Predicates.blocks;
import static com.gregtechceu.gtceu.api.pattern.Predicates.controller;

/** Registers the 5x5x14 Large Supercritical Steam Turbine multiblock generator. */
public final class SFLargeSupercriticalTurbineMachines {
    public static MultiblockMachineDefinition LARGE_SUPERCRITICAL_STEAM_TURBINE;

    private SFLargeSupercriticalTurbineMachines() {}

    public static void registerMachines(GTCEuAPI.RegisterEvent<ResourceLocation, MachineDefinition> event) {
        if (LARGE_SUPERCRITICAL_STEAM_TURBINE != null) {
            return;
        }
        LARGE_SUPERCRITICAL_STEAM_TURBINE = SFRegistrate.REGISTRATE
                .multiblock("large_supercritical_steam_turbine", LargeSupercriticalSteamTurbineMachine::new)
                .langValue("Large Supercritical Steam Turbine")
                .rotationState(RotationState.NON_Y_AXIS)
                .generator(true)
                .recipeType(SFRecipeTypes.SUPERCRITICAL_STEAM_TURBINE_FUELS)
                .appearanceBlock(SFBlocks.SUPERCRITICAL_TURBINE_CASING)
                .pattern(SFLargeSupercriticalTurbineMachines::buildPattern)
                .shapeInfos(SFLargeSupercriticalTurbineMachines::buildShapeInfos)
                .workableCasingModel(
                        SuperFlatCore.id("block/supercritical_turbine_casing"),
                        GTCEu.id("block/multiblock/generator/large_plasma_turbine"))
                .register();
    }

    public static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (LARGE_SUPERCRITICAL_STEAM_TURBINE != null && GTCEu.id("item").equals(event.getTabKey().location())) {
            event.accept(LARGE_SUPERCRITICAL_STEAM_TURBINE.asStack());
        }
    }

    private static BlockPattern buildPattern(MultiblockMachineDefinition definition) {
        TraceabilityPredicate rotorHolder = abilities(PartAbility.ROTOR_HOLDER);
        AbilityPredicateMetadata.record(rotorHolder, new PartAbility[]{PartAbility.ROTOR_HOLDER});

        TraceabilityPredicate fluidImport = abilities(PartAbility.IMPORT_FLUIDS).setPreviewCount(2);
        AbilityPredicateMetadata.record(fluidImport, new PartAbility[]{PartAbility.IMPORT_FLUIDS});

        TraceabilityPredicate fluidExport = abilities(PartAbility.EXPORT_FLUIDS).setPreviewCount(1);
        AbilityPredicateMetadata.record(fluidExport, new PartAbility[]{PartAbility.EXPORT_FLUIDS});

        TraceabilityPredicate maintenance = abilities(PartAbility.MAINTENANCE).setExactLimit(1);
        AbilityPredicateMetadata.record(maintenance, new PartAbility[]{PartAbility.MAINTENANCE});

        TraceabilityPredicate energyOutput = abilities(
                PartAbility.OUTPUT_ENERGY,
                PartAbility.SUBSTATION_OUTPUT_ENERGY).setMaxGlobalLimited(8, 1);
        AbilityPredicateMetadata.record(energyOutput, new PartAbility[]{
                PartAbility.OUTPUT_ENERGY,
                PartAbility.SUBSTATION_OUTPUT_ENERGY
        });

        FactoryBlockPattern builder = FactoryBlockPattern.start();
        for (String[] aisle : LargeSupercriticalSteamTurbineRules.PATTERN_AISLES) {
            builder.aisle(aisle);
        }
        return builder
                .where('S', controller(blocks(definition.get())))
                .where('C', blocks(SFBlocks.SUPERCRITICAL_TURBINE_CASING.get()))
                .where('G', blocks(GTBlocks.CASING_TUNGSTENSTEEL_GEARBOX.get()))
                .where('P', blocks(GTBlocks.CASING_TUNGSTENSTEEL_PIPE.get()))
                .where('R', rotorHolder)
                .where('Q', blocks(GTBlocks.CASING_PALLADIUM_SUBSTATION.get()).or(energyOutput))
                .where('H', blocks(SFBlocks.SUPERCRITICAL_TURBINE_CASING.get())
                        .or(fluidImport)
                        .or(fluidExport)
                        .or(maintenance)
                        .or(blocks(SFMachines.ROTOR_HATCH.getBlock()).setMaxGlobalLimited(1, 0)))
                .where(' ', Predicates.air())
                .build();
    }

    private static List<MultiblockShapeInfo> buildShapeInfos(MultiblockMachineDefinition definition) {
        int[] repetitions = new int[LargeSupercriticalSteamTurbineRules.DEPTH];
        Arrays.fill(repetitions, 1);
        BlockInfo[][][] preview = definition.getPatternFactory().get().getPreview(repetitions);
        Set<Block> rotorHolderBlocks = Set.copyOf(PartAbility.ROTOR_HOLDER.getAllBlocks());
        BlockState ivRotorState = GTMachines.ROTOR_HOLDER[GTValues.IV].getBlock().defaultBlockState();

        for (int x = 0; x < preview.length; x++) {
            for (int y = 0; y < preview[x].length; y++) {
                for (int z = 0; z < preview[x][y].length; z++) {
                    BlockInfo info = preview[x][y][z];
                    if (info == null) {
                        continue;
                    }
                    BlockState state = info.getBlockState();
                    Block block = state.getBlock();
                    if (!(block instanceof IMachineBlock) || !rotorHolderBlocks.contains(block)) {
                        continue;
                    }
                    state = ivRotorState;
                    IMachineBlock machineBlock = (IMachineBlock) state.getBlock();
                    Direction targetFacing = findOutwardHorizontalFacing(preview, x, y, z);
                    RotationState rotationState = machineBlock.getRotationState();
                    if (rotationState != RotationState.NONE
                            && state.hasProperty(rotationState.property)
                            && rotationState.property.getPossibleValues().contains(targetFacing)) {
                        preview[x][y][z] = BlockInfo.fromBlockState(
                                state.setValue(rotationState.property, targetFacing));
                    }
                }
            }
        }
        return List.of(new MultiblockShapeInfo(preview));
    }

    private static Direction findOutwardHorizontalFacing(BlockInfo[][][] blocks, int x, int y, int z) {
        Direction fallback = null;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            boolean frontOpen = isAirOrOutside(blocks, x + dir.getStepX(), y, z + dir.getStepZ());
            if (!frontOpen) {
                continue;
            }
            if (fallback == null) {
                fallback = dir;
            }
            boolean backSolid = !isAirOrOutside(blocks, x - dir.getStepX(), y, z - dir.getStepZ());
            if (backSolid) {
                return dir;
            }
        }
        return fallback != null ? fallback : Direction.NORTH;
    }

    private static boolean isAirOrOutside(BlockInfo[][][] blocks, int x, int y, int z) {
        if (x < 0 || x >= blocks.length || y < 0 || y >= blocks[x].length || z < 0 || z >= blocks[x][y].length) {
            return true;
        }
        BlockInfo neighbor = blocks[x][y][z];
        return neighbor == null || neighbor.getBlockState().isAir();
    }
}
