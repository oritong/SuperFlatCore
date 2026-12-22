package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.lowdragmc.lowdraglib.gui.texture.ProgressTexture;
import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.ProgressWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.oritong.superflatcore.integration.mana.ManaFluidPolicy;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.List;
import java.util.Locale;

/** Shared mana hatch querying, drainage, and HUD bar helpers for mana-consuming multiblocks. */
final class ManaMultiblockHelper {
    private static final ResourceTexture MANA_BAR_TEXTURE = new ResourceTexture(
            new ResourceLocation("botania", "textures/gui/mana_hud.png"));
    static final ResourceTexture MANA_BAR_FRAME = MANA_BAR_TEXTURE.getSubTexture(
            0, 0, 102.0 / 256.0, 5.0 / 256.0);
    static final ResourceTexture MANA_BAR_EMPTY = MANA_BAR_TEXTURE.getSubTexture(
            0, 5.0 / 256.0, 100.0 / 256.0, 3.0 / 256.0).setColor(0xBF26333D);
    static final ResourceTexture MANA_BAR_FILL = MANA_BAR_TEXTURE.getSubTexture(
            0, 5.0 / 256.0, 100.0 / 256.0, 3.0 / 256.0).setColor(0xBF55B9FF);

    private ManaMultiblockHelper() {}

    static List<ManaFluidHatchPartMachine> findInputHatches(WorkableMultiblockMachine machine) {
        return machine.getParts().stream()
                .filter(ManaFluidHatchPartMachine.class::isInstance)
                .map(ManaFluidHatchPartMachine.class::cast)
                .filter(ManaFluidHatchPartMachine::isInputHatch)
                .toList();
    }

    static long getStoredMana(List<ManaFluidHatchPartMachine> hatches) {
        if (ManaFluidPolicy.getManaFluid() == null) {
            return 0L;
        }
        long total = 0L;
        for (ManaFluidHatchPartMachine hatch : hatches) {
            for (int tank = 0; tank < hatch.tank.getTanks(); tank++) {
                FluidStack fluid = hatch.tank.getFluidInTank(tank);
                if (ManaFluidPolicy.isMana(fluid)) {
                    total += fluid.getAmount();
                }
            }
        }
        return total;
    }

    static long getManaCapacity(List<ManaFluidHatchPartMachine> hatches) {
        long total = 0L;
        for (ManaFluidHatchPartMachine hatch : hatches) {
            for (int tank = 0; tank < hatch.tank.getTanks(); tank++) {
                total += hatch.tank.getTankCapacity(tank);
            }
        }
        return total;
    }

    static boolean consumeMana(List<ManaFluidHatchPartMachine> hatches, long required) {
        if (required <= 0L) {
            return true;
        }
        Fluid manaFluid = ManaFluidPolicy.getManaFluid();
        if (manaFluid == null || getStoredMana(hatches) < required) {
            return false;
        }
        long remaining = required;
        for (ManaFluidHatchPartMachine hatch : hatches) {
            for (int tank = 0; tank < hatch.tank.getTanks() && remaining > 0L; tank++) {
                FluidStack stored = hatch.tank.getFluidInTank(tank);
                if (!ManaFluidPolicy.isMana(stored)) {
                    continue;
                }
                int toDrain = (int) Math.min(Integer.MAX_VALUE, remaining);
                FluidStack drained = hatch.tank.drainInternal(new FluidStack(manaFluid, toDrain),
                        IFluidHandler.FluidAction.EXECUTE);
                remaining -= drained.getAmount();
            }
        }
        return remaining == 0L;
    }

    static void addManaBar(WidgetGroup group, int x, int y, java.util.function.DoubleSupplier progress) {
        group.addWidget(new ImageWidget(x, y, 102, 5, MANA_BAR_FRAME));
        group.addWidget(new ProgressWidget(progress, x + 1, y + 1, 100, 3,
                new ProgressTexture(MANA_BAR_EMPTY, MANA_BAR_FILL)
                        .setFillDirection(ProgressTexture.FillDirection.LEFT_TO_RIGHT)));
    }

    static String formatManaMeter(long current, long capacity) {
        int percent = capacity <= 0L ? 0 : (int) Math.min(100L, current * 100L / capacity);
        return Component.translatable("gui.superflatcore.mana_oppressor.mana").getString()
                + ": " + String.format(Locale.ROOT, "%d/%d mB (%d%%)", current, capacity, percent);
    }

    static double getManaProgress(long current, long capacity) {
        return capacity <= 0L ? 0.0D : Math.min(1.0D, (double) current / capacity);
    }

    static Component formatProgressText(WorkableMultiblockMachine machine) {
        RecipeLogic logic = machine.getRecipeLogic();
        if (!machine.isFormed()) {
            return Component.translatable("gtceu.multiblock.invalid_structure").withStyle(ChatFormatting.RED);
        }
        if (logic.isActive()) {
            return Component.translatable("gtceu.multiblock.progress", (int) (logic.getProgressPercent() * 100));
        }
        return Component.translatable("gtceu.multiblock.idling");
    }
}
