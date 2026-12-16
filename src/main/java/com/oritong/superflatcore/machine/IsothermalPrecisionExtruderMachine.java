package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Isothermal Precision Extruder multiblock.
 *
 * <p>Starts at 1.0x machine speed (2.0x extruder recipe duration), ramps smoothly via Machine Soul
 * Activity up to 4.0x machine speed (0.5x recipe duration) at 120.0 (2400 ticks), and preserves at
 * least 2.0x machine speed (40.0 / 800 ticks) while supplied with {@link GTMaterials#Steam}.</p>
 */
public class IsothermalPrecisionExtruderMachine extends WorkableElectricMultiblockMachine
        implements IMachineSoulActivityMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            IsothermalPrecisionExtruderMachine.class,
            WorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER);

    @Persisted
    @DescSynced
    private boolean steamFloorActive;

    private transient boolean structureCapabilitiesReady;

    public IsothermalPrecisionExtruderMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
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
    public void onStructureFormed() {
        super.onStructureFormed();
        this.structureCapabilitiesReady = true;
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        this.structureCapabilitiesReady = false;
        setSteamFloorActive(false);
    }

    @Override
    public void onPartUnload() {
        super.onPartUnload();
        this.structureCapabilitiesReady = false;
    }

    @Override
    public void notifyStatusChanged(RecipeLogic.Status oldStatus, RecipeLogic.Status newStatus) {
        if (newStatus == RecipeLogic.Status.WORKING && !isRemote()) {
            setSteamFloorActive(false);
        }
        super.notifyStatusChanged(oldStatus, newStatus);
    }

    @Override
    public long getMachineSoulActivityDecayPerTick() {
        long normalDecay = MachineSoulActivityRules.DEFAULT_DECAY_PER_TICK;
        if (isRemote() || !isFormed() || getRecipeLogic().isWorking()) {
            if (!isRemote()) {
                setSteamFloorActive(false);
            }
            return normalDecay;
        }
        long currentTicks = MachineSoulActivityAccess.getActivityTicks(this);
        if (!IsothermalPrecisionExtruderRules.needsSteamToMaintainFloor(currentTicks, normalDecay)) {
            if (!IsothermalPrecisionExtruderRules.hasReachedSteamFloor(currentTicks)) {
                setSteamFloorActive(false);
            }
            return normalDecay;
        }
        if (!structureCapabilitiesReady) {
            // Preserve an active steam floor across the brief async formation window on chunk load.
            return IsothermalPrecisionExtruderRules.calculateDecayPerTick(
                    currentTicks, normalDecay, steamFloorActive);
        }
        boolean steamDrained = consumeMaintenanceSteam(IsothermalPrecisionExtruderRules.STEAM_CONSUMPTION_PER_TICK);
        setSteamFloorActive(steamDrained);
        return IsothermalPrecisionExtruderRules.calculateDecayPerTick(currentTicks, normalDecay, steamDrained);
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
        if (steamFloorActive) {
            textList.add(Component.translatable(
                            IsothermalPrecisionExtruderRules.STEAM_HOLD_ACTIVE_KEY,
                            IsothermalPrecisionExtruderRules.STEAM_CONSUMPTION_PER_TICK)
                    .withStyle(ChatFormatting.AQUA));
        } else if (IsothermalPrecisionExtruderRules.hasReachedSteamFloor(activityTicks)) {
            textList.add(Component.translatable(IsothermalPrecisionExtruderRules.STEAM_HOLD_UNLOCKED_KEY)
                    .withStyle(ChatFormatting.GREEN));
        } else {
            textList.add(Component.translatable(
                            IsothermalPrecisionExtruderRules.STEAM_HOLD_LOCKED_KEY,
                            MachineSoulActivityRules.formatActivityText(
                                    IsothermalPrecisionExtruderRules.STEAM_FLOOR_TICKS))
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    private void setSteamFloorActive(boolean active) {
        if (this.steamFloorActive != active) {
            this.steamFloorActive = active;
            markDirty();
        }
    }

    private boolean consumeMaintenanceSteam(int amount) {
        if (amount <= 0) {
            return false;
        }
        List<IRecipeHandler<FluidIngredient>> handlers = getInputFluidHandlers();
        if (handlers.isEmpty()) {
            return false;
        }
        List<FluidDrainStep> plan = new ArrayList<>();
        int remaining = amount;

        for (IRecipeHandler<FluidIngredient> handler : handlers) {
            if (remaining <= 0) {
                break;
            }
            List<FluidStack> probedFluids = new ArrayList<>();
            for (Object content : handler.getContents()) {
                if (remaining <= 0) {
                    break;
                }
                if (!(content instanceof FluidStack stack) || stack.isEmpty() || !isSteam(stack)) {
                    continue;
                }
                boolean alreadyProbed = false;
                for (FluidStack seen : probedFluids) {
                    if (seen.isFluidEqual(stack)) {
                        alreadyProbed = true;
                        break;
                    }
                }
                if (alreadyProbed) {
                    continue;
                }
                probedFluids.add(stack);

                FluidStack probeStack = stack.copy();
                probeStack.setAmount(remaining);
                int drained = invokeDrain(handler, probeStack, true);
                if (drained > 0) {
                    FluidStack execStack = stack.copy();
                    execStack.setAmount(drained);
                    plan.add(new FluidDrainStep(handler, execStack));
                    remaining -= drained;
                }
            }
        }

        if (remaining > 0) {
            return false;
        }
        for (FluidDrainStep step : plan) {
            invokeDrain(step.handler(), step.stack().copy(), false);
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private List<IRecipeHandler<FluidIngredient>> getInputFluidHandlers() {
        List<IRecipeHandler<?>> raw = getCapabilitiesFlat(IO.IN, FluidRecipeCapability.CAP);
        if (raw.isEmpty()) {
            return List.of();
        }
        List<IRecipeHandler<FluidIngredient>> result = new ArrayList<>(raw.size());
        for (IRecipeHandler<?> handler : raw) {
            result.add((IRecipeHandler<FluidIngredient>) handler);
        }
        return result;
    }

    private static int invokeDrain(IRecipeHandler<FluidIngredient> handler, FluidStack stack, boolean simulate) {
        int requested = stack.getAmount();
        List<FluidIngredient> list = new ArrayList<>(1);
        list.add(FluidIngredient.of(stack));
        List<FluidIngredient> leftover = handler.handleRecipeInner(IO.IN, null, list, simulate);
        if (leftover == null || leftover.isEmpty()) {
            return requested;
        }
        int notDrained = 0;
        for (FluidIngredient rem : leftover) {
            notDrained += Math.max(0, rem.getAmount());
        }
        return Math.max(0, requested - notDrained);
    }

    private static boolean isSteam(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Fluid fluid = stack.getFluid();
        if (GTMaterials.Steam.hasFluid() && fluid == GTMaterials.Steam.getFluid()) {
            return true;
        }
        return fluid.is(GTMaterials.Steam.getFluidTag());
    }

    private record FluidDrainStep(IRecipeHandler<FluidIngredient> handler, FluidStack stack) {}
}
