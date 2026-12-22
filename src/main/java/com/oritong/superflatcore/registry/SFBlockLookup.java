package com.oritong.superflatcore.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;

/** Shared fail-fast lookup helper for blocks referenced by multiblock patterns. */
final class SFBlockLookup {
    private SFBlockLookup() {}

    static Block requireBlock(ResourceLocation id) {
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
