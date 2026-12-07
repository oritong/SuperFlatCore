package com.oritong.superflatcore.mixin.eaep.ae2;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IGrid;
import appeng.api.networking.IManagedGridNode;
import appeng.api.stacks.KeyCounter;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.IUpgradeableObject;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import com.oritong.superflatcore.integration.eaep.api.bridge.IInterfaceWirelessLinkBridge;
import com.oritong.superflatcore.integration.eaep.compat.PatternProviderLogicVirtualCompatBridge;
import com.oritong.superflatcore.integration.eaep.compat.PccardCompat;
import com.oritong.superflatcore.integration.eaep.compat.ProviderUpgradesSupport;
import com.oritong.superflatcore.integration.eaep.init.ModItems;
import com.oritong.superflatcore.integration.eaep.util.wireless.ChannelCardConnectionController;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Shares Programmed Circuit Card's PatternProviderLogic upgrade inventory instead of registering a
 * conflicting IUpgradeableObject implementation.
 */
@Mixin(value = PatternProviderLogic.class, priority = 1100, remap = false)
public abstract class ProviderUpgradesPccardMixin implements IInterfaceWirelessLinkBridge, PatternProviderLogicVirtualCompatBridge {
    @Shadow @Final private PatternProviderLogicHost host;
    @Shadow @Final private IManagedGridNode mainNode;
    @Shadow public abstract IGrid getGrid();
    @Unique private ChannelCardConnectionController superflatcore$channel;

    @Unique
    private IUpgradeInventory superflatcore$getUpgrades() {
        return ((IUpgradeableObject) this).getUpgrades();
    }

    @Override
    public boolean eap$compatIsVirtualCraftingEnabled() {
        return superflatcore$getUpgrades().isInstalled(ModItems.VIRTUAL_CRAFTING_CARD.get());
    }

    @Override
    public IGrid eap$compatGetGrid() {
        return getGrid();
    }

    @Override
    public IManagedGridNode eap$compatGetMainNode() {
        return mainNode;
    }

    @Inject(method = "writeToNBT", at = @At("TAIL"))
    private void superflatcore$cleanupLegacySave(CompoundTag tag, CallbackInfo ci) {
        tag.remove(PccardCompat.LEGACY_AE2_UPGRADES_TAG);
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void superflatcore$loadChannel(CompoundTag tag, CallbackInfo ci) {
        if (!tag.contains(PccardCompat.PCCARD_UPGRADES_TAG, Tag.TAG_LIST)) {
            PccardCompat.migrateUpgrades(tag, PccardCompat.LEGACY_AE2_UPGRADES_TAG, superflatcore$getUpgrades());
        }
        eap$getChannelCardController().onLoaded();
    }

    @Inject(method = "clearContent", at = @At("TAIL"))
    private void superflatcore$clearChannel(CallbackInfo ci) {
        eap$getChannelCardController().onUnloaded();
    }

    @Inject(method = "onMainNodeStateChanged", at = @At("TAIL"))
    private void superflatcore$nodeChanged(CallbackInfo ci) {
        eap$getChannelCardController().onNodeChanged();
    }

    @Override
    public ChannelCardConnectionController eap$getChannelCardController() {
        if (superflatcore$channel == null) {
            superflatcore$channel = ProviderUpgradesSupport.createChannelCardController(host, mainNode, this::superflatcore$getUpgrades);
        }
        return superflatcore$channel;
    }

    @Inject(method = "pushPattern", at = @At("RETURN"))
    private void superflatcore$virtualCompletion(IPatternDetails pattern, KeyCounter[] inputs,
                                                 CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) {
            ProviderUpgradesSupport.tryCompleteVirtualCrafting(pattern, getGrid(), superflatcore$getUpgrades());
        }
    }
}
