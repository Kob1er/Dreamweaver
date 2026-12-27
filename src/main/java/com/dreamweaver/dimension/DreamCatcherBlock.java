package com.dreamweaver.dimension;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/** Ловец снов: над кроватью блокирует провалы. */
public final class DreamCatcherBlock extends Block {
    private static final VoxelShape SHAPE = Block.createCuboidShape(3, 2, 3, 13, 16, 13);

    public DreamCatcherBlock(Settings settings) {
        super(settings);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }
}
