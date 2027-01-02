package com.oritong.superflatcore.machine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.oritong.superflatcore.integration.gtceu.ThermalMachineMigration;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Verifies migrated Blaze & Cold Ice multiblocks, safe coil discount, migration aliases, assets, and source guards. */
public final class ThermalMachinesRulesTest {
    private ThermalMachinesRulesTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testMathRules();
        testPatterns();
        testMigrationRules();
        testAssetsAndLocalization(projectDir);
        testSourceGuards(projectDir);
        System.out.println("ThermalMachinesRulesTest passed.");
    }

    private static void testMathRules() {
        assertEquals(32_500, ThermalMachinesRules.calculateHeatCapacity(32_500, 2), "abyssal coil MV");
        assertEquals(114_814, ThermalMachinesRules.calculateHeatCapacity(114_514, 5), "periodicium coil IV");
        assertEquals(1_920_410, ThermalMachinesRules.calculateHeatCapacity(1_919_810, 8), "infinity coil UV");

        assertClose(1.0, ThermalMachinesRules.safeCoilEutMultiplier(0), 1e-9, "coil tier 0");
        assertClose(0.2, ThermalMachinesRules.safeCoilEutMultiplier(8), 1e-9, "coil tier 8 floor");
        assertClose(0.2, ThermalMachinesRules.safeCoilEutMultiplier(9), 1e-9, "coil tier 9 floor");
        assertClose(0.2, ThermalMachinesRules.safeCoilEutMultiplier(10), 1e-9, "coil tier 10 floor");

        assertEquals(18, ThermalMachinesRules.calculateFluidPerSecond(18.0, 120L), "blaze furnace MV");
        assertEquals(36, ThermalMachinesRules.calculateFluidPerSecond(36.0, 120L), "blaze smelter MV");
        assertEquals(72, ThermalMachinesRules.calculateFluidPerSecond(72.0, 120L), "cold ice freezer MV");

        assertEquals(256, ThermalMachinesRules.resolveMaxParallel(0), "baseline fixed 256");
        assertEquals(256, ThermalMachinesRules.resolveMaxParallel(64), "smaller hatch still keeps 256");
        assertEquals(1024, ThermalMachinesRules.resolveMaxParallel(1024), "larger parallel hatch upgrades");
        assertEquals(Integer.MAX_VALUE, ThermalMachinesRules.resolveMaxParallel(Integer.MAX_VALUE), "int max parallel");
    }

    private static void testPatterns() {
        Map<Character, Integer> bbf = countChars(ThermalMachinesRules.BLAZE_BLAST_FURNACE_AISLES, 5, 7, 5);
        assertEquals(1, bbf.getOrDefault('B', 0), "BBF controller");
        assertEquals(4, bbf.getOrDefault('E', 0), "BBF mufflers");

        Map<Character, Integer> bbs = countChars(ThermalMachinesRules.BLAZE_BLAST_SMELTER_AISLES, 9, 9, 9);
        assertEquals(1, bbs.getOrDefault('K', 0), "BBS controller");
        assertEquals(5, bbs.getOrDefault('I', 0), "BBS mufflers");

        Map<Character, Integer> cif = countChars(ThermalMachinesRules.COLD_ICE_FREEZER_AISLES, 7, 5, 5);
        assertEquals(1, cif.getOrDefault('B', 0), "CIF controller");
        assertEquals(2, cif.getOrDefault('I', 0), "CIF mufflers");
    }

    private static Map<Character, Integer> countChars(String[][] aisles, int depth, int height, int width) {
        assertEquals(depth, aisles.length, "depth");
        Map<Character, Integer> counts = new HashMap<>();
        for (int a = 0; a < aisles.length; a++) {
            assertEquals(height, aisles[a].length, "height aisle " + a);
            for (int r = 0; r < aisles[a].length; r++) {
                String row = aisles[a][r];
                assertEquals(width, row.length(), "width aisle " + a + " row " + r);
                for (int c = 0; c < row.length(); c++) {
                    counts.merge(row.charAt(c), 1, Integer::sum);
                }
            }
        }
        return counts;
    }

    private static void testMigrationRules() {
        assertEqualsStr("superflatcore:blaze_blast_furnace",
                String.valueOf(ThermalMachineMigration.replacement(new ResourceLocation("gtceu", "blaze_blast_furnace"))),
                "BBF migration");
        assertEqualsStr("superflatcore:blaze_blast_smelter",
                String.valueOf(ThermalMachineMigration.replacement(new ResourceLocation("gtceu", "blaze_blast_smelter"))),
                "BBS migration");
        assertEqualsStr("superflatcore:cold_ice_freezer",
                String.valueOf(ThermalMachineMigration.replacement(new ResourceLocation("gtceu", "cold_ice_freezer"))),
                "CIF migration");
        assertTrue(ThermalMachineMigration.replacement(new ResourceLocation("gtceu", "electric_blast_furnace")) == null,
                "unrelated GTCEu machine must not be remapped");
    }

    private static void testAssetsAndLocalization(Path projectDir) throws IOException {
        Path res = projectDir.resolve("src/main/resources");
        for (String name : List.of("blaze_blast_furnace", "blaze_blast_smelter", "cold_ice_freezer")) {
            for (String rel : List.of(
                    "assets/superflatcore/blockstates/" + name + ".json",
                    "assets/superflatcore/models/block/machine/" + name + ".json",
                    "assets/superflatcore/models/item/" + name + ".json")) {
                Path p = res.resolve(rel);
                assertTrue(Files.isRegularFile(p), "missing asset: " + rel);
                JsonElement parsed = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8));
                assertTrue(parsed.isJsonObject(), "invalid JSON: " + rel);
            }
            JsonObject blockstate = JsonParser.parseString(
                    Files.readString(res.resolve("assets/superflatcore/blockstates/" + name + ".json"),
                            StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals(24, blockstate.getAsJsonObject("variants").size(), name + " RotationState.ALL variants");
        }

        List<String> langKeys = List.of(
                "block.superflatcore.blaze_blast_furnace",
                "block.superflatcore.blaze_blast_smelter",
                "block.superflatcore.cold_ice_freezer",
                "superflatcore.multiblock.blaze_blast.heat_capacity",
                "superflatcore.multiblock.blaze_blast.missing_blaze",
                "superflatcore.multiblock.cold_ice_freezer.missing_ice",
                "superflatcore.large_void_miner_random",
                "gtceu.large_void_miner_random",
                "superflatcore.large_void_miner_targeted",
                "gtceu.large_void_miner_targeted",
                "recipe.superflatcore.large_void_miner.random_pool_info",
                "recipe.superflatcore.large_void_miner.drill_chance",
                "recipe.superflatcore.large_void_miner.drill_no_consume",
                "superflatcore.multiblock.large_void_miner.no_drill",
                "superflatcore.multiblock.large_void_miner.pool_status",
                "superflatcore.multiblock.large_void_miner.drill_chance",
                "message.superflatcore.tiab.machine_not_formed",
                "message.superflatcore.tiab.machine_not_working",
                "message.superflatcore.tiab.insufficient_time"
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
                projectDir.resolve("src/main/java/com/oritong/superflatcore/registry/SFThermalMachines.java"),
                StandardCharsets.UTF_8);
        String blazeSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/machine/BlazeThermalMultiblockMachine.java"),
                StandardCharsets.UTF_8);
        String iceSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/machine/ColdIceFreezerMachine.java"),
                StandardCharsets.UTF_8);

        assertTrue(!registrySrc.contains(".tooltips(") && !registrySrc.contains(".tooltipBuilder("),
                "SFThermalMachines must not add unsolicited tooltips");
        assertTrue(registrySrc.contains("PartAbility.INPUT_LASER") && registrySrc.contains("PartAbility.PARALLEL_HATCH"),
                "SFThermalMachines must support laser and parallel hatches");
        assertTrue(blazeSrc.contains("new ArrayList<>(1)"),
                "BlazeThermalMultiblockMachine must pass mutable list to handleRecipeInner");
        assertTrue(iceSrc.contains("new ArrayList<>(1)"),
                "ColdIceFreezerMachine must pass mutable list to handleRecipeInner");
    }

    private static void assertEquals(long expected, long actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + ": expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertEqualsStr(String expected, String actual, String message) {
        if (!expected.equals(actual)) {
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
