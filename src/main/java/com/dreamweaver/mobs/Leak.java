package com.dreamweaver.mobs;

import com.dreamweaver.state.Tension;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

/** Жёсткое пробуждение: что-то из сна выбирается следом и появляется рядом с местом, где уснул. */
public final class Leak {
    private static final String TAG = "dreamweaver_leaked";
    private static final int DELAY = 100;
    private static final int LIFETIME = 3600;
    private static final Map<UUID, Integer> PENDING = new HashMap<>();

    public static void schedule(ServerPlayerEntity player) {
        PENDING.put(player.getUuid(), player.getServer().getTicks() + DELAY);
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(Leak::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PENDING.clear());
    }

    /** Просочившиеся наяву долго не держатся. */
    static void expire(MobEntity mob) {
        if (mob.age > LIFETIME && mob.getCommandTags().contains(TAG)) {
            mob.discard();
        }
    }

    private static void tick(MinecraftServer server) {
        PENDING.entrySet().removeIf(entry -> {
            if (server.getTicks() < entry.getValue()) {
                return false;
            }
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            if (player != null) {
                follow(player);
            }
            return true;
        });
    }

    private static void follow(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        if (world.getRegistryKey() != World.OVERWORLD || world.getDifficulty() == Difficulty.PEACEFUL
                || !ShadowEntity.isPrey(player) || Wards.catcherNear(world, player.getBlockPos())) {
            return;
        }
        Random random = player.getRandom();
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 6.0 + random.nextDouble() * 6.0;
            BlockPos pos = Spots.findFloor(world, BlockPos.ofFloored(player.getX() + Math.cos(angle) * distance,
                    player.getY() + 3.0, player.getZ() + Math.sin(angle) * distance), 6);
            if (pos == null || LikSight.sees(player, Vec3d.ofBottomCenter(pos).add(0.0, 1.2, 0.0))) {
                continue;
            }
            boolean sheptun = random.nextBoolean();
            MobEntity mob = sheptun ? DreamMobs.SHEPTUN.create(world) : DreamMobs.SOMNAMBULA.create(world);
            if (mob != null) {
                mob.refreshPositionAndAngles(sheptun ? pos.up() : pos, random.nextFloat() * 360.0f, 0.0f);
                mob.addCommandTag(TAG);
                world.spawnEntity(mob);
            }
            break;
        }
        if (Tension.tier(player) > 0) {
            ShadowSpawner.spawn(world, player, 6, 14, false);
        }
    }

    private Leak() {
    }
}
