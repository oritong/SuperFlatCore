package com.oritong.superflatcore.integration.industrial;

import com.oritong.superflatcore.mixin.SlaughterFactoryTileMixin;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipFile;

/** Verify SlaughterFactoryTile pink slime doubling hook against Industrial Foregoing bytecode. */
public final class SlaughterFactoryPinkSlimeTest {
    private static final String FILL_OWNER = "com/hrznstudio/titanium/component/fluid/SidedFluidTankComponent";
    private static final String FILL_NAME = "fillForced";
    private static final String FILL_DESC =
            "(Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)I";
    private static final String FILL_TARGET = "L" + FILL_OWNER + ";" + FILL_NAME + FILL_DESC;

    public static void main(String[] args) throws IOException, ReflectiveOperationException {
        if (args.length < 1) {
            throw new IllegalArgumentException("Expected Industrial Foregoing jar path as args[0]");
        }
        verifyTargetBytecode(args[0]);
        verifyMixinAnnotation();
        verifyMixinConfigRegistration();
        verifyAmountScaling();
        System.out.println("Verified SlaughterFactoryTile pink slime 2x hook and overflow-safe scaling");
    }

    private static void verifyTargetBytecode(String industrialForegoingJar) throws IOException {
        ClassNode tile;
        try (var jar = new ZipFile(industrialForegoingJar)) {
            var entry = jar.getEntry("com/buuz135/industrial/block/agriculturehusbandry/tile/SlaughterFactoryTile.class");
            check(entry != null, "SlaughterFactoryTile.class exists in Industrial Foregoing jar");
            try (var stream = jar.getInputStream(entry)) {
                tile = readClass(stream);
            }
        }

        List<MethodNode> workMethods = tile.methods.stream()
                .filter(method -> method.name.equals("work"))
                .toList();
        check(workMethods.size() == 1, "expected exactly one work() method on SlaughterFactoryTile");
        MethodNode work = workMethods.get(0);
        check(work.desc.equals("()Lcom/buuz135/industrial/block/tile/IndustrialWorkingTile$WorkAction;"),
                "unexpected work() descriptor: " + work.desc);

        List<String> filledTanks = new ArrayList<>();
        List<String> filledFluids = new ArrayList<>();
        String lastTankField = null;
        String lastCoreFluid = null;
        for (AbstractInsnNode insn : work.instructions) {
            if (insn instanceof FieldInsnNode field) {
                if (field.owner.equals("com/buuz135/industrial/block/agriculturehusbandry/tile/SlaughterFactoryTile")
                        && (field.name.equals("meat") || field.name.equals("pinkSlime"))) {
                    lastTankField = field.name;
                } else if (field.owner.equals("com/buuz135/industrial/module/ModuleCore")
                        && (field.name.equals("MEAT") || field.name.equals("PINK_SLIME"))) {
                    lastCoreFluid = field.name;
                }
            } else if (insn instanceof MethodInsnNode call
                    && call.owner.equals(FILL_OWNER)
                    && call.name.equals(FILL_NAME)
                    && call.desc.equals(FILL_DESC)) {
                filledTanks.add(lastTankField);
                filledFluids.add(lastCoreFluid);
            }
        }

        check(filledTanks.equals(List.of("meat", "pinkSlime")),
                "expected fillForced calls for [meat, pinkSlime], got " + filledTanks);
        check(filledFluids.equals(List.of("MEAT", "PINK_SLIME")),
                "expected fluids [MEAT, PINK_SLIME], got " + filledFluids);
    }

    private static void verifyMixinAnnotation() throws IOException {
        ClassNode mixin;
        try (var stream = SlaughterFactoryPinkSlimeTest.class.getClassLoader()
                .getResourceAsStream("com/oritong/superflatcore/mixin/SlaughterFactoryTileMixin.class")) {
            check(stream != null, "SlaughterFactoryTileMixin.class found on test classpath");
            mixin = readClass(stream);
        }

        AnnotationNode mixinAnn = findAnnotation(mixin.invisibleAnnotations,
                "Lorg/spongepowered/asm/mixin/Mixin;");
        check(mixinAnn != null, "@Mixin present");
        check(Boolean.FALSE.equals(attr(mixinAnn, "remap")), "@Mixin has remap = false");

        MethodNode handler = mixin.methods.stream()
                .filter(method -> method.name.equals("superflatcore$doublePinkSlimeOutput"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing handler method"));
        check(handler.desc.equals("(Lnet/minecraftforge/fluids/FluidStack;)Lnet/minecraftforge/fluids/FluidStack;"),
                "unexpected handler descriptor: " + handler.desc);

        AnnotationNode modifyArg = findAnnotation(handler.visibleAnnotations,
                "Lorg/spongepowered/asm/mixin/injection/ModifyArg;");
        if (modifyArg == null) {
            modifyArg = findAnnotation(handler.invisibleAnnotations,
                    "Lorg/spongepowered/asm/mixin/injection/ModifyArg;");
        }
        check(modifyArg != null, "@ModifyArg present on handler");
        check(List.of("work").equals(attr(modifyArg, "method")), "@ModifyArg targets work");
        check(Integer.valueOf(0).equals(attr(modifyArg, "index")), "@ModifyArg targets arg index 0");
        check(Boolean.FALSE.equals(attr(modifyArg, "remap")), "@ModifyArg has remap = false");

        AnnotationNode at = (AnnotationNode) attr(modifyArg, "at");
        check(at != null, "@At present");
        check("INVOKE".equals(attr(at, "value")), "@At value is INVOKE");
        check(FILL_TARGET.equals(attr(at, "target")), "@At target matches fillForced");
        check(Integer.valueOf(1).equals(attr(at, "ordinal")), "@At ordinal is 1 (pinkSlime)");
    }

    private static void verifyMixinConfigRegistration() throws IOException {
        try (var stream = SlaughterFactoryPinkSlimeTest.class.getClassLoader()
                .getResourceAsStream("superflatcore.mixins.json")) {
            check(stream != null, "superflatcore.mixins.json found on test classpath");
            String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            check(json.contains("\"SlaughterFactoryTileMixin\""),
                    "SlaughterFactoryTileMixin registered in superflatcore.mixins.json");
        }
    }

    private static void verifyAmountScaling() throws ReflectiveOperationException {
        Method doubleAmount = SlaughterFactoryTileMixin.class.getDeclaredMethod("superflatcore$doubleAmount", int.class);
        doubleAmount.setAccessible(true);

        check((int) doubleAmount.invoke(null, -5) == 0, "negative amount clamps to 0");
        check((int) doubleAmount.invoke(null, 0) == 0, "zero amount stays 0");
        check((int) doubleAmount.invoke(null, 1) == 2, "1 mB doubles to 2 mB");
        check((int) doubleAmount.invoke(null, 20) == 40, "20 HP hostile mob: 20 mB -> 40 mB");
        check((int) doubleAmount.invoke(null, 200) == 400, "10 HP animal: 200 mB -> 400 mB");
        check((int) doubleAmount.invoke(null, Integer.MAX_VALUE / 2) == Integer.MAX_VALUE - 1,
                "exact non-overflowing upper bound");
        check((int) doubleAmount.invoke(null, Integer.MAX_VALUE / 2 + 1) == Integer.MAX_VALUE,
                "overflow saturates at Integer.MAX_VALUE");
        check((int) doubleAmount.invoke(null, Integer.MAX_VALUE) == Integer.MAX_VALUE,
                "max int saturates at Integer.MAX_VALUE");
    }

    private static ClassNode readClass(InputStream stream) throws IOException {
        ClassNode node = new ClassNode();
        new ClassReader(stream).accept(node, 0);
        return node;
    }

    private static AnnotationNode findAnnotation(List<AnnotationNode> annotations, String desc) {
        if (annotations == null) {
            return null;
        }
        for (AnnotationNode ann : annotations) {
            if (desc.equals(ann.desc)) {
                return ann;
            }
        }
        return null;
    }

    private static Object attr(AnnotationNode ann, String name) {
        if (ann.values == null) {
            return null;
        }
        for (int i = 0; i < ann.values.size(); i += 2) {
            if (name.equals(ann.values.get(i))) {
                return ann.values.get(i + 1);
            }
        }
        return null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
