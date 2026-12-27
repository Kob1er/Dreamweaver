package com.dreamweaver.dimension;

import com.mojang.serialization.Codec;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** Разлом: рваная трещина в земле с тусклым свечением на дне. */
public final class RiftFeature extends Feature<DefaultFeatureConfig> {
    public RiftFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        ChunkPos chunk = new ChunkPos(context.getOrigin());

        int cx = chunk.getStartX() + 8;
        int cz = chunk.getStartZ() + 8;
        double angle = random.nextDouble() * Math.PI;
        int half = 9 + random.nextInt(5);
        int maxDepth = 14 + random.nextInt(10);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int level = DreamGen.surface(world, cx, cz) - 1;
        int wiggle = 0;

        for (int t = -half; t <= half; t++) {
            wiggle = Math.max(-2, Math.min(2, wiggle + random.nextInt(3) - 1));
            int x = cx + (int) Math.round(Math.cos(angle) * t - Math.sin(angle) * wiggle);
            int z = cz + (int) Math.round(Math.sin(angle) * t + Math.cos(angle) * wiggle);
            double taper = 1.0 - Math.abs((double) t / (half + 1));
            int depth = (int) (maxDepth * taper) + 2;
            int width = taper > 0.5 ? 1 : 0;

            for (int dx = -width; dx <= width; dx++) {
                for (int dz = -width; dz <= width; dz++) {
                    int top = DreamGen.surface(world, x + dx, z + dz) - 1;
                    // Не резать острова и постройки, висящие над местностью.
                    if (Math.abs(top - level) > 8 || !world.getFluidState(pos.set(x + dx, top, z + dz)).isEmpty()) {
                        continue;
                    }
                    for (int y = top; y > top - depth && y > world.getBottomY() + 5; y--) {
                        DreamGen.set(world, pos.set(x + dx, y, z + dz), Blocks.AIR.getDefaultState());
                    }
                    pos.set(x + dx, top - depth, z + dz);
                    if (!world.isAir(pos) && random.nextInt(3) == 0) {
                        DreamGen.set(world, pos, Blocks.CRYING_OBSIDIAN.getDefaultState());
                    }
                }
            }
        }
        return true;
    }
}
