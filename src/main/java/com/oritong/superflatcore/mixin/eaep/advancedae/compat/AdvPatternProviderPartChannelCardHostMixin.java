/* Ported from ExtendedAE Plus, LGPL-3.0-or-later; see META-INF/licenses/EAEP-NOTICE.txt. */
package com.oritong.superflatcore.mixin.eaep.advancedae.compat;

import com.oritong.superflatcore.integration.eaep.api.bridge.IInterfaceWirelessLinkBridge;
import com.oritong.superflatcore.integration.eaep.util.wireless.ChannelCardConnectionController;
import net.pedroksl.advanced_ae.common.parts.AdvPatternProviderPart;
import org.spongepowered.asm.mixin.Mixin;

/** AdvancedAE 部件把频道卡生命周期转发给共享逻辑。 */
@Mixin(value = AdvPatternProviderPart.class, remap = false)
public abstract class AdvPatternProviderPartChannelCardHostMixin implements IInterfaceWirelessLinkBridge {
    @Override
    public ChannelCardConnectionController eap$getChannelCardController() {
        var logic = ((AdvPatternProviderPart) (Object) this).getLogic();
        return logic instanceof IInterfaceWirelessLinkBridge bridge
                ? bridge.eap$getChannelCardController() : null;
    }
}
