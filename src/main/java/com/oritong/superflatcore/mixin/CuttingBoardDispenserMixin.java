package com.oritong.superflatcore.mixin;

import com.oritong.superflatcore.block.entity.CuttingBoardBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(DispenserBlock.class)
public abstract class CuttingBoardDispenserMixin {
    @ModifyVariable(method = "dispenseFrom", at = @At("STORE"))
    private DispenseItemBehavior superflatcore$useToolOnBoard(DispenseItemBehavior original, ServerLevel level, BlockPos pos) {
        BlockPos target = pos.relative(level.getBlockState(pos).getValue(DispenserBlock.FACING));
        if (!(level.getBlockEntity(target) instanceof CuttingBoardBlockEntity board)) return original;
        return (source, stack) -> {
            boolean success = board.process(stack, null);
            level.levelEvent(success ? 1000 : 1001, pos, 0);
            level.levelEvent(2000, pos, source.getBlockState().getValue(DispenserBlock.FACING).get3DDataValue());
            return stack;
        };
    }
}
