/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.mixin.eaep.ae2.helpers.patternprovider;

import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.helpers.patternprovider.PatternProviderLogic;
import com.oritong.superflatcore.integration.eaep.api.bridge.IInterfaceWirelessLinkBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 注入到 PatternProviderLogic.Ticker 的每tick回调，驱动无线链接状态更新。 */
@Mixin(targets = "appeng.helpers.patternprovider.PatternProviderLogic$Ticker", remap = false)
public abstract class PatternProviderLogicTickerMixin {
    @Shadow(remap = false)
    @Final
    private PatternProviderLogic this$0;

    @Inject(method = "tickingRequest", at = @At("HEAD"))
    private void eap$tickHead(IGridNode node, int ticksSinceLastCall,
                              CallbackInfoReturnable<TickRateModulation> cir) {
        if (node != null && node.getLevel() != null && node.getLevel().isClientSide) {
            return;
        }
        if (this.this$0 instanceof IInterfaceWirelessLinkBridge bridge) {
            bridge.eap$handleDelayedInit();
        }
    }

    @Inject(method = "tickingRequest", at = @At("TAIL"), cancellable = true)
    private void eap$tickTail(IGridNode node, int ticksSinceLastCall,
                              CallbackInfoReturnable<TickRateModulation> cir) {
        if (node != null && node.getLevel() != null && node.getLevel().isClientSide) {
            return;
        }
        if (this.this$0 instanceof IInterfaceWirelessLinkBridge bridge
                && bridge.eap$shouldKeepTicking()
                && cir.getReturnValue() == TickRateModulation.SLEEP) {
            cir.setReturnValue(TickRateModulation.SLOWER);
        }
    }
}
