package com.dreamweaver.mobs;

import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.state.Tension;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

/** Насылает Теней на тех, у кого натянута завеса. */
final class ShadowSpawner {
    private static final int CHECK_PERIOD = 100;
    /** Шанс 1 из N на проверку для каждой ступени Натяжения. */
    private static final int[] CHANCE = {0, 12, 6, 4};
    private static final int HOME_RADIUS = 32;
    private static final int DARK = 7;

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ShadowSpawner::tick);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % CHECK_PERIOD != 0) {
            return;
        }
        ServerWorld world = server.getOverworld();
        if (world.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        for (ServerPlayerEntity player : List.copyOf(world.getPlayers())) {
            int tier = Tension.tier(player);
            boolean day = world.isDay();
            if (tier == 0 || day && tier < 2 || !ShadowEntity.isPrey(player)
                    || player.getRandom().nextInt(CHANCE[tier]) != 0) {
                continue;
            }
            // Ступень задаёт и сколько их может быть разом.
            int present = world.getEntitiesByClass(ShadowEntity.class, player.getBoundingBox().expand(64.0),
                    shadow -> player.getUuid().equals(shadow.getOwnerId())).size();
            if (present >= tier || Wards.catcherNear(world, player.getBlockPos())) {
                continue;
            }
            boolean home = tier == 3 && nearHome(world, player);
            spawn(world, player, 12, 24, day && !home);
        }
    }

    private static boolean nearHome(ServerWorld world, ServerPlayerEntity player) {
        BlockPos home = player.getSpawnPointDimension() == World.OVERWORLD ? player.getSpawnPointPosition() : null;
        return player.getBlockPos().isWithinDistance(home == null ? world.getSpawnPos() : home, HOME_RADIUS);
    }

    /** Ставит Тень в темноте вне поля зрения. needDark: только там, где не видно и неба. */
    static void spawn(ServerWorld world, ServerPlayerEntity player, int min, int max, boolean needDark) {
        Random random = player.getRandom();
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int distance = min + random.nextInt(max - min);
            int x = player.getBlockX() + (int) (Math.cos(angle) * distance);
            int z = player.getBlockZ() + (int) (Math.sin(angle) * distance);
            if (!world.getChunkManager().isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }
            BlockPos pos = Spots.findFloor(world, new BlockPos(x, player.getBlockY() + 6, z), 14);
            if (pos == null || world.getLightLevel(LightType.BLOCK, pos) > DARK
                    || needDark && world.getLightLevel(LightType.SKY, pos) > DARK
                    || Wards.catcherNear(world, pos)
                    || LikSight.sees(player, Vec3d.ofBottomCenter(pos).add(0.0, 0.5, 0.0))) {
                continue;
            }
            ShadowEntity shadow = DreamMobs.SHADOW.create(world);
            if (shadow != null) {
                shadow.refreshPositionAndAngles(pos, random.nextFloat() * 360.0f, 0.0f);
                shadow.setOwner(player);
                world.spawnEntity(shadow);
                shadow.playSound(DreamSounds.SHADOW_EMERGE, 1.4f, 1.0f);
            }
            return;
        }
    }

    private ShadowSpawner() {
    }
}
