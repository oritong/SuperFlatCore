/*
 * Ported and adapted from GTNewHorizons/GT5-Unofficial (MTELargeRocketEngine.java)
 * under LGPL-3.0-or-later. See META-INF/licenses/GT5U-NOTICE.txt.
 */
package com.oritong.superflatcore.machine;

/**
 * Pure power, fuel, air, coolant, and warmup efficiency rules for the Rocketdyne F-1A Engine,
 * ported from GTNH GT5-Unofficial {@code MTELargeRocketEngine} with the following pack changes:
 * <ul>
 *     <li>No pollution calculation or emission.</li>
 *     <li>Minimum 6 L/s ({@code amount < 5}) fuel burn limit removed; small rates down to 1 mB
 *     ramp efficiency by at least 1/tick and generate EU once warmed up.</li>
 *     <li>64-bit integer / floating-point arithmetic to avoid 32-bit overflow with large hatches.</li>
 * </ul>
 */
public final class LargeRocketEngineRules {
    /** Base EU/t matching GT5u {@code GTValues.V[IV] << 1} (8192 * 2). */
    public static final long BASE_EUT = 16_384L;
    public static final int BOOST_MULTIPLIER = 3;
    public static final double UNBOOSTED_BURN_RATIO = 0.9;
    public static final double BOOSTED_BURN_RATIO = 0.3;
    public static final int FREE_FUEL_TICKS_PER_BATCH = 20;
    public static final int CO2_INTERVAL_TICKS = 72;
    public static final long MAINTENANCE_PENALTY_PER_PROBLEM = 1_000L;
    public static final int MAX_MAINTENANCE_PROBLEMS = 6;
    public static final long EFFICIENCY_DECAY_PER_TICK = 1_000L;
    public static final long STARTUP_THRESHOLD_FREE_TICK = 1_000L;
    public static final long STARTUP_THRESHOLD_CONSUME_TICK = 2_000L;
    public static final long SOFT_CAP_1_PER_TICK = 30_000L;
    public static final long SOFT_CAP_2_PER_TICK = 80_000L;
    public static final double SOFT_CAP_1_CBRT = 31.072325;
    public static final double SOFT_CAP_2_CBRT = 43.0886938;
    public static final long EFFICIENCY_DIVISOR = 10_000L;

    public static final int AIR_INTAKE_INTERVAL_TICKS = 20;
    public static final int AIR_INTAKE_IV_CAPACITY = 128_000;
    public static final int AIR_INTAKE_IV_RATE = 5_000;
    public static final int AIR_INTAKE_ZPM_CAPACITY = 256_000;
    public static final int AIR_INTAKE_ZPM_RATE = 40_000;
    public static final int AIR_INTAKE_UHV_CAPACITY = 2_000_000_000;
    public static final int AIR_INTAKE_UHV_RATE = 2_000_000_000;

    private LargeRocketEngineRules() {}

    public record FuelConsumption(int consumedMb, long euProduction) {
        public static final FuelConsumption EMPTY = new FuelConsumption(0, 0L);

        public boolean isValid() {
            return consumedMb > 0 && euProduction > 0L;
        }
    }

    /**
     * Computes EU per 1 mB from a {@code gtceu:rocket_engine} recipe.
     * Matches GT5u {@code aFuel.mSpecialValue * 3} (where {@code FuelFrontend} multiplier is 3).
     */
    public static long extractFuelEuPerMb(long outputEUtTotal, int duration, int fluidAmount) {
        if (outputEUtTotal == 0L || duration <= 0 || fluidAmount <= 0) {
            return 0L;
        }
        long absEUt = outputEUtTotal == Long.MIN_VALUE ? Long.MAX_VALUE : Math.abs(outputEUtTotal);
        if (absEUt <= Long.MAX_VALUE / duration) {
            return (absEUt * duration) / fluidAmount;
        }
        double total = ((double) absEUt * (double) duration) / (double) fluidAmount;
        return total >= Long.MAX_VALUE ? Long.MAX_VALUE : (long) total;
    }

    /**
     * Determines how much fuel to consume from a single hatch stack and the resulting
     * {@code euProduction} value, without the upstream 6 L/s minimum burn restriction.
     */
    public static FuelConsumption calculateFuelConsumption(int hatchAmount, long euPerMb, boolean boosted) {
        if (hatchAmount <= 0 || euPerMb <= 0L) {
            return FuelConsumption.EMPTY;
        }
        if (!boosted) {
            int consume = Math.max(1, (int) (hatchAmount * UNBOOSTED_BURN_RATIO));
            long prod;
            if (euPerMb <= Long.MAX_VALUE / consume) {
                prod = calculateSoftCappedEuProductionFromPerTick((euPerMb * (long) consume) / 20L, false);
            } else {
                prod = calculateSoftCappedEuProductionFromDouble(((double) euPerMb * consume) / 20.0, false);
            }
            return prod > 0L ? new FuelConsumption(consume, prod) : FuelConsumption.EMPTY;
        }

        if (hatchAmount >= BOOST_MULTIPLIER) {
            int baseAmount = Math.max(1, (int) (hatchAmount * BOOSTED_BURN_RATIO));
            int consume = baseAmount * BOOST_MULTIPLIER;
            long prod;
            if (euPerMb <= Long.MAX_VALUE / baseAmount) {
                prod = calculateSoftCappedEuProductionFromPerTick((euPerMb * (long) baseAmount) / 20L, true);
            } else {
                prod = calculateSoftCappedEuProductionFromDouble(((double) euPerMb * baseAmount) / 20.0, true);
            }
            return prod > 0L ? new FuelConsumption(consume, prod) : FuelConsumption.EMPTY;
        }

        // Tiny boosted stack (1 or 2 mB): consume the available fluid without truncating to 0.
        int consume = hatchAmount;
        long prod;
        if (euPerMb <= Long.MAX_VALUE / consume) {
            long totalEnergy = euPerMb * (long) consume;
            if (totalEnergy / (20L * BOOST_MULTIPLIER) <= SOFT_CAP_1_PER_TICK) {
                prod = totalEnergy / 20L;
            } else {
                prod = calculateSoftCappedEuProductionFromDouble((double) totalEnergy / (20.0 * BOOST_MULTIPLIER), true);
            }
        } else {
            prod = calculateSoftCappedEuProductionFromDouble(((double) euPerMb * consume) / (20.0 * BOOST_MULTIPLIER), true);
        }
        return prod > 0L ? new FuelConsumption(consume, prod) : FuelConsumption.EMPTY;
    }

    /** Applies the two GT5u cubic-root soft caps to a 20-tick batch energy value. */
    public static long calculateSoftCappedEuProduction(long totalBatchEnergy, boolean boosted) {
        if (totalBatchEnergy <= 0L) {
            return 0L;
        }
        return calculateSoftCappedEuProductionFromPerTick(totalBatchEnergy / 20L, boosted);
    }

    public static long calculateSoftCappedEuProductionFromPerTick(long perTick, boolean boosted) {
        if (perTick <= 0L) {
            return 0L;
        }
        return calculateSoftCappedEuProductionFromDouble((double) perTick, boosted);
    }

    private static long calculateSoftCappedEuProductionFromDouble(double perTick, boolean boosted) {
        if (perTick <= 0.0 || !Double.isFinite(perTick)) {
            return 0L;
        }
        double effective = perTick;
        if (perTick > SOFT_CAP_1_PER_TICK) {
            double cbrt = Math.cbrt(perTick);
            effective = SOFT_CAP_1_CBRT / cbrt;
            if (perTick >= SOFT_CAP_2_PER_TICK) {
                effective *= SOFT_CAP_2_CBRT / cbrt;
            }
            effective *= perTick;
        }
        long prod = effective >= Long.MAX_VALUE ? Long.MAX_VALUE : (long) effective;
        if (boosted) {
            prod = prod > Long.MAX_VALUE / BOOST_MULTIPLIER ? Long.MAX_VALUE : prod * BOOST_MULTIPLIER;
        }
        return prod;
    }

    public static int calculateAirPerTick(long euProduction) {
        if (euProduction <= 0L) {
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, euProduction / 100L);
    }

    public static int calculateAirPerHatch(int airToConsume, int hatchCount) {
        if (airToConsume <= 0 || hatchCount <= 0) {
            return 0;
        }
        return airToConsume / hatchCount;
    }

    /**
     * Liquid hydrogen amount required per batch to enable 3x boost.
     * Returns 0 when below threshold so the caller treats boost as inactive (avoiding fake 0 mB boost).
     */
    public static int calculateLohAmount(long euProduction) {
        if (euProduction <= 0L) {
            return 0;
        }
        long scaled = euProduction > Long.MAX_VALUE / BOOST_MULTIPLIER
                ? Long.MAX_VALUE
                : euProduction * BOOST_MULTIPLIER;
        return (int) Math.min(Integer.MAX_VALUE, scaled / 1000L);
    }

    public static int calculateCo2Amount(boolean boosted) {
        return boosted ? BOOST_MULTIPLIER : 1;
    }

    /**
     * Per-tick efficiency ramp. Clamps to at least 1 when {@code euProduction > 0} so
     * sub-2000 burn rates enabled by removing the 6 L/s minimum can still warm up.
     */
    public static long calculateEfficiencyIncrease(long euProduction) {
        if (euProduction <= 0L) {
            return 0L;
        }
        return Math.max(1L, euProduction / 2000L);
    }

    public static long calculateMaxEfficiency(long euProduction, int maintenanceProblems) {
        if (euProduction <= 0L) {
            return 0L;
        }
        int clampedProblems = Math.max(0, maintenanceProblems);
        long penalty = clampedProblems * MAINTENANCE_PENALTY_PER_PROBLEM;
        return Math.max(0L, euProduction - penalty);
    }

    /**
     * Computes actual emitted EU/t for the current tick.
     * Preserves GT5u's 1000/2000 startup deadband whenever {@code euProduction >= 2000}, and
     * scales the deadband cap to {@code maxEfficiency} below 2000 so tiny burn rates produce EU.
     */
    public static long calculateOutputEUt(long efficiency, long maxEfficiency, long euProduction, boolean isFreeTick) {
        if (efficiency <= 0L || euProduction <= 0L) {
            return 0L;
        }
        long rawThreshold = isFreeTick ? STARTUP_THRESHOLD_FREE_TICK : STARTUP_THRESHOLD_CONSUME_TICK;
        long threshold = euProduction >= STARTUP_THRESHOLD_CONSUME_TICK
                ? rawThreshold
                : Math.min(rawThreshold, Math.max(0L, maxEfficiency));
        if (efficiency < threshold) {
            return 0L;
        }
        return scaleEfficiencyToEUt(efficiency);
    }

    public static long scaleEfficiencyToEUt(long efficiency) {
        if (efficiency <= 0L) {
            return 0L;
        }
        if (efficiency <= Long.MAX_VALUE / BASE_EUT) {
            return (BASE_EUT * efficiency) / EFFICIENCY_DIVISOR;
        }
        double scaled = ((double) BASE_EUT * (double) efficiency) / (double) EFFICIENCY_DIVISOR;
        return scaled >= Long.MAX_VALUE ? Long.MAX_VALUE : (long) scaled;
    }

    public static long advanceEfficiency(long current, long increase, long maxEfficiency) {
        if (maxEfficiency <= 0L) {
            return 0L;
        }
        long next = current > Long.MAX_VALUE - Math.max(0L, increase)
                ? maxEfficiency
                : current + Math.max(0L, increase);
        return Math.max(0L, Math.min(next, maxEfficiency));
    }

    public static long decayEfficiency(long current) {
        return Math.max(0L, current - EFFICIENCY_DECAY_PER_TICK);
    }

    public static int calculateWarmupPercent(long efficiency, long maxEfficiency) {
        if (maxEfficiency <= 0L || efficiency <= 0L) {
            return 0;
        }
        if (efficiency >= maxEfficiency) {
            return 100;
        }
        return (int) Math.min(100L, ((double) efficiency * 100.0) / (double) maxEfficiency);
    }
}
