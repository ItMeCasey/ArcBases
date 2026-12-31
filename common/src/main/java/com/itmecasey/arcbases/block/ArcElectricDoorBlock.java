package com.itmecasey.arcbases.block;

import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.DoorMode;
import com.itmecasey.arcbases.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shared 2-block-tall electric door used by both Arc Bulkhead Door (sliding horizontal leaves)
 * and Arc Blast Shutter (vertical rolling shutter).
 */
public class ArcElectricDoorBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private static final VoxelShape CLOSED_NS = Block.box(0, 0, 5, 16, 16, 11);
    private static final VoxelShape CLOSED_EW = Block.box(5, 0, 0, 11, 16, 16);
    private static final VoxelShape OPEN_NS = Shapes.or(Block.box(0, 0, 5, 0.8, 16, 11), Block.box(15.2, 0, 5, 16, 16, 11));
    private static final VoxelShape OPEN_EW = Shapes.or(Block.box(5, 0, 0, 11, 16, 0.8), Block.box(5, 0, 15.2, 11, 16, 16));

    private final boolean shutter;

    public ArcElectricDoorBlock(Properties properties, boolean shutter) {
        super(properties);
        this.shutter = shutter;
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(OPEN, false));
    }

    public boolean isShutter() {
        return shutter;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() >= level.getMaxY() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context)) {
            return null;
        }
        return defaultBlockState()
                .setValue(FACING, ArcPlacementRotation.apply(context.getHorizontalDirection().getOpposite(), context.getPlayer()))
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(OPEN, false);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof ArcDoorBlockEntity be) {
            be.setOwner(player.getUUID());
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            DoubleBlockHalf half = state.getValue(HALF);
            BlockPos other = half == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            BlockState otherState = level.getBlockState(other);
            if (otherState.is(this) && otherState.getValue(HALF) != half) {
                if (!player.isCreative() && half == DoubleBlockHalf.UPPER
                        && (!otherState.requiresCorrectToolForDrops() || player.getMainHandItem().isCorrectToolForDrops(otherState))) {
                    Block.dropResources(otherState, level, other, level.getBlockEntity(other), player, player.getMainHandItem());
                }
                level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos basePos = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        if (!(level.getBlockEntity(basePos) instanceof ArcDoorBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (stack.getItem() instanceof DyeItem dye) {
            if (!level.isClientSide()) {
                if (!be.isOwnerOrCreative(player)) {
                    player.sendOverlayMessage(Component.translatable("message.arcbases.not_owner"));
                    return InteractionResult.SUCCESS;
                }
                String itemPath = BuiltInRegistries.ITEM.getKey(dye).getPath();
                String dyeName = itemPath.endsWith("_dye") ? itemPath.substring(0, itemPath.length() - 4) : itemPath;
                ArcGlowColor color = ArcGlowColor.fromDyeName(dyeName);
                be.setGlowColor(color);
                player.sendOverlayMessage(Component.translatable("message.arcbases.door_color", color.id()));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos basePos = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        if (!(level.getBlockEntity(basePos) instanceof ArcDoorBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (!be.isOwnerOrCreative(player)) {
                player.sendOverlayMessage(Component.translatable("message.arcbases.door_locked"));
                return InteractionResult.SUCCESS;
            }
            if (player.isShiftKeyDown()) {
                DoorMode next = be.cycleMode();
                player.sendOverlayMessage(Component.translatable("message.arcbases.door_mode", next.label()));
            } else {
                be.toggleManual(level, basePos);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean ew = state.getValue(FACING).getAxis() == Direction.Axis.X;
        if (state.getValue(OPEN)) {
            return ew ? OPEN_EW : OPEN_NS;
        }
        return ew ? CLOSED_EW : CLOSED_NS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new ArcDoorBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == ModContent.DOOR_ENTITY && state.getValue(HALF) == DoubleBlockHalf.LOWER
                ? (lvl, pos, st, be) -> ArcDoorBlockEntity.tick(lvl, pos, st, (ArcDoorBlockEntity) be)
                : null;
    }
}
