package com.oritong.superflatcore.machine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Verifies Heat Exchanger safe parallel math and ensures coolant hardcoding stays removed. */
public final class HeatExchangerRulesTest {
    private HeatExchangerRulesTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        assertEquals(9_544, HeatExchangerRules.computeMaxSafeParallel(1, 10, 1, 225_000),
                "reactor supercritical steam safe parallel");
        assertEquals(Integer.MAX_VALUE, HeatExchangerRules.computeMaxSafeParallel(0, 0),
                "empty fluid amounts fallback");
        assertEquals(Integer.MAX_VALUE, HeatExchangerRules.computeMaxSafeParallel(1, 1, 1),
                "unit fluid amounts");
        assertEquals(1, HeatExchangerRules.computeMaxSafeParallel(Integer.MAX_VALUE, 1),
                "max int fluid amount");

        String source = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/machine/HeatExchangerMachine.java"),
                StandardCharsets.UTF_8);
        assertTrue(!source.contains("DistilledWater"),
                "HeatExchangerMachine must not hardcode DistilledWater coolant");
        assertTrue(!source.contains("heat_exchanger_cooling"),
                "HeatExchangerMachine must not replace recipe with synthetic heat_exchanger_cooling");
        assertTrue(!source.contains("drainDistilledWater"),
                "HeatExchangerMachine must not contain drainDistilledWater");
        assertTrue(source.contains("HeatExchangerRules.computeMaxSafeParallel"),
                "HeatExchangerMachine must guard parallel against 32-bit fluid overflow");
        System.out.println("HeatExchangerRulesTest passed.");
    }

    private static void assertEquals(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + ": expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
