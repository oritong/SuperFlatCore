package com.oritong.superflatcore.mixin;

import com.buuz135.industrial.block.agriculturehusbandry.tile.SlaughterFactoryTile;

import net.minecraftforge.fluids.FluidStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = SlaughterFactoryTile.class, remap = false)
public abstract class SlaughterFactoryTileMixin {
    @Unique
    private static final int SUPERFLATCORE$PINK_SLIME_MULTIPLIER = 2;

    @ModifyArg(
            method = "work",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/hrznstudio/titanium/component/fluid/SidedFluidTankComponent;fillForced(Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)I",
                    ordinal = 1),
            index = 0,
            remap = false)
    private FluidStack superflatcore$doublePinkSlimeOutput(FluidStack output) {
        if (output.isEmpty()) {
            return output;
        }
        return new FluidStack(output, superflatcore$doubleAmount(output.getAmount()));
    }

    @Unique
    private static int superflatcore$doubleAmount(int amount) {
        if (amount <= 0) {
            return 0;
        }
        return (int) Math.min((long) amount * SUPERFLATCORE$PINK_SLIME_MULTIPLIER, Integer.MAX_VALUE);
    }
}
