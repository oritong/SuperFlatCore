package com.oritong.superflatcore.integration.mana;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** Shared identity check and cached fluid lookup for mana hatches and multiblocks. */
public final class ManaFluidPolicy {
    public static final ResourceLocation MANA_FLUID_ID = new ResourceLocation("technicalflowers", "mana");
    private static volatile Fluid cachedManaFluid;

    private ManaFluidPolicy() {}

    @Nullable
    public static Fluid getManaFluid() {
        Fluid fluid = cachedManaFluid;
        if (fluid == null) {
            fluid = ForgeRegistries.FLUIDS.getValue(MANA_FLUID_ID);
            if (fluid != null && fluid != Fluids.EMPTY) {
                cachedManaFluid = fluid;
            } else {
                return null;
            }
        }
        return fluid;
    }

    public static boolean isMana(FluidStack stack) {
        return !stack.isEmpty() && isMana(stack.getFluid());
    }

    public static boolean isMana(Fluid fluid) {
        Fluid cached = cachedManaFluid;
        if (cached != null) {
            return fluid == cached;
        }
        return fluid == getManaFluid();
    }
}
