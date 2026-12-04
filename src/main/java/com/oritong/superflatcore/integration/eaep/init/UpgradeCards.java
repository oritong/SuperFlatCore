package com.oritong.superflatcore.integration.eaep.init;

import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.*;
import static com.glodblock.github.extendedae.common.EPPItemAndBlock.*;

public final class UpgradeCards {
    public static void register() {
        for (var host : java.util.List.of(AEBlocks.INTERFACE, AEParts.INTERFACE, EX_INTERFACE,
                EX_INTERFACE_PART, OVERSIZE_INTERFACE, OVERSIZE_INTERFACE_PART, AEParts.IMPORT_BUS,
                AEParts.EXPORT_BUS, AEParts.STORAGE_BUS, EX_IMPORT_BUS, EX_EXPORT_BUS)) {
            Upgrades.add(ModItems.CHANNEL_CARD.get(), host, 1);
        }
        for (var host : java.util.List.of(AEBlocks.PATTERN_PROVIDER, AEParts.PATTERN_PROVIDER,
                EX_PATTERN_PROVIDER, EX_PATTERN_PROVIDER_PART)) {
            Upgrades.add(ModItems.CHANNEL_CARD.get(), host, 1);
            Upgrades.add(ModItems.VIRTUAL_CRAFTING_CARD.get(), host, 1);
        }
        for (String id : java.util.List.of("adv_pattern_provider", "small_adv_pattern_provider")) {
            var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("advanced_ae", id));
            if (item != null && item != net.minecraft.world.item.Items.AIR) Upgrades.add(ModItems.CHANNEL_CARD.get(), item, 1);
        }
    }
}
