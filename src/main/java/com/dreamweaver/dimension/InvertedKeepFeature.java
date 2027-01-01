package com.dreamweaver.dimension;

import com.dreamweaver.core.DreamBlocks;
import com.dreamweaver.core.Dreamweaver;
import com.mojang.serialization.Codec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** Перевёрнутая башня или замок, свисающие из парящей скалы. Крыши смотрят вниз. */
public final class InvertedKeepFeature extends Feature<DefaultFeatureConfig> {
    private static final Identifier TOWER_LOOT = Dreamweaver.id("chests/dream_tower");
    private static final Identifier CASTLE_LOOT = Dreamweaver.id("chests/dream_castle");

    private final boolean castle;

    public InvertedKeepFeature(Codec<DefaultFeatureConfig> codec, boolean castle) {
        super(codec);
        this.castle = castle;
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        ChunkPos chunk = new ChunkPos(context.getOrigin());
        int x = chunk.getStartX() + (castle ? 8 : 6 + random.nextInt(5));
        int z = chunk.getStartZ() + (castle ? 8 : 6 + random.nextInt(5));
        int ground = DreamGen.surface(world, x, z);
        int top = Math.min(ground + 56 + random.nextInt(12), world.getTopY() - (castle ? 16 : 8));
        if (top - ground < 40) {
            return false;
        }
        BlockPos center = new BlockPos(x, top, z);

        if (castle) {
            rock(world, random, center, 14);
            tower(world, random, center, 6, 30, CASTLE_LOOT);
            for (int sign = -1; sign <= 1; sign += 2) {
                tower(world, random, center.add(sign * 10, 0, 0), 3, 18, null);
                tower(world, random, center.add(0, 0, sign * 10), 3, 18, null);
                for (int i = 7; i <= 9; i++) {
                    for (int y = 0; y < 6; y++) {
                        DreamGen.set(world, center.add(sign * i, -y, 0), brick(random));
                        DreamGen.set(world, center.add(0, -y, sign * i), brick(random));
                    }
                }
            }
        } else {
            rock(world, random, center, 8);
            tower(world, random, center, 5, 23, TOWER_LOOT);
        }
        // Замок венчает арена Архитектора.
        if (castle) {
            ArchitectArena.build(world, center.up(5));
        }
        // Обратный поток от земли внутрь главной башни (и на арену): по нему можно подняться.
        for (int y = ground; y <= (castle ? top + 6 : top); y++) {
            BlockPos shaft = new BlockPos(x - 1, y, z);
            if (y >= top - 36 || world.isAir(shaft)) {
                DreamGen.set(world, shaft, DreamBlocks.DREAM_UPFLOW.getDefaultState());
            }
        }
        return true;
    }

    /** Скала, из которой растёт постройка. */
    private static void rock(StructureWorldAccess world, Random random, BlockPos center, int radius) {
        for (int layer = 1; layer <= 4; layer++) {
            int r = radius - (layer - 1) * 2;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz <= r * r + random.nextInt(4)) {
                        DreamGen.set(world, center.add(dx, layer, dz), DreamBlocks.DREAM_SLATE.getDefaultState());
                    }
                }
            }
        }
    }

    private static void tower(StructureWorldAccess world, Random random, BlockPos top, int radius, int height,
                              Identifier loot) {
        double outer = (radius + 0.5) * (radius + 0.5);
        double inner = (radius - 0.5) * (radius - 0.5);
        for (int y = 0; y < height; y++) {
            boolean floor = y % 7 == 6;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int distance = dx * dx + dz * dz;
                    if (distance > outer) {
                        continue;
                    }
                    BlockPos pos = top.add(dx, -y, dz);
                    if (distance >= inner) {
                        boolean window = (dx == 0 || dz == 0) && (y % 7 == 2 || y % 7 == 3);
                        DreamGen.set(world, pos, window ? Blocks.AIR.getDefaultState() : brick(random));
                    } else if (floor && random.nextInt(4) != 0) {
                        DreamGen.set(world, pos, Blocks.DEEPSLATE_TILES.getDefaultState());
                    } else {
                        boolean web = random.nextInt(24) == 0;
                        DreamGen.set(world, pos, (web ? Blocks.COBWEB : Blocks.AIR).getDefaultState());
                    }
                }
            }
        }

        // Остроконечная крыша, направленная вниз.
        for (int i = 0; i <= radius; i++) {
            int r = radius - i;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz <= (r + 0.5) * (r + 0.5)) {
                        DreamGen.set(world, top.add(dx, -height - i, dz),
                                Blocks.DEEPSLATE_TILES.getDefaultState());
                    }
                }
            }
        }

        for (int y = 0; y < 3; y++) {
            DreamGen.set(world, top.down(y), Blocks.CHAIN.getDefaultState());
        }
        DreamGen.set(world, top.down(3), Blocks.SOUL_LANTERN.getDefaultState().with(LanternBlock.HANGING, true));

        if (loot != null) {
            // Сундук стоит на втором перекрытии сверху.
            BlockPos chest = top.add(radius - 2, -12, 0);
            DreamGen.set(world, chest.down(), Blocks.DEEPSLATE_TILES.getDefaultState());
            DreamGen.set(world, chest, Blocks.CHEST.getDefaultState());
            LootableContainerBlockEntity.setLootTable(world, random, chest, loot);
        }
    }

    private static BlockState brick(Random random) {
        return (random.nextInt(4) == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS)
                .getDefaultState();
    }
}
