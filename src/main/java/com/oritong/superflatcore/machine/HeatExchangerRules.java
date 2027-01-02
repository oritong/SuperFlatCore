package com.oritong.superflatcore.machine;

/**
 * Pure math helpers for the Heat Exchanger ({@code superflatcore:heat_exchanger}).
 * Kept free of Minecraft/GTCEu imports so unit tests can run without bootstrapping the game.
 */
public final class HeatExchangerRules {
    private HeatExchangerRules() {}

    /**
     * Returns the maximum parallel count such that multiplying any positive fluid amount by it
     * cannot overflow a signed 32-bit integer ({@link Integer#MAX_VALUE}).
     */
    public static int computeMaxSafeParallel(int... fluidAmounts) {
        if (fluidAmounts == null || fluidAmounts.length == 0) {
            return Integer.MAX_VALUE;
        }
        int limit = Integer.MAX_VALUE;
        for (int amount : fluidAmounts) {
            if (amount > 0) {
                limit = Math.min(limit, Integer.MAX_VALUE / amount);
            }
        }
        return Math.max(1, limit);
    }
}
