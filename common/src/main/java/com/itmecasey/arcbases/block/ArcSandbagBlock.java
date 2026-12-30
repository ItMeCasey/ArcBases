package com.itmecasey.arcbases.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Stackable, rounded, auto-connecting sandbag wall that absorbs explosions. */
public class ArcSandbagBlock extends Block {
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty STACKED = BooleanProperty.create("stacked");

    private static final VoxelShape HALF_CORE = Block.box(2.5, 0, 2.5, 13.5, 8, 13.5);
    private static final VoxelShape HALF_N = Block.box(2.5, 0, 0, 13.5, 8, 2.5);
    private static final VoxelShape HALF_S = Block.box(2.5, 0, 13.5, 13.5, 8, 16);
    private static final VoxelShape HALF_W = Block.box(0, 0, 2.5, 2.5, 8, 13.5);
    private static final VoxelShape HALF_E = Block.box(13.5, 0, 2.5, 16, 8, 13.5);

    private static final VoxelShape FULL_CORE = Block.box(2.5, 0, 2.5, 13.5, 16, 13.5);
    private static final VoxelShape FULL_N = Block.box(2.5, 0, 0, 13.5, 16, 2.5);
    private static final VoxelShape FULL_S = Block.box(2.5, 0, 13.5, 13.5, 16, 16);
    private static final VoxelShape FULL_W = Block.box(0, 0, 2.5, 2.5, 16, 13.5);
    private static final VoxelShape FULL_E = Block.box(13.5, 0, 2.5, 16, 16, 13.5);
    private static final VoxelShape[] HALF_SHAPES = buildShapes(false);
    private static final VoxelShape[] FULL_SHAPES = buildShapes(true);

    private static VoxelShape[] buildShapes(boolean tall) {
        VoxelShape[] table = new VoxelShape[16];
        for (int mask = 0; mask < 16; mask++) {
            VoxelShape s = tall ? FULL_CORE : HALF_CORE;
            if ((mask & 1) != 0) s = Shapes.or(s, tall ? FULL_N : HALF_N);
            if ((mask & 2) != 0) s = Shapes.or(s, tall ? FULL_S : HALF_S);
            if ((mask & 4) != 0) s = Shapes.or(s, tall ? FULL_W : HALF_W);
            if ((mask & 8) != 0) s = Shapes.or(s, tall ? FULL_E : HALF_E);
            table[mask] = s;
        }
        return table;
    }

    public ArcSandbagBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(NORTH, false)
                .setValue(SOUTH, false)
                .setValue(EAST, false)
                .setValue(WEST, false)
                .setValue(STACKED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST, STACKED);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return !context.isSecondaryUseActive()
                && context.getItemInHand().is(asItem())
                && !state.getValue(STACKED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockGetter level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState existing = level.getBlockState(pos);
        if (existing.is(this)) {
            return existing.setValue(STACKED, true);
        }
        return defaultBlockState()
                .setValue(NORTH, connects(level.getBlockState(pos.north())))
                .setValue(SOUTH, connects(level.getBlockState(pos.south())))
                .setValue(EAST, connects(level.getBlockState(pos.east())))
                .setValue(WEST, connects(level.getBlockState(pos.west())))
                .setValue(STACKED, false);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess,
                                     BlockPos pos, Direction direction, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (!direction.getAxis().isHorizontal()) {
            return state;
        }
        return state.setValue(propertyFor(direction), connects(neighborState));
    }

    private static boolean connects(BlockState state) {
        return state.getBlock() instanceof ArcSandbagBlock
                || state.getBlock() instanceof ArcHullBlock
                || state.getBlock() instanceof ArcJerseyBarrierBlock;
    }

    private static BooleanProperty propertyFor(Direction dir) {
        return switch (dir) {
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            default -> NORTH;
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int mask = (state.getValue(NORTH) ? 1 : 0)
                | (state.getValue(SOUTH) ? 2 : 0)
                | (state.getValue(WEST) ? 4 : 0)
                | (state.getValue(EAST) ? 8 : 0);
        return state.getValue(STACKED) ? FULL_SHAPES[mask] : HALF_SHAPES[mask];
    }
}
