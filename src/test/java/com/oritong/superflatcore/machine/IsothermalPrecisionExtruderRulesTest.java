package com.oritong.superflatcore.machine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.zip.ZipFile;

/**
 * Verifies Isothermal Precision Extruder pattern geometry, speed/duration math,
 * steam-floor maintenance rules, source wiring, and block/item model assets.
 */
public final class IsothermalPrecisionExtruderRulesTest {
    private static final Set<Character> EXPECTED_SYMBOLS = Set.of(
            ' ', '@', 'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H',
            'I', 'J', 'L', 'M', 'N', 'O', 'P', 'Q', 'R', 'S', 'T');

    private IsothermalPrecisionExtruderRulesTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testPatternGeometryAndSymbols();
        testSpeedAndDurationScaling();
        testSteamFloorDecaySimulation();
        testSourceWiringAndGuards(projectDir);
        testAssetsAndJarTextures(projectDir);
        System.out.println("IsothermalPrecisionExtruderRulesTest passed.");
    }

    private static void testPatternGeometryAndSymbols() {
        String[][] aisles = IsothermalPrecisionExtruderRules.PATTERN_AISLES;
        assertEquals(25, aisles.length, "aisle count");
        assertEquals("AAAAAAAAAAAAAAA", aisles[0][0], "aisle 0 base");
        assertEquals(" OFQQFO JJGLGJJ", aisles[20][2], "aisle 20 layer 2");
        assertEquals(" OFSSFO  G   G ", aisles[21][4], "aisle 21 layer 4");
        assertEquals("        IIIII@M", aisles[24][1], "aisle 24 controller layer");

        int controllerCount = 0;
        int mCount = 0;
        int ctrlAisle = -1;
        int ctrlLayer = -1;
        int ctrlCol = -1;
        Set<Character> seenSymbols = new HashSet<>();

        for (int a = 0; a < aisles.length; a++) {
            assertEquals(11, aisles[a].length, "layer count in aisle " + a);
            for (int l = 0; l < aisles[a].length; l++) {
                String row = aisles[a][l];
                assertEquals(15, row.length(), "col count at aisle=" + a + ", layer=" + l);
                for (int c = 0; c < row.length(); c++) {
                    char ch = row.charAt(c);
                    seenSymbols.add(ch);
                    assertTrue(EXPECTED_SYMBOLS.contains(ch), "Unexpected pattern symbol '" + ch + "'");
                    if (ch == '@') {
                        controllerCount++;
                        ctrlAisle = a;
                        ctrlLayer = l;
                        ctrlCol = c;
                    } else if (ch == 'M') {
                        mCount++;
                    }
                }
            }
        }

        assertEquals(EXPECTED_SYMBOLS, seenSymbols, "all expected pattern symbols should appear");
        assertEquals(1, controllerCount, "controller count");
        assertEquals(24, ctrlAisle, "controller aisle index");
        assertEquals(1, ctrlLayer, "controller layer index");
        assertEquals(13, ctrlCol, "controller col index");
        assertEquals(6, mCount, "computer casing / hatch count M");
    }

    private static void testSpeedAndDurationScaling() {
        assertEquals(800L, IsothermalPrecisionExtruderRules.STEAM_FLOOR_TICKS, "40.0 floor = 800 ticks");
        assertEquals(2400L, IsothermalPrecisionExtruderRules.MAX_ACTIVITY_TICKS, "120.0 cap = 2400 ticks");

        assertClose(1.0D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(-20L), "negative ticks -> 1.0x");
        assertClose(1.0D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(0L), "0 ticks -> 1.0x");
        assertClose(1.5D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(400L), "20.0 -> 1.5x");
        assertClose(2.0D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(800L), "40.0 -> 2.0x");
        assertClose(3.0D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(1600L), "80.0 -> 3.0x");
        assertClose(4.0D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(2400L), "120.0 -> 4.0x");
        assertClose(4.0D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(9999L), "clamped above 120.0 -> 4.0x");

        assertClose(2.0D, IsothermalPrecisionExtruderRules.calculateDurationMultiplier(0L), "0 ticks -> 2.0x duration");
        assertClose(1.0D, IsothermalPrecisionExtruderRules.calculateDurationMultiplier(800L), "800 ticks -> 1.0x duration");
        assertClose(0.5D, IsothermalPrecisionExtruderRules.calculateDurationMultiplier(2400L), "2400 ticks -> 0.5x duration");

        assertEquals(200, IsothermalPrecisionExtruderRules.scaleDuration(100, 0L), "100t at 0.0 -> 200t");
        assertEquals(100, IsothermalPrecisionExtruderRules.scaleDuration(100, 800L), "100t at 40.0 -> 100t");
        assertEquals(50, IsothermalPrecisionExtruderRules.scaleDuration(100, 2400L), "100t at 120.0 -> 50t");
        assertEquals(2, IsothermalPrecisionExtruderRules.scaleDuration(1, 0L), "1t at 0.0 -> 2t");
        assertEquals(1, IsothermalPrecisionExtruderRules.scaleDuration(1, 2400L), "1t at 120.0 clamps >= 1t");
        assertEquals(1, IsothermalPrecisionExtruderRules.scaleDuration(0, 0L), "0t clamps >= 1t");

        assertEquals("1.00x", IsothermalPrecisionExtruderRules.formatSpeedMultiplier(0L), "speed format 0");
        assertEquals("2.00x", IsothermalPrecisionExtruderRules.formatSpeedMultiplier(800L), "speed format 800");
        assertEquals("4.00x", IsothermalPrecisionExtruderRules.formatSpeedMultiplier(2400L), "speed format 2400");
        assertEquals("2.00x", IsothermalPrecisionExtruderRules.formatDurationMultiplier(0L), "dur format 0");
        assertEquals("1.00x", IsothermalPrecisionExtruderRules.formatDurationMultiplier(800L), "dur format 800");
        assertEquals("0.50x", IsothermalPrecisionExtruderRules.formatDurationMultiplier(2400L), "dur format 2400");
    }

    private static void testSteamFloorDecaySimulation() {
        assertEquals(100, IsothermalPrecisionExtruderRules.STEAM_CONSUMPTION_PER_TICK,
                "steam hold consumes 2 B/s = 100 mB/t");
        long normalDecay = MachineSoulActivityRules.DEFAULT_DECAY_PER_TICK;

        // Before reaching 2.0x (800 ticks): never needs steam, decays normally to 0.
        assertTrue(!IsothermalPrecisionExtruderRules.hasReachedSteamFloor(799L), "799 < floor");
        assertTrue(!IsothermalPrecisionExtruderRules.needsSteamToMaintainFloor(799L, normalDecay), "799 no steam");
        assertEquals(normalDecay, IsothermalPrecisionExtruderRules.calculateDecayPerTick(799L, normalDecay, true),
                "799 ignores steam");

        // Cooling from 4.0x (2400) down to 2.0x (800): no steam consumed above 805.
        assertTrue(IsothermalPrecisionExtruderRules.hasReachedSteamFloor(805L), "805 >= floor");
        assertTrue(!IsothermalPrecisionExtruderRules.needsSteamToMaintainFloor(805L, normalDecay),
                "805 decays to 800 without steam");
        assertEquals(normalDecay, IsothermalPrecisionExtruderRules.calculateDecayPerTick(805L, normalDecay, true),
                "805 full decay");

        // Partial overshoot near floor (e.g. 803) clamps smoothly to exactly 800 when steam is present.
        assertTrue(IsothermalPrecisionExtruderRules.needsSteamToMaintainFloor(803L, normalDecay), "803 needs steam");
        assertEquals(3L, IsothermalPrecisionExtruderRules.calculateDecayPerTick(803L, normalDecay, true),
                "803 clamps to 800");

        // Multi-tick decay simulation with steam supplied holds at 800.
        long ticks = 820L;
        for (int i = 0; i < 20; i++) {
            long decay = IsothermalPrecisionExtruderRules.calculateDecayPerTick(ticks, normalDecay, true);
            ticks = MachineSoulActivityRules.stepTick(
                    ticks, false, MachineSoulActivityRules.DEFAULT_GAIN_PER_TICK, decay,
                    IsothermalPrecisionExtruderRules.MAX_ACTIVITY_TICKS);
        }
        assertEquals(800L, ticks, "steam holds activity at 800");

        // Once steam is removed, activity decays normally below 800 and reaches 0.
        long decayNoSteam = IsothermalPrecisionExtruderRules.calculateDecayPerTick(ticks, normalDecay, false);
        assertEquals(normalDecay, decayNoSteam, "no steam -> normal decay");
        ticks = MachineSoulActivityRules.stepTick(
                ticks, false, MachineSoulActivityRules.DEFAULT_GAIN_PER_TICK, decayNoSteam,
                IsothermalPrecisionExtruderRules.MAX_ACTIVITY_TICKS);
        assertEquals(795L, ticks, "800 drops to 795 without steam");

        // Even if steam returns at 795, it cannot re-lock the 800 floor without working back up.
        assertEquals(normalDecay, IsothermalPrecisionExtruderRules.calculateDecayPerTick(ticks, normalDecay, true),
                "795 stays unlocked from floor");
    }

    private static void testSourceWiringAndGuards(Path projectDir) throws IOException {
        Path javaRoot = projectDir.resolve("src/main/java/com/oritong/superflatcore");
        String registrySrc = Files.readString(
                javaRoot.resolve("registry/SFIsothermalExtruderMachines.java"), StandardCharsets.UTF_8);
        assertTrue(registrySrc.contains(".multiblock(\"isothermal_precision_extruder\", IsothermalPrecisionExtruderMachine::new)"),
                "Must register isothermal_precision_extruder");
        assertTrue(registrySrc.contains(".langValue(\"Isothermal Precision Extruder\")"),
                "Must set English langValue");
        assertTrue(registrySrc.contains("RotationState.NON_Y_AXIS"),
                "Must use NON_Y_AXIS rotation");
        assertTrue(registrySrc.contains("GTRecipeTypes.EXTRUDER_RECIPES"),
                "Must proxy GTRecipeTypes.EXTRUDER_RECIPES");
        assertTrue(registrySrc.contains("SFRecipeModifiers.MULTIPLERECIPE")
                        && registrySrc.contains("GTRecipeModifiers.PARALLEL_HATCH")
                        && registrySrc.contains("IsothermalPrecisionExtruderMachine::durationModifier")
                        && registrySrc.contains("GTRecipeModifiers.OC_NON_PERFECT_SUBTICK")
                        && registrySrc.contains("GTRecipeModifiers.BATCH_MODE"),
                "Must configure cross-recipe parallel, parallel hatch, duration, subtick overclock, and batch mode modifiers");
        assertTrue(registrySrc.contains(".alwaysTryModifyRecipe(true)"),
                "Must re-evaluate modifiers across consecutive cycles");
        assertTrue(registrySrc.contains("PartAbility.IMPORT_FLUIDS).setMaxGlobalLimited(1)"),
                "I must allow at most 1 fluid input hatch");
        assertTrue(registrySrc.contains("PartAbility.INPUT_ENERGY)"),
                "M must allow energy input hatch");
        assertTrue(registrySrc.contains("new ResourceLocation(\"mekanism\", \"teleporter_frame\")"),
                "F must reference mekanism:teleporter_frame");
        assertTrue(!registrySrc.contains(".tooltips(") && !registrySrc.contains("tooltipBuilder"),
                "Must not add unsolicited item tooltips");

        String machineSrc = Files.readString(
                javaRoot.resolve("machine/IsothermalPrecisionExtruderMachine.java"), StandardCharsets.UTF_8);
        assertTrue(machineSrc.contains("implements IMachineSoulActivityMachine"),
                "Machine must implement IMachineSoulActivityMachine");
        assertTrue(machineSrc.contains("GTMaterials.Steam"),
                "Machine must consume GTMaterials.Steam for floor maintenance");
        assertTrue(machineSrc.contains("getMachineSoulActivityDecayPerTick()"),
                "Machine must override getMachineSoulActivityDecayPerTick");
    }

    private static void testAssetsAndJarTextures(Path projectDir) throws IOException {
        Path res = projectDir.resolve("src/main/resources");
        Path blockstate = res.resolve("assets/superflatcore/blockstates/isothermal_precision_extruder.json");
        Path blockModel = res.resolve("assets/superflatcore/models/block/machine/isothermal_precision_extruder.json");
        Path itemModel = res.resolve("assets/superflatcore/models/item/isothermal_precision_extruder.json");

        assertTrue(Files.isRegularFile(blockstate), "missing blockstate json");
        assertTrue(Files.isRegularFile(blockModel), "missing block model json");
        assertTrue(Files.isRegularFile(itemModel), "missing item model json");

        JsonObject bsJson = JsonParser.parseString(Files.readString(blockstate, StandardCharsets.UTF_8))
                .getAsJsonObject();
        JsonObject variants = bsJson.getAsJsonObject("variants");
        for (String dir : List.of("north", "south", "east", "west")) {
            assertTrue(variants.has("facing=" + dir), "missing blockstate variant facing=" + dir);
        }

        JsonObject bmJson = JsonParser.parseString(Files.readString(blockModel, StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("superflatcore:isothermal_precision_extruder",
                bmJson.get("machine").getAsString(), "machine id in block model");
        assertEquals("gtceu:machine", bmJson.get("loader").getAsString(), "gtceu:machine loader");
        JsonObject modelVariants = bmJson.getAsJsonObject("variants");
        assertEquals(8, modelVariants.size(), "expected all 8 machine state variants");

        Path gtceuJar = projectDir.resolve("local_maven/com/gregtechceu/gtceu/7.5.3/gtceu-7.5.3.jar");
        assertTrue(Files.isRegularFile(gtceuJar), "gtceu jar missing at " + gtceuJar);
        try (ZipFile zip = new ZipFile(gtceuJar.toFile())) {
            for (Map.Entry<String, JsonElement> entry : modelVariants.entrySet()) {
                JsonObject textures = entry.getValue().getAsJsonObject()
                        .getAsJsonObject("model").getAsJsonObject("textures");
                for (Map.Entry<String, JsonElement> tex : textures.entrySet()) {
                    String val = tex.getValue().getAsString();
                    if (val.startsWith("gtceu:")) {
                        String path = "assets/gtceu/textures/" + val.substring("gtceu:".length()) + ".png";
                        assertTrue(zip.getEntry(path) != null,
                                "missing GTCEu texture in jar: " + path + " (variant " + entry.getKey() + ")");
                    }
                }
            }
        }

        JsonObject imJson = JsonParser.parseString(Files.readString(itemModel, StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("superflatcore:block/machine/isothermal_precision_extruder",
                imJson.get("parent").getAsString(), "item model parent");
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + ": expected [" + expected + "] but got [" + actual + "]");
        }
    }

    private static void assertEquals(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + ": expected [" + expected + "] but got [" + actual + "]");
        }
    }

    private static void assertEquals(long expected, long actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + ": expected [" + expected + "] but got [" + actual + "]");
        }
    }

    private static void assertClose(double expected, double actual, String message) {
        if (Math.abs(expected - actual) > 1e-9D) {
            throw new AssertionError(message + ": expected [" + expected + "] but got [" + actual + "]");
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
