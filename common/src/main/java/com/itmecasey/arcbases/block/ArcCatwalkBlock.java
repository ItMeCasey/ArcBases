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

/** Industrial grated Arc walkway that automatically adds railings on open horizontal edges. */
public class ArcCatwalkBlock extends Block {
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;

    private static final VoxelShape DECK = Block.box(0, 0, 0, 16, 2.5, 16);
    private static final VoxelShape RAIL_N = Block.box(0, 2.5, 0, 16, 16, 1.8);
    private static final VoxelShape RAIL_S = Block.box(0, 2.5, 14.2, 16, 16, 16);
    private static final VoxelShape RAIL_W = Block.box(0, 2.5, 0, 1.8, 16, 16);
    private static final VoxelShape RAIL_E = Block.box(14.2, 2.5, 0, 16, 16, 16);

    public ArcCatwalkBlock(Properties properties) {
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
                .setValue(NORTH, connectsTo(level.getBlockState(pos.north()), level, pos.north(), Direction.SOUTH))
                .setValue(SOUTH, connectsTo(level.getBlockState(pos.south()), level, pos.south(), Direction.NORTH))
                .setValue(EAST, connectsTo(level.getBlockState(pos.east()), level, pos.east(), Direction.WEST))
                .setValue(WEST, connectsTo(level.getBlockState(pos.west()), level, pos.west(), Direction.EAST));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess,
                                     BlockPos pos, Direction direction, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (!direction.getAxis().isHorizontal()) {
            return state;
        }
        return state.setValue(propertyFor(direction), connectsTo(neighborState, level, neighborPos, direction.getOpposite()));
    }

    private static boolean connectsTo(BlockState neighbor, BlockGetter level, BlockPos neighborPos, Direction side) {
        return neighbor.getBlock() instanceof ArcCatwalkBlock
                || neighbor.getBlock() instanceof ArcHullBlock
                || neighbor.getBlock() instanceof ArcElectricDoorBlock
                || neighbor.isFaceSturdy(level, neighborPos, side);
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
        VoxelShape shape = DECK;
        if (!state.getValue(NORTH)) shape = Shapes.or(shape, RAIL_N);
        if (!state.getValue(SOUTH)) shape = Shapes.or(shape, RAIL_S);
        if (!state.getValue(WEST)) shape = Shapes.or(shape, RAIL_W);
        if (!state.getValue(EAST)) shape = Shapes.or(shape, RAIL_E);
        return shape;
    }
}
