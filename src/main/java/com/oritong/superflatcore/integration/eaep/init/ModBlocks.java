package com.oritong.superflatcore.integration.eaep.init;

import appeng.block.crafting.CraftingUnitBlock;
import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.core.definitions.AEBlockEntities;
import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import com.oritong.superflatcore.integration.eaep.content.ae2.MirrorPatternProviderBlock;
import com.oritong.superflatcore.integration.eaep.content.crafting.EPlusCraftingUnitType;
import com.oritong.superflatcore.integration.eaep.content.wireless.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.*;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ExtendedAEPlus.MODID);
    public static final RegistryObject<WirelessTransceiverBlock> WIRELESS_TRANSCEIVER = BLOCKS.register(
            "wireless_transceiver", () -> new WirelessTransceiverBlock(properties()));
    public static final RegistryObject<LabeledWirelessTransceiverBlock> LABELED_WIRELESS_TRANSCEIVER = BLOCKS.register(
            "labeled_wireless_transceiver", () -> new LabeledWirelessTransceiverBlock(properties()));
    public static final RegistryObject<MirrorPatternProviderBlock> MIRROR_PATTERN_PROVIDER = BLOCKS.register(
            "mirror_pattern_provider", MirrorPatternProviderBlock::new);
    public static final RegistryObject<CraftingUnitBlock> CRAFTING_ACCELERATOR_4x = accelerator("4x_crafting_accelerator", EPlusCraftingUnitType.ACCELERATOR_4x);
    public static final RegistryObject<CraftingUnitBlock> CRAFTING_ACCELERATOR_16x = accelerator("16x_crafting_accelerator", EPlusCraftingUnitType.ACCELERATOR_16x);
    public static final RegistryObject<CraftingUnitBlock> CRAFTING_ACCELERATOR_64x = accelerator("64x_crafting_accelerator", EPlusCraftingUnitType.ACCELERATOR_64x);
    public static final RegistryObject<CraftingUnitBlock> CRAFTING_ACCELERATOR_256x = accelerator("256x_crafting_accelerator", EPlusCraftingUnitType.ACCELERATOR_256x);
    public static final RegistryObject<CraftingUnitBlock> CRAFTING_ACCELERATOR_1024x = accelerator("1024x_crafting_accelerator", EPlusCraftingUnitType.ACCELERATOR_1024x);
    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2, 6).requiresCorrectToolForDrops();
    }
    private static RegistryObject<CraftingUnitBlock> accelerator(String id, EPlusCraftingUnitType type) {
        return BLOCKS.register(id, () -> {
            var block = new CraftingUnitBlock(type);
            block.setBlockEntity(CraftingBlockEntity.class, AEBlockEntities.CRAFTING_UNIT, null, null);
            return block;
        });
    }
}
