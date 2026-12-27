package com.dreamweaver.dimension;

import com.dreamweaver.core.DreamBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** Поток, текущий вверх: от земли до первого препятствия. */
public final class UpflowFeature extends Feature<DefaultFeatureConfig> {
    public UpflowFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        ChunkPos chunk = new ChunkPos(context.getOrigin());

        int x = chunk.getStartX() + random.nextInt(14);
        int z = chunk.getStartZ() + random.nextInt(14);
        int ground = DreamGen.surface(world, x, z);
        int width = random.nextInt(3) == 0 ? 1 : 0;

        for (int dx = 0; dx <= width; dx++) {
            for (int dz = 0; dz <= width; dz++) {
                for (int y = ground; y < ground + 40 && y < world.getTopY(); y++) {
                    BlockPos pos = new BlockPos(x + dx, y, z + dz);
                    if (!world.isAir(pos)) {
                        break;
                    }
                    DreamGen.set(world, pos, DreamBlocks.DREAM_UPFLOW.getDefaultState());
                }
            }
        }
        return true;
    }
}
