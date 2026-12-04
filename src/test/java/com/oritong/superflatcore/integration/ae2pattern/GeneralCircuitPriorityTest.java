package com.oritong.superflatcore.integration.ae2pattern;

import java.util.List;
import java.util.Map;

/** Pure policy checks, without a running Minecraft client or recipe-viewer state. */
public final class GeneralCircuitPriorityTest {
    public static void main(String[] args) {
        for (String tier : List.of("ulv", "lv", "mv", "hv", "ev", "iv", "luv", "zpm", "uv",
                "uhv", "uev", "uiv", "uxv", "opv", "max")) {
            check(GeneralCircuitPriority.isGeneralCircuit("kubejs", "general_circuit_" + tier), tier);
        }
        check(!GeneralCircuitPriority.isGeneralCircuit("othermod", "general_circuit_lv"), "wrong namespace");
        check(!GeneralCircuitPriority.isGeneralCircuit("kubejs", "general_circuit_mega"), "unknown tier");
        check(!GeneralCircuitPriority.isGeneralCircuit("kubejs", "general_circuit_lv_extra"), "suffix");
        check(!GeneralCircuitPriority.isGeneralCircuit("kubejs", "general_circuit_"), "missing tier");

        String circuit = "lv circuit";
        String bookmark = "bookmarked electronic circuit";
        Map<String, Integer> original = Map.of(circuit, 0, bookmark, Integer.MAX_VALUE, "stock", 120);
        var preferred = GeneralCircuitPriority.prioritize(original, List.of(circuit));
        check(preferred.get(circuit) > preferred.get(bookmark), "craftable circuit outranks EAEP bookmark");
        check(preferred.get(bookmark) > preferred.get("stock"), "other priorities retain their order");
        check(original.get(circuit) == 0 && original.get(bookmark) == Integer.MAX_VALUE,
                "do not mutate another mod's priority map");

        var notCraftable = GeneralCircuitPriority.prioritize(original, List.of());
        check(notCraftable.equals(original), "stored-only or unavailable circuits do not get a preference");

        var craftableWithoutStock = GeneralCircuitPriority.prioritize(Map.of(bookmark, 3), List.of(circuit));
        check(craftableWithoutStock.get(circuit) > craftableWithoutStock.get(bookmark),
                "zero-stock craftable circuit is still preferred");
        var multiple = GeneralCircuitPriority.prioritize(original, List.of(circuit, "hv circuit"));
        check(multiple.get(circuit) > multiple.get(bookmark)
                && multiple.get("hv circuit") > multiple.get(bookmark), "all craftable circuit tiers are preferred");
        System.out.println("General circuit priority checks passed");
    }

    private static void check(boolean value, String description) {
        if (!value) {
            throw new AssertionError(description);
        }
    }
}
