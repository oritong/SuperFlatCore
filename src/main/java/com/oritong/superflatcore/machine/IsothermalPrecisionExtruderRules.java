package com.oritong.superflatcore.machine;

import java.util.Locale;

/**
 * Pure math, speed/duration/energy scaling, coil-tier Chaos Value gain, extra glass fluid
 * selection, and multiblock pattern rules for {@link IsothermalPrecisionExtruderMachine}.
 */
public final class IsothermalPrecisionExtruderRules {
    public static final double MAX_ACTIVITY_VALUE = 120.0D;
    public static final long MAX_ACTIVITY_TICKS =
            MachineSoulActivityRules.activityToTicks(MAX_ACTIVITY_VALUE);

    /**
     * Machine speed starts at 1.0x (1.35x base extruder recipe duration) and caps at 4.0x
     * (0.3375x recipe duration) at 120.0 Chaos Value (2400 ticks).
     */
    public static final double MIN_SPEED_MULTIPLIER = 1.0D;
    public static final double MAX_SPEED_MULTIPLIER = 4.0D;
    public static final double BASE_DURATION_MULTIPLIER = 1.35D;

    /** Base EU/t multiplier: 0.8x (4/5), applied before parallel and overclocking. */
    public static final long VOLTAGE_NUMERATOR = 8L;
    public static final long VOLTAGE_DENOMINATOR = 10L;

    /** Extra fluid consumed per single recipe run (6 mB Liquid Glass or 2 mB Liquid Borosilicate Glass). */
    public static final int LIQUID_GLASS_MB_PER_RECIPE = 6;
    public static final int BOROSILICATE_GLASS_MB_PER_RECIPE = 2;

    public static final String SPEED_DISPLAY_KEY =
            "superflatcore.multiblock.isothermal_precision_extruder.speed_multiplier";
    public static final String COIL_CHAOS_GAIN_KEY =
            "superflatcore.multiblock.isothermal_precision_extruder.coil_chaos_gain";

    public static final String[][] PATTERN_AISLES = {
            {"AAAAAAAAAAAAAAA", "               ", "               ", " B   B    DDD  ", "          DDD  ", "          DDD  ", "               ", " B   B         ", "               ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "         EE EE ", " B   B    DDD  ", "BBB BBB  D   D ", " B   B   D   D ", "         D   D ", " B   B    DDD  ", "BBB BBB        ", " B   B         ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "         EE EE ", " B   B    FLF  ", "B B B B  F   F ", " B   B   F   F ", "         F   F ", " B   B    FFF  ", "B B B B        ", " B   B         ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "         EE EE ", " B   B    DLD  ", "B B B B  D   D ", " B   B   D   D ", "         D   D ", " B   B    DDD  ", "B B B B        ", " B   B         ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "         EE EE ", " B   B    FLF  ", "B B B B  F   F ", " B   B   F   F ", "         F   F ", " B   B    FFF  ", "B B B B        ", " B   B         ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "         EE EE ", " B   B    DLD  ", "B B B B  D   D ", " B   B   D   D ", "         D   D ", " B   B    DDD  ", "B B B B        ", " B   B         ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "E E E E  EE EE ", "BBB BBB   HLH  ", "LBLLLBL  H   H ", "BLB BLB  H   H ", "ELE ELE  H   H ", "BBB BBB   HHH  ", "LBLLLBL   HHH  ", "BLB BLB   HHH  ", "          HHH  ", "               "},
            {"AAAAAAAAAAAAAAA", "E E E E  EE EE ", "BBB BBB   RRR  ", "NTN NTN  H   H ", "BNB BNB  N   N ", "E E E E  H   H ", "BBB BBB  H   H ", "NTN NTN  H   H ", "BNB BNB  H   H ", "         H   H ", "          HHH  "},
            {"AAAAAAAAAAAAAAA", "E E E E  EE EE ", "BBB BBB   RRR  ", "N N N N  H   H ", "BNB BNB  N   N ", "E E E E  H   H ", "BBB BBB  H   H ", "N N N N  H   H ", "BNB BNB  H   H ", "         H   H ", "          HHH  "},
            {"AAAAAAAAAAAAAAA", "E E E E  EE EE ", "BBB BBB   HLH  ", "B B B B  H   H ", "BBB BBB  H   H ", "E E E E  H   H ", "BBB BBB   HHH  ", "B B B B   HHH  ", "BBB BBB   HHH  ", "          HHH  ", "               "},
            {"AAAAAAAAAAAAAAA", "E E E E  EE EE ", "FFF FFF   DLD  ", "F F F F  D   D ", "FFF FFF  D   D ", "E E E E  D   D ", "FFF FFF   DDD  ", "F F F F        ", "FFF FFF        ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "E E E E CCCCCCC", "DDD DDD  CCLCC ", "D D D D  C   C ", "DDD DDD  C   C ", "E E E E  C   C ", "DDD DDD   CCC  ", "D D D D        ", "DDD DDD        ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "E E E E CCCCCCC", "BBB BBB CCCLCCC", "BPB BPB CC   CC", "BBB BBB  C   C ", "E E E E  C   C ", "BBB BBB   CCC  ", "BPB BPB        ", "BBB BBB        ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "E E E E CCCCCCC", "DDD DDD JJGLGJJ", "DPD DPD  G   G ", "DDD DDD  G   G ", "E E E E  C   C ", "DDD DDD   GCG  ", "DPD DPD        ", "DDD DDD        ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "E E E E CCCCCCC", "BBB BBB JJGLGJJ", "BPB BPB  G   G ", "BBB BBB  G   G ", "E E E E  C   C ", "BBB BBB   GCG  ", "BPB BPB        ", "BBB BBB        ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "E E E E CCCCCCC", "DDD DDD JJGLGJJ", "DPD DPD  G   G ", "DDD DDD  G   G ", "E E E E  C   C ", "DDD DDD   GCG  ", "DPD DPD        ", "DDD DDD        ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "E E E E CCCCCCC", "FFF FFF JJGLGJJ", "F F F F  G   G ", "FFF FFF  G   G ", "E E E E  C   C ", "FFF FFF   GCG  ", "F F F F        ", "FFF FFF        ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "        CCCCCCC", "BBB BBB JJGLGJJ", "B B B B  G   G ", "BBB BBB  G   G ", "         C   C ", "BBB BBB   GCG  ", "B B B B        ", "BBB BBB        ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "        CCCCCCC", " B   B  JJGLGJJ", "BBB BBB  G   G ", " B   B   G   G ", "         C   C ", " B   B    GCG  ", "BBB BBB        ", " B   B         ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "        CCCCCCC", "        JJGLGJJ", "         G   G ", "         G   G ", "         C   C ", "          GCG  ", "               ", "               ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", " OFOOFO CCCCCCC", " OFQQFO JJGLGJJ", " OFOOFO  G   G ", "  FOOF   G   G ", "         C   C ", "          GCG  ", "               ", "               ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", " OF CFO CCCCCCC", " Q    Q JJGLGJJ", " O    O  G   G ", " OFSSFO  G   G ", "         C   C ", "          GCG  ", "               ", "               ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", " OF CFO CCCCCCC", " Q    Q JJGLGJJ", " O    O  G   G ", " OFSSFO  G   G ", "         C   C ", "          GCG  ", "               ", "               ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", " OFOOFO CCCCCCM", " OFQQFO CCCCCCM", " OFOOFO CCCCCCM", "  FOOF   CCCCC ", "         CCCCC ", "          CCC  ", "               ", "               ", "               ", "               "},
            {"AAAAAAAAAAAAAAA", "        IIIII@M", "        IIIIIIM", "         IIIIIM", "          III  ", "               ", "               ", "               ", "               ", "               ", "               "}
    };

    private IsothermalPrecisionExtruderRules() {}

    /**
     * Computes Chaos Value gain in ticks per working server tick:
     * {@code 1 + max(0, coilTier)} (positively correlated with heating coil tier).
     */
    public static long calculateActivityGainPerTick(int coilTier) {
        return MachineSoulActivityRules.DEFAULT_GAIN_PER_TICK + Math.max(0, coilTier);
    }

    /** Applies the machine's 0.8x EU/t discount with half-up rounding, keeping positive voltage >= 1. */
    public static long scaleBaseVoltage(long voltage) {
        if (voltage <= 0L) {
            return voltage;
        }
        return Math.max(1L, (voltage / VOLTAGE_DENOMINATOR) * VOLTAGE_NUMERATOR
                + ((voltage % VOLTAGE_DENOMINATOR) * VOLTAGE_NUMERATOR + 5L) / VOLTAGE_DENOMINATOR);
    }

    /**
     * Computes machine speed multiplier in {@code [1.0, 4.0]} from Chaos Value ticks.
     * Linearly ramps from 1.0x at 0.0 to 4.0x at 120.0 (2400 ticks).
     */
    public static double calculateSpeedMultiplier(long activityTicks) {
        double progress = MachineSoulActivityRules.progressRatio(activityTicks, MAX_ACTIVITY_TICKS);
        return MIN_SPEED_MULTIPLIER + (MAX_SPEED_MULTIPLIER - MIN_SPEED_MULTIPLIER) * progress;
    }

    /**
     * Computes recipe duration multiplier relative to the base extruder recipe duration:
     * 1.35x at 0.0 Chaos Value down to 0.3375x (1.35 / 4.0) at 120.0 (2400 ticks).
     */
    public static double calculateDurationMultiplier(long activityTicks) {
        return BASE_DURATION_MULTIPLIER / calculateSpeedMultiplier(activityTicks);
    }

    /** Scales base recipe duration by the current Chaos Value duration multiplier, clamped to >= 1 tick. */
    public static int scaleDuration(int durationTicks, long activityTicks) {
        if (durationTicks <= 0) {
            return 1;
        }
        long scaled = Math.round(durationTicks * calculateDurationMultiplier(activityTicks));
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, scaled));
    }

    /**
     * Chooses between Liquid Borosilicate Glass (2 mB/run) and Liquid Glass (6 mB/run):
     * prefers Borosilicate Glass whenever available unless it would throttle parallels while
     * Liquid Glass has more available runs.
     */
    public static boolean shouldPreferBorosilicateGlass(int boroRuns, int glassRuns, int maxParallel) {
        if (boroRuns <= 0) {
            return false;
        }
        if (glassRuns <= 0) {
            return true;
        }
        int targetRuns = Math.max(1, maxParallel);
        return boroRuns >= targetRuns || boroRuns >= glassRuns;
    }

    public static String formatSpeedMultiplier(long activityTicks) {
        return String.format(Locale.ROOT, "%.2fx", calculateSpeedMultiplier(activityTicks));
    }

    public static String formatDurationMultiplier(long activityTicks) {
        return String.format(Locale.ROOT, "%.2fx", calculateDurationMultiplier(activityTicks));
    }
}
