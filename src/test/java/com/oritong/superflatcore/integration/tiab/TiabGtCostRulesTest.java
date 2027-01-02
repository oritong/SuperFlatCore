package com.oritong.superflatcore.integration.tiab;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Verifies TIAB GT machine tier-cost scaling rules and mixin registration. */
public final class TiabGtCostRulesTest {
    private TiabGtCostRulesTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        double[] defaults = {1.0, 1.0, 1.0, 1.5, 2.0, 3.0, 5.0, 8.0, 12.0};
        double aboveUv = 16.0;

        assertEquals(0, TiabGtCostRules.resolveEffectiveTier(-1, 0), "min clamp tier");
        assertEquals(5, TiabGtCostRules.resolveEffectiveTier(4, 5), "highest tier wins");
        assertEquals(6, TiabGtCostRules.resolveEffectiveTier(6, 5), "machine tier wins");

        assertClose(1.0, TiabGtCostRules.multiplierForTier(0, defaults, aboveUv), 1e-9, "ULV");
        assertClose(1.0, TiabGtCostRules.multiplierForTier(1, defaults, aboveUv), 1e-9, "LV");
        assertClose(1.0, TiabGtCostRules.multiplierForTier(2, defaults, aboveUv), 1e-9, "MV");
        assertClose(1.5, TiabGtCostRules.multiplierForTier(3, defaults, aboveUv), 1e-9, "HV");
        assertClose(2.0, TiabGtCostRules.multiplierForTier(4, defaults, aboveUv), 1e-9, "EV");
        assertClose(3.0, TiabGtCostRules.multiplierForTier(5, defaults, aboveUv), 1e-9, "IV");
        assertClose(5.0, TiabGtCostRules.multiplierForTier(6, defaults, aboveUv), 1e-9, "LuV");
        assertClose(8.0, TiabGtCostRules.multiplierForTier(7, defaults, aboveUv), 1e-9, "ZPM");
        assertClose(12.0, TiabGtCostRules.multiplierForTier(8, defaults, aboveUv), 1e-9, "UV");
        assertClose(16.0, TiabGtCostRules.multiplierForTier(9, defaults, aboveUv), 1e-9, "UHV");
        assertClose(16.0, TiabGtCostRules.multiplierForTier(14, defaults, aboveUv), 1e-9, "MAX");
        assertClose(0.1, TiabGtCostRules.multiplierForTier(2, new double[]{0.0, 0.0, 0.01}, aboveUv), 1e-9, "floor");

        assertEquals(600, TiabGtCostRules.scaleEnergyCost(600, 1.0), "1x cost");
        assertEquals(900, TiabGtCostRules.scaleEnergyCost(600, 1.5), "1.5x cost");
        assertEquals(1800, TiabGtCostRules.scaleEnergyCost(600, 3.0), "3x IV cost");
        assertEquals(7200, TiabGtCostRules.scaleEnergyCost(600, 12.0), "12x UV cost");
        assertEquals(Integer.MAX_VALUE, TiabGtCostRules.scaleEnergyCost(Integer.MAX_VALUE, 12.0), "overflow clamp");
        assertEquals(0, TiabGtCostRules.scaleEnergyCost(0, 12.0), "zero stays zero");

        String mixinsJson = Files.readString(
                projectDir.resolve("src/main/resources/superflatcore.mixins.json"), StandardCharsets.UTF_8);
        assertTrue(mixinsJson.contains("\"TiabGtCostMixin\""),
                "superflatcore.mixins.json must register TiabGtCostMixin");

        Path res = projectDir.resolve("src/main/resources");
        List<String> langKeys = List.of(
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
        System.out.println("TiabGtCostRulesTest passed.");
    }

    private static void assertEquals(int expected, int actual, String message) {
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
