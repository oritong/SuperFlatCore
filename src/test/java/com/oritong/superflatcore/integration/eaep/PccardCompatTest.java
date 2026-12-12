package com.oritong.superflatcore.integration.eaep;

import com.oritong.superflatcore.asm.PccardUpgradePatch;
import com.oritong.superflatcore.integration.eaep.compat.PccardSlotState;
import com.oritong.superflatcore.integration.eaep.compat.UpgradeSlotCompat;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipFile;

/** Verifies Programmed Circuit Card optional compatibility, upgrade slot expansion, and mixin isolation. */
public final class PccardCompatTest {
    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();

        Path projectDir = Path.of(args[0]);
        Path ae2Jar = Path.of(args[1]);
        Path advancedAeJar = Path.of(args[2]);

        verifyMetadataAndConfig(projectDir);
        verifyMixinPluginSafety();
        verifyMixinPrioritiesAndHooks(ae2Jar, advancedAeJar);
        verifySlotStateDecisionMatrix();
        verifyUpgradePatch(PccardUpgradePatch.AE2_MIXIN, PccardUpgradePatch.AE2_MIN_SLOTS, true);
        verifyUpgradePatch(PccardUpgradePatch.ADV_MIXIN, PccardUpgradePatch.ADV_MIN_SLOTS, false);
        verifyOptionalAdvPatchSkippedWhenAbsent();
        verifyPccardCompatBytecode();

        System.out.println("Verified Programmed Circuit Card optional compatibility, slot expansion, and mixin isolation");
    }

    private static void verifyMetadataAndConfig(Path projectDir) throws Exception {
        String modsToml = Files.readString(projectDir.resolve("src/main/resources/META-INF/mods.toml"), StandardCharsets.UTF_8);
        check(modsToml.contains("modId=\"pccard\""), "mods.toml must declare pccard dependency");
        int pccardIndex = modsToml.indexOf("modId=\"pccard\"");
        String pccardSection = modsToml.substring(pccardIndex, Math.min(modsToml.length(), pccardIndex + 160));
        check(pccardSection.contains("mandatory=false"), "pccard dependency must be optional (mandatory=false)");
        check(pccardSection.contains("ordering=\"AFTER\""), "pccard dependency must load AFTER");

        String mixinsJson = Files.readString(projectDir.resolve("src/main/resources/superflatcore.mixins.json"), StandardCharsets.UTF_8);
        check(mixinsJson.contains("\"eaep.ae2.ProviderUpgradesPccardMixin\""),
                "superflatcore.mixins.json must register ProviderUpgradesPccardMixin");

        String updateChecker = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/client/SFUpdateChecker.java"),
                StandardCharsets.UTF_8);
        check(updateChecker.contains("CURRENT_PACK_VERSION = \"0.2.9\""),
                "SFUpdateChecker must declare pack version 0.2.9");
    }

    private static void verifyMixinPluginSafety() throws Exception {
        for (String name : List.of(
                "com/oritong/superflatcore/integration/eaep/compat/PccardSlotState.class",
                "com/oritong/superflatcore/asm/PccardUpgradePatch.class")) {
            ClassNode node = readResource(name);
            for (MethodNode method : node.methods) {
                for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (insn instanceof MethodInsnNode call) {
                        check(!call.owner.startsWith("net/minecraft/")
                                        && !call.owner.startsWith("appeng/")
                                        && !"net/minecraftforge/fml/ModList".equals(call.owner),
                                name + " must stay safe for early MixinConfigPlugin loading (found " + call.owner + ")");
                    }
                }
            }
        }
    }

    private static void verifyMixinPrioritiesAndHooks(Path ae2Jar, Path advancedAeJar) throws Exception {
        for (String name : List.of(
                "com/oritong/superflatcore/mixin/eaep/ae2/ProviderUpgradesPccardMixin.class",
                "com/oritong/superflatcore/mixin/eaep/advancedae/compat/AdvPatternProviderLogicChannelCardMixin.class")) {
            ClassNode node = readResource(name);
            AnnotationNode mixin = node.invisibleAnnotations == null ? null : node.invisibleAnnotations.stream()
                    .filter(a -> "Lorg/spongepowered/asm/mixin/Mixin;".equals(a.desc)).findFirst().orElse(null);
            check(mixin != null && mixin.values != null, "Missing @Mixin on " + name);
            Integer priority = null;
            for (int i = 0; i + 1 < mixin.values.size(); i += 2) {
                if ("priority".equals(mixin.values.get(i))) {
                    priority = (Integer) mixin.values.get(i + 1);
                }
            }
            check(priority != null && priority > 1000,
                    name + " must have priority > 1000 to patch pccard's priority-1000 mixins");
        }

        ClassNode pccardProviderMixin = readResource("com/oritong/superflatcore/mixin/eaep/ae2/ProviderUpgradesPccardMixin.class");
        for (String itf : pccardProviderMixin.interfaces) {
            check(!"appeng/api/upgrades/IUpgradeableObject".equals(itf),
                    "ProviderUpgradesPccardMixin must not re-implement IUpgradeableObject");
        }
        check(pccardProviderMixin.methods.stream().noneMatch(m -> "getUpgrades".equals(m.name)),
                "ProviderUpgradesPccardMixin must not overwrite pccard's getUpgrades()");

        try (var ae2 = new ZipFile(ae2Jar.toFile()); var advAe = new ZipFile(advancedAeJar.toFile())) {
            verifyTargetHasMethod(ae2, "appeng/helpers/patternprovider/PatternProviderLogic",
                    "<init>", "(Lappeng/api/networking/IManagedGridNode;Lappeng/helpers/patternprovider/PatternProviderLogicHost;I)V");
            verifyTargetHasMethod(advAe, "net/pedroksl/advanced_ae/common/logic/AdvPatternProviderLogic",
                    "<init>", "(Lappeng/api/networking/IManagedGridNode;Lnet/pedroksl/advanced_ae/common/logic/AdvPatternProviderLogicHost;I)V");
        }
    }

    private static void verifySlotStateDecisionMatrix() {
        check(PccardSlotState.isPccardManagingSlots(true, false, false),
                "pccard manages slots when installed without appflux or disableSlot");
        check(!PccardSlotState.isPccardManagingSlots(false, false, false),
                "absent pccard does not manage slots");
        check(!PccardSlotState.isPccardManagingSlots(true, true, false),
                "appflux disables pccard slot management");
        check(!PccardSlotState.isPccardManagingSlots(true, false, true),
                "disableSlot flag disables pccard slot management");
        check(!UpgradeSlotCompat.usesExternalUpgradeSlots(),
                "test runtime without pccard uses local upgrade slots");
        check(UpgradeSlotCompat.shouldManageLocalUpgradeInventory(),
                "test runtime without pccard manages local upgrade inventory");
    }

    private static void verifyUpgradePatch(String mixinName, int expectedMinSlots, boolean required) {
        ClassNode node = createSyntheticMergedLogic(mixinName);
        check(PccardUpgradePatch.apply(node, mixinName, expectedMinSlots, required),
                "Patch must succeed for " + mixinName);
        MethodNode merged = node.methods.get(0);
        int bridgeCalls = 0;
        int originalCalls = 0;
        int pushedMinSlots = -1;
        AbstractInsnNode prev = null;
        for (AbstractInsnNode insn = merged.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode call) {
                if ("com/oritong/superflatcore/integration/eaep/compat/PccardCompat".equals(call.owner)
                        && "createUpgrades".equals(call.name)) {
                    bridgeCalls++;
                    if (prev != null) {
                        pushedMinSlots = prev.getOpcode() - Opcodes.ICONST_0;
                    }
                } else if ("appeng/api/upgrades/UpgradeInventories".equals(call.owner)
                        && "forMachine".equals(call.name)) {
                    originalCalls++;
                }
            }
            prev = insn;
        }
        check(bridgeCalls == 1 && originalCalls == 0, "Expected single bridged forMachine call for " + mixinName);
        check(pushedMinSlots == expectedMinSlots,
                "Expected minSlots=" + expectedMinSlots + " for " + mixinName + ", got " + pushedMinSlots);

        check(PccardUpgradePatch.apply(node, mixinName, expectedMinSlots, required),
                "Second patch pass must be idempotent");
        check(countBridgeCalls(merged) == 1, "Idempotent pass must not duplicate arguments or calls");

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        check(writer.toByteArray().length > 0, "Patched bytecode must serialize cleanly");
    }

    private static void verifyOptionalAdvPatchSkippedWhenAbsent() {
        ClassNode empty = new ClassNode();
        empty.version = Opcodes.V17;
        empty.access = Opcodes.ACC_PUBLIC;
        empty.name = "net/pedroksl/advanced_ae/common/logic/AdvPatternProviderLogic";
        empty.superName = "java/lang/Object";
        check(!PccardUpgradePatch.apply(empty, PccardUpgradePatch.ADV_MIXIN, PccardUpgradePatch.ADV_MIN_SLOTS, false),
                "Optional AdvAE patch must return false when pccard AdvAE mixin is absent");
    }

    private static void verifyPccardCompatBytecode() throws IOException {
        ClassNode compat = readResource("com/oritong/superflatcore/integration/eaep/compat/PccardCompat.class");
        boolean hasCreateUpgrades = compat.methods.stream().anyMatch(m ->
                "createUpgrades".equals(m.name)
                        && "(Lnet/minecraft/world/level/ItemLike;ILappeng/api/upgrades/MachineUpgradesChanged;Ljava/lang/Object;I)Lappeng/api/upgrades/IUpgradeInventory;".equals(m.desc));
        check(hasCreateUpgrades, "PccardCompat.createUpgrades descriptor must match PccardUpgradePatch");

        boolean invokesChannelControllerChanged = false;
        boolean invokesOriginalCallback = false;
        boolean callsMathMax = false;
        for (MethodNode method : compat.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call) {
                    if ("java/lang/Math".equals(call.owner) && "max".equals(call.name)) {
                        callsMathMax = true;
                    }
                    if ("appeng/api/upgrades/MachineUpgradesChanged".equals(call.owner)
                            && "onUpgradesChanged".equals(call.name)) {
                        invokesOriginalCallback = true;
                    }
                    if ("com/oritong/superflatcore/integration/eaep/util/wireless/ChannelCardConnectionController".equals(call.owner)
                            && "onUpgradesChanged".equals(call.name)) {
                        invokesChannelControllerChanged = true;
                    }
                }
            }
        }
        check(callsMathMax, "createUpgrades must enforce minimum slot count");
        check(invokesOriginalCallback, "createUpgrades must preserve pccard upgrade-change callback");
        check(invokesChannelControllerChanged, "createUpgrades must notify ChannelCardConnectionController");
    }

    private static void verifyTargetHasMethod(ZipFile jar, String className, String methodName, String desc) throws IOException {
        var entry = jar.getEntry(className + ".class");
        check(entry != null, "Missing class " + className + " in jar");
        try (InputStream in = jar.getInputStream(entry)) {
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
            boolean found = node.methods.stream().anyMatch(m -> methodName.equals(m.name) && desc.equals(m.desc));
            check(found, "Missing method " + className + "." + methodName + desc);
        }
    }

    private static int countBridgeCalls(MethodNode method) {
        int count = 0;
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode call
                    && "com/oritong/superflatcore/integration/eaep/compat/PccardCompat".equals(call.owner)
                    && "createUpgrades".equals(call.name)) {
                count++;
            }
        }
        return count;
    }

    private static ClassNode createSyntheticMergedLogic(String mixinName) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "appeng/helpers/patternprovider/PatternProviderLogic";
        node.superName = "java/lang/Object";

        MethodNode initHook = new MethodNode(
                Opcodes.ACC_PRIVATE,
                "handler$zz000$pccard$init",
                "(Lappeng/api/networking/IManagedGridNode;Lappeng/helpers/patternprovider/PatternProviderLogicHost;ILorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V",
                null,
                null);
        AnnotationNode mergedAnnotation = new AnnotationNode("Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;");
        mergedAnnotation.values = List.of("mixin", mixinName, "priority", 1000);
        initHook.visibleAnnotations = List.of(mergedAnnotation);

        initHook.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        initHook.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        initHook.instructions.add(new InsnNode(Opcodes.ICONST_1));
        initHook.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        initHook.instructions.add(new MethodInsnNode(
                Opcodes.INVOKESTATIC,
                "appeng/api/upgrades/UpgradeInventories",
                "forMachine",
                "(Lnet/minecraft/world/level/ItemLike;ILappeng/api/upgrades/MachineUpgradesChanged;)Lappeng/api/upgrades/IUpgradeInventory;",
                false));
        initHook.instructions.add(new InsnNode(Opcodes.POP));
        initHook.instructions.add(new InsnNode(Opcodes.RETURN));
        initHook.maxStack = 4;
        initHook.maxLocals = 5;

        node.methods.add(initHook);
        return node;
    }

    private static ClassNode readResource(String path) throws IOException {
        try (InputStream in = PccardCompatTest.class.getClassLoader().getResourceAsStream(path)) {
            check(in != null, "Missing class resource " + path);
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, 0);
            return node;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
