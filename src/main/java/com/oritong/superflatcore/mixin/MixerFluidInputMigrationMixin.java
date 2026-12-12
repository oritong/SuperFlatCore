package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.WorkableTieredMachine;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.oritong.superflatcore.integration.gtceu.MixerFluidInputMigration;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MetaMachineBlockEntity.class, remap = false)
public abstract class MixerFluidInputMigrationMixin {
    @Inject(method = "m_142466_(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("HEAD"), remap = false)
    private void superflatcore$upgradeMixerBeforeLoad(CompoundTag tag, CallbackInfo ci) {
        var machine = ((MetaMachineBlockEntity) (Object) this).getMetaMachine();
        if (machine instanceof WorkableTieredMachine tiered && tiered.getRecipeType() == GTRecipeTypes.MIXER_RECIPES) {
            MixerFluidInputMigration.upgrade(tag, tiered.importFluids.getTanks());
        }
    }
}
