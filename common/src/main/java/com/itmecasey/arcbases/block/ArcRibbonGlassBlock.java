package com.itmecasey.arcbases.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Translucent tempered Arc glass with seamless animated waving energy ribbons. */
public class ArcRibbonGlassBlock extends TransparentBlock {
    public ArcRibbonGlassBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        return adjacentState.is(this) || super.skipRendering(state, adjacentState, side);
    }
}
