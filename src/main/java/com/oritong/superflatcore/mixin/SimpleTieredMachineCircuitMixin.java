package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.SimpleTieredMachine;
import com.oritong.superflatcore.machine.ProgrammedCircuitInput;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SimpleTieredMachine.class, remap = false)
public abstract class SimpleTieredMachineCircuitMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void superflatcore$routeCircuits(IMachineBlockEntity holder, int tier,
            Int2IntFunction tankScalingFunction, Object[] args, CallbackInfo ci) {
        var machine = (SimpleTieredMachine) (Object) this;
        ProgrammedCircuitInput.attach(machine, machine.importItems, machine);
    }
}
