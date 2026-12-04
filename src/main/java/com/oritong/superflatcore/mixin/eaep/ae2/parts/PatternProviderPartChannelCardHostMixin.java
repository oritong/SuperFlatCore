/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.mixin.eaep.ae2.parts;

import appeng.parts.crafting.PatternProviderPart;
import com.oritong.superflatcore.integration.eaep.api.bridge.IInterfaceWirelessLinkBridge;
import com.oritong.superflatcore.integration.eaep.util.wireless.ChannelCardConnectionController;
import org.spongepowered.asm.mixin.Mixin;

/** 样板供应器部件把进出世界生命周期转发给供应器逻辑。 */
@Mixin(value = PatternProviderPart.class, remap = false)
public abstract class PatternProviderPartChannelCardHostMixin implements IInterfaceWirelessLinkBridge {
    @Override
    public ChannelCardConnectionController eap$getChannelCardController() {
        var logic = ((PatternProviderPart) (Object) this).getLogic();
        return logic instanceof IInterfaceWirelessLinkBridge bridge
                ? bridge.eap$getChannelCardController() : null;
    }
}
