package com.oritong.superflatcore.integration.moreburners;

import com.rekindled.embers.blockentity.MiniBoilerBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.dragonegg.moreburners.config.CommonConfig;
import net.dragonegg.moreburners.content.block.BaseBurnerBlock;
import net.dragonegg.moreburners.content.block.EmberBurnerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class MoreBurnersIntegration {
    private MoreBurnersIntegration() {}

    public static double getConfiguredEmberCost() {
        return Math.max(0.0, CommonConfig.EMBER_BURNER_EMBER_COST.get());
    }

    public static double getCycleEmberCost() {
        return getConfiguredEmberCost() * 100.0;
    }

    public static void heatMiniBoiler(Level level, BlockPos pos, MiniBoilerBlockEntity boiler) {
        if (level.isClientSide()) {
            return;
        }
        BlockPos burnerPos = pos.below();
        BlockState burnerState = level.getBlockState(burnerPos);
        if (!(burnerState.getBlock() instanceof EmberBurnerBlock)) {
            return;
        }
        BlockEntity burner = level.getBlockEntity(burnerPos);
        if (!(burner instanceof MoreBurnersEmberBurnerAccess access)
                || !access.superflatcore$isCycleWorking()) {
            return;
        }
        double heat = getHeatLevel(burnerState.getValue(BaseBurnerBlock.HEAT_LEVEL));
        if (heat > 0.0) {
            boiler.boil(heat);
        }
    }

    private static double getHeatLevel(BlazeBurnerBlock.HeatLevel heatLevel) {
        return switch (heatLevel) {
            case FADING, KINDLED -> 1.0;
            case SEETHING -> 2.0;
            default -> 0.0;
        };
    }
}
