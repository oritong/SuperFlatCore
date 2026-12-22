package com.oritong.superflatcore.mixin;

import com.oritong.superflatcore.blackhole.CardboardBoxBlackHoleHelper;
import mekanism.common.item.block.ItemBlockCardboardBox;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemBlockCardboardBox.class, remap = false)
public abstract class MekanismCardboardBoxMixin {
    @Inject(method = "onItemUseFirst", at = @At("HEAD"), cancellable = true, remap = false)
    private void superflatcore$pickUpBlackHole(ItemStack stack, UseOnContext context,
                                               CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult result = CardboardBoxBlackHoleHelper.tryPickUp((ItemBlockCardboardBox) (Object) this, stack, context);
        if (result != null) {
            cir.setReturnValue(result);
        }
    }
}
