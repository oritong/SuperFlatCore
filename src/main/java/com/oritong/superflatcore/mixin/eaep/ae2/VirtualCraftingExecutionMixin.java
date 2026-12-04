package com.oritong.superflatcore.mixin.eaep.ae2;

import appeng.crafting.execution.CraftingCpuLogic;
import appeng.crafting.execution.ExecutingCraftingJob;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import com.oritong.superflatcore.integration.eaep.compat.VirtualCraftingExecution;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CraftingCpuLogic.class, remap = false)
public abstract class VirtualCraftingExecutionMixin {
    @Shadow private ExecutingCraftingJob job;
    @Shadow @Final private CraftingCPUCluster cluster;
    @Shadow protected abstract void finishJob(boolean success);

    @Inject(method = "executeCrafting", at = @At("HEAD"))
    private void superflatcore$begin(CallbackInfoReturnable<Integer> cir) { VirtualCraftingExecution.begin(this, job); }
    @Inject(method = "executeCrafting", at = @At("RETURN"))
    private void superflatcore$finish(CallbackInfoReturnable<Integer> cir) {
        if (VirtualCraftingExecution.end(this, job)) {
            cluster.updateOutput(null);
            finishJob(true);
        }
    }
}
