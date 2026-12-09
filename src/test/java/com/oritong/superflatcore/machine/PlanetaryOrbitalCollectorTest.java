package com.oritong.superflatcore.machine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;

/** Verifies Planetary Orbital Collector geometry, equator placement rules, assets, and wiring. */
public final class PlanetaryOrbitalCollectorTest {
    private PlanetaryOrbitalCollectorTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testPatternGeometryAndSymbols();
        testStructureCenterAndEquatorRules();
        testRecipeTypeIndexNormalization();
        testSourceGuards(projectDir);
        testAssetsAndLocalization(projectDir);
        System.out.println("PlanetaryOrbitalCollectorTest passed.");
    }

    private static void testPatternGeometryAndSymbols() {
        String[][] aisles = PlanetaryOrbitalCollectorRules.PATTERN_AISLES;
        assertEquals(13, aisles.length, "aisle count");
        int countA = 0;
        int countB = 0;
        int countC = 0;
        int countD = 0;
        int countE = 0;
        int countS = 0;
        int countSpace = 0;
        int sAisle = -1;
        int sRow = -1;
        int sCol = -1;

        for (int a = 0; a < aisles.length; a++) {
            assertEquals(22, aisles[a].length, "row count in aisle " + a);
            for (int r = 0; r < aisles[a].length; r++) {
                String row = aisles[a][r];
                assertEquals(13, row.length(), "col count at aisle=" + a + ", row=" + r);
                for (int c = 0; c < row.length(); c++) {
                    char ch = row.charAt(c);
                    switch (ch) {
                        case 'A' -> countA++;
                        case 'B' -> countB++;
                        case 'C' -> countC++;
                        case 'D' -> countD++;
                        case 'E' -> countE++;
                        case 'S' -> {
                            countS++;
                            sAisle = a;
                            sRow = r;
                            sCol = c;
                        }
                        case ' ' -> countSpace++;
                        default -> throw new AssertionError("Unexpected pattern symbol '" + ch + "'");
                    }
                    // Left-right symmetry check across column 6
                    assertEquals(ch, row.charAt(12 - c), "left-right symmetry at a=" + a + ", r=" + r + ", c=" + c);
                }
            }
        }

        // Front-back symmetry across aisle 6 (only controller S at (7,14,6) vs E at (5,14,6) differs)
        for (int a = 0; a < aisles.length; a++) {
            int mirrorA = 12 - a;
            for (int r = 0; r < aisles[a].length; r++) {
                for (int c = 0; c < 13; c++) {
                    char ch = aisles[a][r].charAt(c);
                    char mirror = aisles[mirrorA][r].charAt(c);
                    if ((a == 7 && r == 14 && c == 6) || (a == 5 && r == 14 && c == 6)) {
                        assertTrue((ch == 'S' && mirror == 'E') || (ch == 'E' && mirror == 'S'),
                                "controller mirror slot mismatch");
                    } else {
                        assertEquals(ch, mirror, "front-back symmetry at a=" + a + ", r=" + r + ", c=" + c);
                    }
                }
            }
        }

        assertEquals(1, countS, "controller count");
        assertEquals(7, sAisle, "controller aisle index");
        assertEquals(14, sRow, "controller row index");
        assertEquals(6, sCol, "controller col index");
        assertEquals(137, countA, "symbol A count");
        assertEquals(93, countB, "symbol B count");
        assertEquals(12, countC, "symbol C count");
        assertEquals(5, countD, "symbol D count");
        assertEquals(52, countE, "symbol E count");
        assertEquals(3418, countSpace, "space count");
    }

    private static void testStructureCenterAndEquatorRules() {
        // Vertical center axis is at aisle=6, col=6, 1 block behind S (aisle=7, col=6).
        assertEquals(new BlockPos(0, 64, 8),
                PlanetaryOrbitalCollectorRules.calculateStructureCenter(new BlockPos(0, 64, 7), Direction.NORTH),
                "NORTH facing shifts +Z");
        assertEquals(new BlockPos(0, 64, 8),
                PlanetaryOrbitalCollectorRules.calculateStructureCenter(new BlockPos(0, 64, 9), Direction.SOUTH),
                "SOUTH facing shifts -Z");
        assertEquals(new BlockPos(9, 64, 8),
                PlanetaryOrbitalCollectorRules.calculateStructureCenter(new BlockPos(10, 64, 8), Direction.EAST),
                "EAST facing shifts -X, preserves Z");
        assertEquals(new BlockPos(11, 64, 8),
                PlanetaryOrbitalCollectorRules.calculateStructureCenter(new BlockPos(10, 64, 8), Direction.WEST),
                "WEST facing shifts +X, preserves Z");

        for (int z = -8; z <= 8; z++) {
            assertTrue(PlanetaryOrbitalCollectorRules.isEquatorZ(z), "z=" + z + " must satisfy equator range [-8, 8]");
        }
        for (int z : new int[]{Integer.MIN_VALUE, -100, -9, 9, 100, Integer.MAX_VALUE}) {
            assertTrue(!PlanetaryOrbitalCollectorRules.isEquatorZ(z), "z=" + z + " must not satisfy equator");
        }

        // Across all 4 horizontal facings, valid placements exist whenever center Z is in [-8, 8].
        Map<Direction, int[]> validControllerRanges = new EnumMap<>(Direction.class);
        validControllerRanges.put(Direction.NORTH, new int[]{-9, 7});
        validControllerRanges.put(Direction.SOUTH, new int[]{-7, 9});
        validControllerRanges.put(Direction.EAST, new int[]{-8, 8});
        validControllerRanges.put(Direction.WEST, new int[]{-8, 8});

        for (Direction facing : List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)) {
            int[] range = validControllerRanges.get(facing);
            for (int ctrlZ = -12; ctrlZ <= 12; ctrlZ++) {
                boolean expected = ctrlZ >= range[0] && ctrlZ <= range[1];
                boolean actual = PlanetaryOrbitalCollectorRules.isCenterAtEquator(
                        new BlockPos(5, 80, ctrlZ), facing);
                assertEquals(expected, actual, "facing=" + facing + ", controllerZ=" + ctrlZ);
            }
        }
    }

    private static void testRecipeTypeIndexNormalization() {
        assertEquals(0, PlanetaryOrbitalCollectorRules.normalizeRecipeTypeIndex(0, 2), "index 0 stays 0");
        assertEquals(1, PlanetaryOrbitalCollectorRules.normalizeRecipeTypeIndex(1, 2), "index 1 stays 1");
        assertEquals(0, PlanetaryOrbitalCollectorRules.normalizeRecipeTypeIndex(2, 2), "index 2 wraps to 0");
        assertEquals(1, PlanetaryOrbitalCollectorRules.normalizeRecipeTypeIndex(-1, 2), "index -1 wraps to 1");
        assertEquals(0, PlanetaryOrbitalCollectorRules.normalizeRecipeTypeIndex(3, 0), "empty types clamps to 0");
    }

    private static void testSourceGuards(Path projectDir) throws IOException {
        String recipeTypesSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/recipe/SFRecipeTypes.java"),
                StandardCharsets.UTF_8);
        assertTrue(recipeTypesSrc.contains("ORBITAL_GAS_COLLECTION_RECIPES = register(\n"
                        + "                    \"orbital_gas_collection\", GTRecipeTypes.MULTIBLOCK)")
                        || recipeTypesSrc.contains("register(\r\n                    \"orbital_gas_collection\", GTRecipeTypes.MULTIBLOCK)")
                        || recipeTypesSrc.contains("register(\"orbital_gas_collection\", GTRecipeTypes.MULTIBLOCK)"),
                "SFRecipeTypes must register orbital_gas_collection as a standalone recipe type");
        assertTrue(!recipeTypesSrc.contains("glimmer_collector"),
                "orbital_gas_collection must not proxy gtceu:glimmer_collector");
        assertTrue(!recipeTypesSrc.contains("copyGTRecipe("),
                "SFRecipeTypes must not retain unused recipe proxying helpers for orbital_gas_collection");
        assertTrue(recipeTypesSrc.contains(".setMaxIOSize(1, 0, 0, 1)"),
                "orbital_gas_collection must have 1 item input and 1 fluid output");
        assertTrue(recipeTypesSrc.contains(".setEUIO(IO.IN)"),
                "orbital_gas_collection must accept EU input");

        String registrySrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/registry/SFOrbitalMachines.java"),
                StandardCharsets.UTF_8);
        assertTrue(registrySrc.contains("multiblock(\"planetary_orbital_collector\", PlanetaryOrbitalCollectorMachine::new)"),
                "SFOrbitalMachines must register planetary_orbital_collector");
        assertTrue(registrySrc.contains("new ResourceLocation(\"gtceu\", \"glimmer_collector\")"),
                "SFOrbitalMachines must resolve gtceu:glimmer_collector");
        assertTrue(registrySrc.contains("GTRegistries.RECIPE_TYPES.get(GLIMMER_COLLECTOR_ID)"),
                "SFOrbitalMachines must look up gtceu:glimmer_collector from GTRegistries.RECIPE_TYPES");
        assertTrue(registrySrc.contains(".recipeTypes(glimmerCollector, SFRecipeTypes.ORBITAL_GAS_COLLECTION_RECIPES)"),
                "planetary_orbital_collector must accept both gtceu:glimmer_collector and superflatcore:orbital_gas_collection");
        assertTrue(registrySrc.contains("new ResourceLocation(\"gtnn\", \"iridium_casing\")"),
                "pattern must reference gtnn:iridium_casing");
        assertTrue(registrySrc.contains("new ResourceLocation(\"gtceu\", \"refined_radiance_frame\")"),
                "pattern must reference gtceu:refined_radiance_frame");
        assertTrue(registrySrc.contains("GTBlocks.COIL_NICHROME"),
                "pattern must reference gtceu:nichrome_coil_block");
        assertTrue(registrySrc.contains("SFBlocks.INCONEL_REINFORCED_CASING"),
                "pattern must reference superflatcore:inconel_reinforced_casing");
        assertTrue(registrySrc.contains("PartAbility.MAINTENANCE).setExactLimit(1)"),
                "pattern must require exactly 1 maintenance hatch");
        assertTrue(registrySrc.contains("PartAbility.PARALLEL_HATCH"),
                "pattern must allow PartAbility.PARALLEL_HATCH");
        assertTrue(!registrySrc.contains("tooltipBuilder"),
                "SFOrbitalMachines must not add unsolicited tooltips");

        String machineSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/machine/PlanetaryOrbitalCollectorMachine.java"),
                StandardCharsets.UTF_8);
        assertTrue(machineSrc.contains("RecipeLogic.putFailureReason(this, recipe, createEquatorFailureComponent())"),
                "PlanetaryOrbitalCollectorMachine must report failure reason via RecipeLogic");
        assertTrue(machineSrc.contains("public boolean beforeWorking(") && machineSrc.contains("public boolean onWorking(")
                        && machineSrc.contains("public void addDisplayText("),
                "PlanetaryOrbitalCollectorMachine must enforce equator requirement in logic and controller display");
        assertTrue(machineSrc.contains("public GTRecipeType getRecipeType(")
                        && machineSrc.contains("public void setActiveRecipeType(")
                        && machineSrc.contains("recipeLogic.markLastRecipeDirty()"),
                "PlanetaryOrbitalCollectorMachine must support controller mode switching cleanly");

        String mainSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/SuperFlatCore.java"),
                StandardCharsets.UTF_8);
        assertTrue(mainSrc.contains("SFOrbitalMachines::registerMachines")
                        && mainSrc.contains("SFOrbitalMachines::addCreativeTabItems"),
                "SuperFlatCore must wire SFOrbitalMachines listeners");
    }

    private static void testAssetsAndLocalization(Path projectDir) throws IOException {
        Path res = projectDir.resolve("src/main/resources");
        Path blockstate = res.resolve("assets/superflatcore/blockstates/planetary_orbital_collector.json");
        Path blockModel = res.resolve("assets/superflatcore/models/block/machine/planetary_orbital_collector.json");
        Path itemModel = res.resolve("assets/superflatcore/models/item/planetary_orbital_collector.json");

        assertTrue(Files.exists(blockstate), "missing blockstate json");
        assertTrue(Files.exists(blockModel), "missing block model json");
        assertTrue(Files.exists(itemModel), "missing item model json");

        JsonObject bsJson = JsonParser.parseString(Files.readString(blockstate, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject variants = bsJson.getAsJsonObject("variants");
        for (String dir : List.of("north", "south", "east", "west")) {
            assertTrue(variants.has("facing=" + dir), "missing blockstate variant facing=" + dir);
        }

        JsonObject bmJson = JsonParser.parseString(Files.readString(blockModel, StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("superflatcore:planetary_orbital_collector", bmJson.get("machine").getAsString(), "machine id in model");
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
        assertEquals("superflatcore:block/machine/planetary_orbital_collector",
                imJson.get("parent").getAsString(), "item model parent");

        JsonObject zh = JsonParser.parseString(
                Files.readString(res.resolve("assets/superflatcore/lang/zh_cn.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("行星轨道采集器", zh.get("block.superflatcore.planetary_orbital_collector").getAsString(), "zh block name");
        assertEquals("轨道气体采集", zh.get("superflatcore.orbital_gas_collection").getAsString(), "zh superflatcore recipe name");
        assertEquals("轨道气体采集", zh.get("gtceu.orbital_gas_collection").getAsString(), "zh gtceu recipe name");
        assertEquals("无法触及赤道位置",
                zh.get(PlanetaryOrbitalCollectorRules.NOT_AT_EQUATOR_KEY).getAsString(), "zh equator error");

        JsonObject en = JsonParser.parseString(
                Files.readString(res.resolve("assets/superflatcore/lang/en_us.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        for (String key : Set.of(
                "block.superflatcore.planetary_orbital_collector",
                "superflatcore.orbital_gas_collection",
                "gtceu.orbital_gas_collection",
                PlanetaryOrbitalCollectorRules.NOT_AT_EQUATOR_KEY)) {
            assertTrue(en.has(key) && !en.get(key).getAsString().isBlank(), "missing en_us key: " + key);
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

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
