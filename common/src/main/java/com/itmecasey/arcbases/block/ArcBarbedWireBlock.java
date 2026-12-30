package com.itmecasey.arcbases.block;

import com.itmecasey.arcbases.ArcBasesConfig;
import com.itmecasey.arcbases.compat.ArcEffectsCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Coiled metallic barbed wire / shock fence. Slows & damages entities; zaps harder when powered by redstone. */
public class ArcBarbedWireBlock extends Block {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 11, 15);

    public ArcBarbedWireBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                   Orientation orientation, boolean movedByPiston) {
        if (!level.isClientSide()) {
            boolean powered = level.hasNeighborSignal(pos);
            if (powered != state.getValue(POWERED)) {
                level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                                InsideBlockEffectApplier applier, boolean isPrecise) {
        entity.makeStuckInBlock(state, new Vec3(0.45, 0.25, 0.45));
        if (!(level instanceof ServerLevel sl) || !(entity instanceof LivingEntity living)) {
            return;
        }
        if (living instanceof Player p && p.isCreative()) {
            return;
        }
        if (living.tickCount % 10 != 0) {
            return;
        }
        boolean powered = state.getValue(POWERED);
        float dmg = ArcBasesConfig.barbedWireDamage() + (powered ? ArcBasesConfig.shockFenceBonusDamage() : 0.0F);
        if (dmg > 0.0F) {
            living.hurtServer(sl, level.damageSources().cactus(), dmg);
            if (powered) {
                ArcEffectsCompat.emitShockSparks(sl, pos);
            }
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
