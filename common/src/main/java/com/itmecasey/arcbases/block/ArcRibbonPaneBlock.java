package com.itmecasey.arcbases.block;

import com.itmecasey.arcbases.ArcBasesConfig;
import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.compat.ArcEffectsCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Thin pure-ribbon pane between attached blocks (NO solid glass pane model!).
 * Emits one continuous silent Arc Effects {@code trail} ribbon from left-to-right and top-to-bottom across connected runs.
 */
public class ArcRibbonPaneBlock extends IronBarsBlock {
    private static final int WAVE_INTERVAL = 16;

    public ArcRibbonPaneBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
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
}
