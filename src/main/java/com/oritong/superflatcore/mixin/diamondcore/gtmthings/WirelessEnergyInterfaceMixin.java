package com.oritong.superflatcore.mixin.diamondcore.gtmthings;

import com.gregtechceu.gtceu.api.machine.trait.NotifiableEnergyContainer;
import com.oritong.superflatcore.compat.diamondcore.gtmthings.FeEuConversionHelper;
import net.minecraftforge.energy.IEnergyStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "com.hepdd.gtmthings.common.block.machine.electric.WirelessEnergyInterface", remap = false)
public abstract class WirelessEnergyInterfaceMixin implements IEnergyStorage {
    @Shadow(remap = false)
    @Final
    public NotifiableEnergyContainer energyContainer;

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        return FeEuConversionHelper.receiveEnergy(energyContainer, maxReceive, simulate);
    }

    @Override public int extractEnergy(int maxExtract, boolean simulate) { return 0; }
    @Override public int getEnergyStored() { return FeEuConversionHelper.getEnergyStored(energyContainer); }
    @Override public int getMaxEnergyStored() { return Integer.MAX_VALUE; }
    @Override public boolean canExtract() { return false; }
    @Override public boolean canReceive() { return true; }
}
