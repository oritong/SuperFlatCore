package com.oritong.superflatcore.integration.ae2pattern;

import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Shared matching rules for manual selection and automatic upload. */
public final class PatternUploadRules {
    private PatternUploadRules() {
    }

    public static String resolve(String id, String title, Map<String, String> mappings, Set<String> ambiguousPaths) {
        String key = id == null ? "" : id.strip();
        String exact = mappings.get(key.toLowerCase(Locale.ROOT));
        if (exact != null) {
            return exact;
        }
        String path = key.substring(key.indexOf(':') + 1);
        if (ambiguousPaths.contains(path)) {
            return key; // Do not silently cross two mods with the same recipe type path.
        }
        String alias = mappings.get(path.toLowerCase(Locale.ROOT));
        if (alias != null) {
            return alias;
        }
        return title == null || title.isBlank() ? path : title;
    }

    public static boolean matches(String name, String query) {
        return name.toLowerCase(Locale.ROOT).contains(query.strip().toLowerCase(Locale.ROOT));
    }

    public static <T> T uniqueMatch(Collection<T> entries, String query, Function<T, String> name,
                                    Function<T, String> group) {
        if (query == null || query.isBlank()) {
            return null;
        }
        var groups = entries.stream().filter(entry -> matches(name.apply(entry), query))
                .collect(Collectors.toMap(group, Function.identity(), (first, second) -> first));
        return groups.size() == 1 ? groups.values().iterator().next() : null;
    }
}
