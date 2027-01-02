package com.oritong.superflatcore.mixin.client;

import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.client.model.machine.UnbakedMachineModel;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRender;
import com.oritong.superflatcore.client.DigesterFluidRenderHooks;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = UnbakedMachineModel.class, remap = false)
public abstract class UnbakedMachineModelMixin {
    @Shadow @Final private MachineDefinition definition;
    @Shadow @Final @Mutable private List<DynamicRender<?, ?>> dynamicRenders;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void superflatcore$appendDigesterFluidRender(CallbackInfo ci) {
        this.dynamicRenders = DigesterFluidRenderHooks.appendIfDigester(this.definition, this.dynamicRenders);
    }
}
