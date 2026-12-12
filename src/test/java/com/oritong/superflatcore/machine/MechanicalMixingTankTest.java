package com.oritong.superflatcore.machine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.oritong.superflatcore.integration.gtceu.MixerFluidInputMigration;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

/** Verifies Mechanical Mixing Tank geometry, scaling math, wiring, assets, and localization. */
public final class MechanicalMixingTankTest {
    private MechanicalMixingTankTest() {}

    public static void main(String[] args) throws IOException, CommandSyntaxException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testPatternGeometryAndSymbols();
        testVoltageAndDurationScalingMath();
        testLegacyMixerLoad();
        testSourceWiringAndGuards(projectDir);
        testAssetsAndLocalization(projectDir);
        System.out.println("MechanicalMixingTankTest passed.");
    }

    private static void testPatternGeometryAndSymbols() {
        String[][] aisles = MechanicalMixingTankRules.PATTERN_AISLES;
        assertEquals(3, aisles.length, "aisle count");
        assertEquals("AAA", aisles[0][0], "back row 0");
        assertEquals(" C ", aisles[0][4], "back top");
        assertEquals("A A", aisles[1][1], "mid hollow row 1");
        assertEquals("A A", aisles[1][2], "mid hollow row 2");
        assertEquals("ADA", aisles[1][3], "mid mixer row 3");
        assertEquals("CEC", aisles[1][4], "mid top gearbox/frame");
        assertEquals("ABA", aisles[2][0], "front controller row 0");
        assertEquals("AAA", aisles[2][1], "front casing row 1");
        assertEquals(" C ", aisles[2][4], "front top");

        int countA = 0;
        int countB = 0;
        int countC = 0;
        int countD = 0;
        int countE = 0;
        int countSpace = 0;
        int bAisle = -1;
        int bRow = -1;
        int bCol = -1;

        for (int a = 0; a < aisles.length; a++) {
            assertEquals(5, aisles[a].length, "row count in aisle " + a);
            for (int r = 0; r < aisles[a].length; r++) {
                String row = aisles[a][r];
                assertEquals(3, row.length(), "col count at aisle=" + a + ", row=" + r);
                for (int c = 0; c < row.length(); c++) {
                    char ch = row.charAt(c);
                    switch (ch) {
                        case 'A' -> countA++;
                        case 'B' -> {
                            countB++;
                            bAisle = a;
                            bRow = r;
                            bCol = c;
                        }
                        case 'C' -> countC++;
                        case 'D' -> countD++;
                        case 'E' -> countE++;
                        case ' ' -> countSpace++;
                        default -> throw new AssertionError("Unexpected pattern symbol '" + ch + "'");
                    }
                    assertEquals(ch, row.charAt(2 - c), "left-right symmetry at a=" + a + ", r=" + r + ", c=" + c);
                }
            }
        }

        assertEquals(1, countB, "controller count");
        assertEquals(2, bAisle, "controller aisle index");
        assertEquals(0, bRow, "controller row index");
        assertEquals(1, bCol, "controller col index");
        assertEquals(32, countA, "symbol A count");
        assertEquals(4, countC, "symbol C count");
        assertEquals(1, countD, "symbol D count");
        assertEquals(1, countE, "symbol E count");
        assertEquals(6, countSpace, "space count");
    }

    private static void testVoltageAndDurationScalingMath() {
        assertEquals(0L, MechanicalMixingTankRules.scaleBaseVoltage(0L), "0 EU/t stays 0");
        assertEquals(-5L, MechanicalMixingTankRules.scaleBaseVoltage(-5L), "negative EU/t unchanged");
        assertEquals(1L, MechanicalMixingTankRules.scaleBaseVoltage(1L), "1 EU/t clamps to 1");
        assertEquals(1L, MechanicalMixingTankRules.scaleBaseVoltage(2L), "2 EU/t rounds to 1");
        assertEquals(3L, MechanicalMixingTankRules.scaleBaseVoltage(4L), "4 EU/t rounds to 3");
        assertEquals(5L, MechanicalMixingTankRules.scaleBaseVoltage(7L), "7 EU/t rounds to 5");
        assertEquals(11L, MechanicalMixingTankRules.scaleBaseVoltage(16L), "16 EU/t rounds to 11");
        assertEquals(21L, MechanicalMixingTankRules.scaleBaseVoltage(30L), "30 EU/t -> 21");
        assertEquals(84L, MechanicalMixingTankRules.scaleBaseVoltage(120L), "120 EU/t -> 84");
        assertEquals(336L, MechanicalMixingTankRules.scaleBaseVoltage(480L), "480 EU/t -> 336");
        assertEquals(1344L, MechanicalMixingTankRules.scaleBaseVoltage(1920L), "1920 EU/t -> 1344");
        assertTrue(MechanicalMixingTankRules.scaleBaseVoltage(Long.MAX_VALUE) > 0L,
                "Long.MAX_VALUE voltage scaling must not overflow");

        assertEquals(2400L, MechanicalMixingTankRules.MAX_ACTIVITY_TICKS, "120.0 cap = 2400 ticks");
        assertClose(0.9D, MechanicalMixingTankRules.calculateDurationMultiplier(-10L), "negative ticks -> 0.9x");
        assertClose(0.9D, MechanicalMixingTankRules.calculateDurationMultiplier(0L), "0 ticks -> 0.9x");
        assertClose(1.35D, MechanicalMixingTankRules.calculateDurationMultiplier(600L), "30.0 -> 1.35x");
        assertClose(1.8D, MechanicalMixingTankRules.calculateDurationMultiplier(1200L), "60.0 -> 1.80x");
        assertClose(2.7D, MechanicalMixingTankRules.calculateDurationMultiplier(2400L), "120.0 -> 2.70x");
        assertClose(2.7D, MechanicalMixingTankRules.calculateDurationMultiplier(5000L), "clamped above 120.0 -> 2.70x");

        assertEquals(90, MechanicalMixingTankRules.scaleDuration(100, 0L), "100t at 0.0 -> 90t");
        assertEquals(180, MechanicalMixingTankRules.scaleDuration(100, 1200L), "100t at 60.0 -> 180t");
        assertEquals(270, MechanicalMixingTankRules.scaleDuration(100, 2400L), "100t at 120.0 -> 270t");
        assertEquals(1, MechanicalMixingTankRules.scaleDuration(1, 0L), "1t at 0.0 -> 1t");
        assertEquals(3, MechanicalMixingTankRules.scaleDuration(1, 2400L), "1t at 120.0 -> 3t");
        assertEquals(1, MechanicalMixingTankRules.scaleDuration(0, 0L), "0t -> 1t");

        assertEquals("0.90x", MechanicalMixingTankRules.formatDurationMultiplier(0L), "format 0.0");
        assertEquals("1.80x", MechanicalMixingTankRules.formatDurationMultiplier(1200L), "format 60.0");
        assertEquals("2.70x", MechanicalMixingTankRules.formatDurationMultiplier(2400L), "format 120.0");
    }

    private static void testLegacyMixerLoad() throws CommandSyntaxException {
        CompoundTag legacy = TagParser.parseTag("""
                {id:"gtceu:hv_mixer",autoOutputItems:1b,outputFacingFluids:4b,
                 cover:{north:{uid:{id:"gtceu:conveyor_module_hv"},payload:{d:{rate:32}}}},
                 importItems:{Items:[{Slot:0b,id:"minecraft:iron_ingot",Count:4b}]},
                 importFluids:{isDistinct:1b,storages:[
                    {t:11b,p:{FluidName:"minecraft:water",Amount:750,Tag:{custom:1b}}},
                    {t:11b,p:{FluidName:"minecraft:lava",Amount:250}}]},
                 exportFluids:{storages:[{t:11b,p:{FluidName:"gtceu:steam",Amount:100}}]}}
                """);
        CompoundTag mixer = legacy.copy();
        MixerFluidInputMigration.upgrade(mixer, 2);
        assertEquals(legacy, mixer, "machines still using two input tanks must not change");

        MixerFluidInputMigration.upgrade(mixer, 3);
        ListTag tanks = mixer.getCompound("importFluids").getList("storages", Tag.TAG_COMPOUND);
        assertEquals(3, tanks.size(), "LDLib requires the exact runtime tank array length");
        CompoundTag empty = TagParser.parseTag("{t:11b,p:{FluidName:'minecraft:empty',Amount:0}}");
        assertEquals(empty, tanks.getCompound(2), "third tank must not duplicate fluid or its metadata");
        tanks.set(2, TagParser.parseTag("{t:11b,p:{FluidName:'gtceu:oxygen',Amount:900}}"));
        CompoundTag saved = mixer.copy();
        MixerFluidInputMigration.upgrade(mixer, 3);
        assertEquals(saved, mixer, "reloading must preserve a filled third tank");
        tanks.remove(2);
        assertEquals(legacy, mixer, "original slots, covers, items and settings must be unchanged");

        tanks.set(0, empty.copy());
        tanks.set(1, empty.copy());
        MixerFluidInputMigration.upgrade(mixer, 3);
        assertEquals(3, tanks.size(), "empty legacy tanks also need migration");

        CompoundTag unknown = TagParser.parseTag("{importFluids:{storages:[{t:11b,p:{}},{t:1b,p:42}]}}");
        CompoundTag original = unknown.copy();
        MixerFluidInputMigration.upgrade(unknown, 3);
        assertEquals(original, unknown, "unrecognized payloads must not be rewritten");
        CompoundTag missing = new CompoundTag();
        MixerFluidInputMigration.upgrade(missing, 3);
        assertTrue(missing.isEmpty(), "partial sync tags must not gain machine data");
    }

    private static void testSourceWiringAndGuards(Path projectDir) throws IOException {
        Path javaRoot = projectDir.resolve("src/main/java/com/oritong/superflatcore");
        String registrySrc = Files.readString(javaRoot.resolve("registry/SFMixingMachines.java"), StandardCharsets.UTF_8);
        assertTrue(registrySrc.contains("multiblock(\"mechanical_mixing_tank\", MechanicalMixingTankMachine::new)"),
                "SFMixingMachines must register mechanical_mixing_tank");
        assertTrue(registrySrc.contains("RotationState.NON_Y_AXIS"),
                "Mechanical Mixing Tank must use NON_Y_AXIS rotation");
        assertTrue(registrySrc.contains("GTRecipeTypes.MIXER_RECIPES"),
                "Mechanical Mixing Tank must use GTRecipeTypes.MIXER_RECIPES");
        String recipeTypesMixin = Files.readString(javaRoot.resolve("mixin/GTRecipeTypesMixin.java"), StandardCharsets.UTF_8);
        assertTrue(recipeTypesMixin.contains("GTRecipeTypes.MIXER_RECIPES.setMaxIOSize(6, 1, 3, 1)"),
                "Mixer recipes must support three fluid inputs while keeping six item inputs and one output of each type");
        String mixins = Files.readString(projectDir.resolve("src/main/resources/superflatcore.mixins.json"));
        assertTrue(mixins.contains("\"MixerFluidInputMigrationMixin\""), "mixer load migration must be registered");
        assertTrue(registrySrc.contains(".alwaysTryModifyRecipe(true)"),
                "Mechanical Mixing Tank must re-evaluate recipe modifiers on consecutive cycles");
        assertTrue(registrySrc.contains("MechanicalMixingTankMachine::energyModifier")
                        && registrySrc.contains("MechanicalMixingTankMachine::parallelModifier")
                        && registrySrc.contains("GTRecipeModifiers.OC_NON_PERFECT_SUBTICK")
                        && registrySrc.contains("MechanicalMixingTankMachine::durationModifier"),
                "SFMixingMachines must configure all 4 recipe modifiers");
        int energyIdx = registrySrc.indexOf("MechanicalMixingTankMachine::energyModifier");
        int parallelIdx = registrySrc.indexOf("MechanicalMixingTankMachine::parallelModifier");
        int ocIdx = registrySrc.indexOf("GTRecipeModifiers.OC_NON_PERFECT_SUBTICK");
        int durationIdx = registrySrc.indexOf("MechanicalMixingTankMachine::durationModifier");
        assertTrue(energyIdx < parallelIdx && parallelIdx < ocIdx && ocIdx < durationIdx,
                "Modifier order must be energy -> parallel -> OC_NON_PERFECT_SUBTICK -> duration");
        assertTrue(registrySrc.contains("GTBlocks.CASING_STAINLESS_CLEAN"),
                "Pattern must reference clean machine casing");
        assertTrue(registrySrc.contains("PartAbility.MAINTENANCE).setExactLimit(1)"),
                "Pattern must require exactly 1 maintenance hatch in A");
        assertTrue(registrySrc.contains("GTMaterials.StainlessSteel"),
                "Pattern must reference stainless steel frames");
        assertTrue(registrySrc.contains("AllBlocks.MECHANICAL_MIXER"),
                "Pattern must reference create:mechanical_mixer");
        assertTrue(registrySrc.contains("GTBlocks.CASING_STAINLESS_STEEL_GEARBOX"),
                "Pattern must reference gtceu:stainless_steel_gearbox");
        assertTrue(!registrySrc.contains("tooltipBuilder") && !registrySrc.contains(".tooltips("),
                "SFMixingMachines must not add unsolicited item tooltips");

        String machineSrc = Files.readString(
                javaRoot.resolve("machine/MechanicalMixingTankMachine.java"), StandardCharsets.UTF_8);
        assertTrue(machineSrc.contains("implements IMachineSoulActivityMachine"),
                "MechanicalMixingTankMachine must opt into IMachineSoulActivityMachine");
        assertTrue(machineSrc.contains("getMaxMachineSoulActivityTicks()")
                        && machineSrc.contains("MachineSoulActivityAccess.getActivityTicks"),
                "MechanicalMixingTankMachine must enforce 120.0 (2400 ticks) cap and read Machine Soul Activity");
        assertTrue(machineSrc.contains("ParallelLogic.getParallelAmount("),
                "MechanicalMixingTankMachine must use ParallelLogic.getParallelAmount for fixed 16 parallels");

        String mainSrc = Files.readString(javaRoot.resolve("SuperFlatCore.java"), StandardCharsets.UTF_8);
        assertTrue(mainSrc.contains("SFMixingMachines::registerMachines")
                        && mainSrc.contains("SFMixingMachines::addCreativeTabItems"),
                "SuperFlatCore must wire SFMixingMachines listeners");
    }

    private static void testAssetsAndLocalization(Path projectDir) throws IOException {
        Path res = projectDir.resolve("src/main/resources");
        Path blockstate = res.resolve("assets/superflatcore/blockstates/mechanical_mixing_tank.json");
        Path blockModel = res.resolve("assets/superflatcore/models/block/machine/mechanical_mixing_tank.json");
        Path itemModel = res.resolve("assets/superflatcore/models/item/mechanical_mixing_tank.json");

        assertTrue(Files.exists(blockstate), "missing blockstate json");
        assertTrue(Files.exists(blockModel), "missing block model json");
        assertTrue(Files.exists(itemModel), "missing item model json");

        JsonObject bsJson = JsonParser.parseString(Files.readString(blockstate, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject variants = bsJson.getAsJsonObject("variants");
        for (String dir : List.of("north", "south", "east", "west")) {
            assertTrue(variants.has("facing=" + dir), "missing blockstate variant facing=" + dir);
        }

        JsonObject bmJson = JsonParser.parseString(Files.readString(blockModel, StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("superflatcore:mechanical_mixing_tank", bmJson.get("machine").getAsString(), "machine id in model");
        assertEquals("gtceu:machine", bmJson.get("loader").getAsString(), "gtceu:machine loader");
        JsonObject modelVariants = bmJson.getAsJsonObject("variants");
        assertEquals(8, modelVariants.size(), "expected all 8 machine state variants");

        Path gtceuJar = projectDir.resolve("local_maven/com/gregtechceu/gtceu/7.5.3/gtceu-7.5.3.jar");
        assertTrue(Files.exists(gtceuJar), "gtceu jar missing at " + gtceuJar);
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

        JsonObject imJson = JsonParser.parseString(Files.readString(itemModel, StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("superflatcore:block/machine/mechanical_mixing_tank",
                imJson.get("parent").getAsString(), "item model parent");

        JsonObject zh = JsonParser.parseString(
                Files.readString(res.resolve("assets/superflatcore/lang/zh_cn.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("机械搅拌罐", zh.get("block.superflatcore.mechanical_mixing_tank").getAsString(), "zh block name");
        assertTrue(zh.has("superflatcore.multiblock.fixed_parallel")
                        && !zh.get("superflatcore.multiblock.fixed_parallel").getAsString().isBlank(),
                "missing zh fixed_parallel key");
        assertTrue(zh.has(MechanicalMixingTankRules.DURATION_MULTIPLIER_KEY)
                        && !zh.get(MechanicalMixingTankRules.DURATION_MULTIPLIER_KEY).getAsString().isBlank(),
                "missing zh duration_multiplier key");

        JsonObject en = JsonParser.parseString(
                Files.readString(res.resolve("assets/superflatcore/lang/en_us.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        for (String key : Set.of(
                "block.superflatcore.mechanical_mixing_tank",
                "superflatcore.multiblock.fixed_parallel",
                MechanicalMixingTankRules.DURATION_MULTIPLIER_KEY)) {
            assertTrue(en.has(key) && !en.get(key).getAsString().isBlank(), "missing en_us key: " + key);
        }

        String buildGradle = Files.readString(projectDir.resolve("build.gradle"), StandardCharsets.UTF_8);
        String modsToml = Files.readString(res.resolve("META-INF/mods.toml"), StandardCharsets.UTF_8);
        String readme = Files.readString(projectDir.resolve("README.md"), StandardCharsets.UTF_8);
        Matcher bgVer = Pattern.compile("version = '([^']+)'").matcher(buildGradle);
        assertTrue(bgVer.find(), "build.gradle must declare mod version");
        String version = bgVer.group(1);
        assertTrue(modsToml.contains("version=\"" + version + "\""), "mods.toml must match build.gradle version " + version);
        assertTrue(readme.contains("Current version: `" + version + "`"), "README.md must match build.gradle version " + version);
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (!java.util.Objects.equals(expected, actual)) {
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
