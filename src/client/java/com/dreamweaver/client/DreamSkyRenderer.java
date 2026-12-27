package com.dreamweaver.client;

import com.dreamweaver.core.Dreamweaver;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/** Небо сна: трещины в завесе и глаз, который открывается шире, когда тает Ясность. */
final class DreamSkyRenderer implements DimensionRenderingRegistry.SkyRenderer {
    private static final Identifier EYE = Dreamweaver.id("textures/sky/eye.png");
    private static final Identifier RIFT = Dreamweaver.id("textures/sky/rift.png");

    @Override
    public void render(WorldRenderContext context) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null || player.hasStatusEffect(StatusEffects.BLINDNESS)
                || player.hasStatusEffect(StatusEffects.DARKNESS)) {
            return;
        }
        MatrixStack matrices = context.matrixStack();
        float time = context.world().getTime() + context.tickDelta();
        float fear = 1.0f - ClientDreamState.getClarity() / 100.0f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);

        float pulse = 0.55f + 0.25f * MathHelper.sin(time * 0.02f);
        quad(matrices, RIFT, 70.0f, 28.0f, 36.0f, 36.0f, pulse);
        quad(matrices, RIFT, 205.0f, 48.0f, 26.0f, 26.0f, pulse * 0.8f);
        quad(matrices, RIFT, 300.0f, 20.0f, 20.0f, 20.0f, pulse * 0.6f);

        float open = 0.25f + 0.75f * fear;
        float blink = time % 260.0f;
        if (blink < 10.0f) {
            open *= Math.abs(blink - 5.0f) / 5.0f;
        }
        quad(matrices, EYE, 150.0f, 45.0f, 32.0f, 26.0f * open, 0.6f + 0.4f * fear);

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    /** Прямоугольник на небе: направление задаётся поворотом и высотой в градусах. */
    private static void quad(MatrixStack matrices, Identifier texture, float yaw, float elevation,
                             float halfWidth, float halfHeight, float alpha) {
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(elevation));
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        buffer.vertex(matrix, -halfWidth, halfHeight, -100.0f).texture(0.0f, 0.0f).next();
        buffer.vertex(matrix, -halfWidth, -halfHeight, -100.0f).texture(0.0f, 1.0f).next();
        buffer.vertex(matrix, halfWidth, -halfHeight, -100.0f).texture(1.0f, 1.0f).next();
        buffer.vertex(matrix, halfWidth, halfHeight, -100.0f).texture(1.0f, 0.0f).next();
        tessellator.draw();
        matrices.pop();
    }
}
