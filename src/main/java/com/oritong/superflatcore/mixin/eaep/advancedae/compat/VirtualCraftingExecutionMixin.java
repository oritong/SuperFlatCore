package com.oritong.superflatcore.mixin.eaep.advancedae.compat;

import com.oritong.superflatcore.integration.eaep.compat.VirtualCraftingExecution;
import net.pedroksl.advanced_ae.common.cluster.AdvCraftingCPU;
import net.pedroksl.advanced_ae.common.logic.AdvCraftingCPULogic;
import net.pedroksl.advanced_ae.common.logic.ExecutingCraftingJob;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AdvCraftingCPULogic.class, remap = false)
public abstract class VirtualCraftingExecutionMixin {
    @Shadow private ExecutingCraftingJob job;
    @Shadow @Final private AdvCraftingCPU cpu;
    @Shadow protected abstract void finishJob(boolean success);

    @Inject(method = "executeCrafting", at = @At("HEAD"))
    private void superflatcore$begin(CallbackInfoReturnable<Integer> cir) { VirtualCraftingExecution.begin(this, job); }
    @Inject(method = "executeCrafting", at = @At("RETURN"))
    private void superflatcore$finish(CallbackInfoReturnable<Integer> cir) {
        if (VirtualCraftingExecution.end(this, job)) {
            cpu.updateOutput(null);
            finishJob(true);
        }
    }
}
