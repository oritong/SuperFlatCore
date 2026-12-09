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
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.oritong.superflatcore.machine.PlanetaryOrbitalCollectorMachine;
import com.oritong.superflatcore.machine.PlanetaryOrbitalCollectorRules;
import com.oritong.superflatcore.recipe.SFRecipeTypes;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Objects;

/**
 * Registers the Planetary Orbital Collector multiblock machine.
 */
public final class SFOrbitalMachines {
    public static final ResourceLocation GLIMMER_COLLECTOR_ID =
            new ResourceLocation("gtceu", "glimmer_collector");
    public static final ResourceLocation IRIDIUM_CASING_ID =
            new ResourceLocation("gtnn", "iridium_casing");
    public static final ResourceLocation REFINED_RADIANCE_FRAME_ID =
            new ResourceLocation("gtceu", "refined_radiance_frame");
    public static final ResourceLocation IRIDIUM_CASING_TEXTURE_ID =
            new ResourceLocation("gtnn", "block/casings/solid/iridium_casing");

    public static MultiblockMachineDefinition PLANETARY_ORBITAL_COLLECTOR;

    private SFOrbitalMachines() {}

    public static void registerMachines(GTCEuAPI.RegisterEvent<ResourceLocation, MachineDefinition> event) {
        if (PLANETARY_ORBITAL_COLLECTOR != null) {
            return;
        }
        GTRecipeType glimmerCollector = Objects.requireNonNull(
                GTRegistries.RECIPE_TYPES.get(GLIMMER_COLLECTOR_ID),
                "Pack recipe type gtceu:glimmer_collector must be registered before planetary_orbital_collector");
        PLANETARY_ORBITAL_COLLECTOR = SFRegistrate.REGISTRATE
                .multiblock("planetary_orbital_collector", PlanetaryOrbitalCollectorMachine::new)
                .rotationState(RotationState.NON_Y_AXIS)
                .allowExtendedFacing(false)
                .recipeTypes(glimmerCollector, SFRecipeTypes.ORBITAL_GAS_COLLECTION_RECIPES)
                .recipeModifiers(GTRecipeModifiers.PARALLEL_HATCH, GTRecipeModifiers.OC_NON_PERFECT_SUBTICK)
                .appearanceBlock(SFOrbitalMachines::iridiumCasingBlock)
                .pattern(SFOrbitalMachines::buildPattern)
                .workableCasingModel(IRIDIUM_CASING_TEXTURE_ID, GTCEu.id("block/multiblock/bedrock_ore_miner"))
                .register();
    }

    public static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (PLANETARY_ORBITAL_COLLECTOR != null && event.getTabKey().location().equals(GTCEu.id("item"))) {
            event.accept(PLANETARY_ORBITAL_COLLECTOR.asStack());
        }
    }

    private static BlockPattern buildPattern(MultiblockMachineDefinition definition) {
        FactoryBlockPattern builder = FactoryBlockPattern.start();
        for (String[] aisle : PlanetaryOrbitalCollectorRules.PATTERN_AISLES) {
            builder.aisle(aisle);
        }
        Block iridiumCasing = iridiumCasingBlock();
        return builder
                .where('A', Predicates.blocks(iridiumCasing))
                .where('B', Predicates.blocks(refinedRadianceFrameBlock()))
                .where('C', Predicates.blocks(GTBlocks.COIL_NICHROME.get()))
                .where('D', Predicates.blocks(SFBlocks.INCONEL_REINFORCED_CASING.get()))
                .where('E', Predicates.blocks(iridiumCasing)
                        .or(Predicates.autoAbilities(definition.getRecipeTypes()))
                        .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                        .or(Predicates.abilities(PartAbility.PARALLEL_HATCH)))
                .where('S', Predicates.controller(Predicates.blocks(definition.get())))
                .build();
    }

    private static Block iridiumCasingBlock() {
        return requireBlock(IRIDIUM_CASING_ID);
    }

    private static Block refinedRadianceFrameBlock() {
        return requireBlock(REFINED_RADIANCE_FRAME_ID);
    }

    private static Block requireBlock(ResourceLocation id) {
        if (!ForgeRegistries.BLOCKS.containsKey(id)) {
            throw new IllegalStateException("Required block not registered: " + id);
        }
        Block block = ForgeRegistries.BLOCKS.getValue(id);
        if (block == null || block == Blocks.AIR) {
            throw new IllegalStateException("Required block resolved to empty/air: " + id);
        }
        return block;
    }
}
