package com.itmecasey.arcbases.block;

import com.itmecasey.arcbases.ArcBasesConfig;
import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.compat.ArcEffectsCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pure flowing Arc Effects ribbon barrier between attached blocks (NO solid glass cube model!).
 * Emits one continuous silent {@code trail} ribbon from left-to-right and top-to-bottom across connected runs.
 */
public class ArcRibbonGlassBlock extends TransparentBlock {
    private static final int WAVE_INTERVAL = 16;

    public ArcRibbonGlassBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        return true;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !oldState.is(state.getBlock())) {
            level.scheduleTick(pos, this, 2);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!ArcBasesConfig.enableRibbonAnimation() || !ArcEffectsCompat.isPresent()) {
            return;
        }
        ArcEffectsCompat.emitConnectedRibbons(level, pos, this, ArcGlowColor.CYAN.baseRgb());
        level.scheduleTick(pos, this, WAVE_INTERVAL);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (ArcBasesConfig.enableRibbonAnimation() && ArcEffectsCompat.isPresent()
                && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, 2);
        }
    }
}
