package com.dreamweaver.client;

import com.dreamweaver.core.DreamBlocks;
import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.dimension.DreamDimension;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Режиссёр страха: звуки, которые слышит только сам спящий. */
final class DreamDirector {
    private static final Random RANDOM = Random.create();

    private static int eventTimer = 1200;
    private static int whisperTimer = 200;
    private static int walked;
    private static int lastStep = -1;
    private static Vec3d lastPos = Vec3d.ZERO;

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(DreamDirector::tick);

        // Проверочная команда: /dreamfx knock|bell|riser|whisper|step
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommandManager.literal("dreamfx")
                        .then(test("knock", DreamSounds.KNOCK))
                        .then(test("bell", DreamSounds.BELL_FAR))
                        .then(test("riser", DreamSounds.RISER))
                        .then(test("whisper", DreamSounds.WHISPER))
                        .then(test("step", DreamSounds.STEP))));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> test(String name, SoundEvent sound) {
        return ClientCommandManager.literal(name).executes(context -> {
            behind(context.getSource().getPlayer(), sound, 3.0, 0.0, 1.0f, 1.0f);
            return 1;
        });
    }

    private static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.isPaused()
                || !DreamDimension.isDream(player.getWorld())) {
            eventTimer = 1200;
            whisperTimer = 200;
            walked = 0;
            lastStep = -1;
            return;
        }
        float clarity = ClientDreamState.getClarity();

        upflow(client.world, player);
        surroundings(client.world, player);
        if (clarity < 50.0f && --whisperTimer <= 0) {
            // Чем меньше Ясности, тем чаще шепчут.
            whisperTimer = 160 + (int) (clarity * 8) + RANDOM.nextInt(160);
            behind(player, DreamSounds.WHISPER, 2.5, RANDOM.nextBoolean() ? 1.5 : -1.5, 0.8f, 1.0f);
        }
        followingSteps(player, clarity);
        if (--eventTimer <= 0) {
            eventTimer = 1800 + RANDOM.nextInt(2200);
            rareEvent(player);
        }
    }

    private static void rareEvent(ClientPlayerEntity player) {
        switch (RANDOM.nextInt(3)) {
            case 0 -> play(player.getPos().add(0.0, -4.0, 0.0), DreamSounds.KNOCK, 1.0f, 1.0f);
            case 1 -> {
                double angle = RANDOM.nextDouble() * Math.PI * 2;
                play(player.getPos().add(Math.cos(angle) * 30, 10, Math.sin(angle) * 30),
                        DreamSounds.BELL_FAR, 4.0f, 0.85f + RANDOM.nextFloat() * 0.15f);
            }
            default -> behind(player, DreamSounds.RISER, 2.0, 0.0, 1.0f, 1.0f);
        }
    }

    /** При Ясности ниже 25% кто-то идёт следом и делает лишний шаг, когда вы встали. */
    private static void followingSteps(ClientPlayerEntity player, float clarity) {
        Vec3d pos = player.getPos();
        boolean moving = player.isOnGround() && pos.subtract(lastPos).horizontalLengthSquared() > 0.005;
        lastPos = pos;
        if (clarity >= DreamHud.LOW_CLARITY) {
            walked = 0;
            lastStep = -1;
            return;
        }
        if (moving) {
            walked++;
            lastStep = -1;
            if (walked % 9 == 4) {
                behind(player, DreamSounds.STEP, 3.5, 0.0, 0.7f, 0.9f);
            }
        } else if (walked > 30) {
            walked = 0;
            lastStep = 10;
        } else {
            walked = 0;
        }
        if (lastStep >= 0 && lastStep-- == 0) {
            behind(player, DreamSounds.STEP, 2.0, 0.0, 1.0f, 0.8f);
        }
    }

    /** Разломы шепчут, стены перевёрнутых построек скрипят. */
    private static void surroundings(ClientWorld world, ClientPlayerEntity player) {
        if (player.age % 160 != 0) {
            return;
        }
        BlockPos center = player.getBlockPos();
        BlockPos rift = null;
        int bricks = 0;
        for (BlockPos pos : BlockPos.iterate(center.add(-6, -6, -6), center.add(6, 4, 6))) {
            if (rift == null && world.getBlockState(pos).isOf(Blocks.CRYING_OBSIDIAN)) {
                rift = pos.toImmutable();
            } else if (world.getBlockState(pos).isOf(Blocks.DEEPSLATE_BRICKS)) {
                bricks++;
            }
        }
        if (rift != null) {
            play(Vec3d.ofCenter(rift), DreamSounds.WHISPER, 1.0f, 0.7f);
        }
        if (bricks >= 12) {
            behind(player, DreamSounds.CREAK, 3.0, RANDOM.nextBoolean() ? 3.0 : -3.0, 0.8f,
                    0.8f + RANDOM.nextFloat() * 0.3f);
        }
    }

    private static void upflow(ClientWorld world, ClientPlayerEntity player) {
        if (player.age % 45 == 0 && world.getBlockState(player.getBlockPos()).isOf(DreamBlocks.DREAM_UPFLOW)) {
            play(player.getPos(), DreamSounds.UPFLOW, 0.7f, 1.0f);
        }
    }

    /** Играет звук за спиной игрока; side смещает его вбок. */
    private static void behind(ClientPlayerEntity player, SoundEvent sound, double distance, double side,
                               float volume, float pitch) {
        double yaw = Math.toRadians(player.getYaw());
        Vec3d forward = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
        Vec3d right = new Vec3d(-forward.z, 0.0, forward.x);
        play(player.getPos().subtract(forward.multiply(distance)).add(right.multiply(side)), sound, volume, pitch);
    }

    private static void play(Vec3d pos, SoundEvent sound, float volume, float pitch) {
        ClientWorld world = MinecraftClient.getInstance().world;
        if (world != null) {
            world.playSound(pos.x, pos.y, pos.z, sound, SoundCategory.AMBIENT, volume, pitch, false);
        }
    }

    private DreamDirector() {
    }
}
