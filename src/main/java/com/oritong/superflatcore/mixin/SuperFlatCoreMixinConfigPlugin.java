package com.oritong.superflatcore.mixin;

import com.oritong.superflatcore.asm.JeiStockOverlayPatch;
import com.oritong.superflatcore.asm.PccardUpgradePatch;
import com.oritong.superflatcore.asm.RecountItemDecorationPatch;
import com.oritong.superflatcore.integration.eaep.compat.PccardSlotState;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public final class SuperFlatCoreMixinConfigPlugin implements IMixinConfigPlugin {
    private static final String MIXIN_PREFIX = "com.oritong.superflatcore.mixin.";
    private static final String EAEP_PREFIX = MIXIN_PREFIX + "eaep.";
    private static final String EAEP_MOD_ID = "extendedae_plus";
    private static final String ADVANCED_AE_MOD_ID = "advanced_ae";
    private static final String EMI_MOD_ID = "emi";
    private static final String QUICK_MATH_MOD_ID = "pattern_encoding_terminal_quick_math";

    private static final String PROCESSING_PATTERN_AMOUNT_MIXIN =
            MIXIN_PREFIX + "diamondcore.ae2.MixinSetProcessingPatternAmountScreen";
    private static final String RECOUNT_ITEM_DECORATIONS_MIXIN =
            MIXIN_PREFIX + "client.RecountItemDecorationsMixin";
    private static final String EXTENDED_AE_PLUS_JEI_RUNTIME_PROXY_MIXIN =
            MIXIN_PREFIX + "client.ExtendedAEPlusJeiRuntimeProxyMixin";
    private static final String EA2_JEI_STOCK_OVERLAY_MIXIN =
            MIXIN_PREFIX + "client.Ea2JeiStockOverlayMixin";
    private static final String PROVIDER_UPGRADES_PCCARD_MIXIN =
            EAEP_PREFIX + "ae2.ProviderUpgradesPccardMixin";
    private static final String ADV_PROVIDER_CHANNEL_CARD_MIXIN =
            EAEP_PREFIX + "advancedae.compat.AdvPatternProviderLogicChannelCardMixin";

    private static final Set<String> EAEP_FALLBACK_ONLY_MIXINS = Set.of(
            EA2_JEI_STOCK_OVERLAY_MIXIN,
            MIXIN_PREFIX + "client.Ea2EmiStockOverlayMixin",
            MIXIN_PREFIX + "AE2PatternUploadMenuMixin",
            MIXIN_PREFIX + "client.AE2PatternEncodeButtonMixin",
            MIXIN_PREFIX + "client.AE2JeiPatternRecipeMixin",
            MIXIN_PREFIX + "client.AE2BookmarkPriorityMixin",
            MIXIN_PREFIX + "client.AE2EmiPatternRecipeMixin"
    );

    private static final Set<String> LOCAL_PROVIDER_SLOT_MIXINS = Set.of(
            EAEP_PREFIX + "ae2.ProviderUpgradesMixin",
            EAEP_PREFIX + "ae2.ProviderUpgradeMenuMixin",
            EAEP_PREFIX + "ae2.ProviderUpgradeScreenMixin",
            EAEP_PREFIX + "advancedae.menu.AdvPatternProviderMenuUpgradesMixin",
            EAEP_PREFIX + "advancedae.client.gui.AdvPatternProviderScreensUpgradesMixin"
    );

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        LoadingModList mods = FMLLoader.getLoadingModList();
        boolean hasEaep = mods != null && mods.getModFileById(EAEP_MOD_ID) != null;

        if (mixinClassName.startsWith(EAEP_PREFIX)) {
            if (mixinClassName.contains(".advancedae.") && mods != null && mods.getModFileById(ADVANCED_AE_MOD_ID) == null) {
                return false;
            }
            if (mixinClassName.contains(".emi.") && mods != null && mods.getModFileById(EMI_MOD_ID) == null) {
                return false;
            }
            if (hasEaep) {
                return false;
            }
            boolean pccardManagingSlots = PccardSlotState.isPccardManagingSlots();
            if (PROVIDER_UPGRADES_PCCARD_MIXIN.equals(mixinClassName)) {
                return pccardManagingSlots;
            }
            if (LOCAL_PROVIDER_SLOT_MIXINS.contains(mixinClassName)) {
                return !pccardManagingSlots;
            }
            return true;
        }
        if (EXTENDED_AE_PLUS_JEI_RUNTIME_PROXY_MIXIN.equals(mixinClassName)) {
            return hasEaep;
        }
        if (EAEP_FALLBACK_ONLY_MIXINS.contains(mixinClassName)) {
            return !hasEaep;
        }
        if (PROCESSING_PATTERN_AMOUNT_MIXIN.equals(mixinClassName)) {
            return mods == null || mods.getModFileById(QUICK_MATH_MOD_ID) == null;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return Collections.emptyList();
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (RECOUNT_ITEM_DECORATIONS_MIXIN.equals(mixinClassName)) {
            RecountItemDecorationPatch.apply(targetClass);
        }
        if (EA2_JEI_STOCK_OVERLAY_MIXIN.equals(mixinClassName)) {
            JeiStockOverlayPatch.apply(targetClass);
        }
        if (PROVIDER_UPGRADES_PCCARD_MIXIN.equals(mixinClassName)) {
            PccardUpgradePatch.apply(targetClass, PccardUpgradePatch.AE2_MIXIN, PccardUpgradePatch.AE2_MIN_SLOTS, true);
        }
        if (ADV_PROVIDER_CHANNEL_CARD_MIXIN.equals(mixinClassName) && PccardSlotState.isPccardManagingSlots()) {
            PccardUpgradePatch.apply(targetClass, PccardUpgradePatch.ADV_MIXIN, PccardUpgradePatch.ADV_MIN_SLOTS, false);
        }
    }
}
