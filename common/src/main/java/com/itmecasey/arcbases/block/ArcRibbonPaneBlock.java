package com.itmecasey.arcbases.block;

import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.ArcWindowSettings;
import com.itmecasey.arcbases.compat.ArcEffectsCompat;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Clean standalone full 16x16x2 framed Energy Forcefield window panel (no {@code IronBarsBlock} quirks!).
 * Supports vertical walls ({@code X} = E-W, {@code Z} = N-S) and horizontal skylights ({@code Y}).
 * Shift+right-click with an empty hand opens the Barely Core Arc Window screen.
 */
public class ArcRibbonPaneBlock extends Block {
    public static final EnumProperty<ArcGlowColor> COLOR = EnumProperty.create("color", ArcGlowColor.class);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final BooleanProperty UP = BlockStateProperties.UP;       // +Y (for X/Z) or -Z/north (for Y)
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;   // -Y (for X/Z) or +Z/south (for Y)
    public static final BooleanProperty WEST = BlockStateProperties.WEST;   // -X (for X/Y) or -Z (for Z)
    public static final BooleanProperty EAST = BlockStateProperties.EAST;   // +X (for X/Y) or +Z (for Z)

    private static final VoxelShape SHAPE_X = Block.box(0.0, 0.0, 7.0, 16.0, 16.0, 9.0);
    private static final VoxelShape SHAPE_Z = Block.box(7.0, 0.0, 0.0, 9.0, 16.0, 16.0);
    private static final VoxelShape SHAPE_Y = Block.box(0.0, 7.0, 0.0, 16.0, 9.0, 16.0);
    private static final int MAX_RECOLOR = 192;

    public ArcRibbonPaneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(COLOR, ArcGlowColor.CYAN)
                .setValue(AXIS, Direction.Axis.X)
                .setValue(UP, false)
                .setValue(DOWN, false)
                .setValue(WEST, false)
                .setValue(EAST, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR, AXIS, UP, DOWN, WEST, EAST);
    }

    private static VoxelShape shapeFor(BlockState state) {
        return switch (state.getValue(AXIS)) {
            case X -> SHAPE_X;
            case Z -> SHAPE_Z;
            case Y -> SHAPE_Y;
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext ecc && ecc.getEntity() != null) {
            ArcWindowSettings.Entry entry = ArcWindowSettings.get(level, pos);
            if (entry.access().canPassThrough(ecc.getEntity(), entry.owner())) {
                return Shapes.empty();
            }
        }
        return shapeFor(state);
    }

    private boolean connects(BlockState neighbor, Direction.Axis axis) {
        return neighbor.is(this) && neighbor.getValue(AXIS) == axis;
    }

    private static Direction dirUp(Direction.Axis axis) {
        return axis == Direction.Axis.Y ? Direction.NORTH : Direction.UP;
    }

    private static Direction dirDown(Direction.Axis axis) {
        return axis == Direction.Axis.Y ? Direction.SOUTH : Direction.DOWN;
    }

    private static Direction dirWest(Direction.Axis axis) {
        return axis == Direction.Axis.Z ? Direction.NORTH : Direction.WEST;
    }

    private static Direction dirEast(Direction.Axis axis) {
        return dirWest(axis).getOpposite();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        Direction clickedFace = ctx.getClickedFace();
        Direction.Axis axis = null;

        // 1. Smart-snap to the exact block clicked if it's already a pane/skylight
        BlockState clickedState = level.getBlockState(pos.relative(clickedFace.getOpposite()));
        if (clickedState.is(this)) {
            axis = clickedState.getValue(AXIS);
        }
        // 2. Smart-snap to any neighboring pane/skylight if placing next to one
        if (axis == null) {
            for (Direction d : Direction.values()) {
                BlockState ns = level.getBlockState(pos.relative(d));
                if (ns.is(this)) {
                    axis = ns.getValue(AXIS);
                    break;
                }
            }
        }
        // 3. Otherwise use explicit R-rotation mode or look pitch (>45 deg = horizontal skylight)
        if (axis == null) {
            int rot = ArcPlacementRotation.getTurns(ctx.getPlayer());
            if (rot == 1) {
                axis = Direction.Axis.X;
            } else if (rot == 2) {
                axis = Direction.Axis.Z;
            } else if (rot == 3) {
                axis = Direction.Axis.Y;
            } else if (ctx.getPlayer() != null && Math.abs(ctx.getPlayer().getXRot()) > 45.0F) {
                axis = Direction.Axis.Y;
            } else {
                axis = ctx.getHorizontalDirection().getAxis() == Direction.Axis.X
                        ? Direction.Axis.Z : Direction.Axis.X;
            }
        }
        return defaultBlockState()
                .setValue(AXIS, axis)
                .setValue(UP, connects(level.getBlockState(pos.relative(dirUp(axis))), axis))
                .setValue(DOWN, connects(level.getBlockState(pos.relative(dirDown(axis))), axis))
                .setValue(WEST, connects(level.getBlockState(pos.relative(dirWest(axis))), axis))
                .setValue(EAST, connects(level.getBlockState(pos.relative(dirEast(axis))), axis));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof DyeItem) {
            if (!ArcWindowSettings.canEdit(level, pos, player)) {
                if (!level.isClientSide()) {
                    player.sendOverlayMessage(Component.translatable("message.arcbases.window_not_owner"));
                }
                return InteractionResult.SUCCESS;
            }
            if (!level.isClientSide()) {
                String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                String dyeName = path.endsWith("_dye") ? path.substring(0, path.length() - 4) : path;
                ArcGlowColor next = ArcGlowColor.fromDyeName(dyeName);
                if (player.isShiftKeyDown()) {
                    level.setBlock(pos, state.setValue(COLOR, next), Block.UPDATE_ALL);
                } else {
                    recolorConnected(level, pos, state.getValue(AXIS), state.getValue(COLOR), next);
                }
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
            } else {
                ArcEffectsCompat.markForcefieldDirty(pos);
            }
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            if (!ArcWindowSettings.canEdit(level, pos, player)) {
                if (!level.isClientSide()) {
                    player.sendOverlayMessage(Component.translatable("message.arcbases.window_not_owner"));
                }
                return InteractionResult.SUCCESS;
            }
            if (level.isClientSide()) {
                ArcEffectsCompat.openWindowConfig(pos);
            }
            return InteractionResult.SUCCESS;
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (ArcWindowSettings.isLocked(level, pos)) {
            return 0.0F;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    private void recolorConnected(Level level, BlockPos start, Direction.Axis axis,
                                  ArcGlowColor oldColor, ArcGlowColor newColor) {
        if (oldColor == newColor) {
            return;
        }
        Direction[] planeDirs = {dirUp(axis), dirDown(axis), dirWest(axis), dirEast(axis)};
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty() && visited.size() <= MAX_RECOLOR) {
            BlockPos cur = queue.poll();
            BlockState cs = level.getBlockState(cur);
            if (!connects(cs, axis)) {
                continue;
            }
            level.setBlock(cur, cs.setValue(COLOR, newColor), Block.UPDATE_ALL);
            for (Direction d : planeDirs) {
                BlockPos next = cur.relative(d);
                if (!visited.contains(next)) {
                    BlockState ns = level.getBlockState(next);
                    if (connects(ns, axis) && ns.getValue(COLOR) == oldColor) {
                        visited.add(next);
                        queue.add(next);
                    }
                }
            }
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer != null) {
            ArcWindowSettings.onBlockPlaced(level, pos, placer.getUUID());
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide()) {
            ArcEffectsCompat.markForcefieldDirty(pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        ArcWindowSettings.onBlockBroken(level, pos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.isClientSide()) {
            ArcEffectsCompat.markForcefieldDirty(pos);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess scheduledTickAccess,
                                     BlockPos pos, Direction direction, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (level.isClientSide()) {
            ArcEffectsCompat.markForcefieldDirty(pos);
        }
        Direction.Axis axis = state.getValue(AXIS);
        if (direction == dirUp(axis)) {
            return state.setValue(UP, connects(neighborState, axis));
        }
        if (direction == dirDown(axis)) {
            return state.setValue(DOWN, connects(neighborState, axis));
        }
        if (direction == dirWest(axis)) {
            return state.setValue(WEST, connects(neighborState, axis));
        }
        if (direction == dirEast(axis)) {
            return state.setValue(EAST, connects(neighborState, axis));
        }
        return state;
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (level instanceof ServerLevel sl) {
            Vec3 loc = hit.getLocation();
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, loc.x, loc.y, loc.z, 8, 0.15, 0.15, 0.15, 0.08);
            sl.playSound(null, hit.getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.65F, 1.4F);
        }
        Vec3 motion = projectile.getDeltaMovement();
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i());
        double dot = motion.dot(normal);
        if (dot < 0.0) {
            projectile.setDeltaMovement(motion.subtract(normal.scale(2.0 * dot)).scale(0.35));
        } else {
            projectile.setDeltaMovement(Vec3.ZERO);
        }
    }
}
