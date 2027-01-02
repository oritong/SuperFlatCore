package com.oritong.superflatcore.machine;

/**
 * Pure math and structure definition for the Large Supercritical Steam Turbine
 * ({@code superflatcore:large_supercritical_steam_turbine}).
 * Kept free of Minecraft/GTCEu imports so unit tests can run without bootstrapping the game.
 */
public final class LargeSupercriticalSteamTurbineRules {
    public static final int TOTAL_ROTOR_HOLDERS = 8;
    public static final int IV_TIER = 5;
    /** 8A IV = 65,536 EU/t per rotor holder; doubles every voltage tier above IV. */
    public static final long IV_HOLDER_BASE_EUT = 65_536L;

    public static final double FULL_BALANCE_EFFICIENCY_MULTIPLIER = 1.15;
    public static final double FULL_BALANCE_WEAR_MULTIPLIER = 0.50;

    public static final int LUBRICANT_MB_PER_TICK = 5;
    /** Optional lubricant halves rotor wear; running dry stays at normal 1.0x wear. */
    public static final double LUBRICANT_WEAR_MULTIPLIER = 0.50;
    public static final double COLD_START_C1_FLOOR_RATIO = 0.01;

    public static final double BASE_ROTOR_DAMAGE_PER_TICK = 1.0 / 20.0;
    public static final int MAX_MAINTENANCE_PROBLEMS = 6;
    public static final double MAINTENANCE_PENALTY_PER_PROBLEM = 0.10;

    public static final int DEPTH = 14;
    public static final int HEIGHT = 5;
    public static final int WIDTH = 5;

    private static final String[] REAR_DYNAMO_AISLE = {
            "CCCCC",
            "CQQQC",
            "CQQQC",
            "CQQQC",
            "CCCCC"
    };
    private static final String[] PIPE_RING_AISLE = {
            "CHHHC",
            "C P C",
            "CPGPC",
            "C P C",
            "CHHHC"
    };
    private static final String[] ROTOR_BAY_AISLE = {
            "CHHHC",
            "C   C",
            "RGGGR",
            "C   C",
            "CHHHC"
    };
    private static final String[] FRONT_CONTROLLER_AISLE = {
            "CCCCC",
            "CHHHC",
            "CHSHC",
            "CHHHC",
            "CCCCC"
    };

    /**
     * Enlarged 5x5x14 matchbox layout: rear 3x3 palladium dynamo wall, four paired rotor bays
     * (8 rotor holders total, spaced 3 blocks apart along Z), and front controller face.
     */
    public static final String[][] PATTERN_AISLES = {
            REAR_DYNAMO_AISLE,
            PIPE_RING_AISLE,
            ROTOR_BAY_AISLE,
            PIPE_RING_AISLE,
            PIPE_RING_AISLE,
            ROTOR_BAY_AISLE,
            PIPE_RING_AISLE,
            PIPE_RING_AISLE,
            ROTOR_BAY_AISLE,
            PIPE_RING_AISLE,
            PIPE_RING_AISLE,
            ROTOR_BAY_AISLE,
            PIPE_RING_AISLE,
            FRONT_CONTROLLER_AISLE
    };

    private LargeSupercriticalSteamTurbineRules() {}

    /** Base power cap contribution per rotor holder: IV=65,536, LuV=131,072, ZPM=262,144, UV=524,288 EU/t. */
    public static long holderBasePowerEUt(int holderTier) {
        if (holderTier >= IV_TIER) {
            int shift = Math.min(45, holderTier - IV_TIER);
            return IV_HOLDER_BASE_EUT << shift;
        }
        int shift = Math.min(16, IV_TIER - holderTier);
        return Math.max(1L, IV_HOLDER_BASE_EUT >> shift);
    }

    public static double holderPowerContribution(int holderTier, int currentSpeed, int maxSpeed,
                                                 int rotorPowerPercent) {
        if (maxSpeed <= 0 || currentSpeed <= 0 || rotorPowerPercent <= 0) {
            return 0.0;
        }
        double speedRatio = Math.min(1.0, (double) currentSpeed / (double) maxSpeed);
        double powerMultiplier = rotorPowerPercent / 100.0;
        return holderBasePowerEUt(holderTier) * speedRatio * powerMultiplier;
    }

    /** Hard output cap with a 1% cold-start floor so rotors at 0 RPM can spin up. */
    public static double hardCapOutputEUt(double currentPowerCapSum, double fullSpeedPowerCapSum) {
        return Math.max(Math.max(0.0, currentPowerCapSum),
                Math.max(0.0, fullSpeedPowerCapSum) * COLD_START_C1_FLOOR_RATIO);
    }

    public static double effectiveEfficiency(double avgRotorEfficiencyRatio, boolean fullBalance,
                                             int maintenanceProblems) {
        if (avgRotorEfficiencyRatio <= 0.0) {
            return 0.0;
        }
        double balanceFactor = fullBalance ? FULL_BALANCE_EFFICIENCY_MULTIPLIER : 1.0;
        double maintenanceFactor = Math.max(0.1,
                1.0 - Math.max(0, maintenanceProblems) * MAINTENANCE_PENALTY_PER_PROBLEM);
        return avgRotorEfficiencyRatio * balanceFactor * maintenanceFactor;
    }

    public static double outputEUtFromRawFuelEu(double rawFuelEu, double hardCapEUt, double eBase) {
        if (rawFuelEu <= 0.0 || hardCapEUt <= 0.0 || eBase <= 0.0) {
            return 0.0;
        }
        return Math.min(hardCapEUt, rawFuelEu * eBase);
    }

    public static double rawFuelEuForOutput(double outputEUt, double eBase) {
        if (outputEUt <= 0.0 || eBase <= 0.0) {
            return 0.0;
        }
        return outputEUt / eBase;
    }

    public static double calculateWearMultiplier(boolean fullBalance, boolean hasLubricant) {
        double balanceFactor = fullBalance ? FULL_BALANCE_WEAR_MULTIPLIER : 1.0;
        double lubeFactor = hasLubricant ? LUBRICANT_WEAR_MULTIPLIER : 1.0;
        return balanceFactor * lubeFactor;
    }

    public static double calculateRotorDamagePerTick(boolean fullBalance, boolean hasLubricant,
                                                     int maintenanceProblems) {
        return BASE_ROTOR_DAMAGE_PER_TICK
                * calculateWearMultiplier(fullBalance, hasLubricant)
                * (1 + Math.max(0, maintenanceProblems));
    }
}
