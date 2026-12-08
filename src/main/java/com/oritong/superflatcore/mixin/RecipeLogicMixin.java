package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.trait.MachineTrait;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.oritong.superflatcore.event.MachineSoulDispleasureManager;
import com.oritong.superflatcore.machine.IMachineSoulActivityLogic;
import com.oritong.superflatcore.machine.MachineSoulActivityAccess;
import com.oritong.superflatcore.machine.MachineSoulActivityRules;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RecipeLogic.class, remap = false)
public abstract class RecipeLogicMixin implements IMachineSoulActivityLogic {
    // Keep original persisted NBT key so v1.5.29/1.5.30 saves retain accumulated Machine Soul Activity.
    @Unique
    @Persisted(key = "superflatcoreRunningDuration")
    @DescSynced
    private long superflatcore$machineSoulActivityTicks;

    @Unique
    private transient TickableSubscription superflatcore$activitySubscription;

    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true, remap = false)
    private void superflatcore$applyMachineSoulDispleasure(CallbackInfo ci) {
        MetaMachine machine = ((MachineTrait) (Object) this).getMachine();
        if (MachineSoulDispleasureManager.shouldSkipRecipeTick(machine)) {
            ci.cancel();
        }
    }

    @Inject(method = "onMachineLoad", at = @At("TAIL"), remap = false)
    private void superflatcore$onMachineLoad(CallbackInfo ci) {
        superflatcore$updateMachineSoulActivitySubscription();
    }

    @Inject(method = "setStatus", at = @At("TAIL"), remap = false)
    private void superflatcore$onStatusChanged(RecipeLogic.Status status, CallbackInfo ci) {
        superflatcore$updateMachineSoulActivitySubscription();
    }

    @Override
    public long superflatcore$getMachineSoulActivityTicks() {
        return this.superflatcore$machineSoulActivityTicks;
    }

    @Override
    public void superflatcore$setMachineSoulActivityTicks(long ticks) {
        this.superflatcore$machineSoulActivityTicks = Math.max(0L, ticks);
    }

    @Override
    public void superflatcore$updateMachineSoulActivitySubscription() {
        RecipeLogic self = (RecipeLogic) (Object) this;
        MetaMachine host = ((MachineTrait) (Object) this).getMachine();
        if (host == null || host.isRemote() || !MachineSoulActivityAccess.isEnabled(host)) {
            superflatcore$unsubscribeMachineSoulActivity();
            return;
        }
        boolean working = self.isWorking()
                && (!(host instanceof IMultiController controller) || controller.isFormed());
        if (working || this.superflatcore$machineSoulActivityTicks > 0L) {
            this.superflatcore$activitySubscription = host.subscribeServerTick(
                    this.superflatcore$activitySubscription, this::superflatcore$tickMachineSoulActivity);
        } else {
            superflatcore$unsubscribeMachineSoulActivity();
        }
    }

    @Unique
    private void superflatcore$tickMachineSoulActivity() {
        RecipeLogic self = (RecipeLogic) (Object) this;
        MetaMachine host = ((MachineTrait) (Object) this).getMachine();
        if (host == null || host.isRemote()) {
            return;
        }
        if (!MachineSoulActivityAccess.isEnabled(host)) {
            superflatcore$unsubscribeMachineSoulActivity();
            return;
        }
        boolean working = self.isWorking()
                && (!(host instanceof IMultiController controller) || controller.isFormed());
        long maxTicks = MachineSoulActivityAccess.getMaxTicks(host);
        long gain = MachineSoulActivityAccess.getGainPerTick(host);
        long decay = MachineSoulActivityAccess.getDecayPerTick(host);
        long next = MachineSoulActivityRules.stepTick(
                this.superflatcore$machineSoulActivityTicks, working, gain, decay, maxTicks);
        if (next != this.superflatcore$machineSoulActivityTicks) {
            this.superflatcore$machineSoulActivityTicks = next;
        }
        if (!working && next <= 0L) {
            superflatcore$unsubscribeMachineSoulActivity();
        }
    }

    @Unique
    private void superflatcore$unsubscribeMachineSoulActivity() {
        if (this.superflatcore$activitySubscription != null) {
            this.superflatcore$activitySubscription.unsubscribe();
            this.superflatcore$activitySubscription = null;
        }
    }
}
