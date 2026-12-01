package com.oritong.superflatcore.integration.farmersdelight;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Converts the serialized palette before Minecraft resolves missing blocks to air. */
public final class CuttingBoardMigration {
    private static final String OLD_ID = "farmersdelight:cutting_board";
    private static final String NEW_ID = "superflatcore:cutting_board";

    private CuttingBoardMigration() {}

    public static void convertChunk(CompoundTag chunk) {
        for (Tag section : chunk.getList("sections", Tag.TAG_COMPOUND)) {
            CompoundTag states = ((CompoundTag) section).getCompound("block_states");
            for (Tag entry : states.getList("palette", Tag.TAG_COMPOUND)) {
                CompoundTag state = (CompoundTag) entry;
                if (OLD_ID.equals(state.getString("Name"))) state.putString("Name", NEW_ID);
            }
        }
        for (Tag entry : chunk.getList("block_entities", Tag.TAG_COMPOUND)) {
            CompoundTag entity = (CompoundTag) entry;
            if (OLD_ID.equals(entity.getString("id"))) entity.putString("id", NEW_ID);
        }
        // Also preserve cutting-board items in containers and dropped entities in template chunks.
        convertItems(chunk.getList("block_entities", Tag.TAG_COMPOUND));
        convertItems(chunk.getList("entities", Tag.TAG_COMPOUND));
    }

    private static void convertItems(Tag tag) {
        if (tag instanceof CompoundTag compound) {
            if (compound.contains("Count", Tag.TAG_BYTE) && OLD_ID.equals(compound.getString("id"))) {
                compound.putString("id", NEW_ID);
            }
            for (String key : compound.getAllKeys()) convertItems(compound.get(key));
        } else if (tag instanceof net.minecraft.nbt.ListTag list) {
            for (Tag child : list) convertItems(child);
        }
    }
}
