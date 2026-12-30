package com.itmecasey.arcbases.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Industrial recessed Arc vent/grate panel. */
public class ArcGrateBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 13, 0, 16, 16, 16);

    public ArcGrateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
