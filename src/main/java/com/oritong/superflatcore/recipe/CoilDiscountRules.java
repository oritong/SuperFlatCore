package com.oritong.superflatcore.recipe;

/**
 * Pure math rules for heating-coil EU/t discount protection.
 * Kept free of Minecraft/GTCEu imports so unit tests can run without bootstrapping the game.
 */
public final class CoilDiscountRules {
    public static final double MIN_COIL_EUT_MULTIPLIER = 0.2;

    private CoilDiscountRules() {}

    public static double safeCoilEutMultiplier(int coilTier) {
        return Math.max(MIN_COIL_EUT_MULTIPLIER, 1.0 - Math.max(0, coilTier) * 0.1);
    }
}
