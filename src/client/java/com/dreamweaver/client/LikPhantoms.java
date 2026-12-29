package com.dreamweaver.client;

import com.dreamweaver.core.DreamEffects;
import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.mobs.DreamMobs;
import com.dreamweaver.mobs.LikEntity;
import com.dreamweaver.mobs.Spots;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.RaycastContext;

/** При Искажении мерещится Лик: силуэт существует только на этом клиенте и никого не трогает. */
final class LikPhantoms {
    private static LikEntity phantom;
    private static int wait = 100;
    private static int life;
    private static int stared;
    /** Отрицательные номера не пересекаются с настоящими сущностями сервера. */
    private static int nextId = -7000;

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(LikPhantoms::tick);
    }

    private static void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        ClientPlayerEntity player = client.player;
        if (world == null || player == null || phantom != null && phantom.getWorld() != world) {
            phantom = null;
            return;
        }
        if (client.isPaused()) {
            return;
        }
        StatusEffectInstance distortion = player.getStatusEffect(DreamEffects.DISTORTION);
        if (phantom != null) {
            // Исчезает, если подойти, долго смотреть прямо на него или подождать.
            Vec3d to = phantom.getPos().add(0.0, 1.8, 0.0).subtract(player.getEyePos()).normalize();
            stared = player.getRotationVec(1.0f).dotProduct(to) > 0.97 ? stared + 1 : 0;
            if (--life <= 0 || distortion == null || stared > 30 || phantom.squaredDistanceTo(player) < 100.0) {
                world.removeEntity(phantom.getId(), Entity.RemovalReason.DISCARDED);
                phantom = null;
            }
            return;
        }
        if (distortion == null) {
            wait = 100;
            return;
        }
        if (--wait > 0) {
            return;
        }
        // Чем сильнее Искажение, тем чаще мерещится.
        wait = (200 + world.random.nextInt(300)) / (distortion.getAmplifier() + 1);
        spawn(world, player);
    }

    private static void spawn(ClientWorld world, ClientPlayerEntity player) {
        Random random = world.random;
        for (int attempt = 0; attempt < 12; attempt++) {
            // Сбоку от взгляда: заметно краем глаза.
            float side = (20 + random.nextInt(30)) * (random.nextBoolean() ? 1 : -1);
            double angle = Math.toRadians(player.getYaw() + side + 90.0f);
            double distance = 14 + random.nextInt(10);
            BlockPos floor = Spots.findFloor(world, BlockPos.ofFloored(
                    player.getX() + Math.cos(angle) * distance, player.getY() + 5.0,
                    player.getZ() + Math.sin(angle) * distance), 12);
            if (floor == null) {
                continue;
            }
            Vec3d head = Vec3d.ofBottomCenter(floor).add(0.0, 2.4, 0.0);
            if (world.raycast(new RaycastContext(player.getEyePos(), head, RaycastContext.ShapeType.VISUAL,
                    RaycastContext.FluidHandling.NONE, player)).getType() != HitResult.Type.MISS) {
                continue;
            }
            LikEntity ghost = DreamMobs.LIK.create(world);
            if (ghost == null) {
                return;
            }
            float yaw = (float) (MathHelper.atan2(player.getZ() - floor.getZ() - 0.5,
                    player.getX() - floor.getX() - 0.5) * 180.0 / Math.PI) - 90.0f;
            ghost.refreshPositionAndAngles(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, yaw, 0.0f);
            ghost.setBodyYaw(yaw);
            ghost.setHeadYaw(yaw);
            ghost.prevBodyYaw = yaw;
            ghost.prevHeadYaw = yaw;
            ghost.setStance(random.nextInt(LikEntity.STRIKE_STANCE));
            world.addEntity(nextId--, ghost);
            world.playSound(head.x, head.y, head.z, DreamSounds.LIK_NOTICE, SoundCategory.HOSTILE, 0.5f, 0.8f, false);
            phantom = ghost;
            life = 120 + random.nextInt(80);
            stared = 0;
            return;
        }
    }

    private LikPhantoms() {
    }
}
