package com.dreamweaver.dimension;

import com.mojang.serialization.Codec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** Кусок земли, вырванный и повисший над собственным кратером. */
public final class UprootedFeature extends Feature<DefaultFeatureConfig> {
    public UprootedFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        ChunkPos chunk = new ChunkPos(context.getOrigin());

        int cx = chunk.getStartX() + 8;
        int cz = chunk.getStartZ() + 8;
        int radius = 4 + random.nextInt(3);
        int lift = 10 + random.nextInt(14);

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > radius) {
                    continue;
                }
                int top = DreamGen.surface(world, cx + dx, cz + dz) - 1;
                int depth = (int) ((radius - distance) * 1.2) + random.nextInt(2);
                for (int k = 0; k <= depth; k++) {
                    BlockPos source = new BlockPos(cx + dx, top - k, cz + dz);
                    BlockState state = world.getBlockState(source);
                    if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty()) {
                        continue;
                    }
                    BlockPos target = source.up(lift);
                    if (world.isAir(target)) {
                        DreamGen.set(world, target, ReshapeFeature.reshaped(state));
                        DreamGen.set(world, source, Blocks.AIR.getDefaultState());
                    }
                }
            }
        }
        return true;
    }
}
