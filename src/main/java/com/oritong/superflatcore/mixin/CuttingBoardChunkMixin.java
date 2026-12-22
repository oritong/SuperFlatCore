package com.oritong.superflatcore.mixin;

import com.oritong.chocomocha_core.api.platform.ChocoPlatform;
import com.oritong.superflatcore.integration.farmersdelight.CuttingBoardMigration;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChunkSerializer.class)
public abstract class CuttingBoardChunkMixin {
    @ModifyVariable(method = "read", at = @At("HEAD"), argsOnly = true)
    private static CompoundTag superflatcore$replaceMissingCuttingBoard(CompoundTag chunk) {
        if (!ChocoPlatform.services().isModLoaded("farmersdelight")) CuttingBoardMigration.convertChunk(chunk);
        return chunk;
    }
}
