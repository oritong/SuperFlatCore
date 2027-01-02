package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.fluids.store.FluidStorageKeys;
import com.gregtechceu.gtceu.api.gui.fancy.TooltipsPanel;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.ITieredMachine;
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
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.item.TurbineRotorBehaviour;
import com.gregtechceu.gtceu.config.ConfigHolder;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.gregtechceu.gtceu.utils.GTUtil;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import com.oritong.superflatcore.event.MachineSoulDispleasureManager;
import com.oritong.superflatcore.machine.MegaGasTurbineRules.BoostTier;
import com.oritong.superflatcore.machine.MegaGasTurbineRules.DrainPlan;
import com.oritong.superflatcore.machine.MegaGasTurbineRules.OutputPlan;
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
 * Mega Gas Turbine ({@code superflatcore:mega_gas_turbine}): 24-rotor-holder gas generator with
 * native GT rotor spin-up/coast-down, 3-tier NOx boosting, lubricant logistics, piecewise soft caps,
 * full-dynamo halting, and steam waste-heat recovery.
 */
public class MegaGasTurbineMachine extends WorkableElectricMultiblockMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            MegaGasTurbineMachine.class, WorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER);

    private final List<AirIntakeHatchPartMachine> airIntakeHatches = new ArrayList<>();
    private final List<IRotorHolderMachine> rotorHolders = new ArrayList<>();
    private final List<RotorHatchPartMachine> rotorHatches = new ArrayList<>();
    private final List<IMufflerMachine> mufflerMachines = new ArrayList<>();
    private final List<IEnergyContainer> outputEnergyContainers = new ArrayList<>();
    private IMaintenanceMachine maintenanceMachine;
    private double[] rotorWearAccumulators = new double[0];

    private RecipeManager cachedRecipeManager;
    private int cachedRecipeCount = -1;
    private final Map<Fluid, Double> cachedGasFuelEuPerMb = new HashMap<>();

    @Persisted
    private double fuelCreditMb;

    @Persisted
    private String lastFuelId = "";

    private Fluid lastFuelFluid;

    @Persisted
    private double airCreditMb;

    @Persisted
    private double boostCreditMb;

    @Persisted
    private int lastBoostTierOrdinal = BoostTier.NORMAL.ordinal();

    @Persisted
    private double steamRemainderMb;

    @DescSynced
    private long currentOutputEUt;

    @DescSynced
    private long currentDynamoMaxEUt;

    @DescSynced
    private long currentC1;

    @DescSynced
    private long currentC2;

    @DescSynced
    private long currentHardCap;

    @DescSynced
    private int activeBoostTierOrdinal = BoostTier.NORMAL.ordinal();

    @DescSynced
    private int installedRotorCount;

    @DescSynced
    private int totalRotorCount = MegaGasTurbineRules.TOTAL_ROTOR_HOLDERS;

    @DescSynced
    private boolean fullBalanceActive;

    @DescSynced
    private boolean lubricantActive;

    @DescSynced
    private int avgSpeedPercent;

    @DescSynced
    private int effectiveEfficiencyPercent;

    @DescSynced
    private int operatingZone = 1;

    @DescSynced
    private int lastAirPerTick;

    @DescSynced
    private int lastSteamPerTick;

    @DescSynced
    private int lastLubePerTick;

    @DescSynced
    private int wearMultiplierTenths = 10;

    public MegaGasTurbineMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    protected @NotNull RecipeLogic createRecipeLogic(Object... args) {
        return new TurbineRecipeLogic(this);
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
        // Suppress GTCEu's 3x3 rotor obstruction warning icon for compact/embedded rotor holders.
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
            if (part instanceof AirIntakeHatchPartMachine intake) {
                airIntakeHatches.add(intake);
            }
            if (part instanceof IRotorHolderMachine holder) {
                rotorHolders.add(holder);
            }
            if (part instanceof RotorHatchPartMachine rotorHatch) {
                rotorHatches.add(rotorHatch);
            }
            if (part instanceof IMufflerMachine muffler) {
                mufflerMachines.add(muffler);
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
        airIntakeHatches.clear();
        rotorHolders.clear();
        rotorHatches.clear();
        mufflerMachines.clear();
        outputEnergyContainers.clear();
        maintenanceMachine = null;
        rotorWearAccumulators = new double[0];
    }

    private void resetDisplayState() {
        currentOutputEUt = 0L;
        lastAirPerTick = 0;
        lastSteamPerTick = 0;
        lastLubePerTick = 0;
        operatingZone = 1;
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

    private Map<Fluid, Double> getGasFuelEuPerMb(Level level) {
        RecipeManager manager = level.getRecipeManager();
        List<GTRecipe> recipes = manager.getAllRecipesFor(GTRecipeTypes.GAS_TURBINE_FUELS);
        if (manager == cachedRecipeManager && recipes.size() == cachedRecipeCount) {
            return cachedGasFuelEuPerMb;
        }
        cachedRecipeManager = manager;
        cachedRecipeCount = recipes.size();
        cachedGasFuelEuPerMb.clear();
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
            for (FluidStack stack : ingredient.getStacks()) {
                if (stack != null && !stack.isEmpty()) {
                    cachedGasFuelEuPerMb.merge(stack.getFluid(), euPerMb, Math::max);
                }
            }
        }
        return cachedGasFuelEuPerMb;
    }

    private void tickTurbine(TurbineRecipeLogic logic) {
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

        for (IMufflerMachine muffler : mufflerMachines) {
            if (!muffler.isFrontFaceFree()) {
                enterWaiting(logic, Component.translatable("gtceu.multiblock.universal.muffler_obstructed"));
                return;
            }
        }
        int problems = getActiveMaintenanceProblems();
        if (problems >= MegaGasTurbineRules.MAX_MAINTENANCE_PROBLEMS) {
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.mega_gas_turbine.maintenance_broken"));
            return;
        }

        RotorSummary rotors = scanRotors();
        installedRotorCount = rotors.installedCount();
        totalRotorCount = rotorHolders.size();
        fullBalanceActive = rotors.fullBalance();
        avgSpeedPercent = (int) Math.round(rotors.avgSpeedRatio() * 100.0);
        currentC1 = Math.round(rotors.baseC1Sum());
        currentC2 = Math.round(rotors.baseC1Sum() * MegaGasTurbineRules.SOFT_CAP_2_FACTOR);
        currentHardCap = Math.round(MegaGasTurbineRules.hardCapOutputEUt(rotors.baseC1Sum(), rotors.maxSpeedC1Sum()));

        if (rotors.installedCount() == 0) {
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.mega_gas_turbine.no_rotor"));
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
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.mega_gas_turbine.no_dynamo"));
            return;
        }
        if (airIntakeHatches.isEmpty()) {
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.mega_gas_turbine.no_air"));
            return;
        }

        List<IRecipeHandler<?>> inHandlers = getCapabilitiesFlat(IO.IN, FluidRecipeCapability.CAP);
        Map<Fluid, Long> storedFluids = aggregateStoredFluids(inHandlers);
        Map<Fluid, Double> fuelMap = getGasFuelEuPerMb(level);

        if (lastFuelFluid == null && lastFuelId != null && !lastFuelId.isEmpty()) {
            resolveLastFuelFluid();
        }

        Fluid selectedFuel = selectFuel(storedFluids, fuelMap);
        if (selectedFuel == null) {
            enterIdle(logic);
            return;
        }

        double euPerMb = fuelMap.getOrDefault(selectedFuel, 0.0);
        if (euPerMb <= 0.0) {
            enterIdle(logic);
            return;
        }
        boolean switchingFuel = selectedFuel != lastFuelFluid;
        double activeFuelCredit = switchingFuel ? 0.0 : Math.max(0.0, fuelCreditMb);
        long availableFuelMb = storedFluids.getOrDefault(selectedFuel, 0L);

        // Select highest affordable boost tier in descending order.
        BoostTier selectedTier = null;
        Fluid selectedBoostFluid = null;
        double selectedC1 = 0.0;
        double selectedFullSpeedC1 = 0.0;
        double selectedEBase = 0.0;
        long targetOutput = 0L;

        for (BoostTier tier : BoostTier.DESCENDING) {
            Fluid boostFluid = getBoostFluid(tier);
            if (tier != BoostTier.NORMAL && boostFluid == null) {
                continue;
            }
            double c1 = rotors.baseC1Sum() * tier.softCapMultiplier();
            double fullSpeedC1 = rotors.maxSpeedC1Sum() * tier.softCapMultiplier();
            double eBase = MegaGasTurbineRules.effectiveBaseEfficiency(
                    rotors.avgEfficiencyRatio(), rotors.fullBalance(), tier, problems);
            if (eBase <= 0.0) {
                continue;
            }
            double totalAvailFuel = availableFuelMb + activeFuelCredit;
            double maxFromFuel = MegaGasTurbineRules.outputEUtFromRawFuelEu(totalAvailFuel * euPerMb, c1, eBase);
            long hardCapEUt = (long) Math.floor(MegaGasTurbineRules.hardCapOutputEUt(c1, fullSpeedC1));
            long candidateOutput = Math.min(dynamoMaxEUt, Math.min(hardCapEUt, (long) Math.floor(maxFromFuel)));
            if (candidateOutput <= 0L) {
                continue;
            }
            if (tier != BoostTier.NORMAL) {
                double tierBoostCredit = (tier.ordinal() == lastBoostTierOrdinal) ? boostCreditMb : 0.0;
                DrainPlan boostCheck = MegaGasTurbineRules.planCreditDrain(
                        candidateOutput * tier.fluidMbPerEu(), tierBoostCredit);
                if (boostCheck.wholeMbToDrain() > 0) {
                    Fluid bf = boostFluid;
                    if (!depleteFluid(inHandlers, stack -> stack.getFluid() == bf,
                            boostCheck.wholeMbToDrain(), true)) {
                        continue;
                    }
                }
            }
            selectedTier = tier;
            selectedBoostFluid = boostFluid;
            selectedC1 = c1;
            selectedFullSpeedC1 = fullSpeedC1;
            selectedEBase = eBase;
            targetOutput = candidateOutput;
            break;
        }

        if (selectedTier == null || targetOutput <= 0L) {
            enterIdle(logic);
            return;
        }

        // Update telemetry preview for chosen tier even if halted below.
        activeBoostTierOrdinal = selectedTier.ordinal();
        currentC1 = Math.round(selectedC1);
        currentC2 = Math.round(selectedC1 * MegaGasTurbineRules.SOFT_CAP_2_FACTOR);
        currentHardCap = Math.round(MegaGasTurbineRules.hardCapOutputEUt(selectedC1, selectedFullSpeedC1));
        effectiveEfficiencyPercent = (int) Math.round(selectedEBase * 100.0);
        operatingZone = MegaGasTurbineRules.operatingZone(targetOutput, selectedC1);

        // Compute exact fuel drain and clamp down slightly if floating-point rounding exceeded tank stock.
        DrainPlan fuelPlan = MegaGasTurbineRules.planCreditDrain(
                MegaGasTurbineRules.rawFuelEuForOutput(targetOutput, selectedC1, selectedEBase) / euPerMb,
                activeFuelCredit);
        while (targetOutput > 0L && fuelPlan.wholeMbToDrain() > availableFuelMb) {
            targetOutput--;
            fuelPlan = MegaGasTurbineRules.planCreditDrain(
                    MegaGasTurbineRules.rawFuelEuForOutput(targetOutput, selectedC1, selectedEBase) / euPerMb,
                    activeFuelCredit);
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

        // Recompute boost plan with clamped targetOutput.
        double activeBoostCredit = (selectedTier.ordinal() == lastBoostTierOrdinal) ? boostCreditMb : 0.0;
        DrainPlan boostPlan = selectedTier == BoostTier.NORMAL
                ? new DrainPlan(0, 0.0)
                : MegaGasTurbineRules.planCreditDrain(targetOutput * selectedTier.fluidMbPerEu(), activeBoostCredit);
        if (selectedTier != BoostTier.NORMAL && boostPlan.wholeMbToDrain() > 0) {
            Fluid bf = selectedBoostFluid;
            if (!depleteFluid(inHandlers, stack -> stack.getFluid() == bf, boostPlan.wholeMbToDrain(), true)) {
                enterIdle(logic);
                return;
            }
        }

        // Full dynamo halt: do not consume any fuel or fluid.
        if (dynamoFreeSpace < targetOutput) {
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.mega_gas_turbine.energy_full"));
            return;
        }

        // Air intake check (mandatory).
        DrainPlan airPlan = MegaGasTurbineRules.planCreditDrain(
                targetOutput * MegaGasTurbineRules.AIR_MB_PER_EU, airCreditMb);
        if (airPlan.wholeMbToDrain() > 0 && getTotalAir() < airPlan.wholeMbToDrain()) {
            enterWaiting(logic, Component.translatable("superflatcore.multiblock.mega_gas_turbine.no_air"));
            return;
        }

        // Waste-heat steam output check (halt when full unless fluid voiding mode is enabled).
        Fluid steamFluid = GTMaterials.Steam.hasFluid() ? GTMaterials.Steam.getFluid() : null;
        OutputPlan steamPlan = MegaGasTurbineRules.planFloorOutput(
                targetOutput * MegaGasTurbineRules.STEAM_MB_PER_EU, steamRemainderMb);
        boolean voidFluids = canVoidRecipeOutputs(FluidRecipeCapability.CAP);
        List<IRecipeHandler<?>> outHandlers = getCapabilitiesFlat(IO.OUT, FluidRecipeCapability.CAP);
        if (!voidFluids && steamPlan.wholeMbToOutput() > 0) {
            if (steamFluid == null || !canInsertFluid(outHandlers, steamFluid, steamPlan.wholeMbToOutput())) {
                enterWaiting(logic, Component.translatable("superflatcore.multiblock.mega_gas_turbine.steam_full"));
                return;
            }
        }

        // Lubricant check (mandatory for normal wear; turbine keeps running at 10x wear if absent).
        int lubeNeeded = MegaGasTurbineRules.calculateLubricantMbPerTick(selectedTier);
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

        if (selectedTier != BoostTier.NORMAL && boostPlan.wholeMbToDrain() > 0) {
            Fluid bf = selectedBoostFluid;
            depleteFluid(inHandlers, stack -> stack.getFluid() == bf, boostPlan.wholeMbToDrain(), false);
        }
        lastBoostTierOrdinal = selectedTier.ordinal();
        boostCreditMb = boostPlan.nextCreditMb();

        if (hasLubricant) {
            depleteFluid(inHandlers, stack -> stack.getFluid() == lubeFluid, lubeNeeded, false);
        }

        if (airPlan.wholeMbToDrain() > 0) {
            drainAir(airPlan.wholeMbToDrain());
        }
        airCreditMb = airPlan.nextCreditMb();

        if (steamFluid != null && steamPlan.wholeMbToOutput() > 0) {
            insertFluid(outHandlers, steamFluid, steamPlan.wholeMbToOutput());
        }
        steamRemainderMb = steamPlan.nextRemainderMb();

        distributeEnergy(targetOutput);

        logic.setWaiting(null);
        logic.setStatus(RecipeLogic.Status.WORKING);

        if (maintenanceMachine != null && ConfigHolder.INSTANCE.machines.enableMaintenance) {
            maintenanceMachine.onWorking(this);
        }

        // Tick native rotor speed without double-damaging on offsetTimer % 20 == 0.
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
                double damageAdd = MegaGasTurbineRules.calculateRotorDamagePerTick(
                        rotors.fullBalance(), selectedTier, hasLubricant, problems, 1.0, 1.0);
                double nextAcc = rotorWearAccumulators[i] + damageAdd;
                int dmgToApply = (int) Math.floor(nextAcc);
                rotorWearAccumulators[i] = nextAcc - dmgToApply;
                if (dmgToApply > 0) {
                    holder.damageRotor(dmgToApply);
                    // GTCEu shrinks broken rotor stacks to count 0 without replacing the ItemStack instance.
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
        lastAirPerTick = (int) Math.round(targetOutput * MegaGasTurbineRules.AIR_MB_PER_EU);
        lastSteamPerTick = steamPlan.wholeMbToOutput();
        lastLubePerTick = hasLubricant ? lubeNeeded : 0;
        operatingZone = MegaGasTurbineRules.operatingZone(targetOutput, selectedC1);
        double wearMult = MegaGasTurbineRules.calculateWearMultiplier(
                rotors.fullBalance(), selectedTier, hasLubricant, 1.0, 1.0);
        wearMultiplierTenths = (int) Math.round(wearMult * 10.0);
        markDirty();
    }

    private void enterWaiting(TurbineRecipeLogic logic, Component reason) {
        resetDisplayState();
        logic.setWaiting(reason);
        markDirty();
    }

    private void enterIdle(TurbineRecipeLogic logic) {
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
        double baseC1Sum = 0.0;
        double maxSpeedC1Sum = 0.0;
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
            int holderTier = holder instanceof ITieredMachine tiered ? tiered.getTier() : MegaGasTurbineRules.IV_TIER;
            int maxSpeed = holder.getMaxRotorHolderSpeed();
            int currentSpeed = holder.getRotorSpeed();
            int rotorPower = Math.max(0, behaviour.getRotorPower(stack));
            int rotorEfficiency = Math.max(0, behaviour.getRotorEfficiency(stack));

            baseC1Sum += MegaGasTurbineRules.holderSoftCapContribution(holderTier, currentSpeed, maxSpeed, rotorPower);
            maxSpeedC1Sum += MegaGasTurbineRules.holderSoftCapContribution(holderTier, maxSpeed, maxSpeed, rotorPower);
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
        return new RotorSummary(installedCount, baseC1Sum, maxSpeedC1Sum, avgEff, avgSpeed, fullBalance);
    }

    private Fluid selectFuel(Map<Fluid, Long> storedFluids, Map<Fluid, Double> fuelMap) {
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

    @Nullable
    private static Fluid getBoostFluid(BoostTier tier) {
        return switch (tier) {
            case DINITROGEN_TETROXIDE -> GTMaterials.DinitrogenTetroxide.hasFluid()
                    ? GTMaterials.DinitrogenTetroxide.getFluid() : null;
            case NITROUS_OXIDE -> GTMaterials.NitrousOxide.hasFluid()
                    ? GTMaterials.NitrousOxide.getFluid() : null;
            case LIQUID_OXYGEN -> GTMaterials.Oxygen.hasFluid()
                    ? GTMaterials.Oxygen.getFluid(FluidStorageKeys.LIQUID) : null;
            case NORMAL -> null;
        };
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

    private long getTotalAir() {
        long total = 0L;
        for (AirIntakeHatchPartMachine hatch : airIntakeHatches) {
            total += hatch.getAirAmount();
        }
        return total;
    }

    private void drainAir(int amount) {
        int remaining = amount;
        for (AirIntakeHatchPartMachine hatch : airIntakeHatches) {
            if (remaining <= 0) {
                break;
            }
            int drained = hatch.drainAir(remaining, true);
            remaining -= Math.max(0, drained);
        }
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
        textList.add(Component.translatable("superflatcore.multiblock.mega_gas_turbine.output",
                FormattingUtil.formatNumbers(currentOutputEUt),
                voltageName,
                FormattingUtil.formatNumbers(currentDynamoMaxEUt)));
        int zoneEff = operatingZone == 1 ? 100 : (operatingZone == 2 ? 75 : 50);
        textList.add(Component.translatable("superflatcore.multiblock.mega_gas_turbine.soft_caps",
                FormattingUtil.formatNumbers(currentC1),
                FormattingUtil.formatNumbers(currentC2),
                zoneEff));
        textList.add(Component.translatable("superflatcore.multiblock.mega_gas_turbine.hard_cap",
                FormattingUtil.formatNumbers(currentHardCap)));
        BoostTier boost = BoostTier.values()[Math.max(0, Math.min(BoostTier.values().length - 1, activeBoostTierOrdinal))];
        textList.add(Component.translatable("superflatcore.multiblock.mega_gas_turbine.boost_mode",
                Component.translatable("superflatcore.multiblock.mega_gas_turbine.boost." + boost.name().toLowerCase()))
                .withStyle(boost == BoostTier.NORMAL ? ChatFormatting.GRAY : ChatFormatting.AQUA));
        textList.add(Component.translatable("superflatcore.multiblock.mega_gas_turbine.rotors",
                installedRotorCount, totalRotorCount, avgSpeedPercent));
        if (fullBalanceActive) {
            textList.add(Component.translatable("superflatcore.multiblock.mega_gas_turbine.balance_active")
                    .withStyle(ChatFormatting.GREEN));
        }
        textList.add(Component.translatable("superflatcore.multiblock.mega_gas_turbine.efficiency",
                effectiveEfficiencyPercent));
        String wearText = String.format("%.1fx", wearMultiplierTenths / 10.0);
        if (lubricantActive || !recipeLogic.isWorking()) {
            textList.add(Component.translatable("superflatcore.multiblock.mega_gas_turbine.lubricant_ok",
                    lastLubePerTick, wearText));
        } else {
            textList.add(Component.translatable("superflatcore.multiblock.mega_gas_turbine.lubricant_missing",
                    wearText).withStyle(ChatFormatting.RED));
        }
        textList.add(Component.translatable("superflatcore.multiblock.mega_gas_turbine.air_use",
                FormattingUtil.formatNumbers(lastAirPerTick)));
        if (canVoidRecipeOutputs(FluidRecipeCapability.CAP)) {
            textList.add(Component.translatable("superflatcore.multiblock.mega_gas_turbine.steam_voiding",
                    FormattingUtil.formatNumbers(lastSteamPerTick)).withStyle(ChatFormatting.YELLOW));
        } else {
            textList.add(Component.translatable("superflatcore.multiblock.mega_gas_turbine.steam_output",
                    FormattingUtil.formatNumbers(lastSteamPerTick)));
        }
        getDefinition().getAdditionalDisplay().accept(this, textList);
    }

    private record RotorSummary(int installedCount, double baseC1Sum, double maxSpeedC1Sum,
                                double avgEfficiencyRatio, double avgSpeedRatio, boolean fullBalance) {}

    private record FluidTransferStep(IRecipeHandler<FluidIngredient> handler, FluidStack stack) {}

    private static final class TurbineRecipeLogic extends RecipeLogic {
        private final MegaGasTurbineMachine turbine;

        private TurbineRecipeLogic(MegaGasTurbineMachine turbine) {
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
