package com.dreamweaver.dimension;

import com.dreamweaver.core.DreamBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** Кривой каменный шпиль, иногда с черепом на вершине. */
public final class SpireFeature extends Feature<DefaultFeatureConfig> {
    public SpireFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        ChunkPos chunk = new ChunkPos(context.getOrigin());

        int x = chunk.getStartX() + random.nextInt(16);
        int z = chunk.getStartZ() + random.nextInt(16);
        int ground = DreamGen.surface(world, x, z);
        int height = 10 + random.nextInt(16);
        int radius = 2 + random.nextInt(2);
        double leanX = (random.nextDouble() - 0.5) * 0.35;
        double leanZ = (random.nextDouble() - 0.5) * 0.35;

        BlockPos tip = new BlockPos(x, ground, z);
        for (int y = -3; y <= height; y++) {
            double layer = radius * (1.0 - (double) Math.max(y, 0) / height) + 0.4;
            int ox = x + (int) Math.round(leanX * Math.max(y, 0));
            int oz = z + (int) Math.round(leanZ * Math.max(y, 0));
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz <= layer * layer) {
                        DreamGen.set(world, new BlockPos(ox + dx, ground + y, oz + dz),
                                DreamBlocks.DREAM_SLATE.getDefaultState());
                    }
                }
            }
            tip = new BlockPos(ox, ground + y, oz);
        }
        if (random.nextInt(3) == 0) {
            DreamGen.set(world, tip.up(), Blocks.SKELETON_SKULL.getDefaultState());
        }
        return true;
    }
}
