package com.oritong.superflatcore.integration.eaep.init;

import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import com.oritong.superflatcore.integration.eaep.items.materials.*;
import com.oritong.superflatcore.integration.eaep.items.tools.MirrorPatternBindingToolItem;
import net.minecraft.world.item.*;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.*;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ExtendedAEPlus.MODID);
    public static final RegistryObject<Item> WIRELESS_TRANSCEIVER = block(ModBlocks.WIRELESS_TRANSCEIVER);
    public static final RegistryObject<Item> LABELED_WIRELESS_TRANSCEIVER = block(ModBlocks.LABELED_WIRELESS_TRANSCEIVER);
    public static final RegistryObject<Item> MIRROR_PATTERN_PROVIDER = block(ModBlocks.MIRROR_PATTERN_PROVIDER);
    public static final RegistryObject<Item> CRAFTING_ACCELERATOR_4x = block(ModBlocks.CRAFTING_ACCELERATOR_4x);
    public static final RegistryObject<Item> CRAFTING_ACCELERATOR_16x = block(ModBlocks.CRAFTING_ACCELERATOR_16x);
    public static final RegistryObject<Item> CRAFTING_ACCELERATOR_64x = block(ModBlocks.CRAFTING_ACCELERATOR_64x);
    public static final RegistryObject<Item> CRAFTING_ACCELERATOR_256x = block(ModBlocks.CRAFTING_ACCELERATOR_256x);
    public static final RegistryObject<Item> CRAFTING_ACCELERATOR_1024x = block(ModBlocks.CRAFTING_ACCELERATOR_1024x);
    public static final RegistryObject<ChannelCardItem> CHANNEL_CARD = ITEMS.register("channel_card", () -> new ChannelCardItem(new Item.Properties()));
    public static final RegistryObject<VirtualCraftingCardItem> VIRTUAL_CRAFTING_CARD = ITEMS.register("virtual_crafting_card", () -> new VirtualCraftingCardItem(new Item.Properties()));
    public static final RegistryObject<MirrorPatternBindingToolItem> MIRROR_PATTERN_BINDING_TOOL = ITEMS.register("mirror_pattern_binding_tool", () -> new MirrorPatternBindingToolItem(new Item.Properties().stacksTo(1)));
    private static RegistryObject<Item> block(RegistryObject<? extends net.minecraft.world.level.block.Block> block) {
        return ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
    }
    public static void creativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS || event.getTabKey().location().toString().equals("gtceu:item")) {
            ITEMS.getEntries().forEach(item -> event.accept(item.get()));
        }
    }
}
