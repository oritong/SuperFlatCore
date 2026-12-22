package com.oritong.superflatcore.integration.embers;

import com.rekindled.embers.EmbersClientEvents;

/** Client-only bridge so {@link EmbersMalletIntegration} never references client classes on dedicated servers. */
final class EmbersMalletClientHelper {
    private EmbersMalletClientHelper() {}

    static void clearLastTarget() {
        EmbersClientEvents.lastTarget = null;
    }
}
