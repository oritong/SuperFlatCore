package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.trait.MachineTrait;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.oritong.superflatcore.event.MachineSoulDispleasureManager;
import com.oritong.superflatcore.machine.IRunningDurationLogic;
import com.oritong.superflatcore.machine.RunningDurationAccess;
import com.oritong.superflatcore.machine.RunningDurationRules;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RecipeLogic.class, remap = false)
public abstract class RecipeLogicMixin implements IRunningDurationLogic {
    @Unique
    @Persisted(key = "superflatcoreRunningDuration")
    @DescSynced
    private long superflatcore$runningDurationTicks;

    @Unique
    private transient TickableSubscription superflatcore$runtimeSubscription;

    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true, remap = false)
    private void superflatcore$applyMachineSoulDispleasure(CallbackInfo ci) {
        MetaMachine machine = ((MachineTrait) (Object) this).getMachine();
        if (MachineSoulDispleasureManager.shouldSkipRecipeTick(machine)) {
            ci.cancel();
        }
    }

    @Inject(method = "onMachineLoad", at = @At("TAIL"), remap = false)
    private void superflatcore$onMachineLoad(CallbackInfo ci) {
        superflatcore$updateRunningDurationSubscription();
    }

    @Inject(method = "setStatus", at = @At("TAIL"), remap = false)
    private void superflatcore$onStatusChanged(RecipeLogic.Status status, CallbackInfo ci) {
        superflatcore$updateRunningDurationSubscription();
    }

    @Override
    public long superflatcore$getRunningDurationTicks() {
        return this.superflatcore$runningDurationTicks;
    }

    @Override
    public void superflatcore$setRunningDurationTicks(long ticks) {
        this.superflatcore$runningDurationTicks = Math.max(0L, ticks);
    }

    @Override
    public void superflatcore$updateRunningDurationSubscription() {
        RecipeLogic self = (RecipeLogic) (Object) this;
        MetaMachine host = ((MachineTrait) (Object) this).getMachine();
        if (host == null || host.isRemote() || !RunningDurationAccess.isEnabled(host)) {
            superflatcore$unsubscribeRunningDuration();
            return;
        }
        boolean working = self.isWorking()
                && (!(host instanceof IMultiController controller) || controller.isFormed());
        if (working || this.superflatcore$runningDurationTicks > 0L) {
            this.superflatcore$runtimeSubscription = host.subscribeServerTick(
                    this.superflatcore$runtimeSubscription, this::superflatcore$tickRunningDuration);
        } else {
            superflatcore$unsubscribeRunningDuration();
        }
    }

    @Unique
    private void superflatcore$tickRunningDuration() {
        RecipeLogic self = (RecipeLogic) (Object) this;
        MetaMachine host = ((MachineTrait) (Object) this).getMachine();
        if (host == null || host.isRemote()) {
            return;
        }
        if (!RunningDurationAccess.isEnabled(host)) {
            superflatcore$unsubscribeRunningDuration();
            return;
        }
        boolean working = self.isWorking()
                && (!(host instanceof IMultiController controller) || controller.isFormed());
        long maxTicks = RunningDurationAccess.getMaxDurationTicks(host);
        long gain = RunningDurationAccess.getGainPerTick(host);
        long decay = RunningDurationAccess.getDecayPerTick(host);
        long next = RunningDurationRules.stepTick(
                this.superflatcore$runningDurationTicks, working, gain, decay, maxTicks);
        if (next != this.superflatcore$runningDurationTicks) {
            this.superflatcore$runningDurationTicks = next;
        }
        if (!working && next <= 0L) {
            superflatcore$unsubscribeRunningDuration();
        }
    }

    @Unique
    private void superflatcore$unsubscribeRunningDuration() {
        if (this.superflatcore$runtimeSubscription != null) {
            this.superflatcore$runtimeSubscription.unsubscribe();
            this.superflatcore$runtimeSubscription = null;
        }
    }
}
