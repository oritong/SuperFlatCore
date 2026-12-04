package com.oritong.superflatcore.mixin;

import com.oritong.superflatcore.asm.RecountItemDecorationPatch;
import com.oritong.superflatcore.asm.JeiStockOverlayPatch;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public final class SuperFlatCoreMixinConfigPlugin implements IMixinConfigPlugin {
    private static final String QUICK_MATH_MOD_ID = "pattern_encoding_terminal_quick_math";
    private static final String PROCESSING_PATTERN_AMOUNT_MIXIN =
            "com.oritong.superflatcore.mixin.diamondcore.ae2.MixinSetProcessingPatternAmountScreen";
    private static final String RECOUNT_ITEM_DECORATIONS_MIXIN =
            "com.oritong.superflatcore.mixin.client.RecountItemDecorationsMixin";
    private static final String EXTENDED_AE_PLUS_JEI_RUNTIME_PROXY_MIXIN =
            "com.oritong.superflatcore.mixin.client.ExtendedAEPlusJeiRuntimeProxyMixin";
    private static final String EA2_JEI_STOCK_OVERLAY_MIXIN =
            "com.oritong.superflatcore.mixin.client.Ea2JeiStockOverlayMixin";
    private static final String EA2_EMI_STOCK_OVERLAY_MIXIN =
            "com.oritong.superflatcore.mixin.client.Ea2EmiStockOverlayMixin";
    private static final String AE2_PATTERN_UPLOAD_MIXIN =
            "com.oritong.superflatcore.mixin.AE2PatternUploadMenuMixin";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return "superflatcore.refmap.json";
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.startsWith("com.oritong.superflatcore.mixin.eaep.")) {
            LoadingModList mods = FMLLoader.getLoadingModList();
            if (mixinClassName.contains(".advancedae.") && mods != null && mods.getModFileById("advanced_ae") == null) return false;
            if (mixinClassName.contains(".emi.") && mods != null && mods.getModFileById("emi") == null) return false;
            return mods == null || mods.getModFileById("extendedae_plus") == null;
        }
        if (EXTENDED_AE_PLUS_JEI_RUNTIME_PROXY_MIXIN.equals(mixinClassName)) {
            LoadingModList loadingModList = FMLLoader.getLoadingModList();
            return loadingModList != null && loadingModList.getModFileById("extendedae_plus") != null;
        }
        if (EA2_JEI_STOCK_OVERLAY_MIXIN.equals(mixinClassName)
                || EA2_EMI_STOCK_OVERLAY_MIXIN.equals(mixinClassName)
                || AE2_PATTERN_UPLOAD_MIXIN.equals(mixinClassName)
                || mixinClassName.equals("com.oritong.superflatcore.mixin.client.AE2PatternEncodeButtonMixin")
                || mixinClassName.equals("com.oritong.superflatcore.mixin.client.AE2JeiPatternRecipeMixin")
                || mixinClassName.equals("com.oritong.superflatcore.mixin.client.AE2BookmarkPriorityMixin")
                || mixinClassName.equals("com.oritong.superflatcore.mixin.client.AE2EmiPatternRecipeMixin")) {
            LoadingModList loadingModList = FMLLoader.getLoadingModList();
            return loadingModList == null || loadingModList.getModFileById("extendedae_plus") == null;
        }
        if (!PROCESSING_PATTERN_AMOUNT_MIXIN.equals(mixinClassName)) {
            return true;
        }
        LoadingModList loadingModList = FMLLoader.getLoadingModList();
        return loadingModList == null || loadingModList.getModFileById(QUICK_MATH_MOD_ID) == null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return Collections.emptyList();
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (RECOUNT_ITEM_DECORATIONS_MIXIN.equals(mixinClassName)) {
            RecountItemDecorationPatch.apply(targetClass);
        }
        if (EA2_JEI_STOCK_OVERLAY_MIXIN.equals(mixinClassName)) {
            JeiStockOverlayPatch.apply(targetClass);
        }
    }
}
