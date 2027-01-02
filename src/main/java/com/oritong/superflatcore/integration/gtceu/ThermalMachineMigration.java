package com.oritong.superflatcore.integration.gtceu;

import com.oritong.superflatcore.SuperFlatCore;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Preserves existing world saves and item stacks when migrating
 * {@code gtceu:blaze_blast_furnace}, {@code gtceu:blaze_blast_smelter}, and
 * {@code gtceu:cold_ice_freezer} to {@code superflatcore:*}.
 */
@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID)
public final class ThermalMachineMigration {
    public static final String LEGACY_MODID = "gtceu";
    public static final List<String> MIGRATED_PATHS = List.of(
            "blaze_blast_furnace",
            "blaze_blast_smelter",
            "cold_ice_freezer"
    );

    private ThermalMachineMigration() {}

    @Mod.EventBusSubscriber(modid = SuperFlatCore.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBusEvents {
        private ModBusEvents() {}

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void registerAliases(RegisterEvent event) {
            ResourceKey<? extends Registry<?>> key = event.getRegistryKey();
            if (!key.equals(ForgeRegistries.Keys.BLOCKS)
                    && !key.equals(ForgeRegistries.Keys.ITEMS)
                    && !key.equals(ForgeRegistries.Keys.BLOCK_ENTITY_TYPES)) {
                return;
            }
            if (!(event.getForgeRegistry() instanceof ForgeRegistry<?> forge)) {
                return;
            }
            addSafeAliases(forge);
        }

        private static <T> void addSafeAliases(ForgeRegistry<T> registry) {
            for (String path : MIGRATED_PATHS) {
                ResourceLocation oldId = new ResourceLocation(LEGACY_MODID, path);
                ResourceLocation newId = SuperFlatCore.id(path);
                // Only alias once the legacy KubeJS registration is absent, so transition packs still boot.
                if (!registry.containsKey(oldId) && registry.containsKey(newId)) {
                    registry.addAlias(oldId, newId);
                }
            }
        }
    }

    @SubscribeEvent
    public static void missingMappings(MissingMappingsEvent event) {
        remap(event, ForgeRegistries.Keys.BLOCKS, ForgeRegistries.BLOCKS);
        remap(event, ForgeRegistries.Keys.ITEMS, ForgeRegistries.ITEMS);
        remap(event, ForgeRegistries.Keys.BLOCK_ENTITY_TYPES, ForgeRegistries.BLOCK_ENTITY_TYPES);
    }

    private static <T> void remap(MissingMappingsEvent event, ResourceKey<? extends Registry<T>> key,
                                  IForgeRegistry<T> registry) {
        for (var missing : event.getMappings(key, LEGACY_MODID)) {
            ResourceLocation replacement = replacement(missing.getKey());
            if (replacement != null && registry.containsKey(replacement)) {
                missing.remap(registry.getValue(replacement));
            }
        }
    }

    @Nullable
    public static ResourceLocation replacement(ResourceLocation oldId) {
        if (oldId != null
                && LEGACY_MODID.equals(oldId.getNamespace())
                && MIGRATED_PATHS.contains(oldId.getPath())) {
            return SuperFlatCore.id(oldId.getPath());
        }
        return null;
    }
}
