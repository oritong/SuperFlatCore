package com.oritong.superflatcore.asm;

import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.MethodNode;

/** Pure ASM/JDK helper shared by coremod/mixin-plugin patches (no Minecraft/AE2/ModList/CMC refs). */
public final class AsmMixinUtils {
    private static final String MIXIN_MERGED_DESC =
            "Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;";

    private AsmMixinUtils() {}

    public static boolean belongsToMixin(MethodNode method, String mixinName) {
        if (method == null || mixinName == null || method.visibleAnnotations == null) {
            return false;
        }
        for (AnnotationNode annotation : method.visibleAnnotations) {
            if (annotation == null || !MIXIN_MERGED_DESC.equals(annotation.desc) || annotation.values == null) {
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
}
