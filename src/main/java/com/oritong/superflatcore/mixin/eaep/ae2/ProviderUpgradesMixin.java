package com.oritong.superflatcore.mixin.eaep.ae2;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IGrid;
import appeng.api.networking.IManagedGridNode;
import appeng.api.stacks.KeyCounter;
import appeng.api.upgrades.*;
import appeng.helpers.patternprovider.*;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import com.oritong.superflatcore.integration.eaep.ae.wireless.endpoint.GenericNodeEndpointImpl;
import com.oritong.superflatcore.integration.eaep.api.bridge.IInterfaceWirelessLinkBridge;
import com.oritong.superflatcore.integration.eaep.init.ModItems;
import com.oritong.superflatcore.integration.eaep.util.wireless.ChannelCardConnectionController;
import com.oritong.superflatcore.integration.eaep.compat.PatternProviderLogicVirtualCompatBridge;
import com.oritong.superflatcore.integration.eaep.compat.VirtualCraftingExecution;
import com.oritong.superflatcore.mixin.eaep.ae2.accessor.*;
import net.minecraft.nbt.CompoundTag;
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
    private void superflatcore$save(CompoundTag tag, CallbackInfo ci) { getUpgrades().writeToNBT(tag, "compat_upgrades"); }
    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void superflatcore$load(CompoundTag tag, CallbackInfo ci) {
        getUpgrades().readFromNBT(tag, "compat_upgrades");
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
            superflatcore$channel = new ChannelCardConnectionController(this::getUpgrades,
                    () -> mainNode.getNode() == null ? null : mainNode.getNode().getOwningPlayerProfileId(),
                    () -> new GenericNodeEndpointImpl(host::getBlockEntity, mainNode::getNode),
                    host::saveChanges, () -> mainNode.ifPresent((grid, node) -> grid.getTickManager().wakeDevice(node)),
                    () -> host.getBlockEntity().getLevel() == null || host.getBlockEntity().getLevel().isClientSide);
            ChannelCardConnectionController.register(host.getBlockEntity(), superflatcore$channel);
        }
        return superflatcore$channel;
    }

    @Inject(method = "pushPattern", at = @At("RETURN"))
    private void superflatcore$virtualCompletion(IPatternDetails pattern, KeyCounter[] inputs,
                                                 CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue()) || getGrid() == null
                || !getUpgrades().isInstalled(ModItems.VIRTUAL_CRAFTING_CARD.get())) return;
        // Finish only the CPU whose final queued pattern was just dispatched.
        // Earlier tasks and failed pushes must never complete someone else's job.
        for (var cpu : getGrid().getCraftingService().getCpus()) {
            if (!(cpu instanceof CraftingCPUCluster cluster) || !cluster.isBusy()) continue;
            if (VirtualCraftingExecution.currentLogic() != cluster.craftingLogic) continue;
            var logic = (CraftingCpuLogicAccessor) cluster.craftingLogic;
            var job = logic.extendedae_plus$getJob();
            if (job == null) continue;
            var tasks = ((ExecutingCraftingJobAccessor) job).extendedae_plus$getTasks();
            var current = tasks.get(pattern);
            if (current == null || current.extendedae_plus$getValue() > 1) continue;
            boolean last = tasks.entrySet().stream().allMatch(entry -> entry.getValue() == current
                    || entry.getValue().extendedae_plus$getValue() <= 0);
            if (last) {
                VirtualCraftingExecution.request(cluster.craftingLogic, job);
                break;
            }
        }
    }
}
