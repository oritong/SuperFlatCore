package com.oritong.superflatcore.machine;

import java.util.Locale;

/**
 * Pure math, speed/duration scaling, steam-floor maintenance, and multiblock pattern rules for
 * {@link IsothermalPrecisionExtruderMachine}.
 */
public final class IsothermalPrecisionExtruderRules {
    public static final double STEAM_FLOOR_ACTIVITY_VALUE = 40.0D;
    public static final long STEAM_FLOOR_TICKS =
            MachineSoulActivityRules.activityToTicks(STEAM_FLOOR_ACTIVITY_VALUE);
    public static final double MAX_ACTIVITY_VALUE = 120.0D;
    public static final long MAX_ACTIVITY_TICKS =
            MachineSoulActivityRules.activityToTicks(MAX_ACTIVITY_VALUE);

    /**
     * Machine speed starts at 1.0x (0.5x original extruder speed, i.e. 2.0x recipe duration),
     * reaches 2.0x (1.0x original extruder speed) at 40.0 activity (800 ticks),
     * and caps at 4.0x (2.0x original extruder speed, i.e. 0.5x recipe duration) at 120.0 (2400 ticks).
     */
    public static final double MIN_SPEED_MULTIPLIER = 1.0D;
    public static final double STEAM_FLOOR_SPEED_MULTIPLIER = 2.0D;
    public static final double MAX_SPEED_MULTIPLIER = 4.0D;
    public static final double BASE_DURATION_MULTIPLIER = 2.0D;

    /** Steam (mB/t) consumed while non-working to hold Machine Soul Activity at the 2.0x speed floor (2 B/s = 100 mB/t). */
    public static final int STEAM_CONSUMPTION_PER_TICK = 100;

    public static final String SPEED_DISPLAY_KEY =
            "superflatcore.multiblock.isothermal_precision_extruder.speed_multiplier";
    public static final String STEAM_HOLD_ACTIVE_KEY =
            "superflatcore.multiblock.isothermal_precision_extruder.steam_hold_active";
    public static final String STEAM_HOLD_UNLOCKED_KEY =
            "superflatcore.multiblock.isothermal_precision_extruder.steam_hold_unlocked";
    public static final String STEAM_HOLD_LOCKED_KEY =
            "superflatcore.multiblock.isothermal_precision_extruder.steam_hold_locked";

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
     * Computes machine speed multiplier in {@code [1.0, 4.0]} from Machine Soul Activity ticks.
     * Linearly ramps from 1.0x at 0.0 to 2.0x at 40.0 (800 ticks) and 4.0x at 120.0 (2400 ticks).
     */
    public static double calculateSpeedMultiplier(long activityTicks) {
        double progress = MachineSoulActivityRules.progressRatio(activityTicks, MAX_ACTIVITY_TICKS);
        return MIN_SPEED_MULTIPLIER + (MAX_SPEED_MULTIPLIER - MIN_SPEED_MULTIPLIER) * progress;
    }

    /**
     * Computes recipe duration multiplier relative to the base extruder recipe duration:
     * 2.0x at 0.0 activity, 1.0x at 40.0 (800 ticks), and 0.5x at 120.0 (2400 ticks).
     */
    public static double calculateDurationMultiplier(long activityTicks) {
        return BASE_DURATION_MULTIPLIER / calculateSpeedMultiplier(activityTicks);
    }

    /** Scales base recipe duration by the current activity duration multiplier, clamped to >= 1 tick. */
    public static int scaleDuration(int durationTicks, long activityTicks) {
        if (durationTicks <= 0) {
            return 1;
        }
        long scaled = Math.round(durationTicks * calculateDurationMultiplier(activityTicks));
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, scaled));
    }

    public static boolean hasReachedSteamFloor(long activityTicks) {
        return activityTicks >= STEAM_FLOOR_TICKS;
    }

    /**
     * Returns {@code true} only when activity is at or above the 2.0x threshold and one normal decay
     * step would drop it below that floor (so steam is neither checked nor consumed while cooling
     * down well above the floor or below the threshold).
     */
    public static boolean needsSteamToMaintainFloor(long activityTicks, long normalDecayPerTick) {
        long clamped = Math.max(0L, activityTicks);
        long safeDecay = Math.max(0L, normalDecayPerTick);
        return clamped >= STEAM_FLOOR_TICKS && clamped - safeDecay < STEAM_FLOOR_TICKS;
    }

    /**
     * Computes the effective per-tick decay rate, clamping at {@link #STEAM_FLOOR_TICKS} when
     * {@code steamAvailable} is true and the floor has been reached.
     */
    public static long calculateDecayPerTick(long activityTicks, long normalDecayPerTick, boolean steamAvailable) {
        long clamped = Math.max(0L, activityTicks);
        long safeDecay = Math.max(0L, normalDecayPerTick);
        if (!needsSteamToMaintainFloor(clamped, safeDecay) || !steamAvailable) {
            return safeDecay;
        }
        return clamped - STEAM_FLOOR_TICKS;
    }

    public static String formatSpeedMultiplier(long activityTicks) {
        return String.format(Locale.ROOT, "%.2fx", calculateSpeedMultiplier(activityTicks));
    }

    public static String formatDurationMultiplier(long activityTicks) {
        return String.format(Locale.ROOT, "%.2fx", calculateDurationMultiplier(activityTicks));
    }
}
