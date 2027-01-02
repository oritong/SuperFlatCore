package com.oritong.superflatcore.machine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Verifies Large Supercritical Steam Turbine rules, 5x5x14 pattern, assets, lang keys, and source guards. */
public final class LargeSupercriticalSteamTurbineRulesTest {
    private LargeSupercriticalSteamTurbineRulesTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testPowerAndHardCap();
        testEfficiencyAndWear();
        testPatternGeometry();
        testAssetsAndLocalization(projectDir);
        testSourceGuards(projectDir);
        System.out.println("LargeSupercriticalSteamTurbineRulesTest passed.");
    }

    private static void testPowerAndHardCap() {
        assertEquals(65_536L, LargeSupercriticalSteamTurbineRules.holderBasePowerEUt(5), "IV holder base");
        assertEquals(131_072L, LargeSupercriticalSteamTurbineRules.holderBasePowerEUt(6), "LuV holder base");
        assertEquals(262_144L, LargeSupercriticalSteamTurbineRules.holderBasePowerEUt(7), "ZPM holder base");
        assertEquals(524_288L, LargeSupercriticalSteamTurbineRules.holderBasePowerEUt(8), "UV holder base");

        double iv8 = 8.0 * LargeSupercriticalSteamTurbineRules.holderPowerContribution(5, 7000, 7000, 160);
        assertEquals(838_860L, (long) Math.floor(iv8), "8x IV TungstenSteel (160%)");
        double luv8 = 8.0 * LargeSupercriticalSteamTurbineRules.holderPowerContribution(6, 8000, 8000, 280);
        assertEquals(2_936_012L, (long) Math.floor(luv8), "8x LuV HSS-E (280%)");
        double uv8 = 8.0 * LargeSupercriticalSteamTurbineRules.holderPowerContribution(8, 10000, 10000, 400);
        assertEquals(16_777_216L, (long) Math.floor(uv8), "8x UV Neutronium (400%)");

        assertClose(iv8, LargeSupercriticalSteamTurbineRules.outputEUtFromRawFuelEu(1.0e12, iv8, 1.5),
                1e-6, "strict hard cap clamps huge steam input");
        assertClose(0.01 * iv8, LargeSupercriticalSteamTurbineRules.hardCapOutputEUt(0.0, iv8),
                1e-6, "cold-start 1% floor");
        double roundTrip = LargeSupercriticalSteamTurbineRules.outputEUtFromRawFuelEu(
                LargeSupercriticalSteamTurbineRules.rawFuelEuForOutput(500_000.0, 1.15), iv8, 1.15);
        assertClose(500_000.0, roundTrip, 1e-6, "fuel inverse round-trip");
    }

    private static void testEfficiencyAndWear() {
        assertClose(1.15, LargeSupercriticalSteamTurbineRules.effectiveEfficiency(1.0, true, 0), 1e-9, "full balance eff");
        assertClose(1.0, LargeSupercriticalSteamTurbineRules.effectiveEfficiency(1.0, false, 0), 1e-9, "unbalanced eff");
        assertClose(0.5, LargeSupercriticalSteamTurbineRules.calculateWearMultiplier(true, false), 1e-9, "balance dry wear");
        assertClose(0.5, LargeSupercriticalSteamTurbineRules.calculateWearMultiplier(false, true), 1e-9, "lube wear");
        assertClose(0.25, LargeSupercriticalSteamTurbineRules.calculateWearMultiplier(true, true), 1e-9, "balance + lube wear");
        assertClose(1.0, LargeSupercriticalSteamTurbineRules.calculateWearMultiplier(false, false), 1e-9, "dry normal wear");
    }

    private static void testPatternGeometry() {
        String[][] aisles = LargeSupercriticalSteamTurbineRules.PATTERN_AISLES;
        assertEquals(14, aisles.length, "depth");
        Map<Character, Integer> counts = new HashMap<>();
        for (int a = 0; a < aisles.length; a++) {
            assertEquals(5, aisles[a].length, "height aisle " + a);
            for (int r = 0; r < aisles[a].length; r++) {
                String row = aisles[a][r];
                assertEquals(5, row.length(), "width aisle " + a + " row " + r);
                for (int c = 0; c < row.length(); c++) {
                    counts.merge(row.charAt(c), 1, Integer::sum);
                }
            }
        }
        assertEquals(1, counts.getOrDefault('S', 0), "controller count");
        assertEquals(8, counts.getOrDefault('R', 0), "rotor holder count");
        assertEquals(9, counts.getOrDefault('Q', 0), "dynamo casing count");
    }

    private static void testAssetsAndLocalization(Path projectDir) throws IOException {
        Path res = projectDir.resolve("src/main/resources");
        List<String> jsonFiles = List.of(
                "assets/superflatcore/blockstates/large_supercritical_steam_turbine.json",
                "assets/superflatcore/models/block/machine/large_supercritical_steam_turbine.json",
                "assets/superflatcore/models/item/large_supercritical_steam_turbine.json"
        );
        for (String rel : jsonFiles) {
            Path p = res.resolve(rel);
            assertTrue(Files.isRegularFile(p), "missing resource: " + rel);
            JsonElement parsed = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8));
            assertTrue(parsed.isJsonObject(), "invalid JSON object: " + rel);
        }

        List<String> langKeys = List.of(
                "block.superflatcore.large_supercritical_steam_turbine",
                "superflatcore.multiblock.large_supercritical_steam_turbine.output",
                "superflatcore.multiblock.large_supercritical_steam_turbine.rotors",
                "superflatcore.multiblock.large_supercritical_steam_turbine.balance_active",
                "superflatcore.multiblock.large_supercritical_steam_turbine.efficiency",
                "superflatcore.multiblock.large_supercritical_steam_turbine.lubricant_active",
                "superflatcore.multiblock.large_supercritical_steam_turbine.lubricant_optional",
                "superflatcore.multiblock.large_supercritical_steam_turbine.steam_use",
                "superflatcore.multiblock.large_supercritical_steam_turbine.condensate_output",
                "superflatcore.multiblock.large_supercritical_steam_turbine.condensate_voiding",
                "superflatcore.multiblock.large_supercritical_steam_turbine.no_rotor",
                "superflatcore.multiblock.large_supercritical_steam_turbine.no_dynamo",
                "superflatcore.multiblock.large_supercritical_steam_turbine.energy_full",
                "superflatcore.multiblock.large_supercritical_steam_turbine.condensate_full",
                "superflatcore.multiblock.large_supercritical_steam_turbine.maintenance_broken"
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
        String machineSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/machine/LargeSupercriticalSteamTurbineMachine.java"),
                StandardCharsets.UTF_8);
        String registrySrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/registry/SFLargeSupercriticalTurbineMachines.java"),
                StandardCharsets.UTF_8);

        assertTrue(!registrySrc.contains("OUTPUT_LASER"),
                "SFLargeSupercriticalTurbineMachines must not allow laser output hatches");
        assertTrue(!registrySrc.contains(".tooltipBuilder(") && !registrySrc.contains(".tooltips("),
                "SFLargeSupercriticalTurbineMachines must not add unsolicited tooltips");
        assertTrue(!machineSrc.contains("isFrontFaceFree"),
                "LargeSupercriticalSteamTurbineMachine must skip rotor 3x3 clearance checks");
        assertTrue(machineSrc.contains("new ArrayList<>(1)"),
                "LargeSupercriticalSteamTurbineMachine must pass mutable list to handleRecipeInner");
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
