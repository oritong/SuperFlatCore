package com.oritong.superflatcore.compat.diamondcore.gtmthings;

import com.gregtechceu.gtceu.api.capability.compat.FeCompat;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableEnergyContainer;

/** Overflow-safe FE/EU bridge helper for GTMThings' wireless energy interface. */
public final class FeEuConversionHelper {
    private FeEuConversionHelper() {}

    public static int receiveEnergy(NotifiableEnergyContainer energyContainer, int maxReceive, boolean simulate) {
        if (maxReceive <= 0) {
            return 0;
        }
        int ratio = Math.max(1, FeCompat.ratio(true));
        int alignedReceive = maxReceive - maxReceive % ratio;
        if (alignedReceive <= 0) {
            return 0;
        }
        long euToInsert = Math.min(FeCompat.toEu(alignedReceive, ratio), energyContainer.getEnergyCanBeInserted());
        if (euToInsert <= 0) {
            return 0;
        }
        if (!simulate) {
            euToInsert = energyContainer.changeEnergy(euToInsert);
        }
        return toFeSaturated(euToInsert, ratio, alignedReceive);
    }

    public static int getEnergyStored(NotifiableEnergyContainer energyContainer) {
        return toFeSaturated(energyContainer.getEnergyStored(), Math.max(1, FeCompat.ratio(true)), Integer.MAX_VALUE);
    }

    private static int toFeSaturated(long eu, int ratio, int maxFe) {
        if (eu <= 0L || ratio <= 0) {
            return 0;
        }
        long limitEu = (long) maxFe / ratio;
        return eu >= limitEu ? maxFe : (int) (eu * ratio);
    }
}
