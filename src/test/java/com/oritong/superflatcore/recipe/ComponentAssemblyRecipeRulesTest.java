package com.oritong.superflatcore.recipe;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class ComponentAssemblyRecipeRulesTest {
    private static int checks;

    public static void main(String[] args) throws IOException {
        for (String component : new String[] {"electric_motor", "electric_piston", "electric_pump", "conveyor_module",
                "robot_arm", "field_generator", "emitter", "sensor"}) {
            expect(ComponentAssemblyRecipeRules.isComponent("gtceu", "lv_" + component), "LV " + component);
            expect(ComponentAssemblyRecipeRules.getComponentTier("gtceu", "lv_" + component) == 1,
                    "GTNN fallback entries resolve to LV for " + component);
            expect(ComponentAssemblyRecipeRules.isComponent("gtceu", "opv_" + component), "OpV " + component);
            int mvTier = ComponentAssemblyRecipeRules.getComponentTier("gtceu", "mv_" + component);
            expect(mvTier == 2, "MV output tier for " + component);
            expect(!ComponentAssemblyRecipeRules.isMufflerTierSufficient(1, mvTier),
                    "LV muffler rejects MV " + component + " even with an LV-power recipe");
            expect(ComponentAssemblyRecipeRules.isMufflerTierSufficient(2, mvTier),
                    "MV muffler accepts MV " + component + " regardless of recipe EU/t");
            expect(ComponentAssemblyRecipeRules.isMufflerTierSufficient(3, mvTier),
                    "HV muffler accepts lower-tier " + component);
        }
        expect(ComponentAssemblyRecipeRules.getComponentTier("gtceu", "ulv_electric_motor") == 0, "ULV tier index");
        expect(ComponentAssemblyRecipeRules.getComponentTier("gtceu", "lv_electric_motor") == 1, "LV tier index");
        expect(ComponentAssemblyRecipeRules.getComponentTier("gtceu", "luv_electric_motor") == 6, "LuV tier index");
        expect(ComponentAssemblyRecipeRules.getComponentTier("gtceu", "opv_electric_motor") == 13, "OpV tier index");
        expect(ComponentAssemblyRecipeRules.getComponentTier("gtceu", "max_electric_motor") == 14, "MAX tier index");
        expect(ComponentAssemblyRecipeRules.getComponentTier("gtceu", "lv_machine_hull") == -1, "Non-component tier");
        expect(ComponentAssemblyRecipeRules.getComponentTier("gtceu", "fake_electric_motor") == -1, "Invalid tier");
        expect(ComponentAssemblyRecipeRules.getComponentTier("minecraft", "mv_sensor") == -1, "Foreign namespace tier");
        expect(ComponentAssemblyRecipeRules.isMufflerTierSufficient(1, -1), "Other recipes retain normal power checks");
        expect(!ComponentAssemblyRecipeRules.isMufflerTierSufficient(-1, -1), "Missing muffler cannot run recipes");
        expect(!ComponentAssemblyRecipeRules.isComponent("gtceu", "lv_machine_hull"), "Exclude machine hulls");
        expect(!ComponentAssemblyRecipeRules.isComponent("gtceu", "lv_fluid_regulator"), "Exclude fluid regulators");
        expect(!ComponentAssemblyRecipeRules.isComponent("gtceu", "lv_electric_motor_extra"), "Exact component names");
        expect(!ComponentAssemblyRecipeRules.isComponent("gtceu", "electric_motor_lv"), "Registry name ordering");
        expect(!ComponentAssemblyRecipeRules.isComponent("gtceu", "wrapped_lv_electric_motor"), "Exclude wrapped items");
        expect(!ComponentAssemblyRecipeRules.isComponent("minecraft", "lv_electric_motor"), "GT namespace only");
        expect(!ComponentAssemblyRecipeRules.isComponent("gtceu", "electric_motor"), "Tier required");
        expect(ComponentAssemblyRecipeRules.scaleDuration(100) == 100, "Assembler duration remains unchanged in copied recipes");
        expect(ComponentAssemblyRecipeRules.scaleDuration(10) == 10, "Copied recipe duration retains every tick");
        expect(ComponentAssemblyRecipeRules.scaleDuration(1) == 1, "Positive minimum duration");
        expect(ComponentAssemblyRecipeRules.scaleDuration(Integer.MAX_VALUE) == Integer.MAX_VALUE, "Duration saturates");
        expect(ComponentAssemblyRecipeRules.scaleMachineVoltage(32) == 29, "Machine LV power rounds to 29 EU/t");
        expect(ComponentAssemblyRecipeRules.scaleMachineVoltage(120) == 108, "Machine retains its 10 percent power discount");
        expect(ComponentAssemblyRecipeRules.scaleMachineVoltage(5) == 5, "Half EU rounds up");
        expect(ComponentAssemblyRecipeRules.scaleMachineVoltage(1) == 1, "Positive minimum EU/t");
        expect(ComponentAssemblyRecipeRules.scaleMachineVoltage(0) == 0, "Zero EU stays zero");
        expect(ComponentAssemblyRecipeRules.scaleMachineVoltage(Long.MAX_VALUE) == 8301034833169298226L,
                "Long voltage arithmetic retains precision without overflow");
        verifySteelComponentModifierOrder();
        verifyParallelVoltageFailureHandling();
        System.out.println("Passed " + checks + " component assembly selection and scaling checks.");
    }

    private static void verifySteelComponentModifierOrder() throws IOException {
        ClassNode machines = readClass("com/oritong/superflatcore/registry/SFComponentMachines.class");
        MethodNode clinit = machines.methods.stream()
                .filter(method -> "<clinit>".equals(method.name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("SFComponentMachines.<clinit> missing"));
        List<String> modifierSequence = new ArrayList<>();
        for (AbstractInsnNode insn : clinit.instructions) {
            if (insn instanceof InvokeDynamicInsnNode indy) {
                for (Object arg : indy.bsmArgs) {
                    if (arg instanceof Handle handle
                            && "com/oritong/superflatcore/machine/SteelComponentAssemblyLineMachine"
                                    .equals(handle.getOwner())
                            && handle.getName().endsWith("Modifier")) {
                        modifierSequence.add(handle.getName());
                    }
                }
            } else if (insn instanceof FieldInsnNode field
                    && insn.getOpcode() == Opcodes.GETSTATIC
                    && "com/gregtechceu/gtceu/common/data/GTRecipeModifiers".equals(field.owner)
                    && "OC_NON_PERFECT".equals(field.name)) {
                modifierSequence.add(field.name);
            }
        }
        expect(List.of("energyModifier", "parallelModifier", "OC_NON_PERFECT", "durationModifier")
                        .equals(modifierSequence),
                "SteelComponentAssemblyLine must run parallelModifier before OC_NON_PERFECT, got "
                        + modifierSequence);
    }

    private static void verifyParallelVoltageFailureHandling() throws IOException {
        ClassNode machine = readClass("com/oritong/superflatcore/machine/SteelComponentAssemblyLineMachine.class");
        MethodNode parallelModifier = machine.methods.stream()
                .filter(method -> "parallelModifier".equals(method.name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("SteelComponentAssemblyLineMachine.parallelModifier missing"));
        boolean hasInsufficientVoltageKey = false;
        boolean callsCancel = false;
        for (AbstractInsnNode insn : parallelModifier.instructions) {
            if (insn instanceof LdcInsnNode ldc
                    && "gtceu.recipe_modifier.insufficient_voltage".equals(ldc.cst)) {
                hasInsufficientVoltageKey = true;
            } else if (insn instanceof MethodInsnNode call
                    && "com/gregtechceu/gtceu/api/recipe/modifier/ModifierFunction".equals(call.owner)
                    && "cancel".equals(call.name)) {
                callsCancel = true;
            }
        }
        expect(hasInsufficientVoltageKey && callsCancel,
                "parallelModifier must cancel with gtceu.recipe_modifier.insufficient_voltage when power is too low");
    }

    private static ClassNode readClass(String resourcePath) throws IOException {
        try (var stream = ComponentAssemblyRecipeRulesTest.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new AssertionError("Missing class resource: " + resourcePath);
            }
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, 0);
            return node;
        }
    }

    private static void expect(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
        checks++;
    }
}
