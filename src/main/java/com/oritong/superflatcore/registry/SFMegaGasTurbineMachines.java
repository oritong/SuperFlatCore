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
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.common.data.GCYMBlocks;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.lowdragmc.lowdraglib.utils.BlockInfo;
import com.oritong.superflatcore.machine.MegaGasTurbineMachine;
import com.oritong.superflatcore.machine.MegaGasTurbinePattern;
import com.oritong.superflatcore.util.AbilityPredicateMetadata;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static com.gregtechceu.gtceu.api.pattern.Predicates.abilities;
import static com.gregtechceu.gtceu.api.pattern.Predicates.blocks;
import static com.gregtechceu.gtceu.api.pattern.Predicates.controller;
import static com.gregtechceu.gtceu.api.pattern.Predicates.frames;

/** Registers the 64x27x49 Mega Gas Turbine multiblock generator. */
public final class SFMegaGasTurbineMachines {
    public static MultiblockMachineDefinition MEGA_GAS_TURBINE;

    private SFMegaGasTurbineMachines() {}

    public static void registerMachines(GTCEuAPI.RegisterEvent<ResourceLocation, MachineDefinition> event) {
        if (MEGA_GAS_TURBINE != null) {
            return;
        }
        MEGA_GAS_TURBINE = SFRegistrate.REGISTRATE
                .multiblock("mega_gas_turbine", MegaGasTurbineMachine::new)
                .langValue("Mega Gas Turbine")
                .rotationState(RotationState.NON_Y_AXIS)
                .generator(true)
                .recipeType(GTRecipeTypes.GAS_TURBINE_FUELS)
                .appearanceBlock(GTBlocks.CASING_TUNGSTENSTEEL_TURBINE)
                .pattern(SFMegaGasTurbineMachines::buildPattern)
                .shapeInfos(SFMegaGasTurbineMachines::buildShapeInfos)
                .workableCasingModel(
                        GTCEu.id("block/casings/mechanic/machine_casing_turbine_tungstensteel"),
                        GTCEu.id("block/multiblock/generator/large_gas_turbine"))
                .register();
    }

    public static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (MEGA_GAS_TURBINE != null && GTCEu.id("item").equals(event.getTabKey().location())) {
            event.accept(MEGA_GAS_TURBINE.asStack());
        }
    }

    private static BlockPattern buildPattern(MultiblockMachineDefinition definition) {
        Block industrialIron = SFBlockLookup.requireBlock(new ResourceLocation("create", "industrial_iron_block"));
        Block iridiumCasing = SFBlockLookup.requireBlock(new ResourceLocation("gtnn", "iridium_casing"));

        TraceabilityPredicate rotorHolder = abilities(PartAbility.ROTOR_HOLDER);
        AbilityPredicateMetadata.record(rotorHolder, new PartAbility[]{PartAbility.ROTOR_HOLDER});

        TraceabilityPredicate muffler = abilities(PartAbility.MUFFLER);
        AbilityPredicateMetadata.record(muffler, new PartAbility[]{PartAbility.MUFFLER});

        TraceabilityPredicate fluidImport = abilities(PartAbility.IMPORT_FLUIDS).setPreviewCount(2);
        AbilityPredicateMetadata.record(fluidImport, new PartAbility[]{PartAbility.IMPORT_FLUIDS});

        TraceabilityPredicate fluidExport = abilities(PartAbility.EXPORT_FLUIDS).setPreviewCount(2);
        AbilityPredicateMetadata.record(fluidExport, new PartAbility[]{PartAbility.EXPORT_FLUIDS});

        TraceabilityPredicate airIntake = abilities(SFRocketEngineMachines.AIR_INTAKE_HATCH).setPreviewCount(4);
        AbilityPredicateMetadata.record(airIntake, new PartAbility[]{SFRocketEngineMachines.AIR_INTAKE_HATCH});

        TraceabilityPredicate maintenance = abilities(PartAbility.MAINTENANCE).setExactLimit(1);
        AbilityPredicateMetadata.record(maintenance, new PartAbility[]{PartAbility.MAINTENANCE});

        TraceabilityPredicate energyOutput = abilities(
                PartAbility.OUTPUT_ENERGY,
                PartAbility.SUBSTATION_OUTPUT_ENERGY,
                PartAbility.OUTPUT_LASER).setMaxGlobalLimited(16, 1);
        AbilityPredicateMetadata.record(energyOutput, new PartAbility[]{
                PartAbility.OUTPUT_ENERGY,
                PartAbility.SUBSTATION_OUTPUT_ENERGY,
                PartAbility.OUTPUT_LASER
        });

        FactoryBlockPattern builder = FactoryBlockPattern.start();
        for (String[] aisle : MegaGasTurbinePattern.decodeAisles()) {
            builder.aisle(aisle);
        }
        return builder
                .where('@', controller(blocks(definition.get())))
                .where('A', blocks(GTBlocks.CASING_TUNGSTENSTEEL_TURBINE.get()))
                .where('B', blocks(GTBlocks.CASING_TUNGSTENSTEEL_ROBUST.get()))
                .where('C', frames(GTMaterials.TungstenSteel))
                .where('D', blocks(GTBlocks.CASING_GRATE.get()))
                .where('E', blocks(GTBlocks.CASING_INVAR_HEATPROOF.get()))
                .where('F', blocks(industrialIron))
                .where('G', blocks(GCYMBlocks.HEAT_VENT.get()))
                .where('H', blocks(GTBlocks.CASING_EXTREME_ENGINE_INTAKE.get()))
                .where('I', blocks(GTBlocks.CASING_TUNGSTENSTEEL_PIPE.get()))
                .where('J', blocks(Blocks.IRON_BARS))
                .where('K', blocks(GTBlocks.CASING_TEMPERED_GLASS.get()))
                .where('L', blocks(GTBlocks.CASING_TUNGSTENSTEEL_GEARBOX.get()))
                .where('M', blocks(GTBlocks.COIL_KANTHAL.get()))
                .where('N', blocks(GTBlocks.CASING_BRONZE_PIPE.get()))
                .where('O', blocks(GTBlocks.MACHINE_CASING_IV.get()))
                .where('P', blocks(iridiumCasing)
                        .or(fluidImport)
                        .or(fluidExport)
                        .or(airIntake)
                        .or(blocks(SFMachines.ROTOR_HATCH.getBlock()).setPreviewCount(1))
                        .or(maintenance))
                .where('Q', blocks(GTBlocks.CASING_PALLADIUM_SUBSTATION.get())
                        .or(energyOutput))
                .where('R', blocks(Blocks.POLISHED_DEEPSLATE))
                .where('S', blocks(GTBlocks.CASING_STEEL_TURBINE.get()))
                .where('T', rotorHolder)
                .where('U', blocks(GTBlocks.LAMPS.get(DyeColor.WHITE).get()))
                .where('V', muffler)
                .build();
    }

    private static List<MultiblockShapeInfo> buildShapeInfos(MultiblockMachineDefinition definition) {
        int[] repetitions = new int[MegaGasTurbinePattern.DEPTH];
        Arrays.fill(repetitions, 1);
        BlockInfo[][][] preview = definition.getPatternFactory().get().getPreview(repetitions);
        Set<Block> rotorHolderBlocks = Set.copyOf(PartAbility.ROTOR_HOLDER.getAllBlocks());
        Set<Block> mufflerBlocks = Set.copyOf(PartAbility.MUFFLER.getAllBlocks());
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
                    if (!(block instanceof IMachineBlock machineBlock)) {
                        continue;
                    }
                    Direction targetFacing = null;
                    if (rotorHolderBlocks.contains(block)) {
                        state = ivRotorState;
                        block = state.getBlock();
                        machineBlock = (IMachineBlock) block;
                        targetFacing = findOutwardHorizontalFacing(preview, x, y, z);
                    } else if (mufflerBlocks.contains(block)) {
                        targetFacing = Direction.UP;
                    }
                    if (targetFacing == null) {
                        continue;
                    }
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
