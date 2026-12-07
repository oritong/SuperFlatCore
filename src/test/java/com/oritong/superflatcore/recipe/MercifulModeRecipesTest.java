package com.oritong.superflatcore.recipe;

import net.minecraft.resources.ResourceLocation;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.util.List;

/** Verifies Merciful Mode autoclave recipe specs, IDs, and recipe-manager wiring. */
public final class MercifulModeRecipesTest {
    private static int checks;

    private MercifulModeRecipesTest() {}

    public static void main(String[] args) throws IOException {
        expect(!MercifulModeRecipes.shouldPopulate(false), "Merciful autoclave recipes must stay disabled by default");
        expect(MercifulModeRecipes.shouldPopulate(true), "Merciful autoclave recipes must enable with mercifulMode");

        expect(MercifulModeRecipes.isGenerated(new ResourceLocation("superflatcore", "autoclave/merciful/otherworld_log_from_dirt")),
                "Generated dirt recipe ID must match");
        expect(MercifulModeRecipes.isGenerated(new ResourceLocation("superflatcore", "autoclave/merciful/otherworld_log_from_fertilizer")),
                "Generated fertilizer recipe ID must match");
        expect(!MercifulModeRecipes.isGenerated(new ResourceLocation("superflatcore", "autoclave/other")),
                "Unrelated superflatcore autoclave recipe must not match generated prefix");
        expect(!MercifulModeRecipes.isGenerated(new ResourceLocation("kubejs", "autoclave/merciful/otherworld_log_from_dirt")),
                "Foreign namespace must not match generated prefix");
        expect(!MercifulModeRecipes.isGenerated(null), "Null ID must not match");

        List<MercifulModeRecipes.AutoclaveRecipeSpec> specs = MercifulModeRecipes.AUTOCLAVE_SPECS;
        expect(specs.size() == 2, "Expected exactly 2 merciful mode autoclave specs");

        MercifulModeRecipes.AutoclaveRecipeSpec dirtSpec = specs.get(0);
        expect("otherworld_log_from_dirt".equals(dirtSpec.name()), "Dirt recipe name");
        expect(List.of(new MercifulModeRecipes.ItemSpec("occultism:otherworld_sapling", 1)).equals(dirtSpec.inputs()),
                "Dirt recipe inputs");
        expect(new MercifulModeRecipes.ItemSpec("minecraft:dirt", 1).equals(dirtSpec.catalyst()),
                "Dirt recipe catalyst");
        expect("minecraft:water".equals(dirtSpec.fluidId()) && dirtSpec.fluidAmount() == 1000,
                "Dirt recipe fluid");
        expect(List.of(
                new MercifulModeRecipes.ItemSpec("occultism:otherworld_log", 16),
                new MercifulModeRecipes.ItemSpec("occultism:otherworld_sapling", 3)).equals(dirtSpec.outputs()),
                "Dirt recipe outputs");
        expect(dirtSpec.eut() == 60L && dirtSpec.durationTicks() == 200, "Dirt recipe EU/t and duration");

        MercifulModeRecipes.AutoclaveRecipeSpec fertilizerSpec = specs.get(1);
        expect("otherworld_log_from_fertilizer".equals(fertilizerSpec.name()), "Fertilizer recipe name");
        expect(List.of(
                new MercifulModeRecipes.ItemSpec("occultism:otherworld_sapling", 1),
                new MercifulModeRecipes.ItemSpec("gtceu:fertilizer", 4)).equals(fertilizerSpec.inputs()),
                "Fertilizer recipe inputs");
        expect(fertilizerSpec.catalyst() == null, "Fertilizer recipe has no non-consumable catalyst");
        expect("minecraft:water".equals(fertilizerSpec.fluidId()) && fertilizerSpec.fluidAmount() == 1000,
                "Fertilizer recipe fluid");
        expect(List.of(
                new MercifulModeRecipes.ItemSpec("occultism:otherworld_log", 32),
                new MercifulModeRecipes.ItemSpec("occultism:otherworld_sapling", 6)).equals(fertilizerSpec.outputs()),
                "Fertilizer recipe outputs");
        expect(fertilizerSpec.eut() == 30L && fertilizerSpec.durationTicks() == 600,
                "Fertilizer recipe EU/t and duration");

        verifyMercifulRecipesBytecode();
        verifyRecipeManagerMixinWiring();
        System.out.println("Passed " + checks + " Merciful Mode autoclave recipe checks.");
    }

    private static void verifyMercifulRecipesBytecode() throws IOException {
        ClassNode node = readClass("com/oritong/superflatcore/recipe/MercifulModeRecipes.class");
        MethodNode populate = findMethod(node, "populate", "(Ljava/util/Map;Ljava/util/Map;)V");
        boolean readsMercifulConfig = false;
        boolean readsAutoclaveType = false;
        for (AbstractInsnNode insn : populate.instructions) {
            if (insn instanceof FieldInsnNode field && insn.getOpcode() == Opcodes.GETSTATIC) {
                if ("com/oritong/superflatcore/config/SFConfig".equals(field.owner)
                        && "MERCIFUL_MODE".equals(field.name)) {
                    readsMercifulConfig = true;
                } else if ("com/gregtechceu/gtceu/common/data/GTRecipeTypes".equals(field.owner)
                        && "AUTOCLAVE_RECIPES".equals(field.name)) {
                    readsAutoclaveType = true;
                }
            }
        }
        expect(readsMercifulConfig, "MercifulModeRecipes.populate must read SFConfig.MERCIFUL_MODE");
        expect(readsAutoclaveType, "MercifulModeRecipes.populate must target GTRecipeTypes.AUTOCLAVE_RECIPES");
    }

    private static void verifyRecipeManagerMixinWiring() throws IOException {
        ClassNode mixin = readClass("com/oritong/superflatcore/mixin/PackRecipeManagerMixin.class");
        MethodNode finalizeFlagged = findMethod(mixin, "superflatcore$finalizeRecipes", "(Z)V");
        boolean callsMercifulPopulate = false;
        for (AbstractInsnNode insn : finalizeFlagged.instructions) {
            if (insn instanceof MethodInsnNode call
                    && "com/oritong/superflatcore/recipe/MercifulModeRecipes".equals(call.owner)
                    && "populate".equals(call.name)) {
                callsMercifulPopulate = true;
            }
        }
        expect(callsMercifulPopulate, "PackRecipeManagerMixin must call MercifulModeRecipes.populate");

        expect(callsFinalizeWithFlag(findMethod(mixin, "superflatcore$removePackRecipes",
                "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V"), true),
                "apply hook must enable server config recipes");
        expect(callsFinalizeWithFlag(findMethod(mixin, "superflatcore$finalizeSyncedRecipes",
                "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V"), false),
                "replaceRecipes sync hook must preserve server-synced recipes without applying local config");
        expect(callsFinalizeWithFlag(findMethod(mixin, "superflatcore$finalizeRecipes", "()V"), true),
                "KubeJS post finalize hook must enable server config recipes");
    }

    private static boolean callsFinalizeWithFlag(MethodNode method, boolean expectedFlag) {
        int expectedOpcode = expectedFlag ? Opcodes.ICONST_1 : Opcodes.ICONST_0;
        AbstractInsnNode prev = null;
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode call
                    && "com/oritong/superflatcore/mixin/PackRecipeManagerMixin".equals(call.owner)
                    && "superflatcore$finalizeRecipes".equals(call.name)
                    && "(Z)V".equals(call.desc)) {
                return prev != null && prev.getOpcode() == expectedOpcode;
            }
            if (insn.getOpcode() >= 0) {
                prev = insn;
            }
        }
        return false;
    }

    private static MethodNode findMethod(ClassNode node, String name, String desc) {
        return node.methods.stream()
                .filter(m -> name.equals(m.name) && desc.equals(m.desc))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing method " + node.name + "." + name + desc));
    }

    private static ClassNode readClass(String resourcePath) throws IOException {
        try (var stream = MercifulModeRecipesTest.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new AssertionError("Missing class resource: " + resourcePath);
            }
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, 0);
            return node;
        }
    }

    private static void expect(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }
}
