package com.oritong.superflatcore.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Verifies Digester fluid geometry, orientation handling, selection priority, mixin registration, and source guards.
 */
public final class DigesterFluidRenderTest {
    private static final String[][] DIGESTER_PATTERN = {
            {" AAAAA ", " ABBBA ", "  AAA  ", "   H   ", "       "},
            {"AACCCAA", "AD E DA", " DFEFD ", " DGFGD ", "  HHH  "},
            {"ACCCCCA", "B     B", "AF   FA", " G   G ", " HH HH "},
            {"ACCCCCA", "BE   EB", "AE   EA", "HF   FH", " H   H "},
            {"ACCCCCA", "B     B", "AF   FA", " G   G ", " HH HH "},
            {"AACCCAA", "AD E DA", " DFEFD ", " DGFGD ", "  HHH  "},
            {" AAKAA ", " ABBBA ", "  AAA  ", "   H   ", "       "}
    };

    private DigesterFluidRenderTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testSurfaceHeight();
        testOrientationCacheIndices();
        testStandardHorizontalFacings();
        testExtendedFacingsAndPlaneFaceMapping();
        testSelectionPriority();
        testSourceAndMixinGuards(projectDir);
        System.out.println("DigesterFluidRenderTest passed.");
    }

    private static void testSurfaceHeight() {
        float height = DigesterFluidRenderRules.FLUID_LAYER_UP + 1.0f + DigesterFluidRenderRules.SURFACE_FACE_OFFSET;
        assertTrue(Math.abs(height - 2.5f) < 1e-6f, "expected surface height 2.5, got " + height);
        assertEquals("gtceu:digester", DigesterFluidRenderRules.DIGESTER_ID.toString(), "digester resource id");
    }

    private static void testOrientationCacheIndices() {
        Set<Integer> indices = new HashSet<>();
        for (Direction front : Direction.values()) {
            for (Direction upwards : Direction.values()) {
                for (boolean flipped : new boolean[] {false, true}) {
                    int idx = DigesterFluidRenderRules.orientationCacheIndex(front, upwards, flipped);
                    assertTrue(idx >= 0 && idx < DigesterFluidRenderRules.ORIENTATION_CACHE_SIZE,
                            "cache index out of bounds: " + idx);
                    indices.add(idx);
                }
            }
        }
        assertEquals(72, DigesterFluidRenderRules.ORIENTATION_CACHE_SIZE, "cache size");
        assertEquals(72, indices.size(), "expected 72 distinct orientation cache indices");
    }

    private static void testStandardHorizontalFacings() {
        List<Direction> horizontal = List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST);
        for (Direction front : horizontal) {
            Direction back = front.getOpposite();
            Direction left = front.getClockWise();
            Direction right = front.getCounterClockWise();
            List<BlockPos> offsets = DigesterFluidRenderRules.computeOffsets(Direction.UP, back, left, right);
            assertEquals(9, offsets.size(), "offset count for " + front);
            assertEquals(9, new HashSet<>(offsets).size(), "unique offset count for " + front);

            Set<String> seenGrid = new HashSet<>();
            for (BlockPos pos : offsets) {
                assertEquals(2, pos.getY(), "fluid offset Y for " + front);
                int backCoord = pos.getX() * back.getStepX() + pos.getZ() * back.getStepZ();
                int sideCoord = pos.getX() * right.getStepX() + pos.getZ() * right.getStepZ();
                assertTrue(backCoord >= 2 && backCoord <= 4,
                        "backCoord out of range for " + front + ": " + backCoord);
                assertTrue(sideCoord >= -1 && sideCoord <= 1,
                        "sideCoord out of range for " + front + ": " + sideCoord);
                seenGrid.add(backCoord + "," + sideCoord);

                int aisle = 6 - backCoord;
                int col = 3 + sideCoord;
                assertEquals(' ', DIGESTER_PATTERN[aisle][2].charAt(col),
                        "layer 2 interior must be empty at aisle=" + aisle + ", col=" + col);
                assertEquals(' ', DIGESTER_PATTERN[aisle][3].charAt(col),
                        "layer 3 interior must be empty at aisle=" + aisle + ", col=" + col);
            }
            assertEquals(9, seenGrid.size(), "expected full 3x3 grid for " + front);
        }

        // Verify the 3x3 vat perimeter at layer 2 is enclosed by non-space casings on all 4 sides.
        for (int aisle = 2; aisle <= 4; aisle++) {
            assertTrue(DIGESTER_PATTERN[aisle][2].charAt(1) != ' ', "left wall solid at aisle " + aisle);
            assertTrue(DIGESTER_PATTERN[aisle][2].charAt(5) != ' ', "right wall solid at aisle " + aisle);
        }
        for (int col = 2; col <= 4; col++) {
            assertTrue(DIGESTER_PATTERN[1][2].charAt(col) != ' ', "back wall solid at col " + col);
            assertTrue(DIGESTER_PATTERN[5][2].charAt(col) != ' ', "front wall solid at col " + col);
        }
    }

    private static void testExtendedFacingsAndPlaneFaceMapping() {
        List<BlockPos> upsideDown = DigesterFluidRenderRules.computeOffsets(
                Direction.DOWN, Direction.SOUTH, Direction.EAST, Direction.WEST);
        assertEquals(9, upsideDown.size(), "upside-down offset count");
        assertEquals(9, new HashSet<>(upsideDown).size(), "unique upside-down offsets");
        for (BlockPos pos : upsideDown) {
            assertEquals(-2, pos.getY(), "upside-down fluid offset Y");
        }

        List<BlockPos> sideEast = DigesterFluidRenderRules.computeOffsets(
                Direction.EAST, Direction.SOUTH, Direction.UP, Direction.DOWN);
        assertEquals(9, sideEast.size(), "east-up offset count");
        assertEquals(9, new HashSet<>(sideEast).size(), "unique east-up offsets");
        for (BlockPos pos : sideEast) {
            assertEquals(2, pos.getX(), "east-up fluid offset X");
        }

        List<BlockPos> sideWest = DigesterFluidRenderRules.computeOffsets(
                Direction.WEST, Direction.SOUTH, Direction.DOWN, Direction.UP);
        assertEquals(9, sideWest.size(), "west-up offset count");
        assertEquals(9, new HashSet<>(sideWest).size(), "unique west-up offsets");
        for (BlockPos pos : sideWest) {
            assertEquals(-2, pos.getX(), "west-up fluid offset X");
        }

        assertEquals(Direction.UP, DigesterFluidRenderRules.toFluidPlaneFace(Direction.UP), "UP face");
        assertEquals(Direction.DOWN, DigesterFluidRenderRules.toFluidPlaneFace(Direction.DOWN), "DOWN face");
        assertEquals(Direction.SOUTH, DigesterFluidRenderRules.toFluidPlaneFace(Direction.NORTH), "NORTH swapped");
        assertEquals(Direction.NORTH, DigesterFluidRenderRules.toFluidPlaneFace(Direction.SOUTH), "SOUTH swapped");
        assertEquals(Direction.WEST, DigesterFluidRenderRules.toFluidPlaneFace(Direction.EAST), "EAST swapped");
        assertEquals(Direction.EAST, DigesterFluidRenderRules.toFluidPlaneFace(Direction.WEST), "WEST swapped");
    }

    private static void testSelectionPriority() {
        assertEquals("in1",
                DigesterFluidRenderRules.selectFirstNonNull(List.of("in1", "in2"), List.of("out1")),
                "first primary wins");
        assertEquals("in2",
                DigesterFluidRenderRules.selectFirstNonNull(Arrays.asList(null, "in2"), List.of("out1")),
                "skips null primary entries");
        assertEquals("out1",
                DigesterFluidRenderRules.selectFirstNonNull(List.of(), List.of("out1", "out2")),
                "falls back to output when primary empty");
        assertEquals("out2",
                DigesterFluidRenderRules.selectFirstNonNull(Arrays.asList((String) null), Arrays.asList(null, "out2")),
                "falls back and skips null output entries");
        assertEquals(null,
                DigesterFluidRenderRules.selectFirstNonNull(null, null),
                "null lists return null");
    }

    private static void testSourceAndMixinGuards(Path projectDir) throws IOException {
        Path mixinsPath = projectDir.resolve("src/main/resources/superflatcore.mixins.json");
        JsonObject mixinsJson = JsonParser.parseString(Files.readString(mixinsPath, StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertTrue(!arrayContains(mixinsJson.getAsJsonArray("mixins"), "client.UnbakedMachineModelMixin"),
                "UnbakedMachineModelMixin must not be in common mixins");
        assertTrue(arrayContains(mixinsJson.getAsJsonArray("client"), "client.UnbakedMachineModelMixin"),
                "UnbakedMachineModelMixin must be in client mixins");

        Path clientRoot = projectDir.resolve("src/main/java/com/oritong/superflatcore/client");
        String regSrc = Files.readString(clientRoot.resolve("SFClientRegistration.java"), StandardCharsets.UTF_8);
        assertTrue(regSrc.contains("DynamicRenderManager.register(SuperFlatCore.id(\"digester_fluid\"), DigesterFluidDynamicRender.TYPE)"),
                "SFClientRegistration must register digester_fluid dynamic render type");

        String renderSrc = Files.readString(clientRoot.resolve("DigesterFluidDynamicRender.java"), StandardCharsets.UTF_8);
        assertTrue(renderSrc.contains("isFormed()") && renderSrc.contains("isActive()"),
                "renderer must guard isFormed() and isActive()");
        assertTrue(renderSrc.contains("renderFluids"),
                "renderer must respect GTCEu renderFluids config");
        assertTrue(renderSrc.contains("pushPose()") && renderSrc.contains("popPose()"),
                "renderer must wrap drawPlane in pushPose/popPose");
        assertTrue(renderSrc.contains("LightTexture.FULL_BRIGHT"),
                "renderer must force full bright light");
        assertTrue(renderSrc.contains("shouldRenderOffScreen") && renderSrc.contains("return true;"),
                "renderer must return true for shouldRenderOffScreen");
        assertTrue(!renderSrc.contains("cachedFluid") && !renderSrc.contains("cachedRecipe"),
                "renderer must not hold mutable per-renderer cachedFluid/cachedRecipe fields");
        assertTrue(renderSrc.contains("RelativeDirection.UP.getRelative")
                        && renderSrc.contains("RelativeDirection.BACK.getRelative")
                        && renderSrc.contains("RelativeDirection.LEFT.getRelative")
                        && renderSrc.contains("RelativeDirection.RIGHT.getRelative"),
                "DigesterFluidDynamicRender must derive orientation axes from RelativeDirection");
        assertTrue(renderSrc.contains("OFFSET_CACHE[index]"),
                "DigesterFluidDynamicRender must cache computed offsets per orientation");
        assertTrue(renderSrc.contains("if (recipe == null)"),
                "DigesterFluidDynamicRender must guard null recipe");
        int inputsIdx = renderSrc.indexOf("recipe.inputs");
        int outputsIdx = renderSrc.indexOf("recipe.outputs");
        assertTrue(inputsIdx >= 0 && outputsIdx > inputsIdx,
                "DigesterFluidDynamicRender must inspect recipe.inputs before recipe.outputs");

        String rulesSrc = Files.readString(clientRoot.resolve("DigesterFluidRenderRules.java"), StandardCharsets.UTF_8);
        assertTrue(!rulesSrc.contains("com.gregtechceu.gtceu"),
                "DigesterFluidRenderRules must remain pure with no GTCEu imports");
    }

    private static boolean arrayContains(JsonArray array, String target) {
        if (array == null) {
            return false;
        }
        for (JsonElement element : array) {
            if (target.equals(element.getAsString())) {
                return true;
            }
        }
        return false;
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
