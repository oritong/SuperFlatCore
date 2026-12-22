package com.oritong.superflatcore.mixin;

import appeng.block.AEBaseBlock;
import appeng.block.misc.TinyTNTBlock;
import com.oritong.superflatcore.integration.ae2.TinyTntIgnitionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TinyTNTBlock.class, remap = false)
public abstract class TinyTNTBlockMixin extends AEBaseBlock {
    protected TinyTNTBlockMixin(Properties props) {
        super(props);
    }

    /** GTCEu's LighterBehavior detects TNT-like blocks via reflection on IForgeBlock#onCaughtFire. */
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
        InteractionResult result = TinyTntIgnitionHelper.tryIgnite((TinyTNTBlock) (Object) this, level, pos, player, hand);
        if (result != null) {
            cir.setReturnValue(result);
        }
    }
}
