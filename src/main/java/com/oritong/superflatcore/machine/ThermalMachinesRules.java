package com.oritong.superflatcore.machine;

/**
 * Pure math and exact migrated structure layouts for Blaze Blast Furnace,
 * Blaze Blast Smelter, and Cold Ice Freezer.
 * Kept free of Minecraft/GTCEu imports so unit tests can run without bootstrapping the game.
 */
public final class ThermalMachinesRules {
    public static final int MIN_FIXED_PARALLEL = 256;
    public static final double MIN_COIL_EUT_MULTIPLIER = 0.2;
    public static final double DURATION_MULTIPLIER = 0.7;
    public static final double EUT_MULTIPLIER = 0.85;
    public static final double BLAZE_FURNACE_FUEL_COEFF = 18.0;
    public static final double BLAZE_SMELTER_FUEL_COEFF = 36.0;
    public static final double COLD_ICE_FREEZER_FUEL_COEFF = 72.0;
    public static final int MV_TIER = 2;

    /** Exact 5x7x5 layout copied from kubejs {@code gtceu:blaze_blast_furnace}. */
    public static final String[][] BLAZE_BLAST_FURNACE_AISLES = {
            {"AAAAA", "CDDDC", "CDDDC", "CDDDC", "CDDDC", "CDDDC", "AAAAA"},
            {"AAAAA", "D   D", "D   D", "D   D", "D   D", "D   D", "AAEAA"},
            {"AAAAA", "D   D", "D   D", "D   D", "D   D", "D   D", "AEAEA"},
            {"AAAAA", "D   D", "D   D", "D   D", "D   D", "D   D", "AAEAA"},
            {"AABAA", "CDDDC", "CDDDC", "CDDDC", "CDDDC", "CDDDC", "AAAAA"}
    };

    /** Exact 9x9x9 layout copied from kubejs {@code gtceu:blaze_blast_smelter}. */
    public static final String[][] BLAZE_BLAST_SMELTER_AISLES = {
            {"AAAAAAAAA", "B   C   B", "B   C   B", "B   C   B", "BCCCICCCB", "B   C   B", "B   C   B", "B   C   B", "AAAAAAAAA"},
            {"AAAAAAAAA", " EEEEEEE ", "         ", "    F    ", "C  F F  C", "    F    ", "         ", " EEEEEEE ", "AAAAAAAAA"},
            {"AAAAAAAAA", " E     E ", "    F    ", "   F F   ", "C FF FF C", "   F F   ", "    F    ", " E     E ", "AAAAAAAAA"},
            {"AAAAAAAAA", " E  F  E ", "   F F   ", "  F   F  ", "CFFFFFFFC", "  F   F  ", "   F F   ", " E  F  E ", "AAAAAAAAA"},
            {"AAAAAAAAA", "CCCF FCCC", "C F   F C", "CF     FC", "I  F F  I", "CF     FC", "C F   F C", "CCCF FCCC", "AAAAIAAAA"},
            {"AAAAAAAAA", " E  F  E ", "   F F   ", "  F   F  ", "CFFFFFFFC", "  F   F  ", "   F F   ", " E  F  E ", "AAAAAAAAA"},
            {"AAAAAAAAA", " E  C  E ", "    F    ", "   F F   ", "C FF FF C", "   F F   ", "    F    ", " E  C  E ", "AAAAAAAAA"},
            {"AAAAAAAAA", " EEECEEE ", "         ", "    F    ", "C  F F  C", "    F    ", "         ", " EEECEEE ", "AAAAAAAAA"},
            {"AAAAKAAAA", "B   C   B", "B   C   B", "B   C   B", "BCCCICCCB", "B   C   B", "B   C   B", "B   C   B", "AAAAAAAAA"}
    };

    /** Exact 7x5x5 layout copied from kubejs {@code gtceu:cold_ice_freezer}. */
    public static final String[][] COLD_ICE_FREEZER_AISLES = {
            {"AAAAA", "CD DC", "CD DC", "CD DC", "AAAAA"},
            {"AAAAA", "DEFED", "DEIED", "DEFED", "AAAAA"},
            {"AAAAA", "E   E", "E   E", "E   E", "AAAAA"},
            {"AAAAA", "G H G", "G H G", "G H G", "AAAAA"},
            {"AAAAA", "E   E", "E   E", "E   E", "AAAAA"},
            {"AAAAA", "DEFED", "DEIED", "DEFED", "AAAAA"},
            {"AABAA", "CD DC", "CD DC", "CD DC", "AAAAA"}
    };

    private ThermalMachinesRules() {}

    public static int calculateHeatCapacity(int coilTemp, int machineTier) {
        return coilTemp + 100 * Math.max(0, machineTier - MV_TIER);
    }

    public static int calculateFluidPerSecond(double coefficient, long tierVoltageAmps) {
        double safePower = Math.max(0L, tierVoltageAmps);
        double amount = Math.round(coefficient * Math.sqrt(safePower / 120.0));
        if (!Double.isFinite(amount) || amount <= 1.0) {
            return 1;
        }
        return amount >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) amount;
    }

    public static int resolveMaxParallel(int hatchParallel) {
        return Math.max(MIN_FIXED_PARALLEL, hatchParallel);
    }

    public static double safeCoilEutMultiplier(int coilTier) {
        return Math.max(MIN_COIL_EUT_MULTIPLIER, 1.0 - Math.max(0, coilTier) * 0.1);
    }
}
