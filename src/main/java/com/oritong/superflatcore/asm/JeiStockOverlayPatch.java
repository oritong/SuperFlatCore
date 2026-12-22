package com.oritong.superflatcore.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** JEI 15.74 reuses local slot 0 for an Iterator, so a TAIL instance injection is invalid. */
public final class JeiStockOverlayPatch {
    public static final String DESCRIPTOR = "(Lnet/minecraft/client/gui/GuiGraphics;)V";
    public static final String HOOK = "superflatcore$renderStock";
    public static final String ORIGINAL = "superflatcore$renderWithoutStock";

    private JeiStockOverlayPatch() {}

    public static void apply(ClassNode target) {
        if (target.methods.stream().anyMatch(method -> method.name.equals(ORIGINAL) && method.desc.equals(DESCRIPTOR))) {
            return;
        }
        MethodNode original = target.methods.stream()
                .filter(method -> method.name.equals("render") && method.desc.equals(DESCRIPTOR))
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing JEI ingredient renderer"));
        if (target.methods.stream().noneMatch(method -> method.name.equals(HOOK) && method.desc.equals(DESCRIPTOR))) {
            throw new IllegalStateException("Missing JEI stock overlay hook");
        }
        var wrapper = new MethodNode(Opcodes.ASM9, original.access, original.name, original.desc,
                original.signature, original.exceptions.toArray(String[]::new));
        original.name = ORIGINAL;
        wrapper.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        wrapper.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        wrapper.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, target.name, ORIGINAL, DESCRIPTOR, false));
        wrapper.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        wrapper.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        wrapper.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, target.name, HOOK, DESCRIPTOR, false));
        wrapper.instructions.add(new InsnNode(Opcodes.RETURN));
        wrapper.maxStack = 2;
        wrapper.maxLocals = 2;
        target.methods.add(wrapper);
    }
}
