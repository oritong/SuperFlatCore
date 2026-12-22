package com.oritong.superflatcore.integration.eaep.util.wireless;

import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.upgrades.IUpgradeableObject;
import appeng.parts.AEBasePart;
import com.oritong.superflatcore.integration.eaep.ae.wireless.endpoint.GenericNodeEndpointImpl;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Shared channel-card controller wiring and ticker hooks for AE2 part mixins. */
public final class ChannelCardPartSupport {
    private ChannelCardPartSupport() {}

    public static ChannelCardConnectionController createController(AEBasePart part) {
        IUpgradeableObject upgradeable = (IUpgradeableObject) part;
        IActionHost actionHost = (IActionHost) part;
        ChannelCardConnectionController controller = new ChannelCardConnectionController(
                upgradeable::getUpgrades,
                () -> fallbackOwner(actionHost),
                () -> new GenericNodeEndpointImpl(
                        () -> part.getHost().getBlockEntity(),
                        actionHost::getActionableNode),
                () -> part.getHost().markForUpdate(),
                () -> wakeNode(actionHost),
                part::isClientSide);
        var blockEntity = part.getHost().getBlockEntity();
        if (blockEntity != null) {
            ChannelCardConnectionController.register(blockEntity, controller);
        }
        return controller;
    }

    @Nullable
    public static TickingRequest awakeRequestIfNeeded(ChannelCardConnectionController controller, TickingRequest original) {
        return controller.shouldKeepTicking()
                ? new TickingRequest(original.minTickRate(), original.maxTickRate(), false, original.canBeAlerted())
                : null;
    }

    @Nullable
    public static TickRateModulation tickAndModulate(ChannelCardConnectionController controller, TickRateModulation original) {
        controller.tick();
        return controller.shouldKeepTicking() && original == TickRateModulation.SLEEP
                ? TickRateModulation.SLOWER
                : null;
    }

    @Nullable
    private static UUID fallbackOwner(IActionHost actionHost) {
        IGridNode node = actionHost.getActionableNode();
        return node != null ? node.getOwningPlayerProfileId() : null;
    }

    private static void wakeNode(IActionHost actionHost) {
        IGridNode node = actionHost.getActionableNode();
        if (node != null && node.getGrid() != null) {
            node.getGrid().getTickManager().wakeDevice(node);
        }
    }
}
