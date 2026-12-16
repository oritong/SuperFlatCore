package com.oritong.superflatcore.mixin;

import appeng.block.AEBaseBlock;
import appeng.block.misc.TinyTNTBlock;
import com.gregtechceu.gtceu.api.item.ComponentItem;
import com.gregtechceu.gtceu.common.item.tool.behavior.LighterBehavior;
import com.gregtechceu.gtceu.data.recipe.CustomTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TinyTNTBlock.class, remap = false)
public abstract class TinyTNTBlockMixin extends AEBaseBlock {
    protected TinyTNTBlockMixin(Properties props) {
        super(props);
    }

    /**
     * GTCEu's LighterBehavior detects TNT-like blocks via reflection on IForgeBlock#onCaughtFire.
     */
    @Override
    public void onCaughtFire(BlockState state, Level level, BlockPos pos,
                             @Nullable Direction face, @Nullable LivingEntity igniter) {
        ((TinyTNTBlock) (Object) this).startFuse(level, pos, igniter);
        level.gameEvent(igniter, GameEvent.PRIME_FUSE, pos);
    }

    @Inject(method = "m_6227_", at = @At("HEAD"), cancellable = true, remap = false)
    private void superflatcore$igniteWithModdedIgniter(BlockState state, Level level, BlockPos pos,
                                                       Player player, InteractionHand hand,
                                                       BlockHitResult hit,
                                                       CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack heldItem = player.getItemInHand(hand);
        if (heldItem.isEmpty() || heldItem.getItem() == Items.FLINT_AND_STEEL || superflatcore$hasLighterBehavior(heldItem)) {
            return;
        }
        if (!(heldItem.getItem() instanceof FlintAndSteelItem) && !heldItem.is(CustomTags.TOOLS_IGNITER)) {
            return;
        }
        if (!level.mayInteract(player, pos)) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }

        ((TinyTNTBlock) (Object) this).startFuse(level, pos, player);
        level.setBlock(pos, level.getFluidState(pos).createLegacyBlock(), Block.UPDATE_ALL_IMMEDIATE);
        level.gameEvent(player, GameEvent.PRIME_FUSE, pos);
        if (!player.isCreative()) {
            if (heldItem.isDamageableItem()) {
                heldItem.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            } else {
                heldItem.shrink(1);
            }
        }
        cir.setReturnValue(InteractionResult.sidedSuccess(level.isClientSide()));
    }

    @Unique
    private static boolean superflatcore$hasLighterBehavior(ItemStack stack) {
        if (!(stack.getItem() instanceof ComponentItem componentItem)) {
            return false;
        }
        return componentItem.getComponents().stream().anyMatch(LighterBehavior.class::isInstance);
    }
}
