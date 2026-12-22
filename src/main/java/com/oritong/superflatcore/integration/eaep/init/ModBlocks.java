package com.oritong.superflatcore.integration.eaep.init;

import appeng.block.crafting.CraftingUnitBlock;
import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.core.definitions.AEBlockEntities;
import com.oritong.chocomocha_core.api.registry.ChocoRegistries;
import com.oritong.chocomocha_core.api.registry.ModRegistry;
import com.oritong.chocomocha_core.api.registry.RegistryEntry;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.eaep.content.ae2.MirrorPatternProviderBlock;
import com.oritong.superflatcore.integration.eaep.content.crafting.EPlusCraftingUnitType;
import com.oritong.superflatcore.integration.eaep.content.wireless.LabeledWirelessTransceiverBlock;
import com.oritong.superflatcore.integration.eaep.content.wireless.WirelessTransceiverBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {
    private static final ModRegistry<Block> BLOCKS = ChocoRegistries.blocks(SuperFlatCore.MODID);

    public static final RegistryEntry<WirelessTransceiverBlock> WIRELESS_TRANSCEIVER = BLOCKS.register(
            "wireless_transceiver", () -> new WirelessTransceiverBlock(properties()));
    public static final RegistryEntry<LabeledWirelessTransceiverBlock> LABELED_WIRELESS_TRANSCEIVER = BLOCKS.register(
            "labeled_wireless_transceiver", () -> new LabeledWirelessTransceiverBlock(properties()));
    public static final RegistryEntry<MirrorPatternProviderBlock> MIRROR_PATTERN_PROVIDER = BLOCKS.register(
            "mirror_pattern_provider", MirrorPatternProviderBlock::new);
    public static final RegistryEntry<CraftingUnitBlock> CRAFTING_ACCELERATOR_4x =
            accelerator("4x_crafting_accelerator", EPlusCraftingUnitType.ACCELERATOR_4x);
    public static final RegistryEntry<CraftingUnitBlock> CRAFTING_ACCELERATOR_16x =
            accelerator("16x_crafting_accelerator", EPlusCraftingUnitType.ACCELERATOR_16x);
    public static final RegistryEntry<CraftingUnitBlock> CRAFTING_ACCELERATOR_64x =
            accelerator("64x_crafting_accelerator", EPlusCraftingUnitType.ACCELERATOR_64x);
    public static final RegistryEntry<CraftingUnitBlock> CRAFTING_ACCELERATOR_256x =
            accelerator("256x_crafting_accelerator", EPlusCraftingUnitType.ACCELERATOR_256x);
    public static final RegistryEntry<CraftingUnitBlock> CRAFTING_ACCELERATOR_1024x =
            accelerator("1024x_crafting_accelerator", EPlusCraftingUnitType.ACCELERATOR_1024x);

    private ModBlocks() {}

    public static void register() {
        BLOCKS.register();
    }

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(2, 6)
                .requiresCorrectToolForDrops();
    }

    private static RegistryEntry<CraftingUnitBlock> accelerator(String id, EPlusCraftingUnitType type) {
        return BLOCKS.register(id, () -> {
            var block = new CraftingUnitBlock(type);
            block.setBlockEntity(CraftingBlockEntity.class, AEBlockEntities.CRAFTING_UNIT, null, null);
            return block;
        });
    }
}
