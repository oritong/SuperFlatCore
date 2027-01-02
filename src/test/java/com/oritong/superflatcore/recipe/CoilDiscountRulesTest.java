package com.oritong.superflatcore.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Verifies safe coil EU/t discount floor rules and confirms migrated thermal multiblocks stay removed. */
public final class CoilDiscountRulesTest {
    private CoilDiscountRulesTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testCoilDiscountFloor();
        testSourceGuards(projectDir);
        System.out.println("CoilDiscountRulesTest passed.");
    }

    private static void testCoilDiscountFloor() {
        assertClose(1.0, CoilDiscountRules.safeCoilEutMultiplier(-1), 1e-9, "negative coil tier");
        assertClose(1.0, CoilDiscountRules.safeCoilEutMultiplier(0), 1e-9, "coil tier 0");
        assertClose(0.9, CoilDiscountRules.safeCoilEutMultiplier(1), 1e-9, "coil tier 1");
        assertClose(0.3, CoilDiscountRules.safeCoilEutMultiplier(7), 1e-9, "coil tier 7");
        assertClose(0.2, CoilDiscountRules.safeCoilEutMultiplier(8), 1e-9, "coil tier 8 floor");
        assertClose(0.2, CoilDiscountRules.safeCoilEutMultiplier(9), 1e-9, "coil tier 9 floor");
        assertClose(0.2, CoilDiscountRules.safeCoilEutMultiplier(10), 1e-9, "coil tier 10 floor");
        assertClose(0.2, CoilDiscountRules.safeCoilEutMultiplier(100), 1e-9, "coil tier 100 floor");
    }

    private static void testSourceGuards(Path projectDir) throws IOException {
        String modifiersSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/recipe/SFRecipeModifiers.java"),
                StandardCharsets.UTF_8);
        assertTrue(modifiersSrc.contains("COIL_EUT_DISCOUNT"),
                "SFRecipeModifiers must keep COIL_EUT_DISCOUNT");
        assertTrue(modifiersSrc.contains("CoilDiscountRules"),
                "SFRecipeModifiers must delegate to CoilDiscountRules");
        assertTrue(!modifiersSrc.contains("ThermalMachinesRules"),
                "SFRecipeModifiers must not reference ThermalMachinesRules");

        String mainSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/SuperFlatCore.java"),
                StandardCharsets.UTF_8);
        assertTrue(!mainSrc.contains("SFThermalMachines"),
                "SuperFlatCore must not reference SFThermalMachines");

        Path res = projectDir.resolve("src/main/resources");
        List<String> removedKeys = List.of(
                "block.superflatcore.blaze_blast_furnace",
                "block.superflatcore.blaze_blast_smelter",
                "block.superflatcore.cold_ice_freezer"
        );
        for (String langFile : List.of("assets/superflatcore/lang/zh_cn.json", "assets/superflatcore/lang/en_us.json")) {
            JsonObject lang = JsonParser.parseString(
                    Files.readString(res.resolve(langFile), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : removedKeys) {
                assertTrue(!lang.has(key), "removed thermal lang key " + key + " still present in " + langFile);
            }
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
