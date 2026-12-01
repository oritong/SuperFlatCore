package com.oritong.superflatcore.mixin;

import com.oritong.superflatcore.registry.SFMobEffects;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class NourishmentAlwaysEatMixin {
    @Inject(method = "canEat", at = @At("HEAD"), cancellable = true)
    private void superflatcore$eatWhileNourished(boolean alwaysEat, CallbackInfoReturnable<Boolean> cir) {
        if (((Player) (Object) this).hasEffect(SFMobEffects.NOURISHMENT.get())) cir.setReturnValue(true);
    }
}
