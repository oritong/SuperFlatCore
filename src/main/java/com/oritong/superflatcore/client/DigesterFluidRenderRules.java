package com.oritong.superflatcore.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure geometry and selection rules for the Digester multiblock renderer.
 */
public final class DigesterFluidRenderRules {
    public static final ResourceLocation DIGESTER_ID = new ResourceLocation("gtceu", "digester");
    public static final int FLUID_LAYER_UP = 2;
    public static final int MIN_BACK_OFFSET = 2;
    public static final int MAX_BACK_OFFSET = 4;
    public static final int SIDE_RADIUS = 1;
    // Places the top face at FLUID_LAYER_UP + 1.0f + SURFACE_FACE_OFFSET = 2.5f.
    public static final float SURFACE_FACE_OFFSET = -0.5f;
    public static final int ORIENTATION_CACHE_SIZE = 6 * 6 * 2;

    private DigesterFluidRenderRules() {}

    public static int orientationCacheIndex(Direction frontFacing, Direction upwardsFacing, boolean flipped) {
        return (frontFacing.ordinal() * 6 + upwardsFacing.ordinal()) * 2 + (flipped ? 1 : 0);
    }

    public static List<BlockPos> computeOffsets(Direction upDir, Direction backDir,
                                                Direction leftDir, Direction rightDir) {
        List<BlockPos> offsets = new ArrayList<>((MAX_BACK_OFFSET - MIN_BACK_OFFSET + 1) * (SIDE_RADIUS * 2 + 1));
        for (int back = MIN_BACK_OFFSET; back <= MAX_BACK_OFFSET; back++) {
            BlockPos base = BlockPos.ZERO.relative(upDir, FLUID_LAYER_UP).relative(backDir, back);
            offsets.add(base);
            for (int side = 1; side <= SIDE_RADIUS; side++) {
                offsets.add(base.relative(leftDir, side));
                offsets.add(base.relative(rightDir, side));
            }
        }
        return List.copyOf(offsets);
    }

    /**
     * GTCEu's RenderUtil.DIRECTION_POSITION_MAP swaps horizontal NORTH/SOUTH and EAST/WEST vertices,
     * matching FluidAreaRender's opposite-face adjustment.
     */
    public static Direction toFluidPlaneFace(Direction upDir) {
        return upDir.getAxis() == Direction.Axis.Y ? upDir : upDir.getOpposite();
    }

    @Nullable
    public static <T> T selectFirstNonNull(@Nullable List<T> primary, @Nullable List<T> fallback) {
        T fromPrimary = firstNonNull(primary);
        return fromPrimary != null ? fromPrimary : firstNonNull(fallback);
    }

    @Nullable
    private static <T> T firstNonNull(@Nullable List<T> candidates) {
        if (candidates == null) {
            return null;
        }
        for (T candidate : candidates) {
            if (candidate != null) {
                return candidate;
            }
        }
        return null;
    }
}
