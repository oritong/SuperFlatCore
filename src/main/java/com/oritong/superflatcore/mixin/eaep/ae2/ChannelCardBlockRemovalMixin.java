package com.oritong.superflatcore.mixin.eaep.ae2;

import com.oritong.superflatcore.integration.eaep.util.wireless.ChannelCardConnectionController;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntity.class)
public abstract class ChannelCardBlockRemovalMixin {
    @Inject(method = "setRemoved", at = @At("HEAD"))
    private void superflatcore$remove(CallbackInfo ci) {
        ChannelCardConnectionController.unloadFor((BlockEntity) (Object) this);
    }
}
