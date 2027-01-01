package com.dreamweaver.dimension;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

/** Стена, которой не было. Тает сама по отложенному тику; можно и разбить. */
public final class PhantomWallBlock extends Block {
    public static final int LIFE_TICKS = 120;

    public PhantomWallBlock(Settings settings) {
        super(settings);
    }

    /** Соседние куски стены не рисуют грани друг внутри друга. */
    @Override
    public boolean isSideInvisible(BlockState state, BlockState stateFrom, Direction direction) {
        return stateFrom.isOf(this) || super.isSideInvisible(state, stateFrom, direction);
    }

    @Override
    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        world.removeBlock(pos, false);
    }
}
