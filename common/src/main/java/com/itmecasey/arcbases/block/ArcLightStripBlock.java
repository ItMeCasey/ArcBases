package com.itmecasey.arcbases.block;

import com.itmecasey.arcbases.ArcGlowColor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Low-profile recessed Arc light strip attachable to any block face (light level 15, dyeable glow). */
public class ArcLightStripBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final EnumProperty<ArcGlowColor> COLOR = EnumProperty.create("color", ArcGlowColor.class);

    private static final VoxelShape DOWN = Block.box(1.5, 13.5, 5.5, 14.5, 16, 10.5);
    private static final VoxelShape UP = Block.box(1.5, 0, 5.5, 14.5, 2.5, 10.5);
    private static final VoxelShape NORTH = Block.box(1.5, 5.5, 13.5, 14.5, 10.5, 16);
    private static final VoxelShape SOUTH = Block.box(1.5, 5.5, 0, 14.5, 10.5, 2.5);
    private static final VoxelShape WEST = Block.box(13.5, 5.5, 1.5, 16, 10.5, 14.5);
    private static final VoxelShape EAST = Block.box(0, 5.5, 1.5, 2.5, 10.5, 14.5);

    public ArcLightStripBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(COLOR, ArcGlowColor.CYAN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COLOR);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof DyeItem) {
            if (!level.isClientSide()) {
                String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                String dyeName = path.endsWith("_dye") ? path.substring(0, path.length() - 4) : path;
                level.setBlock(pos, state.setValue(COLOR, ArcGlowColor.fromDyeName(dyeName)), Block.UPDATE_ALL);
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case UP -> UP;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> DOWN;
        };
    }
}
