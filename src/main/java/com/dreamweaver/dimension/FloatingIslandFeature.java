package com.dreamweaver.dimension;

import com.dreamweaver.core.DreamBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** Парящий остров; под некоторыми висит перевёрнутое дерево. */
public final class FloatingIslandFeature extends Feature<DefaultFeatureConfig> {
    public FloatingIslandFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        ChunkPos chunk = new ChunkPos(context.getOrigin());
        int x = chunk.getStartX() + random.nextInt(16);
        int z = chunk.getStartZ() + random.nextInt(16);
        int ground = world.getTopY(Heightmap.Type.WORLD_SURFACE_WG, x, z);
        int y = Math.min(ground + 24 + random.nextInt(32), world.getTopY() - 24);
        int radius = 4 + random.nextInt(4);
        int depth = radius + random.nextInt(4);
        BlockPos center = new BlockPos(x, y, z);

        for (int dy = 0; dy <= depth; dy++) {
            double layer = radius * (1.0 - (double) dy / (depth + 1));
            int reach = (int) Math.ceil(layer);
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (dx * dx + dz * dz > layer * layer + random.nextInt(3)) {
                        continue;
                    }
                    BlockPos pos = center.add(dx, -dy, dz);
                    if (!world.isAir(pos)) {
                        continue;
                    }
                    Block block = dy == 0 ? DreamBlocks.ASH_MOSS : DreamBlocks.DREAM_SLATE;
                    world.setBlockState(pos, block.getDefaultState(), Block.NOTIFY_LISTENERS);
                    if (dy == 0 && random.nextInt(24) == 0 && world.isAir(pos.up())) {
                        world.setBlockState(pos.up(), Blocks.AMETHYST_CLUSTER.getDefaultState(),
                                Block.NOTIFY_LISTENERS);
                    }
                }
            }
        }

        if (random.nextBoolean()) {
            BlockPos bottom = center.down(depth + 1);
            int length = 3 + random.nextInt(4);
            for (int i = 0; i < length; i++) {
                if (world.isAir(bottom.down(i))) {
                    world.setBlockState(bottom.down(i), DreamBlocks.DREAM_LOG.getDefaultState(),
                            Block.NOTIFY_LISTENERS);
                }
            }
            InvertedTreeFeature.canopy(world, random, bottom.down(length), 2);
        }
        return true;
    }
}
