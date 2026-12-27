package com.dreamweaver.dimension;

import com.dreamweaver.core.DreamBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

import java.util.Set;

/** Заменяет породу и грунт в чанке на блоки сна. Рельеф не меняется. */
public final class ReshapeFeature extends Feature<DefaultFeatureConfig> {
    /** Рудные жилы и прочая порода, не входящая в BASE_STONE_OVERWORLD. */
    private static final Set<Block> STONE_LIKE = Set.of(
            Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.CALCITE, Blocks.TERRACOTTA,
            Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.RAW_IRON_BLOCK,
            Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE, Blocks.RAW_COPPER_BLOCK);

    public ReshapeFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    /** Блок сна вместо обычного; прочие блоки возвращаются без изменений. */
    static BlockState reshaped(BlockState state) {
        if (state.isIn(BlockTags.BASE_STONE_OVERWORLD) || STONE_LIKE.contains(state.getBlock())) {
            return DreamBlocks.DREAM_SLATE.getDefaultState();
        }
        if (state.isIn(BlockTags.DIRT) || state.isIn(BlockTags.SAND) || state.isOf(Blocks.GRAVEL)) {
            return DreamBlocks.ASH_MOSS.getDefaultState();
        }
        return state;
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        ChunkPos chunk = new ChunkPos(context.getOrigin());
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int x = chunk.getStartX(); x <= chunk.getEndX(); x++) {
            for (int z = chunk.getStartZ(); z <= chunk.getEndZ(); z++) {
                int top = world.getTopY(Heightmap.Type.WORLD_SURFACE_WG, x, z);
                for (int y = world.getBottomY(); y < top; y++) {
                    BlockState state = world.getBlockState(pos.set(x, y, z));
                    if (state.isAir()) {
                        continue;
                    }
                    BlockState replacement = reshaped(state);
                    if (replacement != state) {
                        world.setBlockState(pos, replacement, Block.NOTIFY_LISTENERS);
                    }
                }
            }
        }
        return true;
    }
}
