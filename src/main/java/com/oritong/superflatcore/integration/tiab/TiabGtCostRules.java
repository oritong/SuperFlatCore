package com.oritong.superflatcore.integration.tiab;

/**
 * Pure tier-cost scaling rules for Time in a Bottle used on GT electric machines.
 * Kept free of Minecraft/GTCEu imports so unit tests can run without bootstrapping the game.
 */
public final class TiabGtCostRules {
    public static final double MIN_MULTIPLIER = 0.1;

    private TiabGtCostRules() {}

    public static int resolveEffectiveTier(int machineTier, int voltageTier) {
        return Math.max(0, Math.max(machineTier, voltageTier));
    }

    public static double multiplierForTier(int tier, double[] tierMultipliers, double aboveUvMultiplier) {
        double raw;
        if (tierMultipliers == null || tierMultipliers.length == 0) {
            raw = aboveUvMultiplier;
        } else if (tier <= 0) {
            raw = tierMultipliers[0];
        } else if (tier < tierMultipliers.length) {
            raw = tierMultipliers[tier];
        } else {
            raw = aboveUvMultiplier;
        }
        if (!Double.isFinite(raw)) {
            return 1.0;
        }
        return Math.max(MIN_MULTIPLIER, raw);
    }

    public static int scaleEnergyCost(int baseCost, double multiplier) {
        if (baseCost <= 0) {
            return baseCost;
        }
        double effective = Double.isFinite(multiplier) ? Math.max(MIN_MULTIPLIER, multiplier) : 1.0;
        double raw = (double) baseCost * effective;
        if (!Double.isFinite(raw) || raw >= Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        long scaled = Math.max(1L, (long) Math.ceil(raw - 1e-9));
        return scaled > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) scaled;
    }
}
