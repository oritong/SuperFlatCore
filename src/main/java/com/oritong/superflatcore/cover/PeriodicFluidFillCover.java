package com.oritong.superflatcore.cover;

import com.gregtechceu.gtceu.api.capability.ICoverable;
import com.gregtechceu.gtceu.api.cover.CoverBehavior;
import com.gregtechceu.gtceu.api.cover.CoverDefinition;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.Direction;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;

import javax.annotation.ParametersAreNonnullByDefault;

/** Shared periodic fluid-filling cover base used by air-intake and infinite-water covers. */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
abstract class PeriodicFluidFillCover extends CoverBehavior {
    static final int UPDATE_INTERVAL = 20;
    private TickableSubscription subscription;

    PeriodicFluidFillCover(CoverDefinition definition, ICoverable coverHolder, Direction attachedSide) {
        super(definition, coverHolder, attachedSide);
    }

    protected abstract FluidStack createFluidBatch();

    @Override
    public boolean canAttach() {
        return super.canAttach()
                && FluidUtil.getFluidHandler(coverHolder.getLevel(), coverHolder.getPos(), attachedSide).isPresent();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        subscription = coverHolder.subscribeServerTick(subscription, this::update);
    }

    @Override
    public void onRemoved() {
        super.onRemoved();
        if (subscription != null) {
            subscription.unsubscribe();
            subscription = null;
        }
    }

    public void update() {
        if (coverHolder.getOffsetTimer() % UPDATE_INTERVAL == 0) {
            FluidUtil.getFluidHandler(coverHolder.getLevel(), coverHolder.getPos(), attachedSide)
                    .ifPresent(handler -> handler.fill(createFluidBatch(), IFluidHandler.FluidAction.EXECUTE));
        }
    }
}
