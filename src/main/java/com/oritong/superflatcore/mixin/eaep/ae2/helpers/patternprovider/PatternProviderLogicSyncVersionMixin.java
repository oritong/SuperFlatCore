/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.mixin.eaep.ae2.helpers.patternprovider;

import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.api.inventories.InternalInventory;
import com.oritong.superflatcore.integration.eaep.api.bridge.PatternProviderLogicSyncBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PatternProviderLogic.class, remap = false)
public abstract class PatternProviderLogicSyncVersionMixin implements PatternProviderLogicSyncBridge {
    @Unique
    private long eap$patternSyncVersion;

    @Inject(method = "onChangeInventory", at = @At("TAIL"))
    private void eap$trackPatternInventoryChanges(InternalInventory inv, int slot, CallbackInfo ci) {
        this.eap$patternSyncVersion++;
    }

    @Override
    public long eap$getPatternSyncVersion() {
        return this.eap$patternSyncVersion;
    }
}
