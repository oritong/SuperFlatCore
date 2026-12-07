package com.oritong.superflatcore.mixin.eaep.ae2;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IGrid;
import appeng.api.networking.IManagedGridNode;
import appeng.api.stacks.KeyCounter;
import appeng.api.upgrades.*;
import appeng.helpers.patternprovider.*;
import com.oritong.superflatcore.integration.eaep.api.bridge.IInterfaceWirelessLinkBridge;
import com.oritong.superflatcore.integration.eaep.compat.PccardCompat;
import com.oritong.superflatcore.integration.eaep.compat.ProviderUpgradesSupport;
import com.oritong.superflatcore.integration.eaep.init.ModItems;
import com.oritong.superflatcore.integration.eaep.util.wireless.ChannelCardConnectionController;
import com.oritong.superflatcore.integration.eaep.compat.PatternProviderLogicVirtualCompatBridge;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.List;

/** Dedicated upgrade inventory and the channel/virtual card behavior from EAEP. */
@Mixin(value = PatternProviderLogic.class, remap = false)
public abstract class ProviderUpgradesMixin implements IUpgradeableObject, IInterfaceWirelessLinkBridge, PatternProviderLogicVirtualCompatBridge {
    @Shadow @Final private PatternProviderLogicHost host;
    @Shadow @Final private IManagedGridNode mainNode;
    @Shadow public abstract IGrid getGrid();
    @Shadow public abstract void updatePatterns();
    @Unique private IUpgradeInventory superflatcore$upgrades;
    @Unique private ChannelCardConnectionController superflatcore$channel;

    @Inject(method = "<init>(Lappeng/api/networking/IManagedGridNode;Lappeng/helpers/patternprovider/PatternProviderLogicHost;I)V", at = @At("TAIL"))
    private void superflatcore$init(IManagedGridNode node, PatternProviderLogicHost host, int slots, CallbackInfo ci) {
        superflatcore$upgrades = UpgradeInventories.forMachine(host.getTerminalIcon().getItem(), 2, () -> {
            host.saveChanges();
            updatePatterns();
            eap$getChannelCardController().onUpgradesChanged();
        });
    }
    @Override public IUpgradeInventory getUpgrades() {
        return superflatcore$upgrades == null ? UpgradeInventories.empty() : superflatcore$upgrades;
    }
    @Override public boolean eap$compatIsVirtualCraftingEnabled() { return getUpgrades().isInstalled(ModItems.VIRTUAL_CRAFTING_CARD.get()); }
    @Override public IGrid eap$compatGetGrid() { return getGrid(); }
    @Override public IManagedGridNode eap$compatGetMainNode() { return mainNode; }
    @Inject(method = "writeToNBT", at = @At("TAIL"))
    private void superflatcore$save(CompoundTag tag, CallbackInfo ci) {
        getUpgrades().writeToNBT(tag, PccardCompat.LEGACY_AE2_UPGRADES_TAG);
        tag.remove(PccardCompat.PCCARD_UPGRADES_TAG);
    }
    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void superflatcore$load(CompoundTag tag, CallbackInfo ci) {
        var upgrades = getUpgrades();
        upgrades.readFromNBT(tag, PccardCompat.LEGACY_AE2_UPGRADES_TAG);
        if (!tag.contains(PccardCompat.LEGACY_AE2_UPGRADES_TAG, Tag.TAG_LIST)) {
            PccardCompat.migrateUpgrades(tag, PccardCompat.PCCARD_UPGRADES_TAG, upgrades);
        }
        eap$getChannelCardController().onLoaded();
    }
    @Inject(method = "addDrops", at = @At("TAIL"))
    private void superflatcore$drops(List<ItemStack> drops, CallbackInfo ci) {
        for (var stack : getUpgrades()) if (!stack.isEmpty()) drops.add(stack.copy());
    }
    @Inject(method = "clearContent", at = @At("TAIL"))
    private void superflatcore$clear(CallbackInfo ci) { getUpgrades().clear(); eap$getChannelCardController().onUnloaded(); }
    @Inject(method = "onMainNodeStateChanged", at = @At("TAIL"))
    private void superflatcore$nodeChanged(CallbackInfo ci) { eap$getChannelCardController().onNodeChanged(); }

    @Override public ChannelCardConnectionController eap$getChannelCardController() {
        if (superflatcore$channel == null) {
            superflatcore$channel = ProviderUpgradesSupport.createChannelCardController(host, mainNode, this::getUpgrades);
        }
        return superflatcore$channel;
    }

    @Inject(method = "pushPattern", at = @At("RETURN"))
    private void superflatcore$virtualCompletion(IPatternDetails pattern, KeyCounter[] inputs,
                                                 CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) {
            ProviderUpgradesSupport.tryCompleteVirtualCrafting(pattern, getGrid(), getUpgrades());
        }
    }
}
