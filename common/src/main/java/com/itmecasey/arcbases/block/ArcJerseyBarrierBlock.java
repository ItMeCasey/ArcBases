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

/** Heavy blast-resistant concrete & gunmetal jersey barrier with precomputed VoxelShape lookup table. */
public class ArcJerseyBarrierBlock extends Block {
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;

    private static final VoxelShape CORE = Block.box(3, 0, 3, 13, 15.5, 13);
    private static final VoxelShape ARM_N = Block.box(3, 0, 0, 13, 15.5, 3);
    private static final VoxelShape ARM_S = Block.box(3, 0, 13, 13, 15.5, 16);
    private static final VoxelShape ARM_W = Block.box(0, 0, 3, 3, 15.5, 13);
    private static final VoxelShape ARM_E = Block.box(13, 0, 3, 16, 15.5, 13);
    private static final VoxelShape[] SHAPES = buildShapes();

    private static VoxelShape[] buildShapes() {
        VoxelShape[] table = new VoxelShape[16];
        for (int mask = 0; mask < 16; mask++) {
            VoxelShape s = CORE;
            if ((mask & 1) != 0) s = Shapes.or(s, ARM_N);
            if ((mask & 2) != 0) s = Shapes.or(s, ARM_S);
            if ((mask & 4) != 0) s = Shapes.or(s, ARM_W);
            if ((mask & 8) != 0) s = Shapes.or(s, ARM_E);
            table[mask] = s;
        }
        return table;
    }

    public ArcJerseyBarrierBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(NORTH, false)
                .setValue(SOUTH, false)
                .setValue(EAST, false)
                .setValue(WEST, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockGetter level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        return defaultBlockState()
                .setValue(NORTH, connects(level.getBlockState(pos.north())))
                .setValue(SOUTH, connects(level.getBlockState(pos.south())))
                .setValue(EAST, connects(level.getBlockState(pos.east())))
                .setValue(WEST, connects(level.getBlockState(pos.west())));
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
        return state.getBlock() instanceof ArcJerseyBarrierBlock
                || state.getBlock() instanceof ArcHullBlock
                || state.getBlock() instanceof ArcSandbagBlock;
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
        return SHAPES[mask];
    }
}
