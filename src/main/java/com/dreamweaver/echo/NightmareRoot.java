package com.dreamweaver.echo;

import com.dreamweaver.core.DreamBlocks;
import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.dimension.DreamDimension;
import com.dreamweaver.mobs.Noise;
import com.dreamweaver.state.DreamState;
import com.dreamweaver.state.Tension;
import com.dreamweaver.state.Village;
import com.dreamweaver.state.VillageState;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PillarBlock;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

/** Корень кошмара: растёт в мире снов на месте проклятой деревни. */
final class NightmareRoot {
    private static final int SENSE_DISTANCE = 128;
    private static final double DRAIN_DISTANCE = 10.0;
    /** Дуги вокруг сердца: расстояние от центра и высота. */
    private static final int[][] ARCH = {{5, 0}, {5, 1}, {5, 2}, {5, 3}, {4, 4}, {3, 5}, {2, 5}};

    private static long lastScream;

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(NightmareRoot::tick);
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (state.isOf(DreamBlocks.NIGHTMARE_ROOT) && DreamDimension.isDream(world)
                    && world instanceof ServerWorld dream && player instanceof ServerPlayerEntity serverPlayer) {
                broken(dream, serverPlayer, pos);
            }
        });
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (player instanceof ServerPlayerEntity serverPlayer && !player.isSpectator()
                    && DreamDimension.isDream(world) && world.getBlockState(pos).isOf(DreamBlocks.NIGHTMARE_ROOT)
                    && Math.abs(world.getTime() - lastScream) > 60) {
                // Корень кричит, гасит свет и тянет Ясность.
                lastScream = world.getTime();
                world.playSound(null, pos, DreamSounds.ROOT_SCREAM, SoundCategory.HOSTILE, 3.0f, 1.0f);
                serverPlayer.addStatusEffect(
                        new StatusEffectInstance(StatusEffects.DARKNESS, 80, 0, false, false, false));
                DreamState.drainClarity(serverPlayer, 1.5f);
                Noise.emit(serverPlayer.getServerWorld(), pos, 40, serverPlayer, 3.0f);
            }
            return ActionResult.PASS;
        });
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 10 != 0) {
            return;
        }
        ServerWorld dream = server.getWorld(DreamDimension.WORLD);
        if (dream == null || dream.getPlayers().isEmpty()) {
            return;
        }
        VillageState state = VillageState.get(server);
        for (Village village : state.all()) {
            if (village.cleansed) {
                continue;
            }
            List<ServerPlayerEntity> near = dream.getPlayers(
                    player -> !player.isSpectator() && isNear(player, village.center()));
            if (near.isEmpty()) {
                continue;
            }
            BlockPos center = village.center();
            if (village.root == null) {
                if (isLoaded(dream, center)) {
                    village.root = build(dream, center);
                    state.markDirty();
                }
                continue;
            }
            if (!isLoaded(dream, village.root)) {
                continue;
            }
            if (!dream.getBlockState(village.root).isOf(DreamBlocks.NIGHTMARE_ROOT)) {
                // Убран не киркой (команда, удалённое измерение): вырастает снова.
                village.root = build(dream, center);
                state.markDirty();
            }
            pulse(dream, village.root, near);
        }
    }

    private static void pulse(ServerWorld dream, BlockPos root, List<ServerPlayerEntity> players) {
        int ticks = dream.getServer().getTicks();
        if (ticks % 40 == 0) {
            dream.playSound(null, root, DreamSounds.ROOT_HEARTBEAT, SoundCategory.HOSTILE, 4.0f, 1.0f);
        }
        for (ServerPlayerEntity player : players) {
            // Столб душ, видимый издалека.
            for (int i = 1; i <= 24; i++) {
                dream.spawnParticles(player, ParticleTypes.SOUL, true,
                        root.getX() + 0.5, root.getY() + i * 1.5, root.getZ() + 0.5, 1, 0.15, 0.4, 0.15, 0.01);
            }
            double distance = Math.sqrt(player.getBlockPos().getSquaredDistance(root));
            if (distance <= DRAIN_DISTANCE) {
                DreamState.drainClarity(player, 0.25f);
            } else if (ticks % 100 == 0) {
                player.sendMessage(Text.translatable("message.dreamweaver.root_distance", (int) distance), true);
            }
        }
    }

    private static boolean isNear(ServerPlayerEntity player, BlockPos center) {
        double dx = player.getX() - center.getX();
        double dz = player.getZ() - center.getZ();
        return dx * dx + dz * dz <= SENSE_DISTANCE * SENSE_DISTANCE;
    }

    private static boolean isLoaded(ServerWorld world, BlockPos pos) {
        for (int dx = -12; dx <= 12; dx += 12) {
            for (int dz = -12; dz <= 12; dz += 12) {
                if (!world.getChunkManager().isChunkLoaded((pos.getX() + dx) >> 4, (pos.getZ() + dz) >> 4)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean solid(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return !state.isAir() && !state.isReplaceable() && !state.isOf(DreamBlocks.DREAM_LOG)
                && !state.isOf(DreamBlocks.DREAM_LEAVES) && !state.isOf(DreamBlocks.DREAM_UPFLOW);
    }

    /** Первый свободный блок над землёй, начиная поиск с высоты from. */
    private static int ground(ServerWorld world, int x, int z, int from) {
        BlockPos.Mutable pos = new BlockPos.Mutable(x,
                Math.max(world.getBottomY() + 1, Math.min(from, world.getTopY() - 16)), z);
        while (pos.getY() < world.getTopY() - 16 && solid(world, pos)) {
            pos.move(Direction.UP);
        }
        while (pos.getY() > world.getBottomY() + 1 && !solid(world, pos.down())) {
            pos.move(Direction.DOWN);
        }
        return pos.getY();
    }

    /** Строит Корень и возвращает позицию сердца. */
    static BlockPos build(ServerWorld world, BlockPos around) {
        Random random = Random.create(world.getSeed() ^ around.asLong());
        int x = around.getX();
        int z = around.getZ();
        BlockPos base = new BlockPos(x, ground(world, x, z, around.getY() + 24), z);
        BlockPos heart = base.up(2);

        for (BlockPos pos : BlockPos.iterate(base.add(-3, 0, -3), base.add(3, 6, 3))) {
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        }
        world.setBlockState(base, root(Direction.Axis.Y));
        world.setBlockState(base.up(), root(Direction.Axis.Y));
        world.setBlockState(heart, DreamBlocks.NIGHTMARE_ROOT.getDefaultState());

        // Корни, расползающиеся по земле.
        for (int k = 0; k < 8; k++) {
            double angle = k * Math.PI / 4 + (random.nextDouble() - 0.5) * 0.5;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            Direction.Axis axis = Math.abs(cos) > Math.abs(sin) ? Direction.Axis.X : Direction.Axis.Z;
            int length = 7 + random.nextInt(6);
            int wiggle = 0;
            for (int i = 1; i <= length; i++) {
                wiggle = Math.max(-2, Math.min(2, wiggle + random.nextInt(3) - 1));
                int px = x + (int) Math.round(cos * i - sin * wiggle);
                int pz = z + (int) Math.round(sin * i + cos * wiggle);
                BlockPos pos = new BlockPos(px, ground(world, px, pz, base.getY() + 6), pz);
                world.setBlockState(pos, root(axis));
                if (i <= 2) {
                    world.setBlockState(pos.up(), root(Direction.Axis.Y));
                }
            }
        }
        // Дуги, смыкающиеся над сердцем, как рёбра.
        for (int k = 0; k < 4; k++) {
            double angle = Math.PI / 4 + k * Math.PI / 2;
            for (int[] step : ARCH) {
                BlockPos pos = base.add((int) Math.round(Math.cos(angle) * step[0]), step[1],
                        (int) Math.round(Math.sin(angle) * step[0]));
                world.setBlockState(pos, root(Direction.Axis.Y));
            }
        }
        return heart;
    }

    private static BlockState root(Direction.Axis axis) {
        return DreamBlocks.DREAM_ROOT.getDefaultState().with(PillarBlock.AXIS, axis);
    }

    /** Убирает корни вокруг уничтоженного сердца. */
    static void wither(ServerWorld world, BlockPos heart) {
        for (BlockPos pos : BlockPos.iterate(heart.add(-14, -10, -14), heart.add(14, 8, 14))) {
            BlockState state = world.getBlockState(pos);
            if (state.isOf(DreamBlocks.DREAM_ROOT) || state.isOf(DreamBlocks.NIGHTMARE_ROOT)) {
                world.removeBlock(pos, false);
            }
        }
    }

    private static void broken(ServerWorld dream, ServerPlayerEntity player, BlockPos pos) {
        for (Village village : VillageState.get(dream.getServer()).all()) {
            if (!village.cleansed && pos.equals(village.root)) {
                wither(dream, pos);
                VillageCurse.cleanse(dream.getServer(), village);
                Tension.add(player, -20.0f);
                VillageCurse.title(player, "village_freed");
                player.playSound(DreamSounds.CLEANSE, SoundCategory.AMBIENT, 1.0f, 1.0f);
            }
        }
    }

    private NightmareRoot() {
    }
}
