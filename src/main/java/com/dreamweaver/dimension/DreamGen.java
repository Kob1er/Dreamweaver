package com.dreamweaver.dimension;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;

/** Общие помощники генерации. */
final class DreamGen {
    static void set(StructureWorldAccess world, BlockPos pos, BlockState state) {
        if (!world.isOutOfHeightLimit(pos)) {
            world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
        }
    }

    /** Первый свободный блок над поверхностью. */
    static int surface(StructureWorldAccess world, int x, int z) {
        return world.getTopY(Heightmap.Type.WORLD_SURFACE_WG, x, z);
    }

    private DreamGen() {
    }
}
