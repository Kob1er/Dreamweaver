package com.dreamweaver.dimension;

import com.dreamweaver.core.DreamBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.PillarBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** Дерево вверх ногами: крона у земли, корни в небе. */
public final class InvertedTreeFeature extends Feature<DefaultFeatureConfig> {
    public InvertedTreeFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        BlockPos origin = context.getOrigin();
        if (!world.isAir(origin) || !world.getBlockState(origin.down()).isOf(DreamBlocks.ASH_MOSS)) {
            return false;
        }

        int height = 6 + random.nextInt(4);
        canopy(world, random, origin.up(), 2);
        for (int i = 0; i < height; i++) {
            // Иногда из ствола смотрит глаз.
            boolean eye = i == height / 2 && random.nextInt(4) == 0;
            world.setBlockState(origin.up(i), (eye ? DreamBlocks.DREAM_EYE : DreamBlocks.DREAM_LOG).getDefaultState(),
                    Block.NOTIFY_LISTENERS);
        }

        BlockPos crown = origin.up(height - 1);
        for (Direction direction : Direction.Type.HORIZONTAL) {
            int length = random.nextInt(3);
            for (int i = 1; i <= length; i++) {
                BlockPos root = crown.offset(direction, i).up(i - 1);
                if (world.isAir(root)) {
                    world.setBlockState(root, DreamBlocks.DREAM_LOG.getDefaultState()
                            .with(PillarBlock.AXIS, direction.getAxis()), Block.NOTIFY_LISTENERS);
                }
            }
        }
        return true;
    }

    static void canopy(StructureWorldAccess world, Random random, BlockPos center, int radius) {
        for (BlockPos pos : BlockPos.iterate(center.add(-radius, -1, -radius), center.add(radius, 1, radius))) {
            int dx = pos.getX() - center.getX();
            int dy = pos.getY() - center.getY();
            int dz = pos.getZ() - center.getZ();
            if (dx * dx + dy * dy * 3 + dz * dz <= radius * radius + random.nextInt(2) && world.isAir(pos)) {
                world.setBlockState(pos, DreamBlocks.DREAM_LEAVES.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
    }
}
