package com.oritong.superflatcore.cover;

import com.gregtechceu.gtceu.api.capability.ICoverable;
import com.gregtechceu.gtceu.api.cover.CoverDefinition;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.Direction;
import net.minecraftforge.fluids.FluidStack;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class AirIntakeCover extends PeriodicFluidFillCover {
    private final int batchTransferAmount;

    public AirIntakeCover(CoverDefinition definition, ICoverable coverHolder, Direction attachedSide,
                          int transferRate) {
        super(definition, coverHolder, attachedSide);
        this.batchTransferAmount = toSecondBatchAmount(transferRate);
    }

    @Override
    protected FluidStack createFluidBatch() {
        return GTMaterials.Air.getFluid(batchTransferAmount);
    }

    private static int toSecondBatchAmount(int transferRate) {
        return transferRate > Integer.MAX_VALUE / UPDATE_INTERVAL
                ? Integer.MAX_VALUE
                : transferRate * UPDATE_INTERVAL;
    }
}
