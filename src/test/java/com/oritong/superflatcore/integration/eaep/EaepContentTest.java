package com.oritong.superflatcore.integration.eaep;

import com.google.gson.*;
import com.oritong.superflatcore.integration.eaep.ae.wireless.LabelNetworkRegistry;
import com.oritong.superflatcore.integration.eaep.content.crafting.EPlusCraftingUnitType;
import com.oritong.superflatcore.integration.eaep.compat.VirtualCraftingExecution;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipFile;

/** Validates the exact runtime hooks and complete resource graph without creating a game world. */
public final class EaepContentTest {
    private static final Set<String> IDS = Set.of("wireless_transceiver", "labeled_wireless_transceiver",
            "channel_card", "virtual_crafting_card", "mirror_pattern_provider", "mirror_pattern_binding_tool",
            "4x_crafting_accelerator", "16x_crafting_accelerator", "64x_crafting_accelerator",
            "256x_crafting_accelerator", "1024x_crafting_accelerator");
    private static final Map<String, ClassNode> TARGETS = new HashMap<>();

    public static void main(String[] args) throws Exception {
        Path project = Path.of(args[0]);
        for (int i = 1; i < args.length; i++) {
            try (var jar = new ZipFile(args[i])) {
                for (var entries = jar.entries(); entries.hasMoreElements();) {
                    var entry = entries.nextElement();
                    if (entry.getName().endsWith(".class")) {
                        var node = new ClassNode();
                        new ClassReader(jar.getInputStream(entry)).accept(node, ClassReader.SKIP_CODE);
                        TARGETS.put(node.name, node);
                    }
                }
            }
        }
        var config = JsonParser.parseString(Files.readString(project.resolve("src/main/resources/superflatcore.mixins.json"))).getAsJsonObject();
        int hooks = 0;
        for (String side : List.of("mixins", "client")) {
            for (var entry : config.getAsJsonArray(side)) {
                String name = entry.getAsString();
                if (!name.startsWith("eaep.")) continue;
                var mixin = readClass("com/oritong/superflatcore/mixin/" + name.replace('.', '/'));
                var annotation = annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations).stream()
                        .filter(a -> a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")).findFirst().orElseThrow();
                var targetNames = new ArrayList<String>();
                Object values = value(annotation, "value");
                if (values instanceof List<?> types) for (var type : types) targetNames.add(((Type) type).getInternalName());
                Object targets = value(annotation, "targets");
                if (targets instanceof List<?> names) for (var target : names) targetNames.add(target.toString().replace('.', '/'));
                for (String targetName : targetNames) {
                    if (!TARGETS.containsKey(targetName)) {
                        // Minecraft targets are remapped/verified by the Mixin annotation processor.
                        check(targetName.startsWith("net/minecraft/"), "Missing target " + targetName);
                        continue;
                    }
                    for (var field : mixin.fields) {
                        if (annotations(field.visibleAnnotations, field.invisibleAnnotations).stream()
                                .anyMatch(a -> a.desc.endsWith("/Shadow;"))) {
                            check(findField(targetName, field.name), name + ": missing shadow field " + field.name);
                        }
                    }
                    for (var method : mixin.methods) {
                        for (var a : annotations(method.visibleAnnotations, method.invisibleAnnotations)) {
                            if (a.desc.endsWith("/Shadow;")) {
                                check(findMethod(targetName, method.name + method.desc), name + ": missing shadow " + method.name);
                            }
                            var selectors = value(a, "method");
                            if (selectors instanceof List<?> list) {
                                for (var selector : list) {
                                    String text = selector.toString();
                                    check(findMethod(targetName, text), name + ": missing injection " + text);
                                    hooks++;
                                }
                            }
                            if (a.desc.endsWith("/Accessor;")) {
                                String field = (String) value(a, "value");
                                check(findField(targetName, field), name + ": missing accessor " + field);
                                hooks++;
                            }
                            if (a.desc.endsWith("/Invoker;")) {
                                String called = (String) value(a, "value");
                                check(findMethod(targetName, called), name + ": missing invoker " + called);
                                hooks++;
                            }
                        }
                    }
                }
            }
        }
        net.minecraftforge.registries.EaepMigrationTestHarness.verify();
        Path root = project.resolve("src/main/resources/eaep_fallback");
        Set<String> recipes = new HashSet<>();
        try (var files = Files.walk(root.resolve("data/superflatcore/recipes"))) {
            for (var path : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                var recipe = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
                String result = recipe.getAsJsonObject("result").get("item").getAsString();
                if (result.startsWith("superflatcore:")) recipes.add(result.substring("superflatcore:".length()));
            }
        }
        check(recipes.equals(IDS), "Recipe set must cover exactly the 11 requested items: " + recipes);
        var lang = JsonParser.parseString(Files.readString(root.resolve("assets/superflatcore/lang/zh_cn.json"))).getAsJsonObject();
        try (var files = Files.walk(project.resolve("src/main/java/com/oritong/superflatcore/integration/eaep"))) {
            var keys = java.util.regex.Pattern.compile("\"((?:(?:item|block)\\.superflatcore|(?:tooltip\\.)?extendedae_plus)\\.[a-zA-Z0-9_.]+)\"");
            for (var source : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                var matcher = keys.matcher(Files.readString(source));
                while (matcher.find()) {
                    String key = matcher.group(1);
                    if (key.endsWith(".")) continue;
                    check(lang.has(key), "Missing Chinese translation " + key);
                }
            }
        }
        for (String screen : List.of("pattern_provider", "ex_pattern_provider", "adv_pattern_provider", "small_adv_pattern_provider")) {
            var style = JsonParser.parseString(readJarResource(args, "assets/ae2/screens/" + screen + ".json")).getAsJsonObject();
            check(style.getAsJsonArray("includes").toString().contains("common/common.json"), "Provider must include common upgrade panel style");
        }
        var commonStyle = JsonParser.parseString(readJarResource(args, "assets/ae2/screens/common/common.json")).getAsJsonObject();
        check(commonStyle.getAsJsonObject("widgets").has("upgrades"), "Upgrade panel layout must exist");
        for (String id : IDS) {
            check(Files.exists(root.resolve("assets/superflatcore/models/item/" + id + ".json")), "Missing item model " + id);
            check(lang.has("item.superflatcore." + id) || lang.has("block.superflatcore." + id), "Missing Chinese name " + id);
            if (id.contains("transceiver") || id.contains("accelerator") || id.equals("mirror_pattern_provider")) {
                check(Files.exists(root.resolve("assets/superflatcore/blockstates/" + id + ".json")), "Missing blockstate " + id);
                check(Files.exists(root.resolve("data/superflatcore/loot_tables/blocks/" + id + ".json")), "Missing loot " + id);
            }
        }
        try (var files = Files.walk(root.resolve("assets/superflatcore"))) {
            for (var path : files.filter(p -> p.toString().endsWith(".json") && !p.toString().contains("lang")).toList()) {
                validateReferences(root, JsonParser.parseString(Files.readString(path)));
            }
        }
        int[] expected = {4, 16, 64, 256, 1024};
        for (int i = 0; i < expected.length; i++) check(EPlusCraftingUnitType.values()[i].getAcceleratorThreads() == expected[i], "Accelerator threads");
        check("中文_Alpha-12".equals(LabelNetworkRegistry.normalizeLabel(" 中文_Alpha-12 ")), "Label unicode/trim");
        check(LabelNetworkRegistry.normalizeLabel("a/b") == null, "Illegal label");
        check(LabelNetworkRegistry.normalizeLabel(" ") == null, "Empty label");
        check(Files.exists(root.resolve("assets/superflatcore/textures/gui/show_ae2_inventory_on.png")), "Missing enabled overlay button");
        check(Files.exists(root.resolve("assets/superflatcore/textures/gui/show_ae2_inventory_off.png")), "Missing disabled overlay button");
        Object cpu = new Object(), otherCpu = new Object(), job = new Object(), otherJob = new Object();
        VirtualCraftingExecution.begin(cpu, job);
        check(VirtualCraftingExecution.currentLogic() == cpu, "Track actual executing CPU");
        VirtualCraftingExecution.request(otherCpu, job);
        check(!VirtualCraftingExecution.end(cpu, job), "Other CPU must not finish");
        VirtualCraftingExecution.begin(cpu, job);
        VirtualCraftingExecution.request(cpu, job);
        check(VirtualCraftingExecution.end(cpu, job), "Successful final dispatch completes after execution");
        VirtualCraftingExecution.begin(cpu, job);
        VirtualCraftingExecution.request(cpu, job);
        check(!VirtualCraftingExecution.end(cpu, otherJob), "Changed job must not finish");
        VirtualCraftingExecution.begin(cpu, job);
        check(!VirtualCraftingExecution.end(cpu, job), "No successful dispatch must not finish");
        check(VirtualCraftingExecution.currentLogic() == null, "Clear execution context");
        System.out.println("Verified " + hooks + " runtime hooks, 11 recipes, names, model/texture graph, accelerator tiers and label rules");
    }

    private static String readJarResource(String[] jars, String resource) throws IOException {
        for (int i = 1; i < jars.length; i++) {
            try (var jar = new ZipFile(jars[i])) {
                var entry = jar.getEntry(resource);
                if (entry != null) return new String(jar.getInputStream(entry).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            }
        }
        throw new AssertionError("Missing runtime resource " + resource);
    }

    private static void validateReferences(Path root, JsonElement element) {
        if (element.isJsonObject()) for (var entry : element.getAsJsonObject().entrySet()) validateReferences(root, entry.getValue());
        else if (element.isJsonArray()) for (var value : element.getAsJsonArray()) validateReferences(root, value);
        else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String ref = element.getAsString();
            if (!ref.startsWith("superflatcore:")) return;
            String path = ref.substring("superflatcore:".length());
            if (path.matches("block/crafting/[0-9]+x_accelerator_formed_v2")) return; // Native AE2 connected model.
            check(Files.exists(root.resolve("assets/superflatcore/models/" + path + ".json"))
                    || Files.exists(root.resolve("assets/superflatcore/textures/" + path + ".png")), "Missing model/texture " + ref);
        }
    }
    private static ClassNode readClass(String name) throws IOException {
        try (var in = EaepContentTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            var node = new ClassNode(); new ClassReader(in).accept(node, 0); return node;
        }
    }
    private static boolean findMethod(String owner, String selector) {
        var node = TARGETS.get(owner);
        if (node == null) return false;
        if (node.methods.stream().anyMatch(m -> selector.equals(m.name) || selector.equals(m.name + m.desc))) return true;
        return !selector.startsWith("<init>") && findMethod(node.superName, selector);
    }
    private static boolean findField(String owner, String field) {
        var node = TARGETS.get(owner);
        return node != null && (node.fields.stream().anyMatch(f -> f.name.equals(field)) || findField(node.superName, field));
    }
    private static List<AnnotationNode> annotations(List<AnnotationNode> first, List<AnnotationNode> second) {
        var list = new ArrayList<AnnotationNode>(); if (first != null) list.addAll(first); if (second != null) list.addAll(second); return list;
    }
    private static Object value(AnnotationNode a, String key) {
        if (a.values != null) for (int i = 0; i < a.values.size(); i += 2) if (a.values.get(i).equals(key)) return a.values.get(i + 1);
        return null;
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
