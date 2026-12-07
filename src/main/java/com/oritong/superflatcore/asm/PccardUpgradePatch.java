package com.oritong.superflatcore.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Expands Programmed Circuit Card's pattern-provider upgrade inventory so EAEP cards fit alongside it,
 * and forwards upgrade-change callbacks to SuperFlatCore's channel-card controller.
 */
public final class PccardUpgradePatch {
    public static final String AE2_MIXIN = "yuuki1293.pccard.mixins.common.MixinAddUpgradeSlot";
    public static final String ADV_MIXIN = "yuuki1293.pccard.mixins.advanced_ae.MixinAdvAddUpgradeSlot";
    public static final int AE2_MIN_SLOTS = 3;
    public static final int ADV_MIN_SLOTS = 2;

    private static final String UPGRADE_INVENTORIES = "appeng/api/upgrades/UpgradeInventories";
    private static final String FOR_MACHINE = "forMachine";
    private static final String FOR_MACHINE_DESC =
            "(Lnet/minecraft/world/level/ItemLike;ILappeng/api/upgrades/MachineUpgradesChanged;)Lappeng/api/upgrades/IUpgradeInventory;";
    private static final String BRIDGE_OWNER = "com/oritong/superflatcore/integration/eaep/compat/PccardCompat";
    private static final String BRIDGE_METHOD = "createUpgrades";
    private static final String BRIDGE_DESC =
            "(Lnet/minecraft/world/level/ItemLike;ILappeng/api/upgrades/MachineUpgradesChanged;Ljava/lang/Object;I)Lappeng/api/upgrades/IUpgradeInventory;";

    private PccardUpgradePatch() {}

    public static boolean apply(ClassNode target, String pccardMixinName, int minSlots, boolean required) {
        boolean foundMixinMethod = false;
        for (MethodNode method : target.methods) {
            if (!belongsToMixin(method, pccardMixinName)) {
                continue;
            }
            foundMixinMethod = true;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode call)) {
                    continue;
                }
                if (call.getOpcode() == Opcodes.INVOKESTATIC
                        && BRIDGE_OWNER.equals(call.owner)
                        && BRIDGE_METHOD.equals(call.name)
                        && BRIDGE_DESC.equals(call.desc)) {
                    return true;
                }
                if (call.getOpcode() == Opcodes.INVOKESTATIC
                        && UPGRADE_INVENTORIES.equals(call.owner)
                        && FOR_MACHINE.equals(call.name)
                        && FOR_MACHINE_DESC.equals(call.desc)) {
                    InsnList extraArgs = new InsnList();
                    extraArgs.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    extraArgs.add(pushInt(minSlots));
                    method.instructions.insertBefore(call, extraArgs);
                    call.owner = BRIDGE_OWNER;
                    call.name = BRIDGE_METHOD;
                    call.desc = BRIDGE_DESC;
                    method.maxStack = Math.max(method.maxStack + 2, 6);
                    return true;
                }
            }
        }
        if (required || foundMixinMethod) {
            throw new IllegalStateException("Could not find UpgradeInventories.forMachine in " + pccardMixinName + " on " + target.name);
        }
        return false;
    }

    private static boolean belongsToMixin(MethodNode method, String mixinName) {
        if (method.visibleAnnotations == null) {
            return false;
        }
        for (AnnotationNode annotation : method.visibleAnnotations) {
            if (!"Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;".equals(annotation.desc)
                    || annotation.values == null) {
                continue;
            }
            for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                if ("mixin".equals(annotation.values.get(i)) && mixinName.equals(annotation.values.get(i + 1))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static AbstractInsnNode pushInt(int value) {
        if (value >= -1 && value <= 5) {
            return new InsnNode(Opcodes.ICONST_0 + value);
        }
        if (value >= Byte.MIN_VALUE && value <= Byte.MAX_VALUE) {
            return new IntInsnNode(Opcodes.BIPUSH, value);
        }
        return new LdcInsnNode(value);
    }
}
