package com.oritong.superflatcore.compat.diamondcore.bettergtae;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.chance.logic.ChanceLogic;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongMaps;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import top.ialdaiaxiariyay.bettergtae.common.machine.multiblock.part.CraftingPatternPartMachine;

import java.util.List;

/** Pattern multiplier and batch recipe building helpers for BetterGTAE mixins. */
public final class BetterGtaePatternHelper {
    private BetterGtaePatternHelper() {}

    public static GenericStack getPrimaryOutput(IPatternDetails patternDetails) {
        GenericStack[] outputs = patternDetails.getOutputs();
        return outputs.length > 0 ? outputs[0] : null;
    }

    public static boolean checkInput(KeyCounter[] inputHolder) {
        if (inputHolder == null) {
            return false;
        }
        for (KeyCounter input : inputHolder) {
            if (input == null) {
                return false;
            }
            for (Object2LongMap.Entry<AEKey> entry : input) {
                AEKey key = entry.getKey();
                if (!(key instanceof AEItemKey || key instanceof AEFluidKey)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static long calculateMultiplier(IPatternDetails patternDetails, KeyCounter[] inputHolder) {
        IPatternDetails.IInput[] inputs = patternDetails.getInputs();
        long multiplier = Long.MAX_VALUE;
        boolean foundInput = false;

        for (int i = 0; i < inputs.length; i++) {
            IPatternDetails.IInput input = inputs[i];
            if (input == null) {
                continue;
            }
            if (i >= inputHolder.length) {
                return 0;
            }
            long inputMultiplier = calculateInputMultiplier(input, inputHolder[i]);
            foundInput = true;
            if (inputMultiplier <= 0) {
                return 0;
            }
            multiplier = Math.min(multiplier, inputMultiplier);
        }
        return foundInput && multiplier != Long.MAX_VALUE ? multiplier : 0;
    }

    private static long calculateInputMultiplier(IPatternDetails.IInput input, KeyCounter inputHolder) {
        long requiredMultiplier = Math.max(1L, input.getMultiplier());
        long normalizedAmount = 0;
        long rawAmount = 0;
        boolean matchedTemplate = false;

        for (Object2LongMap.Entry<AEKey> entry : inputHolder) {
            long amount = entry.getLongValue();
            if (amount <= 0) {
                continue;
            }
            rawAmount += amount;
            long templateAmount = getTemplateAmount(input, entry.getKey());
            if (templateAmount > 0) {
                matchedTemplate = true;
                normalizedAmount += amount / templateAmount;
            }
        }
        if (rawAmount <= 0) {
            return 0;
        }
        return (matchedTemplate ? normalizedAmount : rawAmount) / requiredMultiplier;
    }

    private static long getTemplateAmount(IPatternDetails.IInput input, AEKey key) {
        GenericStack[] possibleInputs = input.getPossibleInputs();
        if (possibleInputs.length == 0) {
            return 1;
        }
        for (GenericStack possibleInput : possibleInputs) {
            if (possibleInput != null && key.matches(possibleInput)) {
                return Math.max(1L, possibleInput.amount());
            }
        }
        return 0;
    }

    public static GTRecipe buildAssemblerRecipe(WorkableElectricMultiblockMachine machine,
                                                CraftingPatternPartMachine patternPart) {
        if (patternPart == null) {
            return null;
        }
        GTRecipe recipe = GTRecipeBuilder.ofRaw().buildRawRecipe();
        List<Content> outputList = recipe.outputs.computeIfAbsent(ItemRecipeCapability.CAP,
                capability -> new ObjectArrayList<>());
        long remainingParallel = Integer.MAX_VALUE;
        int totalRuns = 0;

        for (var it = Object2LongMaps.fastIterator(patternPart.outputItems);
             it.hasNext() && remainingParallel > 0;) {
            var entry = it.next();
            GenericStack output = entry.getKey();
            if (!(output.what() instanceof AEItemKey outputKey) || output.amount() <= 0) {
                it.remove();
                continue;
            }
            long queuedRuns = entry.getLongValue();
            long maxRunsForOneContent = Math.max(1L, Integer.MAX_VALUE / output.amount());
            long extractedRuns = Math.min(Math.min(queuedRuns, remainingParallel), maxRunsForOneContent);
            int totalItems = (int) Math.min(Integer.MAX_VALUE, extractedRuns * output.amount());
            if (extractedRuns <= 0 || totalItems <= 0) {
                it.remove();
                continue;
            }
            ItemStack outputStack = outputKey.toStack();
            outputStack.setCount(totalItems);
            outputList.add(new Content(SizedIngredient.create(outputStack),
                    ChanceLogic.getMaxChancedValue(), ChanceLogic.getMaxChancedValue(), 0));

            remainingParallel -= extractedRuns;
            totalRuns = saturatedAdd(totalRuns, extractedRuns);
            queuedRuns -= extractedRuns;
            if (queuedRuns == 0) {
                it.remove();
            } else {
                entry.setValue(queuedRuns);
            }
        }
        if (outputList.isEmpty()) {
            return null;
        }
        recipe.duration = Math.max(1, machine.getTier() * 10);
        recipe.parallels = Math.max(1, totalRuns);
        recipe.subtickParallels = 1;
        recipe.batchParallels = 1;
        return recipe;
    }

    private static int saturatedAdd(int left, long right) {
        if (right <= 0) {
            return left;
        }
        long sum = left + right;
        return sum > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) sum;
    }
}
