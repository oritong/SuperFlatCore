/*
 * Ported and adapted from GTNewHorizons/GT5-Unofficial (MTELargeRocketEngine.java,
 * GregtechCustomHatches.java) under LGPL-3.0-or-later. See META-INF/licenses/GT5U-NOTICE.txt.
 */
package com.oritong.superflatcore.registry;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.block.IMachineBlock;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IRotorHolderMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.MultiblockShapeInfo;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.pattern.predicates.SimplePredicate;
import com.gregtechceu.gtceu.common.data.GCYMBlocks;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterialBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.lowdragmc.lowdraglib.utils.BlockInfo;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.machine.AirIntakeHatchPartMachine;
import com.oritong.superflatcore.machine.LargeRocketEngineMachine;
import com.oritong.superflatcore.machine.LargeRocketEngineRules;
import com.oritong.superflatcore.util.AbilityPredicateMetadata;

import dev.arbor.gtnn.data.GTNNRecipeTypes;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

import java.util.List;
import java.util.Set;

import static com.gregtechceu.gtceu.api.pattern.Predicates.abilities;
import static com.gregtechceu.gtceu.api.pattern.Predicates.blocks;
import static com.gregtechceu.gtceu.api.pattern.Predicates.controller;
import static com.gregtechceu.gtceu.api.pattern.Predicates.frames;

/** Registers the Rocketdyne F-1A Engine controller and its three GT++ air intake hatch tiers. */
public final class SFRocketEngineMachines {
    public static final PartAbility AIR_INTAKE_HATCH = new PartAbility("air_intake_hatch");

    public static final MachineDefinition AIR_INTAKE_HATCH_IV = registerAirIntakeHatch(
            "air_intake_hatch",
            "Air Intake Hatch",
            GTValues.IV,
            LargeRocketEngineRules.AIR_INTAKE_IV_CAPACITY,
            LargeRocketEngineRules.AIR_INTAKE_IV_RATE);

    public static final MachineDefinition EXTREME_AIR_INTAKE_HATCH = registerAirIntakeHatch(
            "extreme_air_intake_hatch",
            "Extreme Air Intake Hatch",
            GTValues.ZPM,
            LargeRocketEngineRules.AIR_INTAKE_ZPM_CAPACITY,
            LargeRocketEngineRules.AIR_INTAKE_ZPM_RATE);

    public static final MachineDefinition ATMOSPHERIC_AIR_INTAKE_HATCH = registerAirIntakeHatch(
            "atmospheric_air_intake_hatch",
            "Atmospheric Intake Hatch",
            GTValues.UHV,
            LargeRocketEngineRules.AIR_INTAKE_UHV_CAPACITY,
            LargeRocketEngineRules.AIR_INTAKE_UHV_RATE);

    public static final MultiblockMachineDefinition LARGE_ROCKET_ENGINE = SFRegistrate.REGISTRATE
            .multiblock("large_rocket_engine", LargeRocketEngineMachine::new)
            .langValue("Rocketdyne F-1A Engine")
            .rotationState(RotationState.ALL)
            .generator(true)
            .recipeType(GTNNRecipeTypes.INSTANCE.getROCKET_ENGINE_RECIPES())
            .appearanceBlock(SFBlocks.TURBODYNE_CASING)
            .pattern(definition -> {
                var hatchCasing = blocks(SFBlocks.TURBODYNE_CASING.get());
                var airIntake = abilities(AIR_INTAKE_HATCH).setMinGlobalLimited(1, 8);
                var maintenance = abilities(PartAbility.MAINTENANCE).setExactLimit(1);
                var fluidInput = abilities(PartAbility.IMPORT_FLUIDS).setMinGlobalLimited(1, 1);
                var muffler = abilities(PartAbility.MUFFLER).setMinGlobalLimited(1, 1);
                var dynamoOutput = abilities(
                        PartAbility.OUTPUT_ENERGY,
                        PartAbility.SUBSTATION_OUTPUT_ENERGY)
                        .setMaxGlobalLimited(2, 1);
                var laserOutput = abilities(PartAbility.OUTPUT_LASER)
                        .setMaxGlobalLimited(1, 0);
                var rotorHatch = blocks(SFMachines.ROTOR_HATCH.getBlock()).setMaxGlobalLimited(1, 1);
                var rotorHolder = new TraceabilityPredicate(new SimplePredicate(state -> {
                    if (MetaMachine.getMachine(state.getWorld(), state.getPos()) instanceof IRotorHolderMachine holder) {
                        return state.getWorld().getBlockState(state.getPos().relative(holder.self().getFrontFacing())).isAir();
                    }
                    return false;
                }, () -> PartAbility.ROTOR_HOLDER.getAllBlocks().stream()
                        .map(BlockInfo::fromBlock)
                        .toArray(BlockInfo[]::new)))
                        .addTooltips(Component.translatable("gtceu.multiblock.pattern.clear_amount_3"));
                AbilityPredicateMetadata.record(rotorHolder, new PartAbility[]{PartAbility.ROTOR_HOLDER});

                return FactoryBlockPattern.start()
                        .aisle("                              ", "                              ", "AABCDDDDDDCBBA                ", "AABBBBBBBBBBBA                ", "AABCDDDDDDCBBA                ", "                              ", "                              ")
                        .aisle("                              ", "AABCBBBBBBCBBA                ", "  E          B  BBBBB    FGGF ", "  E  H  H  I BJJKDKDK    FGGF ", "  E          B  BBBBB    FGGF ", "AABCBBBBBBCBBA                ", "                              ")
                        .aisle("AABCBBBBBBCBBA                ", "  E        C B  BBBBB    FGGF ", "  E  H  H  H L BH H HMMMMB   N", "  E  H  H  H HBBH H HMMMMBPPPN", "  E  H  H  H L BH H HMMMMB   N", "  E          B  BBBBB    FGGF ", "AABCBBBBBBCBBA                ")
                        .aisle("AABBBBBBBBBBBA                ", "  E  H  H  I BJJKDKDK    FGGF ", "  E  H  H  H HBBH H HMMMMBPPPN", "  Q  Q  Q  Q H  H Q QRRRRRSSSN", "  E  H  H  H HBBH H HMMMMBPPPN", "  E  H  H  I BJJKDKDK    FGGF ", "AABBBBBBBBCBBA                ")
                        .aisle("AABCBBBBBBCBBA                ", "  E          B  BBBBB    FGGF ", "  E  H  H  H L BH H HMMMMB   N", "  E  H  H  H HBBH H HMOMMBPPPN", "  E  H  H  H L BH H HMMMMB   N", "  E          B  BBBBB    FGGF ", "AABCBBBBBBCBBA                ")
                        .aisle("                              ", "AABCBBBBBBCBBA                ", "  E          B  BBBBB    FGGF ", "  E  H  H  I BJJKDKDK    FGGF ", "  E          B  BBBBB    FGGF ", "AABCBBBBBBCBBA                ", "                              ")
                        .aisle("                              ", "                              ", "AABCDDDDDDCBBA                ", "AABBBBBBBBBBBA                ", "AABCDDDDDDCBBA                ", "                              ", "                              ")
                        .where('A', blocks(GTBlocks.CASING_STEEL_TURBINE.get()))
                        .where('B', blocks(GTBlocks.CASING_TITANIUM_TURBINE.get()))
                        .where('C', blocks(GTBlocks.CASING_TUNGSTENSTEEL_TURBINE.get()))
                        .where('D', blocks(GTBlocks.CASING_TEMPERED_GLASS.get()))
                        .where('E', blocks(GTBlocks.CASING_GRATE.get()))
                        .where('F', blocks(GCYMBlocks.CASING_NONCONDUCTING.get()))
                        .where('G', blocks(SFBlocks.INCONEL_REINFORCED_CASING.get()))
                        .where('H', blocks(GCYMBlocks.HEAT_VENT.get()))
                        .where('I', blocks(GCYMBlocks.CASING_HIGH_TEMPERATURE_SMELTING.get()))
                        .where('J', frames(GTMaterials.StainlessSteel))
                        .where('K', blocks(GTBlocks.CASING_ENGINE_INTAKE.get()))
                        .where('L', blocks(GTBlocks.CASING_EXTREME_ENGINE_INTAKE.get()))
                        .where('M', hatchCasing
                                .or(maintenance)
                                .or(fluidInput)
                                .or(muffler)
                                .or(dynamoOutput)
                                .or(laserOutput)
                                .or(rotorHatch))
                        .where('N', blocks(GCYMBlocks.CASING_NONCONDUCTING.get()).or(airIntake))
                        .where('O', controller(blocks(definition.get())))
                        .where('P', blocks(GTMaterialBlocks.MATERIAL_BLOCKS.get(TagPrefix.block, GTMaterials.NeodymiumMagnetic).get()))
                        .where('Q', rotorHolder)
                        .where('R', blocks(GTBlocks.CASING_TITANIUM_PIPE.get()))
                        .where('S', blocks(GTBlocks.CASING_TITANIUM_GEARBOX.get()))
                        .build();
            })
            .shapeInfos(SFRocketEngineMachines::buildShapeInfos)
            .workableCasingModel(
                    SuperFlatCore.id("block/turbodyne_casing"),
                    SuperFlatCore.id("block/multiblock/large_rocket_engine"))
            .register();

    private SFRocketEngineMachines() {}

    private static List<MultiblockShapeInfo> buildShapeInfos(MultiblockMachineDefinition definition) {
        BlockInfo[][][] preview = definition.getPatternFactory().get().getPreview(new int[]{1, 1, 1, 1, 1, 1, 1});
        Set<Block> rotorHolderBlocks = Set.copyOf(PartAbility.ROTOR_HOLDER.getAllBlocks());
        Set<Block> airIntakeBlocks = Set.copyOf(AIR_INTAKE_HATCH.getAllBlocks());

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
                    RotationState rotationState = machineBlock.getRotationState();
                    if (rotationState == RotationState.NONE || !state.hasProperty(rotationState.property)) {
                        continue;
                    }
                    Direction targetFacing = null;
                    if (rotorHolderBlocks.contains(block)) {
                        targetFacing = isAirOrOutside(preview, x + 1, y, z) ? Direction.EAST : Direction.WEST;
                    } else if (airIntakeBlocks.contains(block)) {
                        targetFacing = Direction.WEST;
                    }
                    if (targetFacing != null && rotationState.property.getPossibleValues().contains(targetFacing)) {
                        preview[x][y][z] = BlockInfo.fromBlockState(state.setValue(rotationState.property, targetFacing));
                    }
                }
            }
        }
        return List.of(new MultiblockShapeInfo(preview));
    }

    private static boolean isAirOrOutside(BlockInfo[][][] blocks, int x, int y, int z) {
        if (x < 0 || x >= blocks.length || y < 0 || y >= blocks[x].length || z < 0 || z >= blocks[x][y].length) {
            return true;
        }
        BlockInfo neighbor = blocks[x][y][z];
        return neighbor == null || neighbor.getBlockState().isAir();
    }

    private static MachineDefinition registerAirIntakeHatch(String id, String langValue,
                                                            int tier, int capacity, int rate) {
        return SFRegistrate.REGISTRATE
                .machine(id, holder -> new AirIntakeHatchPartMachine(holder, tier, capacity, rate))
                .langValue(langValue)
                .rotationState(RotationState.ALL)
                .abilities(AIR_INTAKE_HATCH)
                .modelProperty(GTMachineModelProperties.IS_FORMED, false)
                .overlayTieredHullModel(GTCEu.id("block/machine/part/muffler_hatch"))
                .tier(tier)
                .register();
    }

    public static void registerMachines(GTCEuAPI.RegisterEvent<ResourceLocation, MachineDefinition> event) {}

    public static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (GTCEu.id("item").equals(event.getTabKey().location())) {
            event.accept(LARGE_ROCKET_ENGINE.asStack());
            event.accept(AIR_INTAKE_HATCH_IV.asStack());
            event.accept(EXTREME_AIR_INTAKE_HATCH.asStack());
            event.accept(ATMOSPHERIC_AIR_INTAKE_HATCH.asStack());
        }
    }
}
