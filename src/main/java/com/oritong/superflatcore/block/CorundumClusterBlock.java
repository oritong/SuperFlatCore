package com.oritong.superflatcore.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class CorundumClusterBlock extends Block implements SimpleWaterloggedBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private final Size size;
    private final ResourceLocation dropItemId;

    public CorundumClusterBlock(Properties properties, Size size, ResourceLocation dropItemId) {
        super(properties);
        this.size = size;
        this.dropItemId = dropItemId;
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.DOWN)
                .setValue(WATERLOGGED, false));
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (size != Size.CLUSTER || dropItemId == null) {
            return List.of();
        }
        Item item = ForgeRegistries.ITEMS.getValue(dropItemId);
        if (item == null) {
            return List.of();
        }
        int count = 2 + builder.getLevel().getRandom().nextInt(2);
        return List.of(new ItemStack(item, count));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return size.shape(state.getValue(FACING));
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos supportPos = pos.relative(facing.getOpposite());
        return level.getBlockState(supportPos).isFaceSturdy(level, supportPos, facing);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
                                boolean moving) {
        if (!canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getClickedFace())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(FluidTags.WATER));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATERLOGGED);
    }

    public enum Size {
        SMALL(6, 4),
        MEDIUM(5, 6),
        LARGE(4, 7),
        CLUSTER(3, 7);

        private final Map<Direction, VoxelShape> shapes;

        Size(int inset, int length) {
            int max = 16 - inset;
            EnumMap<Direction, VoxelShape> map = new EnumMap<>(Direction.class);
            map.put(Direction.DOWN, box(inset, 16 - length, inset, max, 16, max));
            map.put(Direction.UP, box(inset, 0, inset, max, length, max));
            map.put(Direction.NORTH, box(inset, inset, 16 - length, max, max, 16));
            map.put(Direction.SOUTH, box(inset, inset, 0, max, max, length));
            map.put(Direction.WEST, box(16 - length, inset, inset, 16, max, max));
            map.put(Direction.EAST, box(0, inset, inset, length, max, max));
            this.shapes = Map.copyOf(map);
        }

        private VoxelShape shape(Direction facing) {
            return shapes.get(facing);
        }
    }
}
