/*
 * Ported and adapted from GTNewHorizons/GT5-Unofficial (MTELargeRocketEngine.java)
 * under LGPL-3.0-or-later. See META-INF/licenses/GT5U-NOTICE.txt.
 */
package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.fluids.store.FluidStorageKeys;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMaintenanceMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMufflerMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IRotorHolderMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.item.TurbineRotorBehaviour;
import com.gregtechceu.gtceu.config.ConfigHolder;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.gregtechceu.gtceu.utils.GTUtil;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import com.oritong.superflatcore.event.MachineSoulDispleasureManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Rocketdyne F-1A Engine ported from GTNH GT5-Unofficial {@code MTELargeRocketEngine}.
 *
 * <p>Deviations explicitly requested for this pack:
 * <ul>
 *     <li>Does not emit pollution / environmental hazard (muffler hatch remains in the structure).</li>
 *     <li>Minimum 6 L/s fuel burn limit is removed.</li>
 * </ul>
 */
public class LargeRocketEngineMachine extends WorkableElectricMultiblockMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            LargeRocketEngineMachine.class, WorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER);

    private static final ResourceLocation MEKANISM_LIQUID_HYDROGEN_ID =
            new ResourceLocation("mekanism", "hydrogen");
    private static volatile Fluid cachedMekanismHydrogen;

    private static final int SHUTDOWN_NONE = 0;
    private static final int SHUTDOWN_NO_AIR = 1;
    private static final int SHUTDOWN_NO_REPAIR = 2;

    private final List<AirIntakeHatchPartMachine> airIntakeHatches = new ArrayList<>();
    private final List<IRotorHolderMachine> rotorHolders = new ArrayList<>();
    private final List<RotorHatchPartMachine> rotorHatches = new ArrayList<>();
    private final List<IMufflerMachine> mufflerMachines = new ArrayList<>();
    private IMaintenanceMachine maintenanceMachine;

    @Persisted
    private int freeFuelTicks;

    @Persisted
    private long euProduction;

    @Persisted
    @DescSynced
    private long efficiency;

    @Persisted
    @DescSynced
    private long maxEfficiency;

    @Persisted
    private long efficiencyIncrease;

    @Persisted
    @DescSynced
    private boolean boostEu;

    @Persisted
    private int runtimeTicks;

    @DescSynced
    private long currentOutputEUt;

    @DescSynced
    private long targetMaxEUt;

    @DescSynced
    private int lastAirPerTick;

    @Persisted
    @DescSynced
    private int shutdownReason = SHUTDOWN_NONE;

    private boolean workingLastTick;

    public LargeRocketEngineMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    protected @NotNull RecipeLogic createRecipeLogic(Object... args) {
        return new EngineRecipeLogic(this);
    }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        rebuildPartCaches();
        getRecipeLogic().updateTickSubscription();
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        clearPartCaches();
        resetRuntimeState(true);
    }

    @Override
    public void onPartUnload() {
        super.onPartUnload();
        clearPartCaches();
        currentOutputEUt = 0L;
        workingLastTick = false;
    }

    private void rebuildPartCaches() {
        clearPartCaches();
        for (IMultiPart part : getParts()) {
            if (part instanceof AirIntakeHatchPartMachine intake) {
                airIntakeHatches.add(intake);
            }
            if (part instanceof IRotorHolderMachine rotorHolder) {
                rotorHolders.add(rotorHolder);
            }
            if (part instanceof RotorHatchPartMachine rotorHatch) {
                rotorHatches.add(rotorHatch);
            }
            if (part instanceof IMaintenanceMachine maintenance && maintenanceMachine == null) {
                maintenanceMachine = maintenance;
            }
            if (part instanceof IMufflerMachine muffler) {
                mufflerMachines.add(muffler);
            }
        }
    }

    private void clearPartCaches() {
        airIntakeHatches.clear();
        rotorHolders.clear();
        rotorHatches.clear();
        mufflerMachines.clear();
        maintenanceMachine = null;
    }

    private void resetRuntimeState(boolean clearProduction) {
        freeFuelTicks = 0;
        if (clearProduction) {
            euProduction = 0L;
            targetMaxEUt = 0L;
            lastAirPerTick = 0;
            shutdownReason = SHUTDOWN_NONE;
        }
        efficiency = 0L;
        maxEfficiency = 0L;
        efficiencyIncrease = 0L;
        boostEu = false;
        currentOutputEUt = 0L;
        workingLastTick = false;
    }

    @Override
    public void setWorkingEnabled(boolean isWorkingAllowed) {
        if (isWorkingAllowed) {
            shutdownReason = SHUTDOWN_NONE;
        }
        super.setWorkingEnabled(isWorkingAllowed);
    }

    private void tickEngine(EngineRecipeLogic logic) {
        Level level = getLevel();
        if (level == null || level.isClientSide || !isFormed()) {
            currentOutputEUt = 0L;
            workingLastTick = false;
            return;
        }
        if (!rotorHatches.isEmpty() && !hasAllValidRotors()) {
            refillRotorsFromHatch();
        }
        int problems = checkStructureReadiness(logic);
        if (problems < 0) {
            return;
        }
        if (!consumeAir(logic)) {
            return;
        }
        if (freeFuelTicks != 0 && !workingLastTick && efficiency == 0L) {
            freeFuelTicks = 0;
        }

        List<IRecipeHandler<?>> fluidHandlers = getCapabilitiesFlat(IO.IN, FluidRecipeCapability.CAP);
        boolean needsCo2 = runtimeTicks % LargeRocketEngineRules.CO2_INTERVAL_TICKS == 0;
        Fluid co2Fluid = GTMaterials.CarbonDioxide.hasFluid() ? GTMaterials.CarbonDioxide.getFluid() : null;
        int co2Amount = LargeRocketEngineRules.calculateCo2Amount(boostEu);

        if (freeFuelTicks > 0) {
            tickFreeFuelBatch(logic, fluidHandlers, needsCo2, co2Fluid, co2Amount, problems);
            return;
        }
        if (startNextFuelBatch(level, logic, fluidHandlers, needsCo2, co2Fluid, co2Amount, problems)) {
            return;
        }

        resetRuntimeState(true);
        logic.setWaiting(null);
        logic.setStatus(RecipeLogic.Status.IDLE);
        markDirty();
    }

    private int checkStructureReadiness(EngineRecipeLogic logic) {
        if (logic.isSuspend()) {
            currentOutputEUt = 0L;
            workingLastTick = false;
            return -1;
        }
        if (freeFuelTicks == 0 && logic.isSuspendAfterFinish()) {
            logic.setSuspendAfterFinish(false);
            logic.setStatus(RecipeLogic.Status.SUSPEND);
            currentOutputEUt = 0L;
            workingLastTick = false;
            return -1;
        }
        if (airIntakeHatches.isEmpty()) {
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.large_rocket_engine.no_air"));
            return -1;
        }
        for (IMufflerMachine muffler : mufflerMachines) {
            if (!muffler.isFrontFaceFree()) {
                enterWaiting(logic, Component.translatable("gtceu.multiblock.universal.muffler_obstructed"));
                return -1;
            }
        }
        if (rotorHolders.isEmpty() || !hasAllValidRotors()) {
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.large_rocket_engine.no_rotor"));
            return -1;
        }
        for (IRotorHolderMachine rotorHolder : rotorHolders) {
            if (!rotorHolder.isFrontFaceFree()) {
                enterWaiting(logic, Component.translatable("gtceu.multiblock.universal.rotor_obstructed"));
                return -1;
            }
        }
        int problems = getActiveMaintenanceProblems();
        if (problems >= LargeRocketEngineRules.MAX_MAINTENANCE_PROBLEMS) {
            shutDown(logic, SHUTDOWN_NO_REPAIR);
            return -1;
        }
        return problems;
    }

    private boolean consumeAir(EngineRecipeLogic logic) {
        int airToConsume = LargeRocketEngineRules.calculateAirPerTick(euProduction);
        lastAirPerTick = airToConsume;
        if (getTotalAir() < airToConsume) {
            shutDown(logic, SHUTDOWN_NO_AIR);
            return false;
        }
        int splitAmount = LargeRocketEngineRules.calculateAirPerHatch(airToConsume, airIntakeHatches.size());
        if (splitAmount <= 0) {
            return true;
        }
        // Atomic check across all hatches before draining any hatch.
        for (AirIntakeHatchPartMachine airHatch : airIntakeHatches) {
            if (airHatch.getAirAmount() < splitAmount) {
                freeFuelTicks = 0;
                enterWaiting(logic, Component.translatable("superflatcore.multiblock.large_rocket_engine.no_air"));
                return false;
            }
        }
        for (AirIntakeHatchPartMachine airHatch : airIntakeHatches) {
            airHatch.drainAir(splitAmount, true);
        }
        return true;
    }

    private void tickFreeFuelBatch(EngineRecipeLogic logic, List<IRecipeHandler<?>> fluidHandlers,
                                   boolean needsCo2, Fluid co2Fluid, int co2Amount, int problems) {
        if (needsCo2 && (co2Fluid == null
                || !depleteFluid(fluidHandlers, stack -> stack.getFluid() == co2Fluid, co2Amount, false))) {
            freeFuelTicks = 0;
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.large_rocket_engine.no_co2"));
            return;
        }
        freeFuelTicks--;
        finishGeneratingTick(logic, problems, true);
    }

    private boolean startNextFuelBatch(Level level, EngineRecipeLogic logic, List<IRecipeHandler<?>> fluidHandlers,
                                       boolean needsCo2, Fluid co2Fluid, int co2Amount, int problems) {
        List<FluidStack> storedFluids = collectStoredFluids(fluidHandlers);
        if (storedFluids.isEmpty()) {
            return false;
        }
        List<GTRecipe> recipes = level.getRecipeManager().getAllRecipesFor(getRecipeType());
        Fluid airFluid = GTMaterials.Air.hasFluid() ? GTMaterials.Air.getFluid() : null;
        int lohAmount = LargeRocketEngineRules.calculateLohAmount(euProduction);
        Boolean cachedBoost = null;
        boolean co2Checked = false;

        for (FluidStack hatchFluid : storedFluids) {
            if (hatchFluid.isEmpty() || (airFluid != null && hatchFluid.getFluid() == airFluid)) {
                continue;
            }
            for (GTRecipe recipe : recipes) {
                if (!matchesFuelRecipe(hatchFluid, recipe)) {
                    continue;
                }
                if (needsCo2 && !co2Checked) {
                    co2Checked = true;
                    if (co2Fluid == null
                            || !depleteFluid(fluidHandlers, stack -> stack.getFluid() == co2Fluid, co2Amount, true)) {
                        freeFuelTicks = 0;
                        enterWaiting(logic, Component.translatable("superflatcore.multiblock.large_rocket_engine.no_co2"));
                        return true;
                    }
                }
                if (cachedBoost == null) {
                    cachedBoost = lohAmount > 0
                            && depleteFluid(fluidHandlers, LargeRocketEngineMachine::isLiquidHydrogen, lohAmount, true);
                }
                boolean canBoost = cachedBoost;
                LargeRocketEngineRules.FuelConsumption consumption =
                        planFuelBatch(fluidHandlers, hatchFluid, recipe, canBoost);
                if (!consumption.isValid()) {
                    continue;
                }
                if (needsCo2 && !depleteFluid(fluidHandlers, stack -> stack.getFluid() == co2Fluid, co2Amount, false)) {
                    freeFuelTicks = 0;
                    enterWaiting(logic, Component.translatable("superflatcore.multiblock.large_rocket_engine.no_co2"));
                    return true;
                }
                boolean boostedNow = canBoost && depleteFluid(
                        fluidHandlers, LargeRocketEngineMachine::isLiquidHydrogen, lohAmount, false);
                if (boostedNow != canBoost) {
                    consumption = planFuelBatch(fluidHandlers, hatchFluid, recipe, boostedNow);
                    if (!consumption.isValid()) {
                        continue;
                    }
                }
                FluidStack target = hatchFluid.copy();
                if (!depleteFluid(fluidHandlers, stack -> stack.isFluidEqual(target),
                        consumption.consumedMb(), false)) {
                    continue;
                }
                boostEu = boostedNow;
                euProduction = consumption.euProduction();
                freeFuelTicks = LargeRocketEngineRules.FREE_FUEL_TICKS_PER_BATCH;
                lastAirPerTick = LargeRocketEngineRules.calculateAirPerTick(euProduction);
                finishGeneratingTick(logic, problems, false);
                return true;
            }
        }
        return false;
    }

    private void finishGeneratingTick(EngineRecipeLogic logic, int problems, boolean isFreeTick) {
        efficiencyIncrease = LargeRocketEngineRules.calculateEfficiencyIncrease(euProduction);
        maxEfficiency = LargeRocketEngineRules.calculateMaxEfficiency(euProduction, problems);
        targetMaxEUt = LargeRocketEngineRules.scaleEfficiencyToEUt(maxEfficiency);
        currentOutputEUt = LargeRocketEngineRules.calculateOutputEUt(efficiency, maxEfficiency, euProduction, isFreeTick);
        shutdownReason = SHUTDOWN_NONE;
        workingLastTick = true;

        logic.setWaiting(null);
        logic.setStatus(RecipeLogic.Status.WORKING);
        runtimeTicks = (runtimeTicks + 1) % LargeRocketEngineRules.CO2_INTERVAL_TICKS;

        if (currentOutputEUt > 0L && energyContainer != null) {
            energyContainer.changeEnergy(currentOutputEUt);
        }
        if (maintenanceMachine != null && ConfigHolder.INSTANCE.machines.enableMaintenance) {
            maintenanceMachine.onWorking(this);
        }
        for (IRotorHolderMachine rotorHolder : rotorHolders) {
            rotorHolder.onWorking(this);
            // GTCEu shrinks broken rotor stacks to count 0 without replacing the ItemStack instance.
            if (rotorHolder.getRotorStack().isEmpty()) {
                rotorHolder.setRotorStack(ItemStack.EMPTY);
            }
        }

        efficiency = LargeRocketEngineRules.advanceEfficiency(efficiency, efficiencyIncrease, maxEfficiency);
        markDirty();
    }

    private void enterWaiting(EngineRecipeLogic logic, Component reason) {
        currentOutputEUt = 0L;
        workingLastTick = false;
        efficiency = LargeRocketEngineRules.decayEfficiency(efficiency);
        logic.setWaiting(reason);
        markDirty();
    }

    private void shutDown(EngineRecipeLogic logic, int reason) {
        resetRuntimeState(false);
        shutdownReason = reason;
        logic.setWaiting(null);
        logic.setSuspendAfterFinish(false);
        logic.setStatus(RecipeLogic.Status.SUSPEND);
        markDirty();
    }

    private void refillRotorsFromHatch() {
        for (RotorHatchPartMachine hatch : rotorHatches) {
            hatch.refillController(this);
        }
    }

    private boolean hasAllValidRotors() {
        for (IRotorHolderMachine rotorHolder : rotorHolders) {
            ItemStack stack = rotorHolder.getRotorStack();
            if (stack.isEmpty() || TurbineRotorBehaviour.getBehaviour(stack) == null) {
                return false;
            }
        }
        return !rotorHolders.isEmpty();
    }

    private int getActiveMaintenanceProblems() {
        if (maintenanceMachine == null || !ConfigHolder.INSTANCE.machines.enableMaintenance) {
            return 0;
        }
        return maintenanceMachine.getNumMaintenanceProblems();
    }

    private long getTotalAir() {
        long total = 0L;
        for (AirIntakeHatchPartMachine hatch : airIntakeHatches) {
            total += hatch.getAirAmount();
        }
        return total;
    }

    private static boolean matchesFuelRecipe(FluidStack hatchFluid, GTRecipe recipe) {
        List<Content> fluidInputs = recipe.getInputContents(FluidRecipeCapability.CAP);
        if (fluidInputs.isEmpty()) {
            return false;
        }
        FluidIngredient ingredient = FluidRecipeCapability.CAP.of(fluidInputs.get(0).content);
        return ingredient != null && ingredient.getAmount() > 0 && ingredient.test(hatchFluid);
    }

    private static LargeRocketEngineRules.FuelConsumption planFuelBatch(
            List<IRecipeHandler<?>> handlers,
            FluidStack hatchFluid, GTRecipe recipe, boolean boosted) {
        List<Content> fluidInputs = recipe.getInputContents(FluidRecipeCapability.CAP);
        if (fluidInputs.isEmpty()) {
            return LargeRocketEngineRules.FuelConsumption.EMPTY;
        }
        FluidIngredient ingredient = FluidRecipeCapability.CAP.of(fluidInputs.get(0).content);
        if (ingredient == null || ingredient.getAmount() <= 0 || !ingredient.test(hatchFluid)) {
            return LargeRocketEngineRules.FuelConsumption.EMPTY;
        }
        long outputEUt = recipe.getOutputEUt().getTotalEU();
        long euPerMb = LargeRocketEngineRules.extractFuelEuPerMb(outputEUt, recipe.duration, ingredient.getAmount());
        if (euPerMb <= 0L) {
            return LargeRocketEngineRules.FuelConsumption.EMPTY;
        }
        LargeRocketEngineRules.FuelConsumption consumption =
                LargeRocketEngineRules.calculateFuelConsumption(hatchFluid.getAmount(), euPerMb, boosted);
        if (!consumption.isValid()) {
            return LargeRocketEngineRules.FuelConsumption.EMPTY;
        }
        FluidStack target = hatchFluid.copy();
        return depleteFluid(handlers, stack -> stack.isFluidEqual(target), consumption.consumedMb(), true)
                ? consumption
                : LargeRocketEngineRules.FuelConsumption.EMPTY;
    }

    private static List<FluidStack> collectStoredFluids(List<IRecipeHandler<?>> handlers) {
        List<FluidStack> stacks = new ArrayList<>();
        for (IRecipeHandler<?> handler : handlers) {
            for (Object content : handler.getContents()) {
                if (content instanceof FluidStack stack && !stack.isEmpty()) {
                    stacks.add(stack);
                }
            }
        }
        return stacks;
    }

    @SuppressWarnings("unchecked")
    private static boolean depleteFluid(List<IRecipeHandler<?>> handlers,
                                        Predicate<FluidStack> matcher, int amount, boolean simulateOnly) {
        if (amount <= 0) {
            return false;
        }
        List<FluidDrainStep> plan = new ArrayList<>();
        int remaining = amount;

        for (IRecipeHandler<?> rawHandler : handlers) {
            if (remaining <= 0) {
                break;
            }
            var handler = (IRecipeHandler<FluidIngredient>) rawHandler;
            List<FluidStack> probedFluids = new ArrayList<>();
            for (Object content : handler.getContents()) {
                if (remaining <= 0) {
                    break;
                }
                if (!(content instanceof FluidStack stack) || stack.isEmpty() || !matcher.test(stack)) {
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
        if (simulateOnly) {
            return true;
        }
        for (FluidDrainStep step : plan) {
            invokeDrain(step.handler(), step.stack().copy(), false);
        }
        return true;
    }

    private static int invokeDrain(IRecipeHandler<FluidIngredient> handler, FluidStack stack, boolean simulate) {
        int requested = stack.getAmount();
        List<FluidIngredient> ingredients = new ArrayList<>(1);
        ingredients.add(FluidIngredient.of(stack));
        List<FluidIngredient> leftover = handler.handleRecipeInner(IO.IN, null, ingredients, simulate);
        if (leftover == null || leftover.isEmpty()) {
            return requested;
        }
        int notDrained = 0;
        for (FluidIngredient rem : leftover) {
            notDrained += Math.max(0, rem.getAmount());
        }
        return Math.max(0, requested - notDrained);
    }

    private static boolean isLiquidHydrogen(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Fluid fluid = stack.getFluid();
        if (GTMaterials.Hydrogen.hasFluid()) {
            Fluid gtLiquidHydrogen = GTMaterials.Hydrogen.getFluid(FluidStorageKeys.LIQUID);
            if (gtLiquidHydrogen != null && fluid == gtLiquidHydrogen) {
                return true;
            }
        }
        Fluid mekHydrogen = cachedMekanismHydrogen;
        if (mekHydrogen == null) {
            mekHydrogen = ForgeRegistries.FLUIDS.getValue(MEKANISM_LIQUID_HYDROGEN_ID);
            if (mekHydrogen != null && mekHydrogen != Fluids.EMPTY) {
                cachedMekanismHydrogen = mekHydrogen;
            }
        }
        return fluid == mekHydrogen;
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        for (IMultiPart part : getParts()) {
            part.addMultiText(textList);
        }
        if (!isFormed()) {
            textList.add(Component.translatable("gtceu.multiblock.invalid_structure").withStyle(ChatFormatting.RED));
        } else {
            if (!isWorkingEnabled()) {
                textList.add(Component.translatable("gtceu.multiblock.work_paused").withStyle(ChatFormatting.YELLOW));
                if (shutdownReason == SHUTDOWN_NO_AIR) {
                    textList.add(Component.translatable("superflatcore.multiblock.large_rocket_engine.shutdown.no_air")
                            .withStyle(ChatFormatting.RED));
                } else if (shutdownReason == SHUTDOWN_NO_REPAIR) {
                    textList.add(Component.translatable("superflatcore.multiblock.large_rocket_engine.shutdown.no_repair")
                            .withStyle(ChatFormatting.RED));
                }
            } else if (recipeLogic.isWorking()) {
                textList.add(Component.translatable("gtceu.multiblock.running").withStyle(ChatFormatting.GREEN));
            } else if (recipeLogic.isWaiting()) {
                textList.add(Component.translatable("gtceu.multiblock.waiting").withStyle(ChatFormatting.RED));
                Component reason = recipeLogic.getWaitingReason();
                if (reason != null) {
                    textList.add(reason.copy().withStyle(ChatFormatting.RED));
                }
            } else {
                textList.add(Component.translatable("gtceu.multiblock.idling"));
            }

            String voltageName = GTValues.VNF[GTUtil.getTierByVoltage(currentOutputEUt)];
            textList.add(Component.translatable("superflatcore.multiblock.large_rocket_engine.output",
                    FormattingUtil.formatNumbers(currentOutputEUt), voltageName));
            if (targetMaxEUt > 0L) {
                textList.add(Component.translatable("superflatcore.multiblock.large_rocket_engine.max_output",
                        FormattingUtil.formatNumbers(targetMaxEUt)));
            }
            int warmupPercent = LargeRocketEngineRules.calculateWarmupPercent(efficiency, maxEfficiency);
            textList.add(Component.translatable("superflatcore.multiblock.large_rocket_engine.efficiency",
                    warmupPercent));
            if (boostEu) {
                textList.add(Component.translatable("superflatcore.multiblock.large_rocket_engine.boosted")
                        .withStyle(ChatFormatting.AQUA));
            } else {
                textList.add(Component.translatable("superflatcore.multiblock.large_rocket_engine.unboosted")
                        .withStyle(ChatFormatting.GRAY));
            }
            textList.add(Component.translatable("superflatcore.multiblock.large_rocket_engine.air_use",
                    FormattingUtil.formatNumbers(lastAirPerTick)));
        }
        getDefinition().getAdditionalDisplay().accept(this, textList);
    }

    private record FluidDrainStep(IRecipeHandler<FluidIngredient> handler, FluidStack stack) {}

    private static final class EngineRecipeLogic extends RecipeLogic {
        private final LargeRocketEngineMachine engine;

        private EngineRecipeLogic(LargeRocketEngineMachine engine) {
            super(engine);
            this.engine = engine;
        }

        @Override
        public void serverTick() {
            if (MachineSoulDispleasureManager.shouldSkipRecipeTick(engine)) {
                return;
            }
            engine.tickEngine(this);
        }

        @Override
        public void resetRecipeLogic() {
            super.resetRecipeLogic();
            engine.resetRuntimeState(false);
        }
    }
}
