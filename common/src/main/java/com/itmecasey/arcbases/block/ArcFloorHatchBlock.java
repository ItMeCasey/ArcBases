package com.itmecasey.arcbases.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Rounded hinged Arc floor hatch with blast-resistant framing. */
public class ArcFloorHatchBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private static final VoxelShape CLOSED_SHAPE = Block.box(0, 0, 0, 16, 3, 16);
    private static final VoxelShape RIM_SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 3, 2.2),
            Block.box(0, 0, 13.8, 16, 3, 16),
            Block.box(0, 0, 2.2, 2.2, 3, 13.8),
            Block.box(13.8, 0, 2.2, 16, 3, 13.8));
    private static final VoxelShape OPEN_NORTH = Shapes.or(RIM_SHAPE, Block.box(2.2, 2.8, 13.2, 13.8, 15.5, 15.6));
    private static final VoxelShape OPEN_SOUTH = Shapes.or(RIM_SHAPE, Block.box(2.2, 2.8, 0.4, 13.8, 15.5, 2.8));
    private static final VoxelShape OPEN_EAST = Shapes.or(RIM_SHAPE, Block.box(0.4, 2.8, 2.2, 2.8, 15.5, 13.8));
    private static final VoxelShape OPEN_WEST = Shapes.or(RIM_SHAPE, Block.box(13.2, 2.8, 2.2, 15.6, 15.5, 13.8));

    public ArcFloorHatchBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, ArcPlacementRotation.apply(context.getHorizontalDirection().getOpposite(), context.getPlayer()));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            boolean next = !state.getValue(OPEN);
            level.setBlock(pos, state.setValue(OPEN, next), Block.UPDATE_ALL);
            level.playSound(null, pos, next ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE,
                    SoundSource.BLOCKS, 0.85F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.getValue(OPEN)) {
            return CLOSED_SHAPE;
        }
        return switch (state.getValue(FACING)) {
            case SOUTH -> OPEN_SOUTH;
            case EAST -> OPEN_EAST;
            case WEST -> OPEN_WEST;
            default -> OPEN_NORTH;
        };
    }
}
