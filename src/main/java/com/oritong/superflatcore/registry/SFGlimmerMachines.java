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
import com.oritong.superflatcore.machine.GlimmerSoakingMachine;
import com.oritong.superflatcore.machine.GlimmerSoakingRules;
import com.oritong.superflatcore.recipe.SFGlimmerRecipeTypes;
import com.oritong.superflatcore.recipe.SFRecipeModifiers;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.ForgeRegistries;
import vazkii.botania.common.block.BotaniaBlocks;

/**
 * Registers the Glimmer Soaking Machine multiblock controller.
 */
public final class SFGlimmerMachines {
    public static final ResourceLocation GLIMMER_BLOCK_ID = new ResourceLocation("oritong", "glimmer");

    public static final String[][] PATTERN_AISLES = GlimmerSoakingRules.PATTERN_AISLES;

    public static MultiblockMachineDefinition GLIMMER_SOAKING_MACHINE;

    private SFGlimmerMachines() {}

    public static void registerMachines(GTCEuAPI.RegisterEvent<ResourceLocation, MachineDefinition> event) {
        if (GLIMMER_SOAKING_MACHINE != null) {
            return;
        }
        GLIMMER_SOAKING_MACHINE = SFRegistrate.REGISTRATE
                .multiblock("glimmer_soaking_machine", GlimmerSoakingMachine::new)
                .langValue("Glimmer Soaking Machine")
                .rotationState(RotationState.NON_Y_AXIS)
                .recipeType(SFGlimmerRecipeTypes.GLIMMER_SOAKING_RECIPES)
                .recipeModifiers(true, SFRecipeModifiers.MULTIPLERECIPE, GlimmerSoakingMachine::recipeModifier)
                .appearanceBlock(() -> BotaniaBlocks.livingrockBrick)
                .pattern(SFGlimmerMachines::buildPattern)
                .workableCasingModel(
                        new ResourceLocation("botania", "block/livingrock_bricks"),
                        GTCEu.id("block/multiblock/gcym/large_chemical_bath"))
                .register();
    }

    public static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (GLIMMER_SOAKING_MACHINE != null && GTCEu.id("item").equals(event.getTabKey().location())) {
            event.accept(GLIMMER_SOAKING_MACHINE.asStack());
        }
    }

    private static BlockPattern buildPattern(MultiblockMachineDefinition definition) {
        FactoryBlockPattern builder = FactoryBlockPattern.start();
        for (String[] aisle : PATTERN_AISLES) {
            builder.aisle(aisle);
        }
        return builder
                .where('@', Predicates.controller(Predicates.blocks(definition.get())))
                .where('A', Predicates.blocks(BotaniaBlocks.livingrockBrick)
                        .or(Predicates.abilities(PartAbility.IMPORT_ITEMS).setPreviewCount(1))
                        .or(Predicates.abilities(PartAbility.EXPORT_ITEMS).setPreviewCount(1))
                        .or(Predicates.blocks(SFMachines.MANA_FLUID_INPUT_HATCH.get()).setPreviewCount(1))
                        .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1)))
                .where('B', Predicates.blocks(BotaniaBlocks.manaGlass))
                .where('C', Predicates.blocks(BotaniaBlocks.livingrockBrickWall))
                .where('D', Predicates.blocks(BotaniaBlocks.manasteelBlock))
                .where('E', Predicates.blocks(requireBlock(GLIMMER_BLOCK_ID)))
                .where('F', Predicates.blocks(BotaniaBlocks.livingrockSlate))
                .where('G', Predicates.blocks(BotaniaBlocks.manaDiamondBlock))
                .where('H', Predicates.blocks(BotaniaBlocks.livingrockBrickChiseled))
                .where('I', Predicates.blocks(BotaniaBlocks.lightRelayFork))
                .where('J', Predicates.blocks(BotaniaBlocks.lightRelayToggle))
                .where('K', Predicates.blocks(BotaniaBlocks.lightRelayDetector))
                .where('L', Predicates.blocks(BotaniaBlocks.lightRelayDefault))
                .where('M', Predicates.blocks(BotaniaBlocks.alchemyCatalyst))
                .where('N', Predicates.blocks(BotaniaBlocks.openCrate))
                .where(' ', Predicates.any())
                .build();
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
