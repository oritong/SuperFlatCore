/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.mixin.eaep.ae2;

import com.oritong.superflatcore.integration.eaep.util.wireless.ChannelCardConnectionController;
import appeng.blockentity.grid.AENetworkBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 网络方块实体卸载时统一释放频道卡无线连接。 */
@Mixin(value = AENetworkBlockEntity.class, remap = false)
public abstract class ChannelCardNetworkBlockEntityLifecycleMixin {
    @Inject(method = "onChunkUnloaded", at = @At("HEAD"), remap = false)
    private void eap$unloadChannelControllers(CallbackInfo ci) {
        ChannelCardConnectionController.unloadFor((net.minecraft.world.level.block.entity.BlockEntity) (Object) this);
    }

}
