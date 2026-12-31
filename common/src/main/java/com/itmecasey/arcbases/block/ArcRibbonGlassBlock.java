package com.itmecasey.arcbases.block;

import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.ArcWindowSettings;
import com.itmecasey.arcbases.compat.ArcEffectsCompat;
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
import net.minecraft.world.level.block.TransparentBlock;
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
 * Seamless multi-block Energy Forcefield barrier backed by Arc Effects {@code ForcefieldApi}.
 * Renders a connected outer perimeter gunmetal frame (zero internal mullions across merged sheets).
 * Right-click with any dye to recolor the connected sheet. Blocks and deflects projectiles.
 */
public class ArcRibbonGlassBlock extends TransparentBlock {
    public static final EnumProperty<ArcGlowColor> COLOR = EnumProperty.create("color", ArcGlowColor.class);
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

    public ArcRibbonGlassBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(COLOR, ArcGlowColor.CYAN)
                .setValue(NORTH, false)
                .setValue(SOUTH, false)
                .setValue(EAST, false)
                .setValue(WEST, false)
                .setValue(UP, false)
                .setValue(DOWN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR, NORTH, SOUTH, EAST, WEST, UP, DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        return defaultBlockState()
                .setValue(NORTH, connects(level.getBlockState(pos.north())))
                .setValue(SOUTH, connects(level.getBlockState(pos.south())))
                .setValue(EAST, connects(level.getBlockState(pos.east())))
                .setValue(WEST, connects(level.getBlockState(pos.west())))
                .setValue(UP, connects(level.getBlockState(pos.above())))
                .setValue(DOWN, connects(level.getBlockState(pos.below())));
    }

    private boolean connects(BlockState state) {
        return state.is(this);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        return adjacentState.is(this);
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
                    recolorConnected(level, pos, state.getValue(COLOR), next);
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

    private void recolorConnected(Level level, BlockPos start, ArcGlowColor oldColor, ArcGlowColor newColor) {
        if (oldColor == newColor) {
            return;
        }
        java.util.Set<BlockPos> visited = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty() && visited.size() <= 96) {
            BlockPos cur = queue.poll();
            BlockState cs = level.getBlockState(cur);
            if (!cs.is(this)) {
                continue;
            }
            level.setBlock(cur, cs.setValue(COLOR, newColor), Block.UPDATE_ALL);
            for (Direction d : Direction.values()) {
                BlockPos next = cur.relative(d);
                if (!visited.contains(next)) {
                    BlockState ns = level.getBlockState(next);
                    if (ns.is(this) && ns.getValue(COLOR) == oldColor) {
                        visited.add(next);
                        queue.add(next);
                    }
                }
            }
        }
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext ecc && ecc.getEntity() != null) {
            ArcWindowSettings.Entry entry = ArcWindowSettings.get(level, pos);
            if (entry.access().canPassThrough(ecc.getEntity(), entry.owner())) {
                return Shapes.empty();
            }
        }
        return super.getCollisionShape(state, level, pos, context);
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
        BooleanProperty prop = switch (direction) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            case UP -> UP;
            case DOWN -> DOWN;
        };
        return state.setValue(prop, connects(neighborState));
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
