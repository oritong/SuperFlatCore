package com.oritong.superflatcore.integration.eaep.compat;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IGrid;
import appeng.api.networking.IManagedGridNode;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import com.oritong.superflatcore.integration.eaep.ae.wireless.endpoint.GenericNodeEndpointImpl;
import com.oritong.superflatcore.integration.eaep.init.ModItems;
import com.oritong.superflatcore.integration.eaep.util.wireless.ChannelCardConnectionController;
import com.oritong.superflatcore.mixin.eaep.ae2.accessor.CraftingCpuLogicAccessor;
import com.oritong.superflatcore.mixin.eaep.ae2.accessor.ExecutingCraftingJobAccessor;

import java.util.function.Supplier;

/** Shared channel-card and virtual-crafting helpers for PatternProviderLogic mixins. */
public final class ProviderUpgradesSupport {
    private ProviderUpgradesSupport() {}

    public static ChannelCardConnectionController createChannelCardController(
            PatternProviderLogicHost host, IManagedGridNode mainNode, Supplier<IUpgradeInventory> upgrades) {
        var controller = new ChannelCardConnectionController(
                upgrades,
                () -> mainNode.getNode() == null ? null : mainNode.getNode().getOwningPlayerProfileId(),
                () -> new GenericNodeEndpointImpl(host::getBlockEntity, mainNode::getNode),
                host::saveChanges,
                () -> mainNode.ifPresent((grid, node) -> grid.getTickManager().wakeDevice(node)),
                () -> {
                    var blockEntity = host.getBlockEntity();
                    return blockEntity == null || blockEntity.getLevel() == null || blockEntity.getLevel().isClientSide;
                });
        if (host.getBlockEntity() != null) {
            ChannelCardConnectionController.register(host.getBlockEntity(), controller);
        }
        return controller;
    }

    public static void tryCompleteVirtualCrafting(IPatternDetails pattern, IGrid grid, IUpgradeInventory upgrades) {
        if (grid == null || upgrades == null || !upgrades.isInstalled(ModItems.VIRTUAL_CRAFTING_CARD.get())) {
            return;
        }
        // Finish only the CPU whose final queued pattern was just dispatched.
        // Earlier tasks and failed pushes must never complete someone else's job.
        for (var cpu : grid.getCraftingService().getCpus()) {
            if (!(cpu instanceof CraftingCPUCluster cluster) || !cluster.isBusy()) {
                continue;
            }
            if (VirtualCraftingExecution.currentLogic() != cluster.craftingLogic) {
                continue;
            }
            var logic = (CraftingCpuLogicAccessor) cluster.craftingLogic;
            var job = logic.extendedae_plus$getJob();
            if (job == null) {
                continue;
            }
            var tasks = ((ExecutingCraftingJobAccessor) job).extendedae_plus$getTasks();
            var current = tasks.get(pattern);
            if (current == null || current.extendedae_plus$getValue() > 1) {
                continue;
            }
            boolean last = tasks.entrySet().stream().allMatch(entry -> entry.getValue() == current
                    || entry.getValue().extendedae_plus$getValue() <= 0);
            if (last) {
                VirtualCraftingExecution.request(cluster.craftingLogic, job);
                break;
            }
        }
    }
}
