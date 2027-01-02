package com.oritong.superflatcore.mixin;

import com.haoict.tiab.common.items.AbstractTiabItem;
import com.magorage.tiab.api.ITimeInABottleAPI;
import com.oritong.superflatcore.integration.tiab.TiabGtCostHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Scales TIAB stored-time cost by GT machine tier without altering tiab_gtm_compat's EU-skip logic. */
@Mixin(value = AbstractTiabItem.class, remap = false)
public abstract class TiabGtCostMixin {
    @Inject(method = "accelerateBlock", at = @At("HEAD"), cancellable = true, remap = false)
    private void superflatcore$rejectInactiveGtMachine(ITimeInABottleAPI api, ItemStack stack, Player player,
                                                       Level level, BlockPos pos,
                                                       CallbackInfoReturnable<InteractionResult> cir) {
        if (TiabGtCostHelper.shouldRejectAcceleration(level, pos, player)) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }

    @Redirect(
            method = "accelerateBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/magorage/tiab/api/ITimeInABottleAPI;getEnergyCost(I)I"),
            remap = false)
    private int superflatcore$scaleGtEnergyCost(ITimeInABottleAPI apiInstance, int timeRate,
                                                ITimeInABottleAPI api, ItemStack stack, Player player,
                                                Level level, BlockPos pos) {
        return TiabGtCostHelper.scaleEnergyCost(apiInstance.getEnergyCost(timeRate), level, pos);
    }

    @Redirect(
            method = "accelerateBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/haoict/tiab/common/items/AbstractTiabItem;canUse(Lnet/minecraft/world/item/ItemStack;ZI)Z"),
            remap = false)
    private boolean superflatcore$checkCanUseWithMessage(AbstractTiabItem self, ItemStack stack,
                                                         boolean isCreativeMode, int energyRequired,
                                                         ITimeInABottleAPI api, ItemStack outerStack,
                                                         Player player, Level level, BlockPos pos) {
        boolean allowed = isCreativeMode || api.getStoredTime(stack) >= energyRequired;
        if (!allowed) {
            TiabGtCostHelper.notifyInsufficientTimeIfNeeded(level, pos, player, energyRequired);
        }
        return allowed;
    }
}
