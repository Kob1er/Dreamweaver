package com.dreamweaver.mobs;

import com.dreamweaver.dimension.DreamDimension;
import com.dreamweaver.state.Village;
import com.dreamweaver.state.VillageState;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Heightmap;

/** Подселяет сомнабул неподалёку от спящих. */
final class DreamSpawner {
    private static final int CHECK_PERIOD = 100;
    private static final int CAP = 2;
    private static final int CAP_NEAR_ROOT = 3;

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(DreamSpawner::tick);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % CHECK_PERIOD != 0) {
            return;
        }
        ServerWorld world = server.getWorld(DreamDimension.WORLD);
        if (world == null || world.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        for (ServerPlayerEntity player : List.copyOf(world.getPlayers())) {
            if (player.isCreative() || player.isSpectator()) {
                continue;
            }
            int cap = nearRoot(server, player) ? CAP_NEAR_ROOT : CAP;
            int present = world.getEntitiesByClass(SomnambulaEntity.class,
                    player.getBoundingBox().expand(64.0), mob -> true).size();
            if (present < cap && player.getRandom().nextInt(3) == 0) {
                trySpawn(world, player);
            }
        }
    }

    private static boolean nearRoot(MinecraftServer server, ServerPlayerEntity player) {
        for (Village village : VillageState.get(server).all()) {
            if (!village.cleansed && village.root != null
                    && player.getBlockPos().isWithinDistance(village.root, 48.0)) {
                return true;
            }
        }
        return false;
    }

    private static void trySpawn(ServerWorld world, ServerPlayerEntity player) {
        Random random = player.getRandom();
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int distance = 22 + random.nextInt(14);
            int x = player.getBlockX() + (int) (Math.cos(angle) * distance);
            int z = player.getBlockZ() + (int) (Math.sin(angle) * distance);
            if (!world.getChunkManager().isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }
            BlockPos pos = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(pos.getY() - player.getBlockY()) > 12
                    || !world.getBlockState(pos.down()).isOpaqueFullCube(world, pos.down())
                    || !world.getFluidState(pos).isEmpty()
                    || !world.isAir(pos) || !world.isAir(pos.up()) || !world.isAir(pos.up(2))) {
                continue;
            }
            SomnambulaEntity mob = DreamMobs.SOMNAMBULA.create(world);
            if (mob != null) {
                mob.refreshPositionAndAngles(pos, random.nextFloat() * 360.0f, 0.0f);
                world.spawnEntity(mob);
            }
            return;
        }
    }

    private DreamSpawner() {
    }
}
