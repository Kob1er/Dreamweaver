package com.dreamweaver.dimension;

import com.dreamweaver.core.DreamBlocks;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.StructureWorldAccess;

/** Круглая площадка босса с четырьмя светильниками и печатью. */
public final class ArchitectArena {
    public static final int RADIUS = 9;

    /** floor — центр пола. */
    public static void build(StructureWorldAccess world, BlockPos floor) {
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                int distance = dx * dx + dz * dz;
                if (distance > (RADIUS + 0.5) * (RADIUS + 0.5)) {
                    continue;
                }
                // Кромка другая: её Архитектор не выбивает.
                boolean rim = distance > (RADIUS - 0.5) * (RADIUS - 0.5);
                DreamGen.set(world, floor.add(dx, 0, dz),
                        (rim ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES).getDefaultState());
                for (int y = 1; y <= 6; y++) {
                    DreamGen.set(world, floor.add(dx, y, dz), Blocks.AIR.getDefaultState());
                }
            }
        }
        int edge = RADIUS - 1;
        for (BlockPos base : new BlockPos[] {floor.add(edge, 0, 0), floor.add(-edge, 0, 0),
                floor.add(0, 0, edge), floor.add(0, 0, -edge)}) {
            for (int y = 1; y <= 3; y++) {
                DreamGen.set(world, base.up(y), Blocks.DEEPSLATE_BRICK_WALL.getDefaultState());
            }
            DreamGen.set(world, base.up(4), Blocks.SOUL_LANTERN.getDefaultState());
        }
        DreamGen.set(world, floor.add(3, 1, 0), DreamBlocks.ARCHITECT_SEAL.getDefaultState());
    }

    private ArchitectArena() {
    }
}
