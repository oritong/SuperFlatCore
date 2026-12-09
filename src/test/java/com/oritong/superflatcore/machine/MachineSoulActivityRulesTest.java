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

/** Verifies GregTech Machine Soul Activity rules, opt-in wiring, Jade/UI hooks, and localization. */
public final class MachineSoulActivityRulesTest {
    private MachineSoulActivityRulesTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testAccumulationAndDecayMath();
        testConversionsFormattingAndBounds();
        testSourceWiringAndGuards(projectDir);
        testLocalizationAndVersion(projectDir);
        System.out.println("MachineSoulActivityRulesTest passed.");
    }

    private static void testAccumulationAndDecayMath() {
        long ticks = 0L;
        for (int i = 0; i < 40; i++) {
            ticks = MachineSoulActivityRules.stepTick(ticks, true, MachineSoulActivityRules.UNBOUNDED);
        }
        assertEquals(40L, ticks, "40 working ticks gain +1/tick cleanly");

        // Decaying when not working drops by 5/tick down to 0 without going negative.
        assertEquals(35L, MachineSoulActivityRules.stepTick(40L, false, MachineSoulActivityRules.UNBOUNDED),
                "decay step 1");
        assertEquals(2L, MachineSoulActivityRules.stepTick(7L, false, MachineSoulActivityRules.UNBOUNDED),
                "decay partial 7->2");
        assertEquals(0L, MachineSoulActivityRules.stepTick(2L, false, MachineSoulActivityRules.UNBOUNDED),
                "decay partial 2->0");
        assertEquals(0L, MachineSoulActivityRules.stepTick(0L, false, MachineSoulActivityRules.UNBOUNDED),
                "decay floor at 0");
        assertEquals(0L, MachineSoulActivityRules.stepTick(-10L, false, MachineSoulActivityRules.UNBOUNDED),
                "negative clamped");

        // Bounded per-machine cap stops gain at cap and decays from cap cleanly.
        assertEquals(100L, MachineSoulActivityRules.stepTick(99L, true, 100L), "bounded gain reaches cap");
        assertEquals(100L, MachineSoulActivityRules.stepTick(100L, true, 100L), "bounded gain stays capped");
        assertEquals(95L, MachineSoulActivityRules.stepTick(100L, false, 100L), "bounded decay drops from cap");

        // Overflow guard at Long.MAX_VALUE when unbounded.
        assertEquals(Long.MAX_VALUE,
                MachineSoulActivityRules.stepTick(Long.MAX_VALUE, true, MachineSoulActivityRules.UNBOUNDED),
                "overflow guard");

        // Custom rates override default +1/-5.
        assertEquals(14L, MachineSoulActivityRules.stepTick(10L, true, 4L, 8L, 0L), "custom gain");
        assertEquals(2L, MachineSoulActivityRules.stepTick(10L, false, 4L, 8L, 0L), "custom decay");
    }

    private static void testConversionsFormattingAndBounds() {
        assertEquals(0L, MachineSoulActivityRules.clampTicks(-5L, 0L), "clamp negative unbounded");
        assertEquals(50L, MachineSoulActivityRules.clampTicks(120L, 50L), "clamp positive cap");
        assertEquals(120L, MachineSoulActivityRules.clampTicks(120L, -1L), "negative cap means unbounded");

        assertEquals(0.0D, MachineSoulActivityRules.ticksToActivity(-4L), "negative ticks activity");
        assertEquals(1.5D, MachineSoulActivityRules.ticksToActivity(30L), "30 ticks = 1.5 activity");
        assertEquals(200L, MachineSoulActivityRules.activityToTicks(10.0D), "10.0 activity = 200 ticks");
        assertEquals(0L, MachineSoulActivityRules.activityToTicks(Double.NaN), "NaN activity = 0");
        assertEquals(0L, MachineSoulActivityRules.activityToTicks(-3.0D), "negative activity = 0");

        assertEquals("0.0", MachineSoulActivityRules.formatActivityText(0L), "format 0.0");
        assertEquals("12.5", MachineSoulActivityRules.formatActivityText(250L), "format 250t");
        assertEquals(0.5D, MachineSoulActivityRules.progressRatio(100L, 200L), "50% progress");
        assertEquals(1.0D, MachineSoulActivityRules.progressRatio(300L, 200L), "clamped 100% progress");
        assertEquals(0.0D, MachineSoulActivityRules.progressRatio(0L, 0L), "unbounded 0 progress");
    }

    private static void testSourceWiringAndGuards(Path projectDir) throws IOException {
        Path javaRoot = projectDir.resolve("src/main/java/com/oritong/superflatcore");
        String recipeLogicMixin = Files.readString(javaRoot.resolve("mixin/RecipeLogicMixin.java"), StandardCharsets.UTF_8);
        assertTrue(recipeLogicMixin.contains("implements IMachineSoulActivityLogic"),
                "RecipeLogicMixin must implement IMachineSoulActivityLogic");
        assertTrue(recipeLogicMixin.contains("@Persisted(key = \"superflatcoreRunningDuration\")")
                        && recipeLogicMixin.contains("@DescSynced"),
                "RecipeLogicMixin must preserve persisted NBT key and sync Machine Soul Activity");
        assertTrue(recipeLogicMixin.contains("method = \"onMachineLoad\"")
                        && recipeLogicMixin.contains("method = \"setStatus\""),
                "RecipeLogicMixin must manage activity tick subscription on load and status changes");
        assertTrue(recipeLogicMixin.contains("MachineSoulActivityAccess.isEnabled(host)"),
                "RecipeLogicMixin must only tick opted-in machines");
        assertTrue(recipeLogicMixin.contains("controller.isFormed()"),
                "Unformed multiblocks must decay as non-working");

        String multiMixin = Files.readString(
                javaRoot.resolve("mixin/WorkableElectricMultiblockMachineMixin.java"), StandardCharsets.UTF_8);
        assertTrue(multiMixin.contains("method = \"addDisplayText\"")
                        && multiMixin.contains("MachineSoulActivityAccess.appendDisplayText"),
                "WorkableElectricMultiblockMachineMixin must append Machine Soul Activity display for opted-in machines");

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
        assertTrue(modifiers.contains("MACHINE_SOUL_ACTIVITY")
                        && modifiers.contains("machineSoulActivityWithMaxTicks")
                        && modifiers.contains("machineSoulActivityWithMaxValue")
                        && modifiers.contains("hasMachineSoulActivityModifier"),
                "SFRecipeModifiers must expose Machine Soul Activity modifier helpers");

        String kjsBridge = Files.readString(
                javaRoot.resolve("integration/kjs/GTRecipeModifiersBridge.java"), StandardCharsets.UTF_8);
        for (String symbol : List.of(
                "MACHINE_SOUL_ACTIVITY",
                "machineSoulActivityWithMaxTicks",
                "machineSoulActivityWithMaxValue",
                "getMachineSoulActivityTicks",
                "getMachineSoulActivity",
                "getMachineSoulActivityProgress",
                "setMachineSoulActivityTicks",
                "addMachineSoulActivityTicks",
                "resetMachineSoulActivity",
                "appendMachineSoulActivityDisplay")) {
            assertTrue(kjsBridge.contains(symbol), "GTRecipeModifiersBridge missing " + symbol);
        }

        String jadePlugin = Files.readString(
                javaRoot.resolve("integration/jade/MachineSoulActivityJadePlugin.java"), StandardCharsets.UTF_8);
        assertTrue(jadePlugin.contains("@WailaPlugin(SuperFlatCore.MODID)")
                        && jadePlugin.contains("MetaMachineBlockEntity.class")
                        && jadePlugin.contains("MachineSoulActivityAccess.shouldDisplayNow"),
                "MachineSoulActivityJadePlugin must render tooltips cleanly for opted-in machines");

        // Ensure existing opt-out machines remain unaffected.
        String collectorSrc = Files.readString(
                javaRoot.resolve("machine/PlanetaryOrbitalCollectorMachine.java"), StandardCharsets.UTF_8);
        assertTrue(!collectorSrc.contains("IMachineSoulActivityMachine"),
                "Existing opt-out machines must not opt into Machine Soul Activity implicitly");
    }

    private static void testLocalizationAndVersion(Path projectDir) throws IOException {
        Path res = projectDir.resolve("src/main/resources");
        JsonObject zh = JsonParser.parseString(
                Files.readString(res.resolve("assets/superflatcore/lang/zh_cn.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("机魂活跃度：%s", zh.get(MachineSoulActivityAccess.DISPLAY_KEY).getAsString(), "zh activity label");
        assertEquals("机魂活跃度：%s / %s",
                zh.get(MachineSoulActivityAccess.DISPLAY_CAPPED_KEY).getAsString(), "zh capped activity label");
        assertTrue(!zh.get(MachineSoulActivityAccess.DISPLAY_KEY).getAsString().contains("秒"),
                "zh activity label must not show seconds unit");
        assertTrue(!zh.has("superflatcore.machine.running_duration"),
                "legacy running_duration key should be removed");

        for (String langPath : List.of("assets/superflatcore/lang/zh_cn.json", "assets/superflatcore/lang/en_us.json")) {
            JsonObject lang = JsonParser.parseString(
                    Files.readString(res.resolve(langPath), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : Set.of(
                    MachineSoulActivityAccess.DISPLAY_KEY,
                    MachineSoulActivityAccess.DISPLAY_CAPPED_KEY,
                    "config.jade.plugin_superflatcore.machine_soul_activity",
                    "config.jade.plugin_superflatcore.machine_soul_activity_desc")) {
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
