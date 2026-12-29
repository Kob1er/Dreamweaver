package com.dreamweaver.dimension;

import com.dreamweaver.core.DreamBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/** Бледный цветок изнанки: растёт на пепельном мху и сонном сланце. */
public final class PaleBloomBlock extends PlantBlock {
    private static final VoxelShape SHAPE = createCuboidShape(4.0, 0.0, 4.0, 12.0, 11.0, 12.0);

    public PaleBloomBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isOf(DreamBlocks.ASH_MOSS) || floor.isOf(DreamBlocks.DREAM_SLATE)
                || super.canPlantOnTop(floor, world, pos);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Vec3d offset = state.getModelOffset(world, pos);
        return SHAPE.offset(offset.x, offset.y, offset.z);
    }
}
