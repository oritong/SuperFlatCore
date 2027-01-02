package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.gui.fancy.TooltipsPanel;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.ITieredMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMaintenanceMachine;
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
import com.oritong.superflatcore.machine.MegaGasTurbineRules.DrainPlan;
import com.oritong.superflatcore.machine.MegaGasTurbineRules.OutputPlan;
import com.oritong.superflatcore.recipe.SFRecipeTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Large Supercritical Steam Turbine ({@code superflatcore:large_supercritical_steam_turbine}):
 * 8-rotor-holder enlarged matchbox steam generator with native GT rotor spin-up/coast-down,
 * full-balance bonus, strict hard output cap, optional lubricant wear halving, and condensate return.
 */
public class LargeSupercriticalSteamTurbineMachine extends WorkableElectricMultiblockMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            LargeSupercriticalSteamTurbineMachine.class, WorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER);

    private final List<IRotorHolderMachine> rotorHolders = new ArrayList<>();
    private final List<RotorHatchPartMachine> rotorHatches = new ArrayList<>();
    private final List<IEnergyContainer> outputEnergyContainers = new ArrayList<>();
    private IMaintenanceMachine maintenanceMachine;
    private double[] rotorWearAccumulators = new double[0];

    private RecipeManager cachedRecipeManager;
    private int cachedRecipeCount = -1;
    private final Map<Fluid, SteamFuelSpec> cachedSteamFuels = new HashMap<>();

    @Persisted
    private double fuelCreditMb;

    @Persisted
    private String lastFuelId = "";

    private Fluid lastFuelFluid;

    @Persisted
    private double condensateRemainderMb;

    @DescSynced
    private long currentOutputEUt;

    @DescSynced
    private long currentHardCap;

    @DescSynced
    private long currentDynamoMaxEUt;

    @DescSynced
    private int installedRotorCount;

    @DescSynced
    private int totalRotorCount = LargeSupercriticalSteamTurbineRules.TOTAL_ROTOR_HOLDERS;

    @DescSynced
    private boolean fullBalanceActive;

    @DescSynced
    private boolean lubricantActive;

    @DescSynced
    private int avgSpeedPercent;

    @DescSynced
    private int effectiveEfficiencyPercent;

    @DescSynced
    private int lastFuelPerTick;

    @DescSynced
    private int lastCondensatePerTick;

    @DescSynced
    private int lastLubePerTick;

    @DescSynced
    private int wearMultiplierPercent = 100;

    public LargeSupercriticalSteamTurbineMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    protected @NotNull RecipeLogic createRecipeLogic(Object... args) {
        return new SteamTurbineRecipeLogic(this);
    }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        rebuildPartCaches();
        resolveLastFuelFluid();
        getRecipeLogic().updateTickSubscription();
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        clearPartCaches();
        resetDisplayState();
    }

    @Override
    public void onPartUnload() {
        super.onPartUnload();
        clearPartCaches();
        resetDisplayState();
    }

    @Override
    public void attachTooltips(TooltipsPanel tooltipsPanel) {
        // Suppress GTCEu's 3x3 rotor obstruction warning icon on the compact matchbox casing.
        for (IMultiPart part : getParts()) {
            if (part instanceof IRotorHolderMachine) {
                continue;
            }
            part.attachFancyTooltipsToController(this, tooltipsPanel);
        }
    }

    private void rebuildPartCaches() {
        clearPartCaches();
        for (IMultiPart part : getParts()) {
            if (part instanceof IRotorHolderMachine holder) {
                rotorHolders.add(holder);
            }
            if (part instanceof RotorHatchPartMachine rotorHatch) {
                rotorHatches.add(rotorHatch);
            }
            if (part instanceof IMaintenanceMachine maintenance && maintenanceMachine == null) {
                maintenanceMachine = maintenance;
            }
        }
        for (IRecipeHandler<?> handler : getCapabilitiesFlat(IO.OUT, EURecipeCapability.CAP)) {
            if (handler instanceof IEnergyContainer container) {
                outputEnergyContainers.add(container);
            }
        }
        totalRotorCount = rotorHolders.size();
        rotorWearAccumulators = new double[rotorHolders.size()];
    }

    private void clearPartCaches() {
        rotorHolders.clear();
        rotorHatches.clear();
        outputEnergyContainers.clear();
        maintenanceMachine = null;
        rotorWearAccumulators = new double[0];
    }

    private void resetDisplayState() {
        currentOutputEUt = 0L;
        lastFuelPerTick = 0;
        lastCondensatePerTick = 0;
        lastLubePerTick = 0;
    }

    private void resolveLastFuelFluid() {
        if (lastFuelId == null || lastFuelId.isEmpty()) {
            lastFuelFluid = null;
            return;
        }
        ResourceLocation rl = ResourceLocation.tryParse(lastFuelId);
        if (rl == null) {
            lastFuelFluid = null;
            lastFuelId = "";
            return;
        }
        Fluid fluid = ForgeRegistries.FLUIDS.getValue(rl);
        lastFuelFluid = (fluid != null && fluid != Fluids.EMPTY) ? fluid : null;
    }

    private void setLastFuelFluid(@Nullable Fluid fluid) {
        lastFuelFluid = fluid;
        if (fluid == null) {
            lastFuelId = "";
            return;
        }
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        lastFuelId = key != null ? key.toString() : "";
    }

    private Map<Fluid, SteamFuelSpec> getSteamFuels(Level level) {
        RecipeManager manager = level.getRecipeManager();
        List<GTRecipe> recipes = manager.getAllRecipesFor(SFRecipeTypes.SUPERCRITICAL_STEAM_TURBINE_FUELS);
        if (manager == cachedRecipeManager && recipes.size() == cachedRecipeCount) {
            return cachedSteamFuels;
        }
        cachedRecipeManager = manager;
        cachedRecipeCount = recipes.size();
        cachedSteamFuels.clear();
        for (GTRecipe recipe : recipes) {
            List<Content> fluidInputs = recipe.getInputContents(FluidRecipeCapability.CAP);
            if (fluidInputs.isEmpty()) {
                continue;
            }
            FluidIngredient ingredient = FluidRecipeCapability.CAP.of(fluidInputs.get(0).content);
            if (ingredient == null || ingredient.getAmount() <= 0) {
                continue;
            }
            double euPerMb = MegaGasTurbineRules.extractFuelEuPerMb(
                    recipe.getOutputEUt().getTotalEU(), recipe.duration, ingredient.getAmount());
            if (euPerMb <= 0.0) {
                continue;
            }
            Fluid condensateFluid = null;
            double condensatePerFuelMb = 0.0;
            List<Content> fluidOutputs = recipe.getOutputContents(FluidRecipeCapability.CAP);
            if (!fluidOutputs.isEmpty()) {
                FluidIngredient outIng = FluidRecipeCapability.CAP.of(fluidOutputs.get(0).content);
                if (outIng != null && outIng.getAmount() > 0 && outIng.getStacks().length > 0) {
                    FluidStack outStack = outIng.getStacks()[0];
                    if (outStack != null && !outStack.isEmpty()) {
                        condensateFluid = outStack.getFluid();
                        condensatePerFuelMb = (double) outIng.getAmount() / (double) ingredient.getAmount();
                    }
                }
            }
            for (FluidStack stack : ingredient.getStacks()) {
                if (stack != null && !stack.isEmpty()) {
                    SteamFuelSpec candidate = new SteamFuelSpec(euPerMb, condensateFluid, condensatePerFuelMb);
                    cachedSteamFuels.merge(stack.getFluid(), candidate,
                            (existing, incoming) -> incoming.euPerMb() > existing.euPerMb() ? incoming : existing);
                }
            }
        }
        return cachedSteamFuels;
    }

    private void tickTurbine(SteamTurbineRecipeLogic logic) {
        Level level = getLevel();
        if (level == null || level.isClientSide || !isFormed()) {
            resetDisplayState();
            return;
        }
        if (!rotorHatches.isEmpty()) {
            refillRotorsFromHatch();
        }
        if (logic.isSuspend()) {
            resetDisplayState();
            return;
        }
        if (logic.isSuspendAfterFinish()) {
            logic.setSuspendAfterFinish(false);
            logic.setStatus(RecipeLogic.Status.SUSPEND);
            resetDisplayState();
            return;
        }

        int problems = getActiveMaintenanceProblems();
        if (problems >= LargeSupercriticalSteamTurbineRules.MAX_MAINTENANCE_PROBLEMS) {
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.maintenance_broken"));
            return;
        }

        RotorSummary rotors = scanRotors();
        installedRotorCount = rotors.installedCount();
        totalRotorCount = rotorHolders.size();
        fullBalanceActive = rotors.fullBalance();
        avgSpeedPercent = (int) Math.round(rotors.avgSpeedRatio() * 100.0);
        double hardCapDouble = LargeSupercriticalSteamTurbineRules.hardCapOutputEUt(
                rotors.currentCapSum(), rotors.maxSpeedCapSum());
        currentHardCap = Math.round(hardCapDouble);

        if (rotors.installedCount() == 0) {
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.no_rotor"));
            return;
        }

        long dynamoMaxEUt = 0L;
        long dynamoFreeSpace = 0L;
        for (IEnergyContainer container : outputEnergyContainers) {
            long capOut = MegaGasTurbineRules.mulSaturated(container.getOutputVoltage(), container.getOutputAmperage());
            dynamoMaxEUt = MegaGasTurbineRules.addSaturated(dynamoMaxEUt, Math.max(0L, capOut));
            long space = Math.max(0L, container.getEnergyCapacity() - container.getEnergyStored());
            dynamoFreeSpace = MegaGasTurbineRules.addSaturated(dynamoFreeSpace, space);
        }
        currentDynamoMaxEUt = dynamoMaxEUt;
        if (dynamoMaxEUt <= 0L) {
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.no_dynamo"));
            return;
        }

        List<IRecipeHandler<?>> inHandlers = getCapabilitiesFlat(IO.IN, FluidRecipeCapability.CAP);
        Map<Fluid, Long> storedFluids = aggregateStoredFluids(inHandlers);
        Map<Fluid, SteamFuelSpec> fuelMap = getSteamFuels(level);

        if (lastFuelFluid == null && lastFuelId != null && !lastFuelId.isEmpty()) {
            resolveLastFuelFluid();
        }

        Fluid selectedFuel = selectFuel(storedFluids, fuelMap);
        if (selectedFuel == null) {
            enterIdle(logic);
            return;
        }
        SteamFuelSpec spec = fuelMap.get(selectedFuel);
        if (spec == null || spec.euPerMb() <= 0.0) {
            enterIdle(logic);
            return;
        }

        double eBase = LargeSupercriticalSteamTurbineRules.effectiveEfficiency(
                rotors.avgEfficiencyRatio(), rotors.fullBalance(), problems);
        effectiveEfficiencyPercent = (int) Math.round(eBase * 100.0);
        if (eBase <= 0.0) {
            enterIdle(logic);
            return;
        }

        boolean switchingFuel = selectedFuel != lastFuelFluid;
        double activeFuelCredit = switchingFuel ? 0.0 : Math.max(0.0, fuelCreditMb);
        long availableFuelMb = storedFluids.getOrDefault(selectedFuel, 0L);
        long hardCapEUt = (long) Math.floor(hardCapDouble);
        double maxFromFuel = LargeSupercriticalSteamTurbineRules.outputEUtFromRawFuelEu(
                (availableFuelMb + activeFuelCredit) * spec.euPerMb(), hardCapDouble, eBase);
        long targetOutput = Math.min(dynamoMaxEUt, Math.min(hardCapEUt, (long) Math.floor(maxFromFuel)));
        if (targetOutput <= 0L) {
            enterIdle(logic);
            return;
        }

        double fuelNeededExact = LargeSupercriticalSteamTurbineRules.rawFuelEuForOutput(targetOutput, eBase)
                / spec.euPerMb();
        DrainPlan fuelPlan = MegaGasTurbineRules.planCreditDrain(fuelNeededExact, activeFuelCredit);
        while (targetOutput > 0L && fuelPlan.wholeMbToDrain() > availableFuelMb) {
            targetOutput--;
            fuelNeededExact = LargeSupercriticalSteamTurbineRules.rawFuelEuForOutput(targetOutput, eBase)
                    / spec.euPerMb();
            fuelPlan = MegaGasTurbineRules.planCreditDrain(fuelNeededExact, activeFuelCredit);
        }
        if (targetOutput <= 0L) {
            enterIdle(logic);
            return;
        }
        if (fuelPlan.wholeMbToDrain() > 0) {
            Fluid ff = selectedFuel;
            if (!depleteFluid(inHandlers, stack -> stack.getFluid() == ff, fuelPlan.wholeMbToDrain(), true)) {
                enterIdle(logic);
                return;
            }
        }

        if (dynamoFreeSpace < targetOutput) {
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.energy_full"));
            return;
        }

        Fluid condensateFluid = spec.condensateFluid();
        OutputPlan condensatePlan = condensateFluid == null || spec.condensatePerFuelMb() <= 0.0
                ? new OutputPlan(0, condensateRemainderMb)
                : MegaGasTurbineRules.planFloorOutput(fuelNeededExact * spec.condensatePerFuelMb(), condensateRemainderMb);
        boolean voidFluids = canVoidRecipeOutputs(FluidRecipeCapability.CAP);
        List<IRecipeHandler<?>> outHandlers = getCapabilitiesFlat(IO.OUT, FluidRecipeCapability.CAP);
        if (!voidFluids && condensatePlan.wholeMbToOutput() > 0) {
            if (!canInsertFluid(outHandlers, condensateFluid, condensatePlan.wholeMbToOutput())) {
                enterWaiting(logic, Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.condensate_full"));
                return;
            }
        }

        int lubeNeeded = LargeSupercriticalSteamTurbineRules.LUBRICANT_MB_PER_TICK;
        Fluid lubeFluid = GTMaterials.Lubricant.hasFluid() ? GTMaterials.Lubricant.getFluid() : null;
        boolean hasLubricant = lubeFluid != null
                && depleteFluid(inHandlers, stack -> stack.getFluid() == lubeFluid, lubeNeeded, true);

        // Commit tick atomically.
        if (fuelPlan.wholeMbToDrain() > 0) {
            Fluid ff = selectedFuel;
            depleteFluid(inHandlers, stack -> stack.getFluid() == ff, fuelPlan.wholeMbToDrain(), false);
        }
        setLastFuelFluid(selectedFuel);
        fuelCreditMb = fuelPlan.nextCreditMb();

        if (hasLubricant) {
            depleteFluid(inHandlers, stack -> stack.getFluid() == lubeFluid, lubeNeeded, false);
        }

        if (condensateFluid != null && condensatePlan.wholeMbToOutput() > 0) {
            insertFluid(outHandlers, condensateFluid, condensatePlan.wholeMbToOutput());
        }
        condensateRemainderMb = condensatePlan.nextRemainderMb();

        distributeEnergy(targetOutput);

        logic.setWaiting(null);
        logic.setStatus(RecipeLogic.Status.WORKING);

        if (maintenanceMachine != null && ConfigHolder.INSTANCE.machines.enableMaintenance) {
            maintenanceMachine.onWorking(this);
        }

        boolean anyRotorBroken = false;
        for (int i = 0; i < rotorHolders.size(); i++) {
            IRotorHolderMachine holder = rotorHolders.get(i);
            ItemStack stack = holder.getRotorStack();
            if (stack.isEmpty() || TurbineRotorBehaviour.getBehaviour(stack) == null) {
                continue;
            }
            if (holder.self().getOffsetTimer() % 20L != 0L) {
                holder.onWorking(this);
            } else if (holder.getRotorSpeed() > 0 && holder.getRotorSpeed() < holder.getMaxRotorHolderSpeed()) {
                holder.setRotorSpeed(holder.getRotorSpeed() + 1);
            }
            if (i < rotorWearAccumulators.length) {
                double damageAdd = LargeSupercriticalSteamTurbineRules.calculateRotorDamagePerTick(
                        rotors.fullBalance(), hasLubricant, problems);
                double nextAcc = rotorWearAccumulators[i] + damageAdd;
                int dmgToApply = (int) Math.floor(nextAcc);
                rotorWearAccumulators[i] = nextAcc - dmgToApply;
                if (dmgToApply > 0) {
                    holder.damageRotor(dmgToApply);
                    if (holder.getRotorStack().isEmpty()) {
                        holder.setRotorStack(ItemStack.EMPTY);
                        rotorWearAccumulators[i] = 0.0;
                        anyRotorBroken = true;
                    }
                }
            }
        }
        if (anyRotorBroken && !rotorHatches.isEmpty()) {
            refillRotorsFromHatch();
        }

        currentOutputEUt = targetOutput;
        lubricantActive = hasLubricant;
        lastFuelPerTick = fuelPlan.wholeMbToDrain();
        lastCondensatePerTick = condensatePlan.wholeMbToOutput();
        lastLubePerTick = hasLubricant ? lubeNeeded : 0;
        double wearMult = LargeSupercriticalSteamTurbineRules.calculateWearMultiplier(rotors.fullBalance(), hasLubricant);
        wearMultiplierPercent = (int) Math.round(wearMult * 100.0);
        markDirty();
    }

    private void enterWaiting(SteamTurbineRecipeLogic logic, Component reason) {
        resetDisplayState();
        logic.setWaiting(reason);
        markDirty();
    }

    private void enterIdle(SteamTurbineRecipeLogic logic) {
        resetDisplayState();
        logic.setWaiting(null);
        logic.setStatus(RecipeLogic.Status.IDLE);
        markDirty();
    }

    private void distributeEnergy(long amount) {
        long remaining = amount;
        for (IEnergyContainer container : outputEnergyContainers) {
            if (remaining <= 0L) {
                break;
            }
            long space = Math.max(0L, container.getEnergyCapacity() - container.getEnergyStored());
            if (space <= 0L) {
                continue;
            }
            long toAdd = Math.min(remaining, space);
            long added = container.changeEnergy(toAdd);
            remaining -= Math.max(0L, added);
        }
    }

    private RotorSummary scanRotors() {
        int installedCount = 0;
        double currentCapSum = 0.0;
        double maxSpeedCapSum = 0.0;
        double efficiencySum = 0.0;
        double speedRatioSum = 0.0;
        Material uniformMaterial = null;
        boolean allSameMaterial = true;

        for (IRotorHolderMachine holder : rotorHolders) {
            ItemStack stack = holder.getRotorStack();
            TurbineRotorBehaviour behaviour = TurbineRotorBehaviour.getBehaviour(stack);
            if (stack.isEmpty() || behaviour == null) {
                allSameMaterial = false;
                continue;
            }
            installedCount++;
            int holderTier = holder instanceof ITieredMachine tiered
                    ? tiered.getTier() : LargeSupercriticalSteamTurbineRules.IV_TIER;
            int maxSpeed = holder.getMaxRotorHolderSpeed();
            int currentSpeed = holder.getRotorSpeed();
            int rotorPower = Math.max(0, behaviour.getRotorPower(stack));
            int rotorEfficiency = Math.max(0, behaviour.getRotorEfficiency(stack));

            currentCapSum += LargeSupercriticalSteamTurbineRules.holderPowerContribution(
                    holderTier, currentSpeed, maxSpeed, rotorPower);
            maxSpeedCapSum += LargeSupercriticalSteamTurbineRules.holderPowerContribution(
                    holderTier, maxSpeed, maxSpeed, rotorPower);
            efficiencySum += rotorEfficiency / 100.0;
            if (maxSpeed > 0) {
                speedRatioSum += Math.min(1.0, Math.max(0.0, (double) currentSpeed / (double) maxSpeed));
            }

            Material mat = behaviour.getPartMaterial(stack);
            if (mat == null || mat == GTMaterials.NULL) {
                allSameMaterial = false;
            } else if (uniformMaterial == null) {
                uniformMaterial = mat;
            } else if (uniformMaterial != mat) {
                allSameMaterial = false;
            }
        }

        boolean fullBalance = !rotorHolders.isEmpty()
                && installedCount == rotorHolders.size()
                && allSameMaterial
                && uniformMaterial != null;
        double avgEff = installedCount > 0 ? efficiencySum / installedCount : 0.0;
        double avgSpeed = installedCount > 0 ? speedRatioSum / installedCount : 0.0;
        return new RotorSummary(installedCount, currentCapSum, maxSpeedCapSum, avgEff, avgSpeed, fullBalance);
    }

    private Fluid selectFuel(Map<Fluid, Long> storedFluids, Map<Fluid, SteamFuelSpec> fuelMap) {
        if (lastFuelFluid != null && fuelMap.containsKey(lastFuelFluid)) {
            if (storedFluids.getOrDefault(lastFuelFluid, 0L) > 0L || fuelCreditMb > 0.0) {
                return lastFuelFluid;
            }
        }
        for (Map.Entry<Fluid, Long> entry : storedFluids.entrySet()) {
            if (entry.getValue() > 0L && fuelMap.containsKey(entry.getKey())) {
                return entry.getKey();
            }
        }
        return null;
    }

    private void refillRotorsFromHatch() {
        for (RotorHatchPartMachine hatch : rotorHatches) {
            hatch.refillController(this);
        }
    }

    private int getActiveMaintenanceProblems() {
        if (maintenanceMachine == null || !ConfigHolder.INSTANCE.machines.enableMaintenance) {
            return 0;
        }
        return maintenanceMachine.getNumMaintenanceProblems();
    }

    private static Map<Fluid, Long> aggregateStoredFluids(List<IRecipeHandler<?>> handlers) {
        Map<Fluid, Long> totals = new LinkedHashMap<>();
        for (IRecipeHandler<?> handler : handlers) {
            for (Object content : handler.getContents()) {
                if (content instanceof FluidStack stack && !stack.isEmpty()) {
                    totals.merge(stack.getFluid(), (long) stack.getAmount(), MegaGasTurbineRules::addSaturated);
                }
            }
        }
        return totals;
    }

    @SuppressWarnings("unchecked")
    private static boolean depleteFluid(List<IRecipeHandler<?>> handlers,
                                        Predicate<FluidStack> matcher, int amount, boolean simulateOnly) {
        if (amount <= 0) {
            return true;
        }
        List<FluidTransferStep> plan = new ArrayList<>();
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
                int drained = invokeFluid(IO.IN, handler, probeStack, true);
                if (drained > 0) {
                    FluidStack execStack = stack.copy();
                    execStack.setAmount(drained);
                    plan.add(new FluidTransferStep(handler, execStack));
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
        for (FluidTransferStep step : plan) {
            invokeFluid(IO.IN, step.handler(), step.stack().copy(), false);
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private static boolean canInsertFluid(List<IRecipeHandler<?>> handlers, Fluid fluid, int amount) {
        if (amount <= 0) {
            return true;
        }
        int remaining = amount;
        for (IRecipeHandler<?> rawHandler : handlers) {
            if (remaining <= 0) {
                break;
            }
            var handler = (IRecipeHandler<FluidIngredient>) rawHandler;
            int inserted = invokeFluid(IO.OUT, handler, new FluidStack(fluid, remaining), true);
            remaining -= inserted;
        }
        return remaining <= 0;
    }

    @SuppressWarnings("unchecked")
    private static void insertFluid(List<IRecipeHandler<?>> handlers, Fluid fluid, int amount) {
        if (amount <= 0) {
            return;
        }
        int remaining = amount;
        for (IRecipeHandler<?> rawHandler : handlers) {
            if (remaining <= 0) {
                break;
            }
            var handler = (IRecipeHandler<FluidIngredient>) rawHandler;
            int inserted = invokeFluid(IO.OUT, handler, new FluidStack(fluid, remaining), false);
            remaining -= inserted;
        }
    }

    private static int invokeFluid(IO io, IRecipeHandler<FluidIngredient> handler, FluidStack stack, boolean simulate) {
        int requested = stack.getAmount();
        List<FluidIngredient> ingredients = new ArrayList<>(1);
        ingredients.add(FluidIngredient.of(stack));
        List<FluidIngredient> leftover = handler.handleRecipeInner(io, null, ingredients, simulate);
        if (leftover == null || leftover.isEmpty()) {
            return requested;
        }
        int notTransferred = 0;
        for (FluidIngredient rem : leftover) {
            notTransferred += Math.max(0, rem.getAmount());
        }
        return Math.max(0, requested - notTransferred);
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        for (IMultiPart part : getParts()) {
            part.addMultiText(textList);
        }
        if (!isFormed()) {
            textList.add(Component.translatable("gtceu.multiblock.invalid_structure").withStyle(ChatFormatting.RED));
            getDefinition().getAdditionalDisplay().accept(this, textList);
            return;
        }
        if (!isWorkingEnabled()) {
            textList.add(Component.translatable("gtceu.multiblock.work_paused").withStyle(ChatFormatting.YELLOW));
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
        textList.add(Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.output",
                FormattingUtil.formatNumbers(currentOutputEUt),
                voltageName,
                FormattingUtil.formatNumbers(currentHardCap),
                FormattingUtil.formatNumbers(currentDynamoMaxEUt)));
        textList.add(Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.rotors",
                installedRotorCount, totalRotorCount, avgSpeedPercent));
        if (fullBalanceActive) {
            textList.add(Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.balance_active")
                    .withStyle(ChatFormatting.GREEN));
        }
        textList.add(Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.efficiency",
                effectiveEfficiencyPercent));
        String wearText = String.format("%.2fx", wearMultiplierPercent / 100.0);
        if (lubricantActive) {
            textList.add(Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.lubricant_active",
                    lastLubePerTick, wearText).withStyle(ChatFormatting.AQUA));
        } else {
            textList.add(Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.lubricant_optional",
                    wearText).withStyle(ChatFormatting.GRAY));
        }
        textList.add(Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.steam_use",
                FormattingUtil.formatNumbers(lastFuelPerTick)));
        if (canVoidRecipeOutputs(FluidRecipeCapability.CAP)) {
            textList.add(Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.condensate_voiding",
                    FormattingUtil.formatNumbers(lastCondensatePerTick)).withStyle(ChatFormatting.YELLOW));
        } else {
            textList.add(Component.translatable("superflatcore.multiblock.large_supercritical_steam_turbine.condensate_output",
                    FormattingUtil.formatNumbers(lastCondensatePerTick)));
        }
        getDefinition().getAdditionalDisplay().accept(this, textList);
    }

    private record SteamFuelSpec(double euPerMb, @Nullable Fluid condensateFluid, double condensatePerFuelMb) {}

    private record RotorSummary(int installedCount, double currentCapSum, double maxSpeedCapSum,
                                double avgEfficiencyRatio, double avgSpeedRatio, boolean fullBalance) {}

    private record FluidTransferStep(IRecipeHandler<FluidIngredient> handler, FluidStack stack) {}

    private static final class SteamTurbineRecipeLogic extends RecipeLogic {
        private final LargeSupercriticalSteamTurbineMachine turbine;

        private SteamTurbineRecipeLogic(LargeSupercriticalSteamTurbineMachine turbine) {
            super(turbine);
            this.turbine = turbine;
        }

        @Override
        public void serverTick() {
            if (MachineSoulDispleasureManager.shouldSkipRecipeTick(turbine)) {
                return;
            }
            turbine.tickTurbine(this);
        }

        @Override
        public void resetRecipeLogic() {
            super.resetRecipeLogic();
            turbine.resetDisplayState();
        }
    }
}
