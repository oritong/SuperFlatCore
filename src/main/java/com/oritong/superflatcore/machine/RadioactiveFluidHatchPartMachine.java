package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.transfer.fluid.CustomFluidTank;
import com.gregtechceu.gtceu.common.machine.multiblock.part.FluidHatchPartMachine;
import com.oritong.superflatcore.integration.mekanism.MekanismRadiationIntegration;
import com.oritong.superflatcore.integration.radioactive.IRadioactiveFluidStorage;
import com.oritong.superflatcore.integration.radioactive.RadioactiveFluidPolicy;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;

public final class RadioactiveFluidHatchPartMachine extends FluidHatchPartMachine {
    public static final int CAPACITY = 256000;

    public RadioactiveFluidHatchPartMachine(IMachineBlockEntity holder, IO io) {
        super(holder, GTValues.IV, io, CAPACITY, 1);
    }

    @Override
    protected NotifiableFluidTank createTank(int ignoredCapacity, int slots, Object... args) {
        return new NotifiableFluidTank(this, List.of(new RadioactiveTank(CAPACITY)), io, io);
    }

    @Override
    public void onMachineRemoved() {
        if (getLevel() instanceof ServerLevel serverLevel) {
            MekanismRadiationIntegration.radiateRadioactiveFluidHandler(serverLevel, getPos(), tank);
        }
        super.onMachineRemoved();
    }

    private static final class RadioactiveTank extends CustomFluidTank implements IRadioactiveFluidStorage {
        private RadioactiveTank(int capacity) {
            super(capacity, RadioactiveFluidPolicy::isRadioactive);
        }

        @Override
        public void setFluid(FluidStack stack) {
            super.setFluid(RadioactiveFluidPolicy.isRadioactive(stack) ? stack : FluidStack.EMPTY);
        }
    }
}
