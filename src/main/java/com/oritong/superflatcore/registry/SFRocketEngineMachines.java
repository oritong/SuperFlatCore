/*
 * Ported and adapted from GTNewHorizons/GT5-Unofficial (MTELargeRocketEngine.java,
 * GregtechCustomHatches.java) under LGPL-3.0-or-later. See META-INF/licenses/GT5U-NOTICE.txt.
 */
package com.oritong.superflatcore.registry;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.pattern.predicates.SimplePredicate;
import com.lowdragmc.lowdraglib.utils.BlockInfo;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.machine.AirIntakeHatchPartMachine;
import com.oritong.superflatcore.machine.LargeRocketEngineMachine;
import com.oritong.superflatcore.machine.LargeRocketEngineRules;

import dev.arbor.gtnn.data.GTNNRecipeTypes;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

import java.util.Arrays;
import java.util.function.Supplier;

import static com.gregtechceu.gtceu.api.pattern.Predicates.abilities;
import static com.gregtechceu.gtceu.api.pattern.Predicates.blocks;
import static com.gregtechceu.gtceu.api.pattern.Predicates.controller;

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
                var fixedCasing = blocks(SFBlocks.TURBODYNE_CASING.get());
                // Shared SimplePredicate instances count globally across both 'S' and 'T' positions.
                var sharedHatchCasing = blocks(SFBlocks.TURBODYNE_CASING.get()).setMinGlobalLimited(16);
                var airIntake = abilities(AIR_INTAKE_HATCH).setMinGlobalLimited(1, 8);
                var maintenance = abilities(PartAbility.MAINTENANCE).setExactLimit(1);
                var fluidInput = abilities(PartAbility.IMPORT_FLUIDS).setMinGlobalLimited(1, 1);
                var dynamoOutput = excludeLaserHatches(
                        abilities(PartAbility.OUTPUT_ENERGY, PartAbility.SUBSTATION_OUTPUT_ENERGY)
                                .setMinGlobalLimited(1, 1));

                return FactoryBlockPattern.start()
                        .aisle("CCC", "CMC", "CTC")
                        .aisle("CSC", "SIS", "CTC")
                        .aisle("CSC", "SIS", "CTC")
                        .aisle("CSC", "SIS", "CTC")
                        .aisle("CSC", "SIS", "CTC")
                        .aisle("CSC", "SIS", "CTC")
                        .aisle("CSC", "SIS", "CTC")
                        .aisle("CSC", "SIS", "CTC")
                        .aisle("CSC", "SIS", "CTC")
                        .aisle("CCC", "C~C", "CTC")
                        .where('~', controller(blocks(definition.get())))
                        .where('C', fixedCasing)
                        .where('I', blocks(SFBlocks.INCONEL_REINFORCED_CASING.get()))
                        .where('M', abilities(PartAbility.MUFFLER))
                        .where('S', sharedHatchCasing.or(airIntake).or(fluidInput).or(maintenance))
                        .where('T', sharedHatchCasing.or(airIntake).or(dynamoOutput).or(maintenance))
                        .build();
            })
            .workableCasingModel(
                    SuperFlatCore.id("block/turbodyne_casing"),
                    SuperFlatCore.id("block/multiblock/large_rocket_engine"))
            .register();

    private SFRocketEngineMachines() {}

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

    /**
     * Mutates the existing {@link SimplePredicate} instances in place to reject laser hatches
     * while preserving object identity for global limit counters and EMI ability metadata.
     */
    private static TraceabilityPredicate excludeLaserHatches(TraceabilityPredicate predicate) {
        predicate.common.forEach(SFRocketEngineMachines::filterOutLaser);
        predicate.limited.forEach(SFRocketEngineMachines::filterOutLaser);
        return predicate;
    }

    private static void filterOutLaser(SimplePredicate simple) {
        if (simple.predicate != null) {
            var base = simple.predicate;
            simple.predicate = state -> base.test(state) && !LargeRocketEngineMachine.isLaserHatch(state);
        }
        if (simple.candidates != null) {
            Supplier<BlockInfo[]> baseCandidates = simple.candidates;
            simple.candidates = () -> {
                BlockInfo[] infos = baseCandidates.get();
                if (infos == null || infos.length == 0) {
                    return infos;
                }
                return Arrays.stream(infos)
                        .filter(info -> info == null || !LargeRocketEngineMachine.isLaserBlock(info.getBlockState().getBlock()))
                        .toArray(BlockInfo[]::new);
            };
        }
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
