package com.oritong.superflatcore.integration.eaep;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Old names resolve to the same objects, while new saves use their canonical Core names. */
@Mod.EventBusSubscriber(modid = "superflatcore")
public final class EaepRegistryMigration {
    public static final List<String> BLOCKS = List.of("wireless_transceiver", "labeled_wireless_transceiver",
            "mirror_pattern_provider", "4x_crafting_accelerator", "16x_crafting_accelerator",
            "64x_crafting_accelerator", "256x_crafting_accelerator", "1024x_crafting_accelerator");
    public static final List<String> ITEMS = java.util.stream.Stream.concat(BLOCKS.stream(),
            java.util.stream.Stream.of("channel_card", "virtual_crafting_card", "mirror_pattern_binding_tool")).toList();
    public static final List<String> BLOCK_ENTITIES = List.of("wireless_transceiver", "labeled_wireless_transceiver",
            "mirror_pattern_provider");
    public static final List<String> MENUS = List.of("labeled_wireless_transceiver");

    private EaepRegistryMigration() {}

    /** This is a lookup alias, not a second registration or a replacement item. */
    public static void registerAliases(RegisterEvent event) {
        if (!ExtendedAEPlus.enabled()) return;
        var paths = pathsFor(event.getRegistryKey());
        if (!paths.isEmpty()) addAliases(event.getForgeRegistry(), paths);
    }

    public static <T> void addAliases(IForgeRegistry<T> registry, List<String> paths) {
        if (!(registry instanceof ForgeRegistry<T> forge)) return;
        for (String path : paths) {
            forge.addAlias(new ResourceLocation(ExtendedAEPlus.LEGACY_MODID, path), ExtendedAEPlus.id(path));
        }
    }

    /** Preserve the saved numeric mappings for old worlds as well as name-based NBT lookups. */
    @SubscribeEvent
    public static void missingMappings(MissingMappingsEvent event) {
        if (!ExtendedAEPlus.enabled()) return;
        remap(event, ForgeRegistries.Keys.ITEMS, ForgeRegistries.ITEMS);
        remap(event, ForgeRegistries.Keys.BLOCKS, ForgeRegistries.BLOCKS);
        remap(event, ForgeRegistries.Keys.BLOCK_ENTITY_TYPES, ForgeRegistries.BLOCK_ENTITY_TYPES);
        remap(event, ForgeRegistries.Keys.MENU_TYPES, ForgeRegistries.MENU_TYPES);
    }

    private static <T> void remap(MissingMappingsEvent event, ResourceKey<? extends Registry<T>> key,
                                 IForgeRegistry<T> registry) {
        var paths = pathsFor(key);
        for (var missing : event.getMappings(key, ExtendedAEPlus.LEGACY_MODID)) {
            var replacement = replacement(missing.getKey(), paths, false);
            if (replacement != null && registry.containsKey(replacement)) missing.remap(registry.getValue(replacement));
        }
    }

    public static List<String> pathsFor(ResourceKey<? extends Registry<?>> key) {
        if (key.equals(ForgeRegistries.Keys.ITEMS)) return ITEMS;
        if (key.equals(ForgeRegistries.Keys.BLOCKS)) return BLOCKS;
        if (key.equals(ForgeRegistries.Keys.BLOCK_ENTITY_TYPES)) return BLOCK_ENTITIES;
        if (key.equals(ForgeRegistries.Keys.MENU_TYPES)) return MENUS;
        return List.of();
    }

    @Nullable
    public static ResourceLocation replacement(ResourceLocation old, List<String> paths, boolean eaepInstalled) {
        if (eaepInstalled || !old.getNamespace().equals(ExtendedAEPlus.LEGACY_MODID)
                || !paths.contains(old.getPath())) return null;
        return ExtendedAEPlus.id(old.getPath());
    }
}
