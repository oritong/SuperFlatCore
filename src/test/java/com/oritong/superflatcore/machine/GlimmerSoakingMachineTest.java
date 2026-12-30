package com.oritong.superflatcore.machine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;

/**
 * Verifies Glimmer Soaking Machine geometry, mana data fallback rules, source guards, and model assets.
 */
public final class GlimmerSoakingMachineTest {
    private GlimmerSoakingMachineTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testPatternGeometryAndSymbols();
        testManaRequirementResolution();
        testSourceGuards(projectDir);
        testAssets(projectDir);
        System.out.println("GlimmerSoakingMachineTest passed.");
    }

    private static void testPatternGeometryAndSymbols() {
        String[][] aisles = GlimmerSoakingRules.PATTERN_AISLES;
        assertEquals(5, aisles.length, "aisle count");
        assertEquals("HDDDH", aisles[0][0], "aisle 0 row 0");
        assertEquals("CC CC", aisles[0][5], "aisle 0 row 5");
        assertEquals("DFMFD", aisles[2][0], "aisle 2 row 0");
        assertEquals(" ANA ", aisles[2][5], "aisle 2 row 5");
        assertEquals("GA@AG", aisles[4][1], "aisle 4 controller row");

        int countAt = 0;
        int countA = 0;
        int countB = 0;
        int countC = 0;
        int countD = 0;
        int countE = 0;
        int countF = 0;
        int countG = 0;
        int countH = 0;
        int countI = 0;
        int countJ = 0;
        int countK = 0;
        int countL = 0;
        int countM = 0;
        int countN = 0;
        int countSpace = 0;
        int ctrlAisle = -1;
        int ctrlRow = -1;
        int ctrlCol = -1;

        for (int a = 0; a < aisles.length; a++) {
            assertEquals(6, aisles[a].length, "row count in aisle " + a);
            for (int r = 0; r < aisles[a].length; r++) {
                String row = aisles[a][r];
                assertEquals(5, row.length(), "col count at aisle=" + a + ", row=" + r);
                for (int c = 0; c < row.length(); c++) {
                    char ch = row.charAt(c);
                    switch (ch) {
                        case '@' -> {
                            countAt++;
                            ctrlAisle = a;
                            ctrlRow = r;
                            ctrlCol = c;
                        }
                        case 'A' -> countA++;
                        case 'B' -> countB++;
                        case 'C' -> countC++;
                        case 'D' -> countD++;
                        case 'E' -> countE++;
                        case 'F' -> countF++;
                        case 'G' -> countG++;
                        case 'H' -> countH++;
                        case 'I' -> countI++;
                        case 'J' -> countJ++;
                        case 'K' -> countK++;
                        case 'L' -> countL++;
                        case 'M' -> countM++;
                        case 'N' -> countN++;
                        case ' ' -> countSpace++;
                        default -> throw new AssertionError("Unexpected pattern symbol '" + ch + "'");
                    }
                }
            }
        }

        assertEquals(1, countAt, "controller count");
        assertEquals(4, ctrlAisle, "controller aisle index");
        assertEquals(1, ctrlRow, "controller row index");
        assertEquals(2, ctrlCol, "controller col index");
        assertEquals(31, countA, "symbol A count");
        assertEquals(24, countB, "symbol B count");
        assertEquals(20, countC, "symbol C count");
        assertEquals(12, countD, "symbol D count");
        assertEquals(9, countE, "symbol E count");
        assertEquals(8, countF, "symbol F count");
        assertEquals(8, countG, "symbol G count");
        assertEquals(4, countH, "symbol H count");
        assertEquals(4, countI, "symbol I count");
        assertEquals(3, countJ, "symbol J count");
        assertEquals(3, countK, "symbol K count");
        assertEquals(2, countL, "symbol L count");
        assertEquals(1, countM, "symbol M count");
        assertEquals(1, countN, "symbol N count");
        assertEquals(19, countSpace, "space count");
    }

    private static void testManaRequirementResolution() {
        assertEquals(0L, GlimmerSoakingRules.resolveRequiredMana(null),
                "null recipe data defaults to 0 mana");
        CompoundTag empty = new CompoundTag();
        assertEquals(0L, GlimmerSoakingRules.resolveRequiredMana(empty),
                "missing superflatcore:mana defaults to 0 mana");

        CompoundTag negative = new CompoundTag();
        negative.putLong(GlimmerSoakingRules.MANA_DATA_KEY, -50L);
        assertEquals(0L, GlimmerSoakingRules.resolveRequiredMana(negative),
                "negative mana clamps to 0");

        CompoundTag intMana = new CompoundTag();
        intMana.putInt(GlimmerSoakingRules.MANA_DATA_KEY, 1250);
        assertEquals(1250L, GlimmerSoakingRules.resolveRequiredMana(intMana),
                "int mana data resolves cleanly");

        CompoundTag longMana = new CompoundTag();
        longMana.putLong(GlimmerSoakingRules.MANA_DATA_KEY, 500_000L);
        assertEquals(500_000L, GlimmerSoakingRules.resolveRequiredMana(longMana),
                "long mana data resolves cleanly");

        assertEquals(Integer.MAX_VALUE, GlimmerSoakingRules.MAX_PARALLEL,
                "max parallel should be Integer.MAX_VALUE");
        assertEquals(Integer.MAX_VALUE,
                GlimmerSoakingRules.calculateMaxParallel(Integer.MAX_VALUE, 0L, 0L),
                "zero-mana recipes scale up to full int parallel");
        assertEquals(64,
                GlimmerSoakingRules.calculateMaxParallel(64, 100_000L, 1000L),
                "sufficient mana preserves full item parallel");
        assertEquals(5,
                GlimmerSoakingRules.calculateMaxParallel(64, 5500L, 1000L),
                "partial mana clamps parallel to affordable runs");
        assertEquals(0,
                GlimmerSoakingRules.calculateMaxParallel(64, 999L, 1000L),
                "insufficient mana for 1 run returns 0");
        assertEquals(0,
                GlimmerSoakingRules.calculateMaxParallel(0, 100_000L, 1000L),
                "zero item parallel returns 0");
        assertEquals(Long.MAX_VALUE,
                GlimmerSoakingRules.saturatedMultiply(Long.MAX_VALUE / 2 + 10, 4L),
                "mana scaling saturates at Long.MAX_VALUE");
    }

    private static void testSourceGuards(Path projectDir) throws IOException {
        Path javaRoot = projectDir.resolve("src/main/java/com/oritong/superflatcore");

        String recipeTypeSrc = Files.readString(
                javaRoot.resolve("recipe/SFGlimmerRecipeTypes.java"), StandardCharsets.UTF_8);
        assertTrue(recipeTypeSrc.contains("SuperFlatCore.id(\"glimmer_soaking\")"),
                "SFGlimmerRecipeTypes must register superflatcore:glimmer_soaking");
        assertTrue(recipeTypeSrc.contains(".setMaxIOSize(1, 1, 0, 0)"),
                "glimmer_soaking must allow 1 item input and 1 item output with no fluid slots");
        assertTrue(!recipeTypeSrc.contains("setEUIO("),
                "glimmer_soaking must not require EU IO");
        assertTrue(recipeTypeSrc.contains("recipe.superflatcore.mana_required"),
                "glimmer_soaking should display mana requirement info when provided");

        String machineSrc = Files.readString(
                javaRoot.resolve("machine/GlimmerSoakingMachine.java"), StandardCharsets.UTF_8);
        assertTrue(machineSrc.contains("extends WorkableMultiblockMachine"),
                "GlimmerSoakingMachine must extend WorkableMultiblockMachine (non-electric)");
        assertTrue(machineSrc.contains("ManaFluidHatchPartMachine"),
                "GlimmerSoakingMachine must consume mana from ManaFluidHatchPartMachine");
        assertTrue(machineSrc.contains("ManaFluidPolicy"),
                "GlimmerSoakingMachine must check ManaFluidPolicy for mana fluid");
        assertTrue(machineSrc.contains("ParallelLogic.getParallelAmountWithoutEU")
                        && machineSrc.contains("GlimmerSoakingRules.MAX_PARALLEL"),
                "GlimmerSoakingMachine must apply int max parallel without EU");
        assertTrue(machineSrc.contains("IManaConsumerMachine"),
                "GlimmerSoakingMachine must implement IManaConsumerMachine for MultipleRecipesLogic");
        assertTrue(machineSrc.contains(".data.copy()"),
                "GlimmerSoakingMachine must copy GTRecipe.data before mutating mana values");
        String manaOppressorSrc = Files.readString(
                javaRoot.resolve("machine/ManaOppressorMachine.java"), StandardCharsets.UTF_8);
        assertTrue(manaOppressorSrc.split("\\.data\\.copy\\(\\)", -1).length - 1 >= 2,
                "ManaOppressorMachine must copy GTRecipe.data before mutating mana in both modes");
        String recipeTypesSrc = Files.readString(
                javaRoot.resolve("recipe/SFRecipeTypes.java"), StandardCharsets.UTF_8);
        assertTrue(recipeTypesSrc.contains(".data.copy()"),
                "SFRecipeTypes must copy GTRecipe.data before writing mana infusion metadata");

        String multipleLogicSrc = Files.readString(
                javaRoot.resolve("machine/MultipleRecipesLogic.java"), StandardCharsets.UTF_8);
        assertTrue(multipleLogicSrc.contains("IManaConsumerMachine"),
                "MultipleRecipesLogic must accumulate and validate mana for IManaConsumerMachine");

        String registrySrc = Files.readString(
                javaRoot.resolve("registry/SFGlimmerMachines.java"), StandardCharsets.UTF_8);
        assertTrue(registrySrc.contains(".multiblock(\"glimmer_soaking_machine\", GlimmerSoakingMachine::new)"),
                "SFGlimmerMachines must register glimmer_soaking_machine");
        assertTrue(registrySrc.contains("SFRecipeModifiers.MULTIPLERECIPE"),
                "SFGlimmerMachines must enable cross-recipe parallel (MULTIPLERECIPE)");
        assertTrue(registrySrc.contains(".langValue(\"Glimmer Soaking Machine\")"),
                "SFGlimmerMachines must set English langValue");
        assertTrue(registrySrc.contains("SFMachines.MANA_FLUID_INPUT_HATCH"),
                "Pattern A must accept superflatcore:mana_fluid_input_hatch");
        assertTrue(registrySrc.contains("PartAbility.MAINTENANCE).setExactLimit(1)"),
                "Pattern A must require exactly 1 maintenance hatch");
        assertTrue(registrySrc.contains("new ResourceLocation(\"oritong\", \"glimmer\")"),
                "Pattern E must reference oritong:glimmer");
        assertTrue(registrySrc.contains("BotaniaBlocks.livingrockBrick")
                        && registrySrc.contains("BotaniaBlocks.manaGlass")
                        && registrySrc.contains("BotaniaBlocks.livingrockBrickWall")
                        && registrySrc.contains("BotaniaBlocks.manasteelBlock")
                        && registrySrc.contains("BotaniaBlocks.livingrockSlate")
                        && registrySrc.contains("BotaniaBlocks.manaDiamondBlock")
                        && registrySrc.contains("BotaniaBlocks.livingrockBrickChiseled")
                        && registrySrc.contains("BotaniaBlocks.lightRelayFork")
                        && registrySrc.contains("BotaniaBlocks.lightRelayToggle")
                        && registrySrc.contains("BotaniaBlocks.lightRelayDetector")
                        && registrySrc.contains("BotaniaBlocks.lightRelayDefault")
                        && registrySrc.contains("BotaniaBlocks.alchemyCatalyst")
                        && registrySrc.contains("BotaniaBlocks.openCrate"),
                "Pattern must reference all required Botania blocks");
        assertTrue(!registrySrc.contains(".tooltips(") && !registrySrc.contains("tooltipBuilder"),
                "SFGlimmerMachines must not add unsolicited item tooltips");
    }

    private static void testAssets(Path projectDir) throws IOException {
        Path res = projectDir.resolve("src/main/resources");
        Path blockstate = res.resolve("assets/superflatcore/blockstates/glimmer_soaking_machine.json");
        Path blockModel = res.resolve("assets/superflatcore/models/block/machine/glimmer_soaking_machine.json");
        Path itemModel = res.resolve("assets/superflatcore/models/item/glimmer_soaking_machine.json");

        assertTrue(Files.exists(blockstate), "missing blockstate json");
        assertTrue(Files.exists(blockModel), "missing block model json");
        assertTrue(Files.exists(itemModel), "missing item model json");

        JsonObject bsJson = JsonParser.parseString(Files.readString(blockstate, StandardCharsets.UTF_8))
                .getAsJsonObject();
        JsonObject variants = bsJson.getAsJsonObject("variants");
        for (String dir : List.of("north", "south", "east", "west")) {
            assertTrue(variants.has("facing=" + dir), "missing blockstate variant facing=" + dir);
        }

        JsonObject bmJson = JsonParser.parseString(Files.readString(blockModel, StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("superflatcore:glimmer_soaking_machine", bmJson.get("machine").getAsString(), "machine id in model");
        assertEquals("gtceu:machine", bmJson.get("loader").getAsString(), "gtceu:machine loader");
        JsonObject modelVariants = bmJson.getAsJsonObject("variants");
        assertEquals(8, modelVariants.size(), "expected all 8 machine state variants");

        Path gtceuJar = projectDir.resolve("local_maven/com/gregtechceu/gtceu/7.5.3/gtceu-7.5.3.jar");
        Path botaniaJar = projectDir.resolve("local_maven/vazkii/botania/448/Botania-1.20.1-448-FORGE.jar");
        assertTrue(Files.exists(gtceuJar), "gtceu jar missing at " + gtceuJar);
        assertTrue(Files.exists(botaniaJar), "botania jar missing at " + botaniaJar);

        try (ZipFile gtZip = new ZipFile(gtceuJar.toFile());
             ZipFile botaniaZip = new ZipFile(botaniaJar.toFile())) {
            for (Map.Entry<String, JsonElement> entry : modelVariants.entrySet()) {
                JsonObject textures = entry.getValue().getAsJsonObject()
                        .getAsJsonObject("model").getAsJsonObject("textures");
                for (Map.Entry<String, JsonElement> tex : textures.entrySet()) {
                    String val = tex.getValue().getAsString();
                    if (val.startsWith("gtceu:")) {
                        String path = "assets/gtceu/textures/" + val.substring("gtceu:".length()) + ".png";
                        assertTrue(gtZip.getEntry(path) != null,
                                "missing GTCEu texture in jar: " + path + " (variant " + entry.getKey() + ")");
                    } else if (val.startsWith("botania:")) {
                        String path = "assets/botania/textures/" + val.substring("botania:".length()) + ".png";
                        assertTrue(botaniaZip.getEntry(path) != null,
                                "missing Botania texture in jar: " + path + " (variant " + entry.getKey() + ")");
                    }
                }
            }
        }

        JsonObject imJson = JsonParser.parseString(Files.readString(itemModel, StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("superflatcore:block/machine/glimmer_soaking_machine",
                imJson.get("parent").getAsString(), "item model parent");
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

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
