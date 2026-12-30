package com.oritong.superflatcore.mixin;

import com.oritong.superflatcore.integration.radioactive.IRadioactiveFluidStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Allows AtomicEmbers reactor input/output FluidTanks to accept radioactive fluids. */
@Pseudo
@Mixin(targets = {
        "com.shiory.atomicembers.feature.reactor.blockentity.ReactorInputBlockEntity$1",
        "com.shiory.atomicembers.feature.reactor.blockentity.ReactorInputBlockEntity$3"
}, remap = false)
public abstract class AtomicReactorTankMixin implements IRadioactiveFluidStorage {}
