package com.oritong.superflatcore.integration.eaep;

import java.io.InputStream;
import java.util.*;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** Checks real dependency call sites and executes the original/patched boolean bytecode. */
public final class MachineCompatRegressionTest implements Opcodes {
    public static void main(String[] args) throws Exception {
        try (var extended = new ZipFile(args[0]); var gtnn = new ZipFile(args[1]);
                var ae2 = new ZipFile(args[2]); var advanced = new ZipFile(args[3])) {
            var precise = read(extended.getInputStream(extended.getEntry(
                    "com/glodblock/github/extendedae/common/parts/PartPreciseExportBus.class")));
            var original = method(precise, "useExactAmount");
            var fix = readResource("ExtendedAEPreciseExportBusMixin");
            var redirect = method(fix, "superflatcore$onlyPulseOverridesMode");
            check(calls(original, "appeng/api/upgrades/IUpgradeInventory", "isInstalled") == 1,
                    "precise mode redirect must match the actual isInstalled invocation");
            check(calls(method(precise, "doBusWork"), precise.name, "useExactAmount") == 1,
                    "the bus worker must actually use this mode decision");
            int cases = 0;
            for (boolean card : new boolean[]{false, true}) {
                for (String rs : List.of("IGNORE", "HIGH_SIGNAL", "LOW_SIGNAL", "SIGNAL_PULSE")) {
                    for (String mode : List.of("EXACT", "BATCH")) {
                        var state = new State(card, rs, mode);
                        boolean expected = mode.equals("EXACT") || card && rs.equals("SIGNAL_PULSE");
                        boolean actual = evaluate(original, state, redirect, false);
                        check(actual == expected, "patched decision: " + state);
                        cases++;
                    }
                }
            }
            check(!evaluate(original, new State(true, "IGNORE", "EXACT"), null, false),
                    "baseline must reproduce the installed-redstone-card bug");

            var machines = read(gtnn.getInputStream(gtnn.getEntry("dev/arbor/gtnn/data/GTNNMachines.class")));
            var structure = method(machines, "CHEMICAL_PLANT$lambda$4");
            check(calls(structure, "com/gregtechceu/gtceu/api/pattern/TraceabilityPredicate", "setMinGlobalLimited") == 5,
                    "four IO minimums and the independent energy minimum");
            var structureFix = readResource("GTNNChemicalPlantStructureMixin");
            check(calls(method(structureFix, "superflatcore$optionalIO"),
                    "com/gregtechceu/gtceu/api/pattern/TraceabilityPredicate", "setMinGlobalLimited") == 1,
                    "non-IO abilities must retain their upstream minimum");
            var plant = read(gtnn.getInputStream(gtnn.getEntry(
                    "dev/arbor/gtnn/common/machine/multiblock/ChemicalPlantMachine.class")));
            check(plant.fields.stream().anyMatch(f -> f.name.equals("voltageTier") && f.desc.equals("I")),
                    "voltage rejection hook shadow");
            check(calls(method(plant, "getRealRecipe"), "com/gregtechceu/gtceu/api/recipe/RecipeHelper", "getRecipeEUtTier") == 1,
                    "upstream casing voltage gate still exists");
            var dehydratorStructure = method(machines, "LARGE_DEHYDRATOR$lambda$11");
            check(fieldReads(dehydratorStructure, "com/gregtechceu/gtceu/common/data/GTBlocks", "COIL_NAQUADAH") == 1,
                    "large dehydrator structure must have exactly one COIL_NAQUADAH field read");
            var dehydratorFix = readResource("GTNNLargeDehydratorStructureMixin");
            check(fieldReads(method(dehydratorFix, "superflatcore$useNichromeCoil"),
                    "com/gregtechceu/gtceu/common/data/GTBlocks", "COIL_NICHROME") == 1,
                    "large dehydrator redirect must return GTBlocks.COIL_NICHROME");
            for (var pair : List.of(new Object[]{ae2, "appeng/helpers/patternprovider/PatternProviderLogic"},
                    new Object[]{advanced, "net/pedroksl/advanced_ae/common/logic/AdvPatternProviderLogic"})) {
                var jar = (ZipFile) pair[0];
                var provider = read(jar.getInputStream(jar.getEntry(pair[1] + ".class")));
                check(calls(method(provider, "pushPattern"), "appeng/helpers/patternprovider/PatternProviderTarget",
                        "containsPatternInput") == 1, "smart blocking redirect must have exactly one call site: " + pair[1]);
                check(method(provider, "pushPattern").desc.equals(
                        "(Lappeng/api/crafting/IPatternDetails;[Lappeng/api/stacks/KeyCounter;)Z"),
                        "redirect captures the correct method arguments");
            }
            System.out.println("Verified " + cases + " precise-export bytecode cases, baseline bug, chemical plant constraints and both provider redirects");
        }
    }

    private record State(boolean card, String redstone, String mode) {}

    // Only the instructions used by these two side-effect-free boolean methods are supported.
    // Fail on any upstream change instead of silently substituting a guessed implementation.
    private static boolean evaluate(MethodNode method, State state, MethodNode patch, boolean redirect) {
        var stack = new ArrayList<Object>();
        for (var insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            int op = insn.getOpcode();
            if (op < 0) continue;
            switch (op) {
                case ALOAD -> stack.add(((VarInsnNode) insn).var == 2 && redirect ? "REDSTONE_CARD" : state);
                case GETSTATIC -> stack.add(((FieldInsnNode) insn).name);
                case GETFIELD -> {
                    pop(stack);
                    check(((FieldInsnNode) insn).name.equals("mode"), "unexpected field in mode decision");
                    stack.add(state.mode);
                }
                case INVOKEINTERFACE, INVOKEVIRTUAL -> {
                    var call = (MethodInsnNode) insn;
                    if (call.name.equals("isInstalled")) {
                        pop(stack); pop(stack);
                        stack.add(patch == null ? state.card : evaluate(patch, state, null, true));
                    } else if (call.name.equals("getRSMode")) { pop(stack); stack.add(state.redstone); }
                    else if (call.name.equals("getUpgrades")) { pop(stack); stack.add(state); }
                    else throw new AssertionError("unexpected invocation " + call.name);
                }
                case ICONST_0 -> stack.add(false);
                case ICONST_1 -> stack.add(true);
                case IFEQ, IFNE -> {
                    boolean value = (Boolean) pop(stack);
                    if (op == IFEQ ? !value : value) insn = ((JumpInsnNode) insn).label;
                }
                case IF_ACMPEQ, IF_ACMPNE -> {
                    boolean equal = Objects.equals(pop(stack), pop(stack));
                    if (op == IF_ACMPEQ ? equal : !equal) insn = ((JumpInsnNode) insn).label;
                }
                case GOTO -> insn = ((JumpInsnNode) insn).label;
                case IRETURN -> { return (Boolean) pop(stack); }
                default -> throw new AssertionError("unexpected opcode " + op);
            }
        }
        throw new AssertionError("boolean method did not return");
    }
    private static Object pop(List<Object> stack) { return stack.remove(stack.size() - 1); }
    private static long calls(MethodNode method, String owner, String name) {
        long result = 0;
        for (var instruction : method.instructions)
            if (instruction instanceof MethodInsnNode call && call.owner.equals(owner) && call.name.equals(name)) result++;
        return result;
    }
    private static long fieldReads(MethodNode method, String owner, String name) {
        long result = 0;
        for (var instruction : method.instructions)
            if (instruction instanceof FieldInsnNode field && field.getOpcode() == GETSTATIC
                    && field.owner.equals(owner) && field.name.equals(name)) result++;
        return result;
    }
    private static MethodNode method(ClassNode node, String name) {
        return node.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow();
    }
    private static ClassNode readResource(String name) throws Exception {
        return read(MachineCompatRegressionTest.class.getClassLoader().getResourceAsStream(
                "com/oritong/superflatcore/mixin/" + name + ".class"));
    }
    private static ClassNode read(InputStream stream) throws Exception {
        try (stream) { var node = new ClassNode(); new ClassReader(stream).accept(node, 0); return node; }
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
