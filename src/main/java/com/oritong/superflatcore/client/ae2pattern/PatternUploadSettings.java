package com.oritong.superflatcore.client.ae2pattern;

import com.oritong.chocomocha_core.api.config.JsonConfig;
import com.oritong.chocomocha_core.api.platform.ChocoPlatform;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadRules;
import net.minecraft.core.registries.BuiltInRegistries;

import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Client preferences for the pattern upload UI, backed by ChocoMochaCore's JsonConfig. */
public final class PatternUploadSettings {
    private static PatternUploadSettings instance;

    private final JsonConfig<SettingsData> config;
    private Set<String> cachedAmbiguousPaths;

    public static final class SettingsData {
        public boolean autoUploadUniqueMatch = true;
        public boolean showMappings = true;
        public Map<String, String> mappings = new TreeMap<>();
        public Set<String> pinned = new HashSet<>();
    }

    private PatternUploadSettings() {
        Path path = ChocoPlatform.services().configDir().resolve("superflatcore/pattern_upload.json");
        this.config = new JsonConfig<>(path, SettingsData.class, SettingsData::new);
        SettingsData data = this.config.get();
        normalizeLoadedData(data);
    }

    private static void normalizeLoadedData(SettingsData data) {
        if (data.mappings == null) {
            data.mappings = new TreeMap<>();
        }
        if (data.pinned == null) {
            data.pinned = new HashSet<>();
        }
    }

    public static PatternUploadSettings get() {
        if (instance == null) {
            instance = new PatternUploadSettings();
        }
        return instance;
    }

    public boolean autoUpload() {
        return config.get().autoUploadUniqueMatch;
    }

    public boolean showMappings() {
        return config.get().showMappings;
    }

    public boolean isPinned(String name) {
        return config.get().pinned.contains(name);
    }

    public Map<String, String> mappings() {
        return Map.copyOf(config.get().mappings);
    }

    public boolean toggleAutoUpload() {
        return update(data -> data.autoUploadUniqueMatch = !data.autoUploadUniqueMatch);
    }

    public boolean toggleMappings() {
        return update(data -> data.showMappings = !data.showMappings);
    }

    public boolean togglePinned(String name) {
        return update(data -> {
            if (!data.pinned.remove(name)) {
                data.pinned.add(name);
            }
        });
    }

    public boolean putMapping(String key, String value) {
        String normalized = key.strip().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || value.isBlank()
                || (!normalized.contains(":") && ambiguousPaths().contains(normalized))) {
            return false;
        }
        return update(data -> {
            Map<String, String> sorted = new TreeMap<>(data.mappings);
            sorted.put(normalized, value.strip());
            data.mappings = sorted;
        });
    }

    public boolean removeMapping(String key) {
        String normalized = key.strip().toLowerCase(Locale.ROOT);
        return update(data -> data.mappings.remove(normalized));
    }

    public String resolve(String key, String title) {
        return PatternUploadRules.resolve(key, title, config.get().mappings, ambiguousPaths());
    }

    private Set<String> ambiguousPaths() {
        if (cachedAmbiguousPaths == null) {
            Map<String, Integer> counts = new HashMap<>();
            BuiltInRegistries.RECIPE_TYPE.keySet().forEach(id -> counts.merge(id.getPath(), 1, Integer::sum));
            Set<String> ambiguous = new HashSet<>();
            counts.forEach((key, count) -> {
                if (count > 1) {
                    ambiguous.add(key);
                }
            });
            cachedAmbiguousPaths = Collections.unmodifiableSet(ambiguous);
        }
        return cachedAmbiguousPaths;
    }

    private boolean update(java.util.function.Consumer<SettingsData> editor) {
        try {
            config.update(data -> {
                normalizeLoadedData(data);
                editor.accept(data);
            });
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
