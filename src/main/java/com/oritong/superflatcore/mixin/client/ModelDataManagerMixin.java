package com.oritong.superflatcore.mixin.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraftforge.client.model.data.ModelDataManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ModelDataManager.class, remap = false)
public abstract class ModelDataManagerMixin {
    @Redirect(
            method = "refreshAt",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/Set;iterator()Ljava/util/Iterator;"
            )
    )
    private Iterator<BlockPos> superflatcore$snapshotRefreshSet(Set<BlockPos> needUpdate) {
        return superflatcore$copyAndIterate(needUpdate);
    }

    @Unique
    private static Iterator<BlockPos> superflatcore$copyAndIterate(Set<BlockPos> needUpdate) {
        // Forge stores Collections.synchronizedSet(new HashSet<>()) in needModelDataRefresh,
        // but refreshAt iterates it without holding the set's monitor, racing with requestRefresh.
        synchronized (needUpdate) {
            return new ArrayList<>(needUpdate).iterator();
        }
    }
}
