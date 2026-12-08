package com.oritong.superflatcore.machine;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/** Verifies GregTech running-duration accumulation/decay rules, opt-in wiring, Jade/UI hooks, and localization. */
public final class RunningDurationRulesTest {
    private RunningDurationRulesTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testAccumulationAndDecayMath();
        testConversionsFormattingAndBounds();
        testSourceWiringAndGuards(projectDir);
        testLocalizationAndVersion(projectDir);
        System.out.println("RunningDurationRulesTest passed.");
    }

    private static void testAccumulationAndDecayMath() {
        long ticks = 0L;
        for (int i = 0; i < 40; i++) {
            ticks = RunningDurationRules.stepTick(ticks, true, RunningDurationRules.UNBOUNDED);
        }
        assertEquals(40L, ticks, "40 working ticks gain +1/tick cleanly");

        // Decaying when not working drops by 5/tick down to 0 without going negative.
        assertEquals(35L, RunningDurationRules.stepTick(40L, false, RunningDurationRules.UNBOUNDED), "decay step 1");
        assertEquals(2L, RunningDurationRules.stepTick(7L, false, RunningDurationRules.UNBOUNDED), "decay partial 7->2");
        assertEquals(0L, RunningDurationRules.stepTick(2L, false, RunningDurationRules.UNBOUNDED), "decay partial 2->0");
        assertEquals(0L, RunningDurationRules.stepTick(0L, false, RunningDurationRules.UNBOUNDED), "decay floor at 0");
        assertEquals(0L, RunningDurationRules.stepTick(-10L, false, RunningDurationRules.UNBOUNDED), "negative clamped");

        // Bounded per-machine cap stops gain at cap and decays from cap cleanly.
        assertEquals(100L, RunningDurationRules.stepTick(99L, true, 100L), "bounded gain reaches cap");
        assertEquals(100L, RunningDurationRules.stepTick(100L, true, 100L), "bounded gain stays capped");
        assertEquals(95L, RunningDurationRules.stepTick(100L, false, 100L), "bounded decay drops from cap");

        // Overflow guard at Long.MAX_VALUE when unbounded.
        assertEquals(Long.MAX_VALUE, RunningDurationRules.stepTick(Long.MAX_VALUE, true, RunningDurationRules.UNBOUNDED),
                "overflow guard");

        // Custom rates override default +1/-5.
        assertEquals(14L, RunningDurationRules.stepTick(10L, true, 4L, 8L, 0L), "custom gain");
        assertEquals(2L, RunningDurationRules.stepTick(10L, false, 4L, 8L, 0L), "custom decay");
    }

    private static void testConversionsFormattingAndBounds() {
        assertEquals(0L, RunningDurationRules.clampTicks(-5L, 0L), "clamp negative unbounded");
        assertEquals(50L, RunningDurationRules.clampTicks(120L, 50L), "clamp positive cap");
        assertEquals(120L, RunningDurationRules.clampTicks(120L, -1L), "negative cap means unbounded");

        assertEquals(0.0D, RunningDurationRules.ticksToSeconds(-4L), "negative ticks seconds");
        assertEquals(1.5D, RunningDurationRules.ticksToSeconds(30L), "30 ticks = 1.5s");
        assertEquals(200L, RunningDurationRules.secondsToTicks(10.0D), "10s = 200 ticks");
        assertEquals(0L, RunningDurationRules.secondsToTicks(Double.NaN), "NaN seconds = 0");
        assertEquals(0L, RunningDurationRules.secondsToTicks(-3.0D), "negative seconds = 0");

        assertEquals("0.0", RunningDurationRules.formatSecondsText(0L), "format 0s");
        assertEquals("12.5", RunningDurationRules.formatSecondsText(250L), "format 250t");
        assertEquals(0.5D, RunningDurationRules.progressRatio(100L, 200L), "50% progress");
        assertEquals(1.0D, RunningDurationRules.progressRatio(300L, 200L), "clamped 100% progress");
        assertEquals(0.0D, RunningDurationRules.progressRatio(0L, 0L), "unbounded 0 progress");
    }

    private static void testSourceWiringAndGuards(Path projectDir) throws IOException {
        Path javaRoot = projectDir.resolve("src/main/java/com/oritong/superflatcore");
        String recipeLogicMixin = Files.readString(javaRoot.resolve("mixin/RecipeLogicMixin.java"), StandardCharsets.UTF_8);
        assertTrue(recipeLogicMixin.contains("implements IRunningDurationLogic"),
                "RecipeLogicMixin must implement IRunningDurationLogic");
        assertTrue(recipeLogicMixin.contains("@Persisted(key = \"superflatcoreRunningDuration\")")
                        && recipeLogicMixin.contains("@DescSynced"),
                "RecipeLogicMixin must persist and sync running duration");
        assertTrue(recipeLogicMixin.contains("method = \"onMachineLoad\"")
                        && recipeLogicMixin.contains("method = \"setStatus\""),
                "RecipeLogicMixin must manage runtime tick subscription on load and status changes");
        assertTrue(recipeLogicMixin.contains("RunningDurationAccess.isEnabled(host)"),
                "RecipeLogicMixin must only tick opted-in machines");
        assertTrue(recipeLogicMixin.contains("controller.isFormed()"),
                "Unformed multiblocks must decay as non-working");

        String multiMixin = Files.readString(
                javaRoot.resolve("mixin/WorkableElectricMultiblockMachineMixin.java"), StandardCharsets.UTF_8);
        assertTrue(multiMixin.contains("method = \"addDisplayText\"")
                        && multiMixin.contains("RunningDurationAccess.appendDisplayText"),
                "WorkableElectricMultiblockMachineMixin must append running duration display for opted-in machines");

        JsonObject mixinsJson = JsonParser.parseString(
                Files.readString(projectDir.resolve("src/main/resources/superflatcore.mixins.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        JsonArray commonMixins = mixinsJson.getAsJsonArray("mixins");
        boolean hasRecipeLogicMixin = false;
        boolean hasMultiblockMixin = false;
        for (JsonElement elem : commonMixins) {
            if ("RecipeLogicMixin".equals(elem.getAsString())) {
                hasRecipeLogicMixin = true;
            }
            if ("WorkableElectricMultiblockMachineMixin".equals(elem.getAsString())) {
                hasMultiblockMixin = true;
            }
        }
        assertTrue(hasRecipeLogicMixin && hasMultiblockMixin,
                "superflatcore.mixins.json must register both RecipeLogicMixin and WorkableElectricMultiblockMachineMixin");

        String modifiers = Files.readString(javaRoot.resolve("recipe/SFRecipeModifiers.java"), StandardCharsets.UTF_8);
        assertTrue(modifiers.contains("RUNNING_DURATION")
                        && modifiers.contains("runningDurationWithMaxTicks")
                        && modifiers.contains("runningDurationWithMaxSeconds")
                        && modifiers.contains("hasRunningDurationModifier"),
                "SFRecipeModifiers must expose running-duration modifier helpers");

        String kjsBridge = Files.readString(
                javaRoot.resolve("integration/kjs/GTRecipeModifiersBridge.java"), StandardCharsets.UTF_8);
        for (String symbol : List.of(
                "RUNNING_DURATION",
                "runningDurationWithMaxTicks",
                "runningDurationWithMaxSeconds",
                "getRunningDurationTicks",
                "getRunningDurationSeconds",
                "getRunningDurationProgress",
                "setRunningDurationTicks",
                "addRunningDurationTicks",
                "resetRunningDuration",
                "appendRunningDurationDisplay")) {
            assertTrue(kjsBridge.contains(symbol), "GTRecipeModifiersBridge missing " + symbol);
        }

        String jadePlugin = Files.readString(
                javaRoot.resolve("integration/jade/RunningDurationJadePlugin.java"), StandardCharsets.UTF_8);
        assertTrue(jadePlugin.contains("@WailaPlugin(SuperFlatCore.MODID)")
                        && jadePlugin.contains("MetaMachineBlockEntity.class")
                        && jadePlugin.contains("RunningDurationAccess.shouldDisplayNow"),
                "RunningDurationJadePlugin must render tooltips cleanly for opted-in machines");

        // Ensure existing machines that did not opt in remain unaffected.
        String collectorSrc = Files.readString(
                javaRoot.resolve("machine/PlanetaryOrbitalCollectorMachine.java"), StandardCharsets.UTF_8);
        assertTrue(!collectorSrc.contains("IRunningDurationMachine"),
                "Existing opt-out machines must not opt into running duration implicitly");
    }

    private static void testLocalizationAndVersion(Path projectDir) throws IOException {
        Path res = projectDir.resolve("src/main/resources");
        for (String langPath : List.of("assets/superflatcore/lang/zh_cn.json", "assets/superflatcore/lang/en_us.json")) {
            JsonObject lang = JsonParser.parseString(
                    Files.readString(res.resolve(langPath), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : Set.of(
                    RunningDurationAccess.DISPLAY_KEY,
                    RunningDurationAccess.DISPLAY_CAPPED_KEY,
                    "config.jade.plugin_superflatcore.running_duration",
                    "config.jade.plugin_superflatcore.running_duration_desc")) {
                assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(),
                        "Missing translation key " + key + " in " + langPath);
            }
        }

        String buildGradle = Files.readString(projectDir.resolve("build.gradle"), StandardCharsets.UTF_8);
        String modsToml = Files.readString(res.resolve("META-INF/mods.toml"), StandardCharsets.UTF_8);
        String readme = Files.readString(projectDir.resolve("README.md"), StandardCharsets.UTF_8);
        java.util.regex.Matcher bgVer = java.util.regex.Pattern.compile("version = '([^']+)'").matcher(buildGradle);
        assertTrue(bgVer.find(), "build.gradle must declare mod version");
        String version = bgVer.group(1);
        assertTrue(modsToml.contains("version=\"" + version + "\""), "mods.toml must match build.gradle version " + version);
        assertTrue(readme.contains("Current version: `" + version + "`"), "README.md must match build.gradle version " + version);
    }

    private static void assertEquals(long expected, long actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + ": expected [" + expected + "] but got [" + actual + "]");
        }
    }

    private static void assertEquals(double expected, double actual, String message) {
        if (Double.compare(expected, actual) != 0) {
            throw new AssertionError(message + ": expected [" + expected + "] but got [" + actual + "]");
        }
    }

    private static void assertEquals(String expected, String actual, String message) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError(message + ": expected [" + expected + "] but got [" + actual + "]");
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
