package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import java.util.Iterator;

/** Optional hook for multiblocks that customize MultipleRecipesLogic batch scanning. */
interface IMultiRecipeBatchMachine {
    default boolean shouldUseSingleRecipeMode() {
        return false;
    }

    default Iterator<GTRecipe> createBatchRecipeIterator() {
        return null;
    }

    default boolean isBatchCandidateAllowed(GTRecipe recipe) {
        return true;
    }

    default int getFixedBatchDuration() {
        return -1;
    }

    default void beginBatchSearch() {}

    default void endBatchSearch() {}
}
