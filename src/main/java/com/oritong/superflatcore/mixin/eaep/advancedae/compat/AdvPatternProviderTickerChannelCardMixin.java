/* Ported from ExtendedAE Plus, LGPL-3.0-or-later; see META-INF/licenses/EAEP-NOTICE.txt. */
package com.oritong.superflatcore.mixin.eaep.advancedae.compat;

import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import com.oritong.superflatcore.integration.eaep.api.bridge.IInterfaceWirelessLinkBridge;
import net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogic;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 高级供应器离线时维持低频 tick，直到频道卡连接成功。 */
@Mixin(targets = "net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogic$Ticker", remap = false)
public abstract class AdvPatternProviderTickerChannelCardMixin {
    @Shadow(remap = false)
    @Final
    private AdvPatternProviderLogic this$0;

    @Inject(method = "getTickingRequest", at = @At("RETURN"), cancellable = true)
    private void eap$keepTickerAwake(IGridNode node, CallbackInfoReturnable<TickingRequest> cir) {
        if (this.this$0 instanceof IInterfaceWirelessLinkBridge bridge && bridge.eap$shouldKeepTicking()) {
            var original = cir.getReturnValue();
            cir.setReturnValue(new TickingRequest(
                    original.minTickRate(), original.maxTickRate(), false, original.canBeAlerted()));
        }
    }

    @Inject(method = "tickingRequest", at = @At("RETURN"), cancellable = true)
    private void eap$maintainLink(IGridNode node, int ticksSinceLastCall,
                                  CallbackInfoReturnable<TickRateModulation> cir) {
        if (this.this$0 instanceof IInterfaceWirelessLinkBridge bridge) {
            bridge.eap$handleDelayedInit();
            if (bridge.eap$shouldKeepTicking() && cir.getReturnValue() == TickRateModulation.SLEEP) {
                cir.setReturnValue(TickRateModulation.SLOWER);
            }
        }
    }
}
