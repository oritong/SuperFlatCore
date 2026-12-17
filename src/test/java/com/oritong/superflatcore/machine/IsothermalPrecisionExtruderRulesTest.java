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
 * Verifies Warp Multiphase Extrusion Factory pattern geometry, duration/energy/coil math,
 * extra glass fluid selection rules, source wiring, localization, and block/item model assets.
 */
public final class IsothermalPrecisionExtruderRulesTest {
    private static final Set<Character> EXPECTED_SYMBOLS = Set.of(
            ' ', '@', 'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H',
            'I', 'J', 'L', 'M', 'N', 'O', 'P', 'Q', 'R', 'S', 'T');

    private IsothermalPrecisionExtruderRulesTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testPatternGeometryAndSymbols();
        testSpeedDurationAndEnergyScaling();
        testCoilGainAndGlassSelection();
        testSourceWiringAndGuards(projectDir);
        testAssetsAndLocalization(projectDir);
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

    private static void testSpeedDurationAndEnergyScaling() {
        assertEquals(2400L, IsothermalPrecisionExtruderRules.MAX_ACTIVITY_TICKS, "120.0 cap = 2400 ticks");

        assertClose(1.0D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(-20L), "negative ticks -> 1.0x");
        assertClose(1.0D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(0L), "0 ticks -> 1.0x");
        assertClose(1.5D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(400L), "20.0 -> 1.5x");
        assertClose(2.0D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(800L), "40.0 -> 2.0x");
        assertClose(3.0D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(1600L), "80.0 -> 3.0x");
        assertClose(4.0D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(2400L), "120.0 -> 4.0x");
        assertClose(4.0D, IsothermalPrecisionExtruderRules.calculateSpeedMultiplier(9999L), "clamped above 120.0 -> 4.0x");

        assertClose(1.35D, IsothermalPrecisionExtruderRules.calculateDurationMultiplier(0L), "0 ticks -> 1.35x duration");
        assertClose(0.675D, IsothermalPrecisionExtruderRules.calculateDurationMultiplier(800L), "800 ticks -> 0.675x duration");
        assertClose(0.3375D, IsothermalPrecisionExtruderRules.calculateDurationMultiplier(2400L), "2400 ticks -> 0.3375x duration");

        assertEquals(135, IsothermalPrecisionExtruderRules.scaleDuration(100, 0L), "100t at 0.0 -> 135t");
        assertEquals(68, IsothermalPrecisionExtruderRules.scaleDuration(100, 800L), "100t at 40.0 -> 68t");
        assertEquals(34, IsothermalPrecisionExtruderRules.scaleDuration(100, 2400L), "100t at 120.0 -> 34t");
        assertEquals(1, IsothermalPrecisionExtruderRules.scaleDuration(1, 0L), "1t at 0.0 -> 1t");
        assertEquals(1, IsothermalPrecisionExtruderRules.scaleDuration(1, 2400L), "1t at 120.0 clamps >= 1t");
        assertEquals(1, IsothermalPrecisionExtruderRules.scaleDuration(0, 0L), "0t clamps >= 1t");

        assertEquals("1.00x", IsothermalPrecisionExtruderRules.formatSpeedMultiplier(0L), "speed format 0");
        assertEquals("2.00x", IsothermalPrecisionExtruderRules.formatSpeedMultiplier(800L), "speed format 800");
        assertEquals("4.00x", IsothermalPrecisionExtruderRules.formatSpeedMultiplier(2400L), "speed format 2400");
        assertEquals("1.35x", IsothermalPrecisionExtruderRules.formatDurationMultiplier(0L), "dur format 0");
        assertEquals("0.68x", IsothermalPrecisionExtruderRules.formatDurationMultiplier(800L), "dur format 800");
        assertEquals("0.34x", IsothermalPrecisionExtruderRules.formatDurationMultiplier(2400L), "dur format 2400");

        assertEquals(0L, IsothermalPrecisionExtruderRules.scaleBaseVoltage(0L), "0 EU/t stays 0");
        assertEquals(-5L, IsothermalPrecisionExtruderRules.scaleBaseVoltage(-5L), "negative EU/t unchanged");
        assertEquals(1L, IsothermalPrecisionExtruderRules.scaleBaseVoltage(1L), "1 EU/t clamps >= 1");
        assertEquals(2L, IsothermalPrecisionExtruderRules.scaleBaseVoltage(2L), "2 EU/t -> 2");
        assertEquals(3L, IsothermalPrecisionExtruderRules.scaleBaseVoltage(4L), "4 EU/t -> 3");
        assertEquals(24L, IsothermalPrecisionExtruderRules.scaleBaseVoltage(30L), "30 EU/t -> 24");
        assertEquals(96L, IsothermalPrecisionExtruderRules.scaleBaseVoltage(120L), "120 EU/t -> 96");
        assertEquals(384L, IsothermalPrecisionExtruderRules.scaleBaseVoltage(480L), "480 EU/t -> 384");
        assertEquals(1536L, IsothermalPrecisionExtruderRules.scaleBaseVoltage(1920L), "1920 EU/t -> 1536");
        assertTrue(IsothermalPrecisionExtruderRules.scaleBaseVoltage(Long.MAX_VALUE) > 0L,
                "Long.MAX_VALUE voltage scaling must not overflow");
    }

    private static void testCoilGainAndGlassSelection() {
        assertEquals(1L, IsothermalPrecisionExtruderRules.calculateActivityGainPerTick(-3), "negative tier clamps to 1");
        assertEquals(1L, IsothermalPrecisionExtruderRules.calculateActivityGainPerTick(0), "tier 0 -> +1/t");
        assertEquals(2L, IsothermalPrecisionExtruderRules.calculateActivityGainPerTick(1), "tier 1 -> +2/t");
        assertEquals(6L, IsothermalPrecisionExtruderRules.calculateActivityGainPerTick(5), "tier 5 -> +6/t");
        assertEquals(11L, IsothermalPrecisionExtruderRules.calculateActivityGainPerTick(10), "tier 10 -> +11/t");
        for (int tier = 0; tier < 10; tier++) {
            assertTrue(IsothermalPrecisionExtruderRules.calculateActivityGainPerTick(tier + 1)
                            > IsothermalPrecisionExtruderRules.calculateActivityGainPerTick(tier),
                    "Chaos gain must strictly increase with coil tier " + tier);
        }

        assertEquals(6, IsothermalPrecisionExtruderRules.LIQUID_GLASS_MB_PER_RECIPE, "6 mB liquid glass");
        assertEquals(2, IsothermalPrecisionExtruderRules.BOROSILICATE_GLASS_MB_PER_RECIPE, "2 mB borosilicate glass");

        assertTrue(!IsothermalPrecisionExtruderRules.shouldPreferBorosilicateGlass(0, 0, 64), "neither available");
        assertTrue(!IsothermalPrecisionExtruderRules.shouldPreferBorosilicateGlass(0, 10, 64), "only liquid glass");
        assertTrue(IsothermalPrecisionExtruderRules.shouldPreferBorosilicateGlass(5, 0, 64), "only borosilicate");
        assertTrue(IsothermalPrecisionExtruderRules.shouldPreferBorosilicateGlass(64, 100, 64),
                "prefer borosilicate when full parallel hatch satisfied");
        assertTrue(!IsothermalPrecisionExtruderRules.shouldPreferBorosilicateGlass(2, 100, 64),
                "prefer liquid glass if borosilicate would throttle parallels");
        assertTrue(IsothermalPrecisionExtruderRules.shouldPreferBorosilicateGlass(10, 10, 64),
                "prefer borosilicate on equal runs");
    }

    private static void testSourceWiringAndGuards(Path projectDir) throws IOException {
        Path javaRoot = projectDir.resolve("src/main/java/com/oritong/superflatcore");
        String registrySrc = Files.readString(
                javaRoot.resolve("registry/SFIsothermalExtruderMachines.java"), StandardCharsets.UTF_8);
        assertTrue(registrySrc.contains(".multiblock(\"isothermal_precision_extruder\", IsothermalPrecisionExtruderMachine::new)"),
                "Must register isothermal_precision_extruder");
        assertTrue(registrySrc.contains(".langValue(\"Warp Multiphase Extrusion Factory\")"),
                "Must set English langValue to Warp Multiphase Extrusion Factory");
        assertTrue(registrySrc.contains("RotationState.NON_Y_AXIS"),
                "Must use NON_Y_AXIS rotation");
        assertTrue(registrySrc.contains("GTRecipeTypes.EXTRUDER_RECIPES"),
                "Must proxy GTRecipeTypes.EXTRUDER_RECIPES");
        assertTrue(registrySrc.contains("SFRecipeModifiers.MULTIPLERECIPE")
                        && registrySrc.contains("IsothermalPrecisionExtruderMachine::glassInputModifier")
                        && registrySrc.contains("IsothermalPrecisionExtruderMachine::energyModifier")
                        && registrySrc.contains("GTRecipeModifiers.PARALLEL_HATCH")
                        && registrySrc.contains("IsothermalPrecisionExtruderMachine::durationModifier")
                        && registrySrc.contains("GTRecipeModifiers.OC_NON_PERFECT_SUBTICK")
                        && registrySrc.contains("GTRecipeModifiers.BATCH_MODE"),
                "Must configure cross-recipe parallel, glass input, energy, parallel hatch, duration, subtick overclock, and batch mode modifiers");
        int glassIdx = registrySrc.indexOf("IsothermalPrecisionExtruderMachine::glassInputModifier");
        int energyIdx = registrySrc.indexOf("IsothermalPrecisionExtruderMachine::energyModifier");
        int parallelIdx = registrySrc.indexOf("GTRecipeModifiers.PARALLEL_HATCH");
        int durationIdx = registrySrc.indexOf("IsothermalPrecisionExtruderMachine::durationModifier");
        int ocIdx = registrySrc.indexOf("GTRecipeModifiers.OC_NON_PERFECT_SUBTICK");
        int batchIdx = registrySrc.indexOf("GTRecipeModifiers.BATCH_MODE");
        assertTrue(glassIdx < parallelIdx && energyIdx < parallelIdx
                        && parallelIdx < durationIdx && durationIdx < ocIdx && ocIdx < batchIdx,
                "Glass fluid & 0.8x energy must run before PARALLEL_HATCH, followed by duration -> OC -> BATCH_MODE");
        assertTrue(registrySrc.contains(".alwaysTryModifyRecipe(true)"),
                "Must re-evaluate modifiers across consecutive cycles");
        assertTrue(registrySrc.contains(".where('G', Predicates.heatingCoils())"),
                "G must accept tiered heating coils");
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
        assertTrue(machineSrc.contains("extends CoilWorkableElectricMultiblockMachine")
                        && machineSrc.contains("implements IMachineSoulActivityMachine"),
                "Machine must extend CoilWorkableElectricMultiblockMachine and implement IMachineSoulActivityMachine");
        assertTrue(machineSrc.contains("getMachineSoulActivityGainPerTick()")
                        && machineSrc.contains("getCoilTier()"),
                "Machine must scale Chaos Value gain with coil tier");
        assertTrue(machineSrc.contains("GTMaterials.Glass")
                        && machineSrc.contains("GTMaterials.BorosilicateGlass"),
                "Machine must require Liquid Glass or Liquid Borosilicate Glass");
        assertTrue(!machineSrc.contains("GTMaterials.Steam")
                        && !machineSrc.contains("steamFloorActive")
                        && !machineSrc.contains("getMachineSoulActivityDecayPerTick"),
                "Steam floor maintenance mechanism must be completely removed");
    }

    private static void testAssetsAndLocalization(Path projectDir) throws IOException {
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

        JsonObject zh = JsonParser.parseString(
                Files.readString(res.resolve("assets/superflatcore/lang/zh_cn.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        JsonObject en = JsonParser.parseString(
                Files.readString(res.resolve("assets/superflatcore/lang/en_us.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("跃迁式多相压模厂", zh.get("block.superflatcore.isothermal_precision_extruder").getAsString(), "zh block name");
        assertEquals("Warp Multiphase Extrusion Factory", en.get("block.superflatcore.isothermal_precision_extruder").getAsString(), "en block name");
        for (JsonObject lang : List.of(zh, en)) {
            assertTrue(lang.has(IsothermalPrecisionExtruderRules.SPEED_DISPLAY_KEY)
                            && !lang.get(IsothermalPrecisionExtruderRules.SPEED_DISPLAY_KEY).getAsString().isBlank(),
                    "missing speed_multiplier lang key");
            assertTrue(lang.has(IsothermalPrecisionExtruderRules.COIL_CHAOS_GAIN_KEY)
                            && !lang.get(IsothermalPrecisionExtruderRules.COIL_CHAOS_GAIN_KEY).getAsString().isBlank(),
                    "missing coil_chaos_gain lang key");
            assertTrue(!lang.has("superflatcore.multiblock.isothermal_precision_extruder.steam_hold_active")
                            && !lang.has("superflatcore.multiblock.isothermal_precision_extruder.steam_hold_unlocked")
                            && !lang.has("superflatcore.multiblock.isothermal_precision_extruder.steam_hold_locked"),
                    "removed steam_hold lang keys must not exist");
        }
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
