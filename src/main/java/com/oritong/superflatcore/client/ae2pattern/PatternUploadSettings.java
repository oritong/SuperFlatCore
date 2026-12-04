package com.oritong.superflatcore.client.ae2pattern;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Client preferences belong to the upload UI, rather than a server-wide setting. */
public final class PatternUploadSettings {
    private static PatternUploadSettings instance;
    private final Path path = FMLPaths.CONFIGDIR.get().resolve("superflatcore/pattern_upload.json");
    private final Map<String, String> mappings = new TreeMap<>();
    private final Set<String> pinned = new HashSet<>();
    private boolean autoUpload = true;
    private boolean showMappings = true;

    private PatternUploadSettings() {
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            var root = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            if (root.has("autoUploadUniqueMatch")) autoUpload = root.get("autoUploadUniqueMatch").getAsBoolean();
            if (root.has("showMappings")) showMappings = root.get("showMappings").getAsBoolean();
            if (root.has("mappings")) root.getAsJsonObject("mappings").entrySet()
                    .forEach(entry -> mappings.put(entry.getKey(), entry.getValue().getAsString()));
            if (root.has("pinned")) root.getAsJsonArray("pinned").forEach(entry -> pinned.add(entry.getAsString()));
        } catch (IOException | RuntimeException error) {
            LogManager.getLogger().warn("Unable to read pattern upload settings {}", path, error);
        }
    }

    public static PatternUploadSettings get() {
        if (instance == null) instance = new PatternUploadSettings();
        return instance;
    }

    public boolean autoUpload() { return autoUpload; }
    public boolean showMappings() { return showMappings; }
    public boolean isPinned(String name) { return pinned.contains(name); }
    public Map<String, String> mappings() { return Map.copyOf(mappings); }

    public boolean toggleAutoUpload() { autoUpload = !autoUpload; return save(); }
    public boolean toggleMappings() { showMappings = !showMappings; return save(); }
    public boolean togglePinned(String name) {
        if (!pinned.remove(name)) pinned.add(name);
        return save();
    }

    public boolean putMapping(String key, String value) {
        String normalized = key.strip().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || value.isBlank()
                || (!normalized.contains(":") && ambiguousPaths().contains(normalized))) {
            return false;
        }
        mappings.put(normalized, value.strip());
        return save();
    }

    public boolean removeMapping(String key) {
        mappings.remove(key.strip().toLowerCase(Locale.ROOT));
        return save();
    }

    public String resolve(String key, String title) {
        return PatternUploadRules.resolve(key, title, mappings, ambiguousPaths());
    }

    private Set<String> ambiguousPaths() {
        Map<String, Integer> counts = new HashMap<>();
        BuiltInRegistries.RECIPE_TYPE.keySet().forEach(id -> counts.merge(id.getPath(), 1, Integer::sum));
        Set<String> ambiguous = new HashSet<>();
        counts.forEach((key, count) -> { if (count > 1) ambiguous.add(key); });
        return ambiguous;
    }

    private boolean save() {
        var root = new JsonObject();
        root.addProperty("autoUploadUniqueMatch", autoUpload);
        root.addProperty("showMappings", showMappings);
        var gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        root.add("mappings", gson.toJsonTree(mappings));
        root.add("pinned", gson.toJsonTree(pinned.stream().sorted().toList()));
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, gson.toJson(root));
            return true;
        } catch (IOException error) {
            LogManager.getLogger().warn("Unable to save pattern upload settings {}", path, error);
            return false;
        }
    }
}
