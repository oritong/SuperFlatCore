package com.oritong.superflatcore.machine;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.oritong.superflatcore.machine.LargeVoidMinerRules.WeightedOre;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/** Verifies Large Void Miner ore pool rules, huge-parallel sampling safety, drill chance parsing, and source guards. */
public final class LargeVoidMinerRulesTest {
    private LargeVoidMinerRulesTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testDefaultOrePool();
        testWeightedRollConservationAndScaling();
        testDrillChanceParsing();
        testLocalization(projectDir);
        testSourceGuards(projectDir);
        System.out.println("LargeVoidMinerRulesTest passed.");
    }

    private static void testDefaultOrePool() {
        Map<String, Integer> pool = LargeVoidMinerRules.defaultOreWeights();
        assertEquals(102, pool.size(), "default ore pool size (80 OW + 21 Nether + ancient_debris)");
        assertTrue(pool.containsKey("minecraft:ancient_debris"), "must include ancient_debris");
        assertTrue(!pool.containsKey("embers:ember_crystal"), "must exclude embers:ember_crystal");

        Set<String> excludedEnd = Set.of(
                "gtceu:bastnasite_ore", "gtceu:chromite_ore", "gtceu:cooperite_ore",
                "gtceu:monazite_ore", "gtceu:naquadah_ore", "gtceu:neodymium_ore",
                "gtceu:palladium_ore", "gtceu:platinum_ore", "occultism:iesnium_ore"
        );
        for (Map.Entry<String, Integer> entry : pool.entrySet()) {
            String id = entry.getKey();
            assertTrue(entry.getValue() > 0, "positive weight for " + id);
            assertTrue(!id.contains("raw_"), "must not contain raw ore: " + id);
            assertTrue(!excludedEnd.contains(id), "must exclude End ore from default random pool: " + id);
        }
    }

    private static void testWeightedRollConservationAndScaling() {
        List<WeightedOre> sample = List.of(
                new WeightedOre("gtceu:iron_ore", 100),
                new WeightedOre("gtceu:copper_ore", 50),
                new WeightedOre("minecraft:ancient_debris", 25)
        );
        AtomicLong cursor = new AtomicLong();
        Map<String, Long> small = LargeVoidMinerRules.rollWeightedOres(
                sample, 1L, 16, 4, 16, bound -> Math.floorMod(cursor.getAndAdd(37L), bound));
        long smallSum = small.values().stream().mapToLong(Long::longValue).sum();
        assertEquals(16L, smallSum, "1-run total ore count conservation");

        Map<String, Long> huge = LargeVoidMinerRules.rollWeightedOres(
                sample, Integer.MAX_VALUE, 16, 4, 16, bound -> Math.floorMod(cursor.getAndAdd(97L), bound));
        long hugeSum = huge.values().stream().mapToLong(Long::longValue).sum();
        assertEquals((long) Integer.MAX_VALUE * 16L, hugeSum, "MAX_VALUE-parallel total ore conservation");
        assertTrue(huge.size() <= 16, "distinct roll entries must remain bounded");
    }

    private static void testDrillChanceParsing() {
        assertClose(0.05, LargeVoidMinerRules.parseDrillConsumeChance(0.05), 1e-9, "tungstensteel chance");
        assertClose(0.0, LargeVoidMinerRules.parseDrillConsumeChance(-0.2), 1e-9, "negative clamped to 0");
        assertClose(1.0, LargeVoidMinerRules.parseDrillConsumeChance(2.5), 1e-9, "overflow clamped to 1");
        assertClose(0.0, LargeVoidMinerRules.parseDrillConsumeChance(Double.NaN), 1e-9, "NaN clamped to 0");
        assertClose(0.005, LargeVoidMinerRules.parseDrillConsumeChanceString("0.005"), 1e-9, "string chance");
        assertClose(0.0, LargeVoidMinerRules.parseDrillConsumeChanceString("invalid"), 1e-9, "invalid string");
        assertEquals(1, LargeVoidMinerRules.normalizeRecipeTypeIndex(-1, 2), "negative wrap");
        assertEquals(0, LargeVoidMinerRules.normalizeRecipeTypeIndex(2, 2), "positive wrap");
    }

    private static void testLocalization(Path projectDir) throws IOException {
        Path res = projectDir.resolve("src/main/resources");
        List<String> langKeys = List.of(
                "block.superflatcore.large_void_miner",
                "superflatcore.large_void_miner_random",
                "gtceu.large_void_miner_random",
                "superflatcore.large_void_miner_targeted",
                "gtceu.large_void_miner_targeted",
                "recipe.superflatcore.large_void_miner.random_pool_info",
                "recipe.superflatcore.large_void_miner.drill_chance",
                "recipe.superflatcore.large_void_miner.drill_no_consume",
                "superflatcore.multiblock.large_void_miner.no_drill",
                "superflatcore.multiblock.large_void_miner.pool_status",
                "superflatcore.multiblock.large_void_miner.drill_chance"
        );
        for (String langFile : List.of("assets/superflatcore/lang/zh_cn.json", "assets/superflatcore/lang/en_us.json")) {
            JsonObject lang = JsonParser.parseString(
                    Files.readString(res.resolve(langFile), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : langKeys) {
                assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(),
                        "missing lang key " + key + " in " + langFile);
            }
        }
    }

    private static void testSourceGuards(Path projectDir) throws IOException {
        String registrySrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/registry/SFVoidMachines.java"),
                StandardCharsets.UTF_8);
        String machineSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/machine/LargeVoidMinerMachine.java"),
                StandardCharsets.UTF_8);

        assertTrue(!registrySrc.contains("OUTPUT_ENERGY"),
                "SFVoidMachines must remove OUTPUT_ENERGY");
        assertTrue(registrySrc.contains("PartAbility.INPUT_LASER")
                        && registrySrc.contains("PartAbility.PARALLEL_HATCH")
                        && registrySrc.contains("PartAbility.MAINTENANCE")
                        && registrySrc.contains("LARGE_VOID_MINER_RANDOM_RECIPES")
                        && registrySrc.contains("LARGE_VOID_MINER_TARGETED_RECIPES"),
                "SFVoidMachines must declare INPUT_LASER, PARALLEL_HATCH, MAINTENANCE, and both recipe types");
        assertTrue(machineSrc.contains("new ArrayList<>(1)"),
                "LargeVoidMinerMachine must pass a mutable list to handleRecipeInner");
    }

    private static void assertEquals(long expected, long actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + ": expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertClose(double expected, double actual, double tol, String message) {
        if (Math.abs(expected - actual) > tol) {
            throw new AssertionError(message + ": expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
