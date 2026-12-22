/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.mixin.eaep.ae2.parts.storagebus;

import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.upgrades.IUpgradeableObject;
import appeng.parts.AEBasePart;
import appeng.parts.storagebus.StorageBusPart;
import com.oritong.superflatcore.integration.eaep.api.bridge.IInterfaceWirelessLinkBridge;
import com.oritong.superflatcore.integration.eaep.util.wireless.ChannelCardConnectionController;
import com.oritong.superflatcore.integration.eaep.util.wireless.ChannelCardPartSupport;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** AE2 存储总线的统一频道卡生命周期接入。 */
@Mixin(value = StorageBusPart.class, remap = false)
public abstract class StorageBusPartChannelCardMixin implements IInterfaceWirelessLinkBridge, IUpgradeableObject {
    @Unique private ChannelCardConnectionController eap$channelController;

    @Inject(method = "upgradesChanged", at = @At("TAIL"))
    private void eap$upgradesChanged(CallbackInfo ci) {
        this.eap$getChannelCardController().onUpgradesChanged();
    }

    @Inject(method = "onMainNodeStateChanged", at = @At("TAIL"))
    private void eap$nodeChanged(IGridNodeListener.State reason, CallbackInfo ci) {
        if (reason == IGridNodeListener.State.GRID_BOOT) {
            this.eap$getChannelCardController().onNodeChanged();
        }
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void eap$loaded(CompoundTag tag, CallbackInfo ci) {
        this.eap$getChannelCardController().onLoaded();
    }

    @Inject(method = "getTickingRequest", at = @At("RETURN"), cancellable = true)
    private void eap$keepTickerAwake(IGridNode node, CallbackInfoReturnable<TickingRequest> cir) {
        TickingRequest override = ChannelCardPartSupport.awakeRequestIfNeeded(
                this.eap$getChannelCardController(), cir.getReturnValue());
        if (override != null) {
            cir.setReturnValue(override);
        }
    }

    @Inject(method = "tickingRequest", at = @At("TAIL"), cancellable = true)
    private void eap$tickChannelCard(IGridNode node, int ticksSinceLastCall,
                                     CallbackInfoReturnable<TickRateModulation> cir) {
        TickRateModulation override = ChannelCardPartSupport.tickAndModulate(
                this.eap$getChannelCardController(), cir.getReturnValue());
        if (override != null) {
            cir.setReturnValue(override);
        }
    }

    @Override
    public ChannelCardConnectionController eap$getChannelCardController() {
        if (this.eap$channelController == null) {
            this.eap$channelController = ChannelCardPartSupport.createController((AEBasePart) (Object) this);
        }
        return this.eap$channelController;
    }
}
