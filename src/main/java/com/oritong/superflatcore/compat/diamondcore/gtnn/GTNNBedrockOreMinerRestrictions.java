package com.oritong.superflatcore.compat.diamondcore.gtnn;

import kotlin.Pair;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Set;

public final class GTNNBedrockOreMinerRestrictions {
    private static final Set<ResourceLocation> BANNED_OUTPUTS = Set.of(
            new ResourceLocation("gtceu", "raw_bauxite"),
            new ResourceLocation("gtceu", "raw_coal"));

    private GTNNBedrockOreMinerRestrictions() {}

    public static boolean isBanned(Item item) {
        return item != null && BANNED_OUTPUTS.contains(BuiltInRegistries.ITEM.getKey(item));
    }

    public static boolean isBanned(ItemStack stack) {
        return stack != null && !stack.isEmpty() && isBanned(stack.getItem());
    }

    public static boolean isBannedWeightedOre(Object weightedOre) {
        return weightedOre instanceof Pair<?, ?> pair
                && pair.getSecond() instanceof ItemStack stack
                && isBanned(stack);
    }
}
