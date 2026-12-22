package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.CoilWorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.chance.logic.ChanceLogic;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Warp Multiphase Extrusion Factory multiblock (registry id {@code superflatcore:isothermal_precision_extruder}).
 *
 * <p>Applies a 0.8x base EU/t multiplier, starts at 1.0x machine speed (1.35x recipe duration),
 * ramps smoothly via Chaos Value up to 4.0x machine speed (0.3375x recipe duration) at 120.0
 * (2400 ticks) with gain rate scaling positively with heating coil tier, and requires either
 * 6 mB Liquid Glass or 2 mB Liquid Borosilicate Glass per recipe run.</p>
 */
public class IsothermalPrecisionExtruderMachine extends CoilWorkableElectricMultiblockMachine
        implements IMachineSoulActivityMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            IsothermalPrecisionExtruderMachine.class,
            CoilWorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER);

    public IsothermalPrecisionExtruderMachine(IMachineBlockEntity holder) {
        super(holder);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    public long getMaxMachineSoulActivityTicks() {
        return IsothermalPrecisionExtruderRules.MAX_ACTIVITY_TICKS;
    }

    @Override
    public long getMachineSoulActivityGainPerTick() {
        return IsothermalPrecisionExtruderRules.calculateActivityGainPerTick(getCoilTier());
    }

    public static ModifierFunction glassInputModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof IsothermalPrecisionExtruderMachine extruder)) {
            return ModifierFunction.NULL;
        }
        FluidIngredient borosilicate = createBorosilicateGlassIngredient();
        FluidIngredient glass = createLiquidGlassIngredient();
        int maxHatchParallel = extruder.getParallelHatch()
                .map(hatch -> Math.max(1, hatch.getCurrentParallel()))
                .orElse(1);
        int boroRuns = borosilicate.isEmpty() ? 0 : probeMaxFluidRuns(extruder,
                GTMaterials.BorosilicateGlass.getFluid(),
                IsothermalPrecisionExtruderRules.BOROSILICATE_GLASS_MB_PER_RECIPE);
        int glassRuns = glass.isEmpty() ? 0 : probeMaxFluidRuns(extruder,
                GTMaterials.Glass.getFluid(),
                IsothermalPrecisionExtruderRules.LIQUID_GLASS_MB_PER_RECIPE);
        FluidIngredient chosen = IsothermalPrecisionExtruderRules.shouldPreferBorosilicateGlass(
                boroRuns, glassRuns, maxHatchParallel)
                ? borosilicate
                : (!glass.isEmpty() ? glass : borosilicate);
        if (chosen.isEmpty()) {
            return ModifierFunction.IDENTITY;
        }
        return original -> {
            GTRecipe adjusted = original.copy();
            List<Content> existing = adjusted.inputs.get(FluidRecipeCapability.CAP);
            List<Content> updated = existing == null
                    ? new ArrayList<>(1)
                    : new ArrayList<>(existing.size() + 1);
            if (existing != null) {
                updated.addAll(existing);
            }
            updated.add(new Content(
                    chosen.copy(),
                    ChanceLogic.getMaxChancedValue(),
                    ChanceLogic.getMaxChancedValue(),
                    0));
            adjusted.inputs.put(FluidRecipeCapability.CAP, updated);
            return adjusted;
        };
    }

    public static ModifierFunction energyModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof IsothermalPrecisionExtruderMachine)) {
            return ModifierFunction.NULL;
        }
        return original -> RecipeVoltageScaling.scaleEnergyInputs(
                original, IsothermalPrecisionExtruderRules::scaleBaseVoltage);
    }

    public static ModifierFunction durationModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof IsothermalPrecisionExtruderMachine extruder)) {
            return ModifierFunction.NULL;
        }
        long activityTicks = MachineSoulActivityAccess.getActivityTicks(extruder);
        return original -> {
            GTRecipe adjusted = original.copy();
            adjusted.duration = IsothermalPrecisionExtruderRules.scaleDuration(adjusted.duration, activityTicks);
            return adjusted;
        };
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        if (!isFormed()) {
            return;
        }
        long activityTicks = getMachineSoulActivityTicks();
        textList.add(Component.translatable(
                        IsothermalPrecisionExtruderRules.SPEED_DISPLAY_KEY,
                        Component.literal(IsothermalPrecisionExtruderRules.formatSpeedMultiplier(activityTicks))
                                .withStyle(ChatFormatting.AQUA),
                        Component.literal(IsothermalPrecisionExtruderRules.formatDurationMultiplier(activityTicks))
                                .withStyle(ChatFormatting.YELLOW))
                .withStyle(ChatFormatting.GRAY));
        long gainTicks = getMachineSoulActivityGainPerTick();
        textList.add(Component.translatable(
                        IsothermalPrecisionExtruderRules.COIL_CHAOS_GAIN_KEY,
                        Component.literal(String.valueOf(getCoilTier())).withStyle(ChatFormatting.GOLD),
                        Component.literal("+" + MachineSoulActivityRules.formatActivityText(
                                        gainTicks * MachineSoulActivityRules.TICKS_PER_ACTIVITY_UNIT) + "/s")
                                .withStyle(ChatFormatting.GREEN))
                .withStyle(ChatFormatting.GRAY));
    }

    private static FluidIngredient createBorosilicateGlassIngredient() {
        if (!GTMaterials.BorosilicateGlass.hasFluid()) {
            return FluidIngredient.EMPTY;
        }
        return FluidIngredient.of(GTMaterials.BorosilicateGlass.getFluid(
                IsothermalPrecisionExtruderRules.BOROSILICATE_GLASS_MB_PER_RECIPE));
    }

    private static FluidIngredient createLiquidGlassIngredient() {
        if (!GTMaterials.Glass.hasFluid()) {
            return FluidIngredient.EMPTY;
        }
        return FluidIngredient.of(GTMaterials.Glass.getFluid(
                IsothermalPrecisionExtruderRules.LIQUID_GLASS_MB_PER_RECIPE));
    }

    private static int probeMaxFluidRuns(IsothermalPrecisionExtruderMachine extruder, Fluid fluid, int mbPerRun) {
        if (fluid == null || mbPerRun <= 0) {
            return 0;
        }
        long available = 0L;
        for (IRecipeHandler<?> handler : extruder.getCapabilitiesFlat(IO.IN, FluidRecipeCapability.CAP)) {
            for (Object content : handler.getContents()) {
                if (content instanceof FluidStack stack && !stack.isEmpty() && stack.getFluid() == fluid) {
                    available += stack.getAmount();
                }
            }
        }
        long runs = available / mbPerRun;
        return runs > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) runs;
    }
}
