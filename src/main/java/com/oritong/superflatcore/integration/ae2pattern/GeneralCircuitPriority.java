package com.oritong.superflatcore.integration.ae2pattern;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Priority policy independent of the recipe viewer and its bookmark implementation. */
public final class GeneralCircuitPriority {
    private static final Set<String> TIERS = Set.of(
            "ulv", "lv", "mv", "hv", "ev", "iv", "luv", "zpm", "uv", "uhv",
            "uev", "uiv", "uxv", "opv", "max");
    private static final String PREFIX = "general_circuit_";

    private GeneralCircuitPriority() {
    }

    public static boolean isGeneralCircuit(String namespace, String path) {
        return "kubejs".equals(namespace) && path.startsWith(PREFIX)
                && TIERS.contains(path.substring(PREFIX.length()));
    }

    public static <K> Map<K, Integer> prioritize(Map<K, Integer> original, Collection<K> craftableCircuits) {
        if (craftableCircuits.isEmpty()) {
            return original;
        }
        Map<K, Integer> result = new HashMap<>(original);
        // EAEP bookmarks may already use MAX_VALUE. Reserve that rank for the
        // explicitly requested, craftable circuits after all viewer priorities ran.
        result.replaceAll((key, priority) -> Math.min(priority, Integer.MAX_VALUE - 1));
        for (K circuit : craftableCircuits) {
            result.put(circuit, Integer.MAX_VALUE);
        }
        return result;
    }
}
