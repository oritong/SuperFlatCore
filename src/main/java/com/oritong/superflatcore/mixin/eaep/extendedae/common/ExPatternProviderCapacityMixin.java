/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: https://github.com/GaLicn/ExtendedAE_Plus commit 3a025757a3ec970ae35f34193b42a9738599ff4d (v1.5.5);
 * see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.mixin.eaep.extendedae.common;

import com.glodblock.github.extendedae.common.parts.PartExPatternProvider;
import com.glodblock.github.extendedae.common.tileentities.TileExPatternProvider;
import com.oritong.superflatcore.integration.eaep.compat.UpgradeSlotCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = {PartExPatternProvider.class, TileExPatternProvider.class}, priority = 3000, remap = false)
public abstract class ExPatternProviderCapacityMixin {
    @ModifyArg(
            method = "createLogic",
            at = @At(
                    value = "INVOKE",
                    target = "Lappeng/helpers/patternprovider/PatternProviderLogic;<init>(Lappeng/api/networking/IManagedGridNode;Lappeng/helpers/patternprovider/PatternProviderLogicHost;I)V"
            ),
            index = 2
    )
    private int eap$multiplyCapacity(int original) {
        return UpgradeSlotCompat.multiplyExtendedPatternProviderCapacity(original);
    }
}
