package com.oritong.superflatcore.integration.ae2pattern;

import com.oritong.superflatcore.asm.JeiStockOverlayPatch;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipFile;

/** Verify hooks against the actual AE2 dependency without booting Minecraft. */
public final class PatternUploadIntegrationTest {
    public static void main(String[] args) throws IOException {
        try (var ae2 = new ZipFile(args[0])) {
            verifyHooks(ae2, "client/AE2PatternEncodeButtonMixin", "appeng/client/gui/me/items/PatternEncodingTermScreen");
            verifyHooks(ae2, "client/AE2JeiPatternRecipeMixin", "appeng/integration/modules/jei/transfer/EncodePatternTransferHandler");
            verifyHooks(ae2, "client/AE2EmiPatternRecipeMixin", "appeng/integration/modules/emi/EmiEncodePatternHandler");
            verifyHooks(ae2, "client/AE2GeneralCircuitPriorityMixin", "appeng/integration/modules/jeirei/EncodingHelper");
            verifyHooks(ae2, "client/AE2BookmarkPriorityMixin", "appeng/integration/modules/jeirei/EncodingHelper");
            verifyBlockingInputs(ae2, "appeng/helpers/patternprovider/PatternProviderLogic");
            verifyHooks(ae2, "AE2StockCounterMixin", "appeng/api/stacks/VariantCounter");
            ClassNode counter;
            try (var stream = ae2.getInputStream(ae2.getEntry("appeng/api/stacks/VariantCounter.class"))) {
                counter = read(stream);
            }
            check(counter.methods.stream().anyMatch(method -> method.name.equals("get")
                    && method.desc.equals("(Lappeng/api/stacks/AEKey;)J")), "stock counter get shadow");
            check(counter.methods.stream().anyMatch(method -> method.name.equals("set")
                    && method.desc.equals("(Lappeng/api/stacks/AEKey;J)V")), "stock counter set shadow");
        }
        try (var advancedAe = new ZipFile(args[2])) {
            verifyBlockingInputs(advancedAe, "net/pedroksl/advanced_ae/common/logic/AdvPatternProviderLogic");
        }
        var circuitCell = readResource("com/oritong/superflatcore/integration/ae2/InfiniteProgrammedCircuitCell.class");
        boolean reportsInfiniteCount = false;
        for (var method : circuitCell.methods) {
            if (!method.name.startsWith("lambda$getAvailableStacks$")) continue;
            for (var instruction : method.instructions) {
                if (instruction instanceof LdcInsnNode constant
                        && Long.valueOf(Long.MAX_VALUE).equals(constant.cst)) reportsInfiniteCount = true;
            }
        }
        check(reportsInfiniteCount, "circuit cell advertises 9.22E instead of the old 32-bit quantity");
        try (var jei = new ZipFile(args[1])) {
            ClassNode renderer;
            try (var stream = jei.getInputStream(jei.getEntry("mezz/jei/gui/overlay/ingredients/IngredientListRenderer.class"))) {
                renderer = read(stream);
            }
            var original = renderer.methods.stream().filter(method -> method.name.equals("render")
                    && method.desc.equals(JeiStockOverlayPatch.DESCRIPTOR)).findFirst().orElseThrow();
            renderer.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, JeiStockOverlayPatch.HOOK,
                    JeiStockOverlayPatch.DESCRIPTOR, null, null));
            JeiStockOverlayPatch.apply(renderer);
            check(original.name.equals(JeiStockOverlayPatch.ORIGINAL), "original JEI render is preserved");
            var wrapper = renderer.methods.stream().filter(method -> method.name.equals("render")
                    && method.desc.equals(JeiStockOverlayPatch.DESCRIPTOR)).findFirst().orElseThrow();
            var calls = new ArrayList<String>();
            for (var instruction : wrapper.instructions) {
                if (instruction instanceof MethodInsnNode call) calls.add(call.name);
            }
            check(calls.equals(List.of(JeiStockOverlayPatch.ORIGINAL, JeiStockOverlayPatch.HOOK)),
                    "stock overlay draws once after original JEI render, preserving its receiver");
        }
        var button = readResource("com/oritong/superflatcore/client/ae2pattern/PatternUploadClient$1.class");
        check(button.superName.equals("appeng/client/gui/widgets/IconButton"), "AE2 tooltip owner");
        boolean hasLabel = false;
        for (var method : button.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call) {
                    check(!call.desc.equals("(Lnet/minecraft/client/gui/components/Tooltip;)V"),
                            "upload button must not enable a second, vanilla tooltip");
                    if (call.desc.equals("(Lnet/minecraft/network/chat/Component;)V")) hasLabel = true;
                }
            }
        }
        check(hasLabel, "AE2 tooltip still has a label");
        System.out.println("AE2 upload/bookmark/recipe hooks, provider circuit-blocking hooks, JEI stock wrapper and single tooltip path verified");
    }

    private static void verifyBlockingInputs(ZipFile jar, String targetName) throws IOException {
        verifyHooks(jar, "AE2PatternProviderBlockingMixin", targetName);
        ClassNode target;
        try (var stream = jar.getInputStream(jar.getEntry(targetName + ".class"))) {
            target = read(stream);
        }
        check(target.fields.stream().anyMatch(field -> field.name.equals("patternInputs")
                && field.desc.equals("Ljava/util/Set;") && (field.access & Opcodes.ACC_FINAL) != 0),
                targetName + " blocking input shadow matches the runtime field");
        boolean normalizesInputs = false;
        boolean checksBlockingInputs = false;
        for (var method : target.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call) {
                    if (method.name.equals("updatePatterns") && call.owner.equals("appeng/api/stacks/AEKey")
                            && call.name.equals("dropSecondary")) normalizesInputs = true;
                    if (method.name.equals("pushPattern") && call.name.equals("containsPatternInput")
                            && call.desc.equals("(Ljava/util/Set;)Z")) checksBlockingInputs = true;
                }
            }
        }
        check(normalizesInputs, targetName + " circuit configurations share a normalized blocking key");
        check(checksBlockingInputs, targetName + " dispatch uses the blocking input set");
    }

    private static void verifyHooks(ZipFile ae2, String mixinName, String targetName) throws IOException {
        var mixin = readResource("com/oritong/superflatcore/mixin/" + mixinName + ".class");
        ClassNode target;
        try (var stream = ae2.getInputStream(ae2.getEntry(targetName + ".class"))) {
            target = read(stream);
        }
        int checked = 0;
        for (var method : mixin.methods) {
            List<AnnotationNode> annotations = new ArrayList<>();
            if (method.visibleAnnotations != null) annotations.addAll(method.visibleAnnotations);
            if (method.invisibleAnnotations != null) annotations.addAll(method.invisibleAnnotations);
            for (var annotation : annotations) {
                if (!annotation.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/")) continue;
                @SuppressWarnings("unchecked")
                var selectors = (List<String>) value(annotation, "method");
                if (selectors == null) continue;
                List<MethodNode> selected = new ArrayList<>();
                for (String selector : selectors) {
                    var matches = target.methods.stream().filter(candidate -> selector.equals(candidate.name)
                            || selector.equals(candidate.name + candidate.desc)).toList();
                    check(!matches.isEmpty(), mixinName + " missing target " + selector);
                    selected.addAll(matches);
                }
                Object atValue = value(annotation, "at");
                List<?> ats = atValue instanceof List<?> list ? list : List.of(atValue);
                for (Object item : ats) {
                    if (!(item instanceof AnnotationNode at)) continue;
                    var invocation = (String) value(at, "target");
                    if (!"INVOKE".equals(value(at, "value")) || invocation == null) continue;
                    for (var selectedMethod : selected) {
                        int count = 0;
                        for (var instruction : selectedMethod.instructions) {
                            if (instruction instanceof MethodInsnNode call
                                    && invocation.equals("L" + call.owner + ";" + call.name + call.desc)) count++;
                        }
                        check(count == 1, mixinName + " expected one invocation in " + selectedMethod.name
                                + ", found " + count + ": " + invocation);
                    }
                }
                checked++;
            }
        }
        check(checked > 0, "No hooks checked for " + mixinName);
    }

    private static Object value(AnnotationNode annotation, String key) {
        if (annotation.values == null) return null;
        for (int i = 0; i < annotation.values.size(); i += 2) {
            if (annotation.values.get(i).equals(key)) return annotation.values.get(i + 1);
        }
        return null;
    }

    private static ClassNode readResource(String path) throws IOException {
        try (var stream = PatternUploadIntegrationTest.class.getClassLoader().getResourceAsStream(path)) {
            check(stream != null, "Missing class resource " + path);
            return read(stream);
        }
    }

    private static ClassNode read(InputStream stream) throws IOException {
        var node = new ClassNode();
        new ClassReader(stream).accept(node, 0);
        return node;
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
