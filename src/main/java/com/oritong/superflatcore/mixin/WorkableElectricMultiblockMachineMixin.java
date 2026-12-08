package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.oritong.superflatcore.machine.MachineSoulActivityAccess;

import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = WorkableElectricMultiblockMachine.class, remap = false)
public abstract class WorkableElectricMultiblockMachineMixin {
    @Inject(
            method = "addDisplayText",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/gregtechceu/gtceu/api/machine/MultiblockMachineDefinition;getAdditionalDisplay()Ljava/util/function/BiConsumer;",
                    remap = false),
            remap = false)
    private void superflatcore$appendMachineSoulActivityDisplay(List<Component> textList, CallbackInfo ci) {
        MachineSoulActivityAccess.appendDisplayText((WorkableElectricMultiblockMachine) (Object) this, textList);
    }
}
