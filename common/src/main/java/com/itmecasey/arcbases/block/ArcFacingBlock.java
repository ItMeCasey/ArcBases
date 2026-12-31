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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Horizontal-facing Arc architectural block (roof panels, ridges, corners, eaves,
 * curved walls, battlements, vents, consoles) with optional custom rotated VoxelShapes
 * and right-click dyeable glow accent support.
 */
public class ArcFacingBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<ArcGlowColor> COLOR = EnumProperty.create("color", ArcGlowColor.class);

    private final VoxelShape northShape;
    private final VoxelShape eastShape;
    private final VoxelShape southShape;
    private final VoxelShape westShape;

    public ArcFacingBlock(Properties properties) {
        this(properties, Shapes.block(), Shapes.block(), Shapes.block(), Shapes.block());
    }

    public ArcFacingBlock(Properties properties, VoxelShape northShape) {
        this(properties, northShape, northShape, northShape, northShape);
    }

    public ArcFacingBlock(Properties properties, VoxelShape northShape, VoxelShape eastShape,
                          VoxelShape southShape, VoxelShape westShape) {
        super(properties);
        this.northShape = northShape;
        this.eastShape = eastShape;
        this.southShape = southShape;
        this.westShape = westShape;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COLOR, ArcGlowColor.CYAN));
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
        Direction clicked = context.getClickedFace();
        Direction base = clicked.getAxis().isHorizontal()
                ? clicked
                : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, ArcPlacementRotation.apply(base, context.getPlayer()));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case EAST -> eastShape;
            case SOUTH -> southShape;
            case WEST -> westShape;
            default -> northShape;
        };
    }
}
