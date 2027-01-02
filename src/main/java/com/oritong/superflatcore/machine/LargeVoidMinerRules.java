package com.oritong.superflatcore.machine;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongUnaryOperator;

/**
 * Pure math and default ore-pool rules for the dual-mode Large Void Miner
 * ({@code superflatcore:large_void_miner}).
 * Kept free of Minecraft/GTCEu imports so unit tests can run without bootstrapping the game.
 */
public final class LargeVoidMinerRules {
    public static final String DRILL_CONSUME_CHANCE_KEY = "drill_consume_chance";
    public static final String DRILL_ITEM_KEY = "drill_item";
    public static final int DEFAULT_ORES_PER_RUN = 16;
    public static final int DEFAULT_ROLLS_PER_RUN = 4;
    public static final int DEFAULT_MAX_DISTINCT_ROLLS = 16;

    private static final String[] OVERWORLD_COMMON_ORES = {
            "bentonite", "calcite", "cassiterite", "cassiterite_sand", "chalcopyrite",
            "copper", "fullers_earth", "galena", "garnierite", "glauconite_sand",
            "goethite", "graphite", "gypsum", "hematite", "iron", "lapis", "lazurite",
            "lead", "magnetite", "malachite", "mica", "nickel", "oilsands", "olivine",
            "pyrite", "redstone", "rock_salt", "salt", "soapstone", "sodalite",
            "talc", "tin", "yellow_limonite", "zeolite"
    };
    private static final String[] OVERWORLD_MID_ORES = {
            "almandine", "amethyst", "apatite", "asbestos", "basaltic_mineral_sand",
            "beryllium", "certus_quartz", "cinnabar", "cobaltite", "colemanite",
            "columbite", "diamond", "diatomite", "emerald", "garnet_sand", "gold",
            "granitic_mineral_sand", "green_sapphire", "grossular", "kyanite",
            "lepidolite", "molybdenite", "molybdenum", "opal", "pentlandite",
            "pollucite", "powellite", "pyrolusite", "pyrope", "realgar",
            "red_garnet", "ruby", "sapphire", "silver", "spessartine",
            "spodumene", "szaibelyite", "tantalite", "tricalcium_phosphate", "ulexite",
            "vanadium_magnetite", "wulfenite", "yellow_garnet"
    };
    private static final String[] OVERWORLD_RARE_ORES = {
            "pitchblende", "plutonium", "uraninite"
    };
    private static final String[] NETHER_MID_ORES = {
            "aluminium", "alunite", "barite", "bauxite", "blue_topaz", "bornite",
            "chalcocite", "electrotine", "ilmenite", "lithium", "nether_quartz",
            "quartzite", "saltpeter", "sphalerite", "stibnite", "sulfur",
            "tetrahedrite", "topaz"
    };
    private static final String[] NETHER_RARE_ORES = {
            "pyrochlore", "scheelite", "tungstate"
    };

    private static final Map<String, Integer> DEFAULT_ORE_WEIGHTS = buildDefaultOreWeights();

    private LargeVoidMinerRules() {}

    public record WeightedOre(String itemId, int weight) {}

    private static Map<String, Integer> buildDefaultOreWeights() {
        Map<String, Integer> weights = new LinkedHashMap<>();
        for (String ore : OVERWORLD_COMMON_ORES) {
            weights.put("gtceu:" + ore + "_ore", 100);
        }
        for (String ore : OVERWORLD_MID_ORES) {
            weights.put("gtceu:" + ore + "_ore", 65);
        }
        for (String ore : OVERWORLD_RARE_ORES) {
            weights.put("gtceu:" + ore + "_ore", 40);
        }
        for (String ore : NETHER_MID_ORES) {
            weights.put("gtceu:" + ore + "_ore", 55);
        }
        for (String ore : NETHER_RARE_ORES) {
            weights.put("gtceu:" + ore + "_ore", 35);
        }
        weights.put("minecraft:ancient_debris", 30);
        return Collections.unmodifiableMap(weights);
    }

    /** Returns the default 102-entry standard stone-base ore pool (80 Overworld + 21 Nether + ancient debris). */
    public static Map<String, Integer> defaultOreWeights() {
        return new LinkedHashMap<>(DEFAULT_ORE_WEIGHTS);
    }

    /**
     * O(K log N) weighted batch sampling where {@code K <= maxDistinctRolls}.
     * Guarantees exact total count conservation ({@code saturatedMultiply(totalRuns, oresPerRun)})
     * even when running at {@link Integer#MAX_VALUE} parallels.
     */
    public static Map<String, Long> rollWeightedOres(List<WeightedOre> pool, long totalRuns,
                                                     int oresPerRun, int rollsPerRun, int maxDistinctRolls,
                                                     LongUnaryOperator nextLongBounded) {
        if (pool == null || pool.isEmpty() || totalRuns <= 0L || oresPerRun <= 0) {
            return Map.of();
        }
        long[] prefixSums = new long[pool.size()];
        long runningSum = 0L;
        for (int i = 0; i < pool.size(); i++) {
            int w = Math.max(0, pool.get(i).weight());
            runningSum = MegaGasTurbineRules.addSaturated(runningSum, w);
            prefixSums[i] = runningSum;
        }
        if (runningSum <= 0L) {
            return Map.of();
        }

        long totalOres = MegaGasTurbineRules.mulSaturated(totalRuns, oresPerRun);
        int safeRollsPerRun = Math.max(1, rollsPerRun);
        int safeMaxDistinct = Math.max(1, maxDistinctRolls);
        long desiredPicks = MegaGasTurbineRules.mulSaturated(totalRuns, safeRollsPerRun);
        int pickCount = (int) Math.min(totalOres, Math.min(safeMaxDistinct, desiredPicks));
        pickCount = Math.max(1, pickCount);

        long basePerPick = totalOres / pickCount;
        long remainder = totalOres % pickCount;

        Map<String, Long> result = new LinkedHashMap<>();
        for (int i = 0; i < pickCount; i++) {
            long target = nextLongBounded.applyAsLong(runningSum);
            int selectedIdx = findWeightedIndex(prefixSums, target);
            long amount = basePerPick + (i < remainder ? 1L : 0L);
            if (amount > 0L) {
                result.merge(pool.get(selectedIdx).itemId(), amount, MegaGasTurbineRules::addSaturated);
            }
        }
        return result;
    }

    private static int findWeightedIndex(long[] prefixSums, long target) {
        int lo = 0;
        int hi = prefixSums.length - 1;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (prefixSums[mid] > target) {
                hi = mid;
            } else {
                lo = mid + 1;
            }
        }
        return lo;
    }

    public static double parseDrillConsumeChance(double value) {
        if (!Double.isFinite(value) || value <= 0.0) {
            return 0.0;
        }
        return Math.min(1.0, value);
    }

    public static double parseDrillConsumeChanceString(String raw) {
        if (raw == null || raw.isBlank()) {
            return 0.0;
        }
        try {
            return parseDrillConsumeChance(Double.parseDouble(raw.strip()));
        } catch (NumberFormatException ignored) {
            return 0.0;
        }
    }

    public static int normalizeRecipeTypeIndex(int index, int count) {
        if (count <= 0) {
            return 0;
        }
        int mod = index % count;
        return mod < 0 ? mod + count : mod;
    }
}
