package com.dreamweaver.mobs;

import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;

/** Поиск места, где может встать высокое существо. */
public final class Spots {
    /** Идёт вниз от start и возвращает первую клетку с полом под ногами и тремя клетками воздуха. */
    public static BlockPos findFloor(World world, BlockPos start, int depth) {
        BlockPos.Mutable pos = start.mutableCopy();
        for (int i = 0; i <= depth; i++, pos.move(0, -1, 0)) {
            if (world.getBlockState(pos.down()).isOpaqueFullCube(world, pos.down())
                    && world.isAir(pos) && world.isAir(pos.up()) && world.isAir(pos.up(2))) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private Spots() {
    }
}
