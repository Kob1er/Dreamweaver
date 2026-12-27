package com.dreamweaver.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.dreamweaver.core.DreamBlocks;
import com.dreamweaver.core.DreamEffects;
import com.dreamweaver.core.Dreamweaver;
import com.dreamweaver.dimension.DreamDimension;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.CameraSubmersionType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Полоска Ясности на месте голода и фиолетовая виньетка. */
final class DreamHud {
    static final float LOW_CLARITY = 25.0f;
    private static final Identifier VIGNETTE = Dreamweaver.id("textures/gui/vignette.png");

    private static final Identifier UPFLOW = Dreamweaver.id("textures/gui/upflow.png");
    private static final int TILE = 128;

    static void register() {
        HudRenderCallback.EVENT.register(DreamHud::render);
    }

    private static void render(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden) {
            return;
        }
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        boolean dreaming = DreamDimension.isDream(player.getWorld());
        float clarity = ClientDreamState.getClarity();

        if (dreaming) {
            renderImmersion(context, client, player.age + tickDelta, width, height);
        }

        float alpha = 0.0f;
        if (dreaming && clarity < LOW_CLARITY) {
            alpha = 0.3f + 0.5f * (1.0f - clarity / LOW_CLARITY);
        }
        if (player.hasStatusEffect(DreamEffects.DISTORTION)) {
            float pulse = 0.4f + 0.2f * MathHelper.sin((player.age + tickDelta) * 0.12f);
            alpha = Math.max(alpha, pulse);
        }
        if (alpha > 0.0f) {
            RenderSystem.enableBlend();
            context.setShaderColor(1.0f, 1.0f, 1.0f, alpha);
            context.drawTexture(VIGNETTE, 0, 0, 0.0f, 0.0f, width, height, width, height);
            context.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        }

        if (dreaming && client.interactionManager != null && client.interactionManager.hasStatusBars()
                && !(player.getVehicle() instanceof LivingEntity)) {
            int x = width / 2 + 10;
            int y = height - 39;
            int filled = Math.round(79 * clarity / 100.0f);
            context.fill(x, y + 1, x + 81, y + 8, 0xFF140F28);
            context.fill(x + 1, y + 2, x + 1 + filled, y + 7, clarity < LOW_CLARITY ? 0xFFD0508C : 0xFF8C6CF0);
        }
    }

    /** Во сне вода и поток почти не видны изнутри, поэтому поверх экрана ложится пелена. */
    private static void renderImmersion(DrawContext context, MinecraftClient client, float time,
                                        int width, int height) {
        Camera camera = client.gameRenderer.getCamera();
        if (client.world.getBlockState(camera.getBlockPos()).isOf(DreamBlocks.DREAM_UPFLOW)) {
            context.fill(0, 0, width, height, 0x66321C60);
            int offset = TILE - (int) (time * 7.0f % TILE);
            RenderSystem.enableBlend();
            for (int x = 0; x < width; x += TILE) {
                for (int y = offset - TILE; y < height; y += TILE) {
                    context.drawTexture(UPFLOW, x, y, 0.0f, 0.0f, TILE, TILE, TILE, TILE);
                }
            }
        } else if (camera.getSubmersionType() == CameraSubmersionType.WATER) {
            context.fill(0, 0, width, height, 0x702A0A28);
        }
    }

    private DreamHud() {
    }
}
