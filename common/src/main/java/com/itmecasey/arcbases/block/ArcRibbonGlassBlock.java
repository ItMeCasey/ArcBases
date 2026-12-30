package com.itmecasey.arcbases.block;

import com.itmecasey.arcbases.ArcBasesConfig;
import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.compat.ArcEffectsCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Translucent tempered Arc glass with seamless animated waving energy ribbons.
 * When Arc Effects is installed, periodically emits live waving plasma ribbons between neighboring glass blocks.
 */
public class ArcRibbonGlassBlock extends TransparentBlock {
    public ArcRibbonGlassBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        return adjacentState.is(this) || super.skipRendering(state, adjacentState, side);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!ArcBasesConfig.enableRibbonAnimation() || !ArcEffectsCompat.isPresent()) {
            return;
        }
        Direction dir = Direction.getRandom(random);
        BlockPos neighbor = pos.relative(dir);
        if (level.getBlockState(neighbor).is(this)) {
            ArcEffectsCompat.emitRibbonWave(level, pos, neighbor, ArcGlowColor.CYAN.baseRgb());
        }
    }
}
