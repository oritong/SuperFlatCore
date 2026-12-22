package com.oritong.superflatcore.integration.industrial;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class IndustrialForegoingAugments {
    private static final String AUGMENT_NBT = "TitaniumAugment";

    private IndustrialForegoingAugments() {}

    public static void initializeMissingData(ItemStack stack) {
        if (stack.isEmpty() || stack.getTag() != null && stack.getTag().contains(AUGMENT_NBT, Tag.TAG_COMPOUND)) {
            return;
        }
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (itemId == null) {
            return;
        }
        String namespace = itemId.getNamespace();
        String path = itemId.getPath();
        boolean isIf = "industrialforegoing".equals(namespace);
        boolean isIfeu = "ifeu".equals(namespace);
        if (!isIf && !isIfeu) {
            return;
        }

        CompoundTag augment = createAugmentTag(path, isIf);
        if (augment != null) {
            stack.getOrCreateTag().put(AUGMENT_NBT, augment);
        }
    }

    private static CompoundTag createAugmentTag(String path, boolean industrialForegoing) {
        if (industrialForegoing && path.startsWith("range_addon")) {
            Integer tier = parseTier(path, "range_addon", 0, 11);
            if (tier == null) {
                return null;
            }
            CompoundTag tag = new CompoundTag();
            tag.putFloat("Range", tier);
            return tag;
        }

        int minTier = industrialForegoing ? 1 : 3;
        int maxTier = industrialForegoing ? 2 : 6;
        Integer speedTier = parseTier(path, "speed_addon_", minTier, maxTier);
        if (speedTier != null) {
            CompoundTag tag = new CompoundTag();
            tag.putFloat("Speed", speedTier + 1);
            return tag;
        }
        Integer efficiencyTier = parseTier(path, "efficiency_addon_", minTier, maxTier);
        if (efficiencyTier != null) {
            CompoundTag tag = new CompoundTag();
            tag.putFloat("Efficiency", 1 - efficiencyTier * 0.1f);
            return tag;
        }
        Integer processingTier = parseTier(path, "processing_addon_", minTier, maxTier);
        if (processingTier != null) {
            CompoundTag tag = new CompoundTag();
            tag.putFloat("Processing", processingTier + 1);
            return tag;
        }
        return null;
    }

    private static Integer parseTier(String path, String prefix, int minTier, int maxTier) {
        if (!path.startsWith(prefix)) {
            return null;
        }
        try {
            int tier = Integer.parseInt(path.substring(prefix.length()));
            return tier >= minTier && tier <= maxTier ? tier : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
