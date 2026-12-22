package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.machine.feature.IOverclockMachine;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.feature.ITieredMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.ActionResult;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.chance.logic.ChanceLogic;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.EnergyStack;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class MultipleRecipesLogic extends RecipeLogic {
    private static final int MAX_SELECTED_RECIPES = 64;
    private static final int MAX_SCANNED_RECIPES = 1024;
    private static final int MIN_SYNTHETIC_DURATION = 20;
    private static final int MAX_SYNTHETIC_DURATION = 20 * 500;
    private static final ResourceLocation SYNTHETIC_RECIPE_ID = SuperFlatCore.id("multiple_recipe_batch");

    public MultipleRecipesLogic(IRecipeLogicMachine machine) {
        super(machine);
    }

    @Override
    public void findAndHandleRecipe() {
        IMultiRecipeBatchMachine batchHook = machine instanceof IMultiRecipeBatchMachine hook ? hook : null;
        if (batchHook != null && batchHook.shouldUseSingleRecipeMode()) {
            findAndHandleSingleRecipe();
            return;
        }

        lastFailedMatches = null;
        lastRecipe = null;
        lastOriginRecipe = null;
        failureReasonMap.clear();
        chanceCaches.clear();

        if (!machine.hasCapabilityProxies()) {
            setIdle();
            recipeDirty = false;
            return;
        }

        if (batchHook != null) {
            batchHook.beginBatchSearch();
        }
        try {
            Iterator<GTRecipe> customIterator = batchHook == null ? null : batchHook.createBatchRecipeIterator();
            Iterator<GTRecipe> iterator = customIterator != null ? customIterator : searchRecipe();
            if (iterator == null) {
                setIdle();
                recipeDirty = false;
                return;
            }

            BatchAccumulator accumulator = new BatchAccumulator(batchHook);
            List<Selection> selections = new ArrayList<>();
            int scanned = 0;

            while (iterator.hasNext()
                    && scanned++ < MAX_SCANNED_RECIPES
                    && selections.size() < MAX_SELECTED_RECIPES) {
                GTRecipe origin = iterator.next();
                Selection selection = createSelection(origin, batchHook);
                if (selection == null || !accumulator.canAcceptEnergy(selection) || !accumulator.canAcceptMana(selection)) {
                    continue;
                }

                ActionResult individualResult = RecipeHelper.matchRecipe(machine, selection.modified());
                if (!individualResult.isSuccess()) {
                    putFailureReason(this, origin, individualResult.reason());
                    addLastFailedMatch(origin);
                    continue;
                }

                // Pattern buffer slots are distinct handlers, so only outputs may be checked as one merged recipe.
                GTRecipe previewRecipe = accumulator.createPreviewWith(selection);
                ActionResult outputResult = RecipeHelper.matchRecipe(machine, previewRecipe);
                if (!outputResult.isSuccess()) {
                    putFailureReason(this, origin, outputResult.reason());
                    addLastFailedMatch(origin);
                    continue;
                }

                accumulator.accept(selection);
                selections.add(selection);
                if (accumulator.energyDuration() > MAX_SYNTHETIC_DURATION) {
                    break;
                }
            }

            if (selections.isEmpty()) {
                setIdle();
                recipeDirty = false;
                return;
            }

            GTRecipe previewRecipe = accumulator.createSyntheticRecipe(true);
            ActionResult tickResult = RecipeHelper.matchTickRecipe(machine, previewRecipe);
            if (!tickResult.isSuccess()) {
                for (Selection selection : selections) {
                    addLastFailedMatch(selection.origin());
                    putFailureReason(this, selection.origin(), tickResult.reason());
                }
                setIdle();
                recipeDirty = false;
                return;
            }

            if (!machine.beforeWorking(previewRecipe)) {
                for (Selection selection : selections) {
                    addLastFailedMatch(selection.origin());
                }
                setIdle();
                recipeDirty = false;
                return;
            }

            BatchAccumulator consumed = new BatchAccumulator(batchHook);
            for (Selection selection : selections) {
                ActionResult result = handleRecipeIO(selection.modified(), IO.IN);
                if (result.isSuccess()) {
                    consumed.accept(selection);
                } else {
                    addLastFailedMatch(selection.origin());
                    putFailureReason(this, selection.origin(), result.reason());
                }
            }

            if (consumed.selectedRecipes == 0) {
                setIdle();
                recipeDirty = false;
                return;
            }

            setupSyntheticRecipe(consumed.createSyntheticRecipe(false));
            recipeDirty = false;
        } finally {
            if (batchHook != null) {
                batchHook.endBatchSearch();
            }
        }
    }

    // The vanilla failed-match retry path would start one normal recipe and bypass the batch.
    @Override
    public boolean checkMatchedRecipeAvailable(GTRecipe match) {
        if (machine instanceof IMultiRecipeBatchMachine batchHook && batchHook.shouldUseSingleRecipeMode()) {
            return super.checkMatchedRecipeAvailable(match);
        }
        return false;
    }

    private void findAndHandleSingleRecipe() {
        lastFailedMatches = null;
        if (!recipeDirty && lastRecipe != null && checkRecipe(lastRecipe).isSuccess()) {
            GTRecipe recipe = lastRecipe;
            lastRecipe = null;
            lastOriginRecipe = null;
            setupRecipe(recipe);
        } else {
            failureReasonMap.clear();
            lastRecipe = null;
            lastOriginRecipe = null;
            handleSearchingRecipes(searchRecipe());
        }
        recipeDirty = false;
    }

    @Override
    public void onRecipeFinish() {
        machine.afterWorking();
        if (lastRecipe != null) {
            runAttempt = 0;
            runDelay = 0;
            consecutiveRecipes++;
            handleRecipeIO(lastRecipe, IO.OUT);
        }

        lastRecipe = null;
        lastOriginRecipe = null;

        if (suspendAfterFinish) {
            setStatus(Status.SUSPEND);
            progress = 0;
            duration = 0;
            isActive = false;
            return;
        }

        setIdle();
        findAndHandleRecipe();
    }

    private Selection createSelection(GTRecipe origin, IMultiRecipeBatchMachine batchHook) {
        if (origin == null) {
            return null;
        }
        if (batchHook != null && !batchHook.isBatchCandidateAllowed(origin)) {
            return null;
        }
        GTRecipe modified = machine.fullModifyRecipe(origin.copy());
        if (modified == null || hasUnsupportedTickIO(modified)) {
            return null;
        }

        ActionResult conditionResult = RecipeHelper.checkConditions(modified, this);
        if (!conditionResult.isSuccess()) {
            putFailureReason(this, origin, conditionResult.reason());
            return null;
        }

        long inputEnergy = recipeEnergy(modified.getInputEUt(), modified.duration);
        long outputEnergy = recipeEnergy(modified.getOutputEUt(), modified.duration);
        if (inputEnergy > 0 && outputEnergy > 0) {
            return null;
        }

        return new Selection(origin, modified, inputEnergy, outputEnergy,
                Math.max(1, modified.getTotalRuns()));
    }

    private void setupSyntheticRecipe(GTRecipe synthetic) {
        failureReasonMap.clear();
        lastRecipe = synthetic;
        lastOriginRecipe = null;
        setStatus(Status.WORKING);
        progress = 0;
        duration = synthetic.duration;
        isActive = true;
    }

    private void setIdle() {
        setStatus(Status.IDLE);
        consecutiveRecipes = 0;
        progress = 0;
        duration = 0;
        isActive = false;
        lastRecipe = null;
        lastOriginRecipe = null;
    }

    private void addLastFailedMatch(GTRecipe recipe) {
        if (recipe == null) {
            return;
        }
        if (lastFailedMatches == null) {
            lastFailedMatches = new ArrayList<>();
        }
        lastFailedMatches.add(recipe);
    }

    private long maxEnergyPerTick() {
        long voltage;
        if (machine instanceof IOverclockMachine overclockMachine) {
            voltage = overclockMachine.getOverclockVoltage();
        } else if (machine instanceof ITieredMachine tieredMachine) {
            voltage = tieredMachine.getMaxVoltage();
        } else {
            voltage = machine.getDisplayRecipeVoltage();
        }
        return voltage > 0 ? voltage : Long.MAX_VALUE;
    }

    private static boolean hasUnsupportedTickIO(GTRecipe recipe) {
        return hasUnsupportedTickCapabilities(recipe.tickInputs)
                || hasUnsupportedTickCapabilities(recipe.tickOutputs);
    }

    private static boolean hasUnsupportedTickCapabilities(Map<RecipeCapability<?>, List<Content>> contents) {
        for (RecipeCapability<?> capability : contents.keySet()) {
            if (capability != EURecipeCapability.CAP) {
                return true;
            }
        }
        return false;
    }

    private static long recipeEnergy(EnergyStack energyStack, int duration) {
        if (energyStack == null || energyStack.isEmpty() || duration <= 0) {
            return 0L;
        }
        return saturatedMultiply(energyStack.getTotalEU(), duration);
    }

    private static long saturatedMultiply(long left, long right) {
        if (left <= 0 || right <= 0) {
            return 0L;
        }
        return left > Long.MAX_VALUE / right ? Long.MAX_VALUE : left * right;
    }

    private static long saturatedAdd(long left, long right) {
        if (right <= 0) {
            return left;
        }
        return left > Long.MAX_VALUE - right ? Long.MAX_VALUE : left + right;
    }

    private static int saturatedAddInt(int left, int right) {
        long sum = (long) left + right;
        return sum > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) sum;
    }

    private static long ceilDiv(long value, long divisor) {
        if (value <= 0) {
            return 0L;
        }
        if (divisor <= 0) {
            return Long.MAX_VALUE;
        }
        return 1L + (value - 1L) / divisor;
    }

    private static void addContents(Map<RecipeCapability<?>, List<Content>> target,
                                    Map<RecipeCapability<?>, List<Content>> source) {
        for (Map.Entry<RecipeCapability<?>, List<Content>> entry : source.entrySet()) {
            RecipeCapability<?> capability = entry.getKey();
            List<Content> targetContents = target.computeIfAbsent(capability, ignored -> new ArrayList<>());
            for (Content content : entry.getValue()) {
                targetContents.add(content.copy(capability));
            }
        }
    }

    private static Map<RecipeCapability<?>, List<Content>> copyContents(
            Map<RecipeCapability<?>, List<Content>> source) {
        Map<RecipeCapability<?>, List<Content>> copy = new HashMap<>();
        addContents(copy, source);
        return copy;
    }

    private record Selection(GTRecipe origin, GTRecipe modified, long inputEnergy,
                             long outputEnergy, int totalRuns) {
        EnergyMode energyMode() {
            if (inputEnergy > 0) {
                return EnergyMode.INPUT;
            }
            if (outputEnergy > 0) {
                return EnergyMode.OUTPUT;
            }
            return EnergyMode.NONE;
        }
    }

    private enum EnergyMode {
        NONE,
        INPUT,
        OUTPUT
    }

    private final class BatchAccumulator {
        private final IMultiRecipeBatchMachine batchHook;
        private final Map<RecipeCapability<?>, List<Content>> inputs = new HashMap<>();
        private final Map<RecipeCapability<?>, List<Content>> outputs = new HashMap<>();
        private long inputEnergy;
        private long outputEnergy;
        private int selectedRecipes;
        private int totalRuns;
        private int maxDuration;
        private long mana;
        private EnergyMode energyMode = EnergyMode.NONE;
        private GTRecipe displayRecipe;

        private BatchAccumulator(IMultiRecipeBatchMachine batchHook) {
            this.batchHook = batchHook;
        }

        private boolean canAcceptEnergy(Selection selection) {
            EnergyMode selectionMode = selection.energyMode();
            return energyMode == EnergyMode.NONE
                    || selectionMode == EnergyMode.NONE
                    || energyMode == selectionMode;
        }

        private boolean canAcceptMana(Selection selection) {
            if (!(machine instanceof IManaConsumerMachine manaMachine)) {
                return true;
            }
            long storedMana = manaMachine.getStoredMana();
            long requiredMana = Math.max(0L,
                    selection.modified().data.getLong(IManaConsumerMachine.MANA_DATA_KEY));
            return mana <= storedMana && requiredMana <= storedMana - mana;
        }

        private void accept(Selection selection) {
            addContents(inputs, selection.modified().inputs);
            addContents(outputs, selection.modified().outputs);
            inputEnergy = saturatedAdd(inputEnergy, selection.inputEnergy());
            outputEnergy = saturatedAdd(outputEnergy, selection.outputEnergy());
            selectedRecipes++;
            totalRuns = saturatedAddInt(totalRuns, selection.totalRuns());
            maxDuration = Math.max(maxDuration, selection.modified().duration);
            if (machine instanceof IManaConsumerMachine) {
                mana = saturatedAdd(mana,
                        selection.modified().data.getLong(IManaConsumerMachine.MANA_DATA_KEY));
            }
            if (displayRecipe == null) {
                displayRecipe = selection.modified();
            }
            if (energyMode == EnergyMode.NONE) {
                energyMode = selection.energyMode();
            }
        }

        private GTRecipe createPreviewWith(Selection candidate) {
            Map<RecipeCapability<?>, List<Content>> combinedOutputs = copyContents(outputs);
            addContents(combinedOutputs, candidate.modified().outputs);

            long nextInputEnergy = saturatedAdd(inputEnergy, candidate.inputEnergy());
            long nextOutputEnergy = saturatedAdd(outputEnergy, candidate.outputEnergy());
            EnergyMode nextMode = energyMode == EnergyMode.NONE ? candidate.energyMode() : energyMode;
            int nextRuns = saturatedAddInt(totalRuns, candidate.totalRuns());
            int nextMaxDuration = Math.max(maxDuration, candidate.modified().duration);
            long nextMana = machine instanceof IManaConsumerMachine
                    ? saturatedAdd(mana, candidate.modified().data.getLong(IManaConsumerMachine.MANA_DATA_KEY))
                    : 0L;
            GTRecipe nextDisplay = displayRecipe == null ? candidate.modified() : displayRecipe;
            int duration = computeSyntheticDuration(nextMode, nextInputEnergy, nextOutputEnergy, nextMaxDuration);
            return buildRecipe(new HashMap<>(), combinedOutputs, nextMode, nextInputEnergy, nextOutputEnergy,
                    duration, nextRuns, nextMana, nextDisplay);
        }

        private long energyDuration() {
            long totalEnergy = energyMode == EnergyMode.OUTPUT ? outputEnergy : inputEnergy;
            return totalEnergy <= 0 ? 0L : ceilDiv(totalEnergy, maxEnergyPerTick());
        }

        private GTRecipe createSyntheticRecipe(boolean includeInputs) {
            int recipeDuration = computeSyntheticDuration(energyMode, inputEnergy, outputEnergy, maxDuration);
            return buildRecipe(includeInputs ? copyContents(inputs) : new HashMap<>(),
                    copyContents(outputs), energyMode, inputEnergy, outputEnergy,
                    recipeDuration, totalRuns, mana, displayRecipe);
        }

        private GTRecipe buildRecipe(Map<RecipeCapability<?>, List<Content>> recipeInputs,
                                     Map<RecipeCapability<?>, List<Content>> recipeOutputs,
                                     EnergyMode mode,
                                     long inEnergy,
                                     long outEnergy,
                                     int recipeDuration,
                                     int runs,
                                     long requiredMana,
                                     GTRecipe display) {
            Map<RecipeCapability<?>, List<Content>> tickInputs = new HashMap<>();
            Map<RecipeCapability<?>, List<Content>> tickOutputs = new HashMap<>();
            if (mode == EnergyMode.INPUT && inEnergy > 0) {
                EURecipeCapability.putEUContent(tickInputs,
                        new EnergyStack(Math.max(1L, ceilDiv(inEnergy, recipeDuration))));
            } else if (mode == EnergyMode.OUTPUT && outEnergy > 0) {
                EURecipeCapability.putEUContent(tickOutputs,
                        new EnergyStack(Math.max(1L, ceilDiv(outEnergy, recipeDuration))));
            }

            GTRecipe recipe = new GTRecipe(machine.getRecipeType(), SYNTHETIC_RECIPE_ID,
                    recipeInputs,
                    recipeOutputs,
                    tickInputs,
                    tickOutputs,
                    new HashMap<RecipeCapability<?>, ChanceLogic>(),
                    new HashMap<RecipeCapability<?>, ChanceLogic>(),
                    new HashMap<RecipeCapability<?>, ChanceLogic>(),
                    new HashMap<RecipeCapability<?>, ChanceLogic>(),
                    Collections.emptyList(),
                    Collections.emptyList(),
                    new CompoundTag(),
                    recipeDuration,
                    display == null ? null : display.recipeCategory,
                    display == null ? 0 : display.groupColor);
            recipe.parallels = Math.max(1, runs);
            recipe.subtickParallels = 1;
            recipe.batchParallels = 1;
            if (machine instanceof IManaConsumerMachine) {
                recipe.data.putLong(IManaConsumerMachine.MANA_DATA_KEY, requiredMana);
            }
            return recipe;
        }

        private int computeSyntheticDuration(EnergyMode mode, long inEnergy, long outEnergy, int longest) {
            if (batchHook != null) {
                int fixed = batchHook.getFixedBatchDuration();
                if (fixed > 0) {
                    return fixed;
                }
            }
            long totalEnergy = mode == EnergyMode.OUTPUT ? outEnergy : inEnergy;
            if (totalEnergy <= 0) {
                return Math.max(MIN_SYNTHETIC_DURATION, longest);
            }
            long ticks = Math.max(MIN_SYNTHETIC_DURATION, ceilDiv(totalEnergy, maxEnergyPerTick()));
            return ticks > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) ticks;
        }
    }
}
