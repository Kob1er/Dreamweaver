package com.dreamweaver.client;

import com.dreamweaver.core.DreamEffects;
import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.mobs.DreamMobs;
import com.dreamweaver.mobs.LikEntity;
import com.dreamweaver.mobs.LikSight;
import com.dreamweaver.mobs.Peeks;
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
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.RaycastContext;

/** При Искажении мерещится Лик: он существует только на этом клиенте и никого не трогает. */
final class LikPhantoms {
    private static LikEntity phantom;
    private static boolean peeking;
    private static int wait = 100;
    private static int life;
    private static int noticed;
    private static int vanishing;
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
            if (distortion == null || --life <= 0 || vanishing > 0 && --vanishing == 0 || gone(player)) {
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

    /**
     * Выглядывающий манит и прячется; отвернулся, а вернулся — его уже нет.
     * Силуэт дёргается под взглядом и оседает, если подойти или вглядеться.
     */
    private static boolean gone(ClientPlayerEntity player) {
        double distance = phantom.squaredDistanceTo(player);
        if (distance < 9.0) {
            return true;
        }
        if (vanishing > 0) {
            return false;
        }
        boolean seen = LikSight.seen(player, phantom.getPos(), phantom.getYaw(), phantom.getStance());
        if (seen) {
            noticed++;
        }
        if (peeking) {
            if (noticed > 8 && !seen) {
                return true;
            }
            if (seen && noticed == 15) {
                if (phantom.getStance() == LikEntity.WINDOW_STANCE) {
                    phantom.act(phantom.getWorld().random.nextBoolean() ? "scratch" : "beckon");
                } else {
                    phantom.act("beckon");
                }
            }
            if (noticed > 60) {
                fade();
            }
        } else {
            if (seen && noticed == 4) {
                phantom.act("twitch");
            }
            if (noticed > 30 || distance < 100.0) {
                fade();
            }
        }
        return false;
    }

    private static void fade() {
        boolean side = phantom.getStance() == LikEntity.PEEK_LEFT_STANCE
                || phantom.getStance() == LikEntity.PEEK_RIGHT_STANCE;
        phantom.act(side ? "duck" : "sink");
        vanishing = 12;
    }

    private static void spawn(ClientWorld world, ClientPlayerEntity player) {
        // Сначала ищет окно или угол, и только потом встаёт в открытую.
        Peeks.Spot spot = Peeks.find(world, player, world.random);
        if (spot != null) {
            show(world, spot.floor(), spot.yaw(), spot.stance());
            peeking = true;
            life = 400;
            return;
        }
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
            show(world, floor, Peeks.facing(Vec3d.ofBottomCenter(floor), player.getPos()),
                    random.nextInt(LikEntity.STRIKE_STANCE));
            peeking = false;
            life = 120 + random.nextInt(80);
            return;
        }
    }

    private static void show(ClientWorld world, BlockPos floor, float yaw, int stance) {
        LikEntity ghost = DreamMobs.LIK.create(world);
        if (ghost == null) {
            return;
        }
        ghost.refreshPositionAndAngles(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, yaw, 0.0f);
        ghost.setBodyYaw(yaw);
        ghost.setHeadYaw(yaw);
        ghost.prevBodyYaw = yaw;
        ghost.prevHeadYaw = yaw;
        ghost.setStance(stance);
        world.addEntity(nextId--, ghost);
        boolean atWindow = stance == LikEntity.WINDOW_STANCE;
        world.playSound(ghost.getX(), ghost.getY() + 1.8, ghost.getZ(),
                atWindow ? DreamSounds.LIK_TAP : DreamSounds.LIK_NOTICE, SoundCategory.HOSTILE,
                atWindow ? 1.0f : 0.4f, 0.85f, false);
        phantom = ghost;
        noticed = 0;
        vanishing = 0;
        if (atWindow) {
            ghost.act("knock");
        }
    }

    private LikPhantoms() {
    }
}
