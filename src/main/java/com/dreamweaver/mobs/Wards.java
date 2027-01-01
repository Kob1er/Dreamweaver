package com.dreamweaver.mobs;

import com.dreamweaver.core.DreamBlocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Обереги: Ловец снов не подпускает Теней. */
final class Wards {
    private static final int RADIUS = 16;

    static boolean catcherNear(World world, BlockPos center) {
        for (BlockPos pos : BlockPos.iterate(center.add(-RADIUS, -8, -RADIUS), center.add(RADIUS, 8, RADIUS))) {
            if (pos.isWithinDistance(center, RADIUS) && world.getBlockState(pos).isOf(DreamBlocks.DREAM_CATCHER)) {
                return true;
            }
        }
        return false;
    }

    private Wards() {
    }
}
