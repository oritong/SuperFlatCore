package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.common.machine.multiblock.part.ItemBusPartMachine;
import com.oritong.superflatcore.machine.ProgrammedCircuitInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemBusPartMachine.class, remap = false)
public abstract class ItemBusCircuitMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void superflatcore$routeCircuits(IMachineBlockEntity holder, int tier, IO io,
            Object[] args, CallbackInfo ci) {
        var machine = (ItemBusPartMachine) (Object) this;
        if (io == IO.IN && machine.getCircuitInventory().getSlots() == 1) {
            ProgrammedCircuitInput.attach(machine, machine.getInventory(), machine);
        }
    }
}
