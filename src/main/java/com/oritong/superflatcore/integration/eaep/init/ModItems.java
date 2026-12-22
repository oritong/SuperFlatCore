package com.oritong.superflatcore.integration.eaep.init;

import com.gregtechceu.gtceu.GTCEu;
import com.oritong.chocomocha_core.api.registry.ChocoRegistries;
import com.oritong.chocomocha_core.api.registry.ModRegistry;
import com.oritong.chocomocha_core.api.registry.RegistryEntry;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.eaep.items.materials.ChannelCardItem;
import com.oritong.superflatcore.integration.eaep.items.materials.VirtualCraftingCardItem;
import com.oritong.superflatcore.integration.eaep.items.tools.MirrorPatternBindingToolItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

public final class ModItems {
    private static final ResourceLocation GTCEU_ITEM_TAB = GTCEu.id("item");
    private static final ModRegistry<Item> ITEMS = ChocoRegistries.items(SuperFlatCore.MODID);

    public static final RegistryEntry<Item> WIRELESS_TRANSCEIVER = block(ModBlocks.WIRELESS_TRANSCEIVER);
    public static final RegistryEntry<Item> LABELED_WIRELESS_TRANSCEIVER = block(ModBlocks.LABELED_WIRELESS_TRANSCEIVER);
    public static final RegistryEntry<Item> MIRROR_PATTERN_PROVIDER = block(ModBlocks.MIRROR_PATTERN_PROVIDER);
    public static final RegistryEntry<Item> CRAFTING_ACCELERATOR_4x = block(ModBlocks.CRAFTING_ACCELERATOR_4x);
    public static final RegistryEntry<Item> CRAFTING_ACCELERATOR_16x = block(ModBlocks.CRAFTING_ACCELERATOR_16x);
    public static final RegistryEntry<Item> CRAFTING_ACCELERATOR_64x = block(ModBlocks.CRAFTING_ACCELERATOR_64x);
    public static final RegistryEntry<Item> CRAFTING_ACCELERATOR_256x = block(ModBlocks.CRAFTING_ACCELERATOR_256x);
    public static final RegistryEntry<Item> CRAFTING_ACCELERATOR_1024x = block(ModBlocks.CRAFTING_ACCELERATOR_1024x);
    public static final RegistryEntry<ChannelCardItem> CHANNEL_CARD = ITEMS.register(
            "channel_card", () -> new ChannelCardItem(new Item.Properties()));
    public static final RegistryEntry<VirtualCraftingCardItem> VIRTUAL_CRAFTING_CARD = ITEMS.register(
            "virtual_crafting_card", () -> new VirtualCraftingCardItem(new Item.Properties()));
    public static final RegistryEntry<MirrorPatternBindingToolItem> MIRROR_PATTERN_BINDING_TOOL = ITEMS.register(
            "mirror_pattern_binding_tool", () -> new MirrorPatternBindingToolItem(new Item.Properties().stacksTo(1)));

    private ModItems() {}

    public static void register() {
        ITEMS.register();
    }

    private static RegistryEntry<Item> block(RegistryEntry<? extends Block> block) {
        return ITEMS.register(block.id().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void creativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS
                || GTCEU_ITEM_TAB.equals(event.getTabKey().location())) {
            ITEMS.entries().forEach(item -> event.accept(item.get()));
        }
    }
}
