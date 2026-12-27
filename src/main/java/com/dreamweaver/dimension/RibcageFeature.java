package com.dreamweaver.dimension;

import com.mojang.serialization.Codec;
import net.minecraft.block.Blocks;
import net.minecraft.block.PillarBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** Рёбра и череп огромного существа. */
public final class RibcageFeature extends Feature<DefaultFeatureConfig> {
    public RibcageFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        ChunkPos chunk = new ChunkPos(context.getOrigin());

        boolean alongX = random.nextBoolean();
        Direction forward = alongX ? Direction.EAST : Direction.SOUTH;
        Direction side = alongX ? Direction.SOUTH : Direction.EAST;
        int cx = chunk.getStartX() + 8;
        int cz = chunk.getStartZ() + 8;
        BlockPos start = new BlockPos(cx, DreamGen.surface(world, cx, cz), cz).offset(forward, -6);
        int half = 4;

        for (int i = 0; i <= 12; i++) {
            BlockPos spine = start.offset(forward, i);
            DreamGen.set(world, spine.down(), Blocks.BONE_BLOCK.getDefaultState()
                    .with(PillarBlock.AXIS, forward.getAxis()));
            if (i % 3 != 0) {
                continue;
            }
            int height = 4 + (i == 6 ? 2 : random.nextInt(2));
            for (int sign = -1; sign <= 1; sign += 2) {
                for (int y = -1; y < height; y++) {
                    DreamGen.set(world, spine.offset(side, sign * half).up(y), Blocks.BONE_BLOCK.getDefaultState());
                }
                for (int step = 1; step <= 2; step++) {
                    DreamGen.set(world, spine.offset(side, sign * (half - step)).up(height),
                            Blocks.BONE_BLOCK.getDefaultState().with(PillarBlock.AXIS, side.getAxis()));
                }
            }
        }
        DreamGen.set(world, start.offset(forward, 13), Blocks.SKELETON_SKULL.getDefaultState());
        return true;
    }
}
