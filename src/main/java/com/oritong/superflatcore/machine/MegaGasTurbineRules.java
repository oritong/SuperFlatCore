package com.oritong.superflatcore.machine;

/**
 * Pure math and balancing rules for the Mega Gas Turbine ({@code superflatcore:mega_gas_turbine}).
 * Kept free of Minecraft/GTCEu imports so unit tests can run directly without bootstrapping the game.
 */
public final class MegaGasTurbineRules {
    public static final int TOTAL_ROTOR_HOLDERS = 24;
    /** Matches {@code GTValues.IV}. */
    public static final int IV_TIER = 5;
    public static final long IV_HOLDER_BASE_EUT = 8_192L;

    public static final double FULL_BALANCE_EFFICIENCY_MULTIPLIER = 1.15;
    public static final double FULL_BALANCE_WEAR_MULTIPLIER = 0.50;

    public static final double SOFT_CAP_2_FACTOR = 2.0;
    public static final double HARD_CAP_FACTOR = 3.0;
    public static final double COLD_START_C1_FLOOR_RATIO = 0.01;
    public static final double ZONE_2_EFFICIENCY = 0.75;
    public static final double ZONE_3_EFFICIENCY = 0.50;

    public static final double AIR_MB_PER_EU = 0.002;
    public static final int BASE_LUBRICANT_MB_PER_TICK = 5;
    public static final double NO_LUBRICANT_WEAR_MULTIPLIER = 10.0;
    /** 400 mB steam per 1,000 EU/t (20% raw thermal recovery at 0.5 EU/mB). */
    public static final double STEAM_MB_PER_EU = 0.4;

    public static final double BASE_ROTOR_DAMAGE_PER_TICK = 1.0 / 20.0;
    public static final int MAX_MAINTENANCE_PROBLEMS = 6;
    public static final double MAINTENANCE_PENALTY_PER_PROBLEM = 0.10;

    private static final double EPSILON = 1e-12;

    private MegaGasTurbineRules() {}

    public enum BoostTier {
        NORMAL(1.0, 1.00, 1, 1.0, 0.0),
        LIQUID_OXYGEN(2.0, 1.15, 2, 1.0, 0.0005),
        NITROUS_OXIDE(4.0, 1.30, 2, 2.0, 0.00025),
        DINITROGEN_TETROXIDE(6.0, 1.45, 3, 3.0, 0.00015);

        public static final BoostTier[] DESCENDING = {
                DINITROGEN_TETROXIDE,
                NITROUS_OXIDE,
                LIQUID_OXYGEN,
                NORMAL
        };

        private final double softCapMultiplier;
        private final double fuelEffMultiplier;
        private final int lubricantMultiplier;
        private final double wearMultiplier;
        private final double fluidMbPerEu;

        BoostTier(double softCapMultiplier, double fuelEffMultiplier, int lubricantMultiplier,
                  double wearMultiplier, double fluidMbPerEu) {
            this.softCapMultiplier = softCapMultiplier;
            this.fuelEffMultiplier = fuelEffMultiplier;
            this.lubricantMultiplier = lubricantMultiplier;
            this.wearMultiplier = wearMultiplier;
            this.fluidMbPerEu = fluidMbPerEu;
        }

        public double softCapMultiplier() {
            return softCapMultiplier;
        }

        public double fuelEffMultiplier() {
            return fuelEffMultiplier;
        }

        public int lubricantMultiplier() {
            return lubricantMultiplier;
        }

        public double wearMultiplier() {
            return wearMultiplier;
        }

        public double fluidMbPerEu() {
            return fluidMbPerEu;
        }
    }

    public record DrainPlan(int wholeMbToDrain, double nextCreditMb) {}

    public record OutputPlan(int wholeMbToOutput, double nextRemainderMb) {}

    /** Base C1 contribution per rotor holder: IV=8,192, LuV=16,384, ZPM=32,768, UV=65,536 EU/t. */
    public static long holderBasePowerEUt(int holderTier) {
        if (holderTier >= IV_TIER) {
            int shift = Math.min(48, holderTier - IV_TIER);
            return IV_HOLDER_BASE_EUT << shift;
        }
        int shift = Math.min(13, IV_TIER - holderTier);
        return Math.max(1L, IV_HOLDER_BASE_EUT >> shift);
    }

    public static double holderSoftCapContribution(int holderTier, int currentSpeed, int maxSpeed,
                                                   int rotorPowerPercent) {
        if (maxSpeed <= 0 || currentSpeed <= 0 || rotorPowerPercent <= 0) {
            return 0.0;
        }
        double speedRatio = Math.min(1.0, (double) currentSpeed / (double) maxSpeed);
        double powerMultiplier = rotorPowerPercent / 100.0;
        return holderBasePowerEUt(holderTier) * speedRatio * powerMultiplier;
    }

    public static double effectiveBaseEfficiency(double avgRotorEfficiencyRatio, boolean fullBalance,
                                                 BoostTier tier, int maintenanceProblems) {
        if (avgRotorEfficiencyRatio <= 0.0) {
            return 0.0;
        }
        double balanceFactor = fullBalance ? FULL_BALANCE_EFFICIENCY_MULTIPLIER : 1.0;
        double maintenanceFactor = Math.max(0.1, 1.0 - Math.max(0, maintenanceProblems) * MAINTENANCE_PENALTY_PER_PROBLEM);
        return avgRotorEfficiencyRatio * balanceFactor * tier.fuelEffMultiplier() * maintenanceFactor;
    }

    /** Computes raw fuel EU required to emit {@code outputEUt} under piecewise soft caps C1 and C2=2*C1. */
    public static double rawFuelEuForOutput(double outputEUt, double c1, double eBase) {
        if (outputEUt <= 0.0 || eBase <= 0.0) {
            return 0.0;
        }
        if (c1 <= 0.0) {
            return (outputEUt / ZONE_3_EFFICIENCY) / eBase;
        }
        if (outputEUt <= c1) {
            return outputEUt / eBase;
        }
        double c2 = SOFT_CAP_2_FACTOR * c1;
        if (outputEUt <= c2) {
            return (c1 + (outputEUt - c1) / ZONE_2_EFFICIENCY) / eBase;
        }
        return (c1 + c1 / ZONE_2_EFFICIENCY + (outputEUt - c2) / ZONE_3_EFFICIENCY) / eBase;
    }

    /** Hard output cap at {@code 3.0 * C1}, with a small cold-start floor based on full-speed C1. */
    public static double hardCapOutputEUt(double c1, double fullSpeedC1) {
        double effectiveC1 = Math.max(Math.max(0.0, c1), Math.max(0.0, fullSpeedC1) * COLD_START_C1_FLOOR_RATIO);
        return HARD_CAP_FACTOR * effectiveC1;
    }

    /** Exact inverse of {@link #rawFuelEuForOutput(double, double, double)}, clamped at {@code 3.0 * C1}. */
    public static double outputEUtFromRawFuelEu(double rawFuelEu, double c1, double eBase) {
        if (rawFuelEu <= 0.0 || eBase <= 0.0) {
            return 0.0;
        }
        double effEu = rawFuelEu * eBase;
        if (c1 <= 0.0) {
            return effEu * ZONE_3_EFFICIENCY;
        }
        if (effEu <= c1) {
            return effEu;
        }
        double zone2Cap = c1 + c1 / ZONE_2_EFFICIENCY;
        if (effEu <= zone2Cap) {
            return c1 + (effEu - c1) * ZONE_2_EFFICIENCY;
        }
        return Math.min(HARD_CAP_FACTOR * c1, SOFT_CAP_2_FACTOR * c1 + (effEu - zone2Cap) * ZONE_3_EFFICIENCY);
    }

    public static int operatingZone(long outputEUt, double c1) {
        if (c1 <= 0.0) {
            return 3;
        }
        if (outputEUt <= c1) {
            return 1;
        }
        if (outputEUt <= SOFT_CAP_2_FACTOR * c1) {
            return 2;
        }
        return 3;
    }

    /** Extracts exact EU per 1 mB from a {@code gtceu:gas_turbine} recipe. */
    public static double extractFuelEuPerMb(long outputEUtTotal, int duration, int fluidAmount) {
        if (outputEUtTotal == 0L || duration <= 0 || fluidAmount <= 0) {
            return 0.0;
        }
        double absEUt = outputEUtTotal == Long.MIN_VALUE
                ? (double) Long.MAX_VALUE
                : (double) Math.abs(outputEUtTotal);
        return (absEUt * (double) duration) / (double) fluidAmount;
    }

    /** Pre-paid credit model for fractional fluid consumption: zero free resource and zero drift. */
    public static DrainPlan planCreditDrain(double neededMb, double currentCreditMb) {
        double credit = Double.isFinite(currentCreditMb) ? Math.max(0.0, currentCreditMb) : 0.0;
        if (!Double.isFinite(neededMb) || neededMb <= 0.0) {
            return new DrainPlan(0, credit);
        }
        if (credit >= neededMb) {
            return new DrainPlan(0, credit - neededMb);
        }
        double deficit = neededMb - credit;
        if (deficit <= EPSILON) {
            return new DrainPlan(0, 0.0);
        }
        long wholeLong = (long) Math.ceil(deficit - EPSILON);
        int whole = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, wholeLong));
        double nextCredit = Math.max(0.0, credit + whole - neededMb);
        return new DrainPlan(whole, nextCredit);
    }

    /** Floor output accumulator model for fractional byproduct fluid output: zero phantom steam. */
    public static OutputPlan planFloorOutput(double producedMb, double currentRemainderMb) {
        double remainder = Double.isFinite(currentRemainderMb) ? Math.max(0.0, currentRemainderMb) : 0.0;
        if (!Double.isFinite(producedMb) || producedMb <= 0.0) {
            return new OutputPlan(0, remainder);
        }
        double total = remainder + producedMb;
        long wholeLong = (long) Math.floor(total + EPSILON);
        int whole = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, wholeLong));
        double nextRemainder = Math.max(0.0, total - whole);
        return new OutputPlan(whole, nextRemainder);
    }

    public static int calculateLubricantMbPerTick(BoostTier tier) {
        return BASE_LUBRICANT_MB_PER_TICK * tier.lubricantMultiplier();
    }

    public static double calculateWearMultiplier(boolean fullBalance, BoostTier tier, boolean hasLubricant,
                                                 double lubricantWearFactor, double rotorWearFactor) {
        double balanceFactor = fullBalance ? FULL_BALANCE_WEAR_MULTIPLIER : 1.0;
        double lubeFactor = hasLubricant ? lubricantWearFactor : NO_LUBRICANT_WEAR_MULTIPLIER;
        return balanceFactor * tier.wearMultiplier() * lubeFactor * rotorWearFactor;
    }

    public static double calculateRotorDamagePerTick(boolean fullBalance, BoostTier tier, boolean hasLubricant,
                                                     int maintenanceProblems, double lubricantWearFactor,
                                                     double rotorWearFactor) {
        double mult = calculateWearMultiplier(fullBalance, tier, hasLubricant, lubricantWearFactor, rotorWearFactor);
        return BASE_ROTOR_DAMAGE_PER_TICK * mult * (1 + Math.max(0, maintenanceProblems));
    }

    public static long addSaturated(long a, long b) {
        if (b > 0L && a > Long.MAX_VALUE - b) {
            return Long.MAX_VALUE;
        }
        if (b < 0L && a < Long.MIN_VALUE - b) {
            return Long.MIN_VALUE;
        }
        return a + b;
    }

    public static long mulSaturated(long a, long b) {
        if (a == 0L || b == 0L) {
            return 0L;
        }
        if (a > 0L && b > 0L && a > Long.MAX_VALUE / b) {
            return Long.MAX_VALUE;
        }
        if (a < 0L && b < 0L && a < Long.MAX_VALUE / b) {
            return Long.MAX_VALUE;
        }
        if (a > 0L && b < 0L && b < Long.MIN_VALUE / a) {
            return Long.MIN_VALUE;
        }
        if (a < 0L && b > 0L && a < Long.MIN_VALUE / b) {
            return Long.MIN_VALUE;
        }
        return a * b;
    }
}
