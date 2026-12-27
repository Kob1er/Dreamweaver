package com.dreamweaver.client;

import com.dreamweaver.core.Dreamweaver;
import com.mojang.blaze3d.platform.GlStateManager;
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

/** Небо сна: туманности, закрученные вокруг чёрного солнца. Корона разгорается, когда тает Ясность. */
final class DreamSkyRenderer implements DimensionRenderingRegistry.SkyRenderer {
    private static final Identifier SUN = Dreamweaver.id("textures/sky/black_sun.png");
    private static final Identifier FLARE = Dreamweaver.id("textures/sky/flare.png");

    /** Грани куба: угол, ось u, ось v. Те же числа использовались при генерации текстур. */
    private static final Face[] FACES = {
            new Face("top", -100, 100, -100, 200, 0, 0, 0, 0, 200),
            new Face("north", -100, 100, -100, 200, 0, 0, 0, -200, 0),
            new Face("south", 100, 100, 100, -200, 0, 0, 0, -200, 0),
            new Face("west", -100, 100, 100, 0, 0, -200, 0, -200, 0),
            new Face("east", 100, 100, -100, 0, 0, 200, 0, -200, 0)
    };

    private static final float SUN_YAW = 150.0f;
    private static final float SUN_ELEVATION = 38.0f;

    @Override
    public void render(WorldRenderContext context) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null || player.hasStatusEffect(StatusEffects.BLINDNESS)
                || player.hasStatusEffect(StatusEffects.DARKNESS)) {
            return;
        }
        MatrixStack matrices = context.matrixStack();
        float time = context.world().getTime() % 24000L + context.tickDelta();
        float fear = 1.0f - ClientDreamState.getClarity() / 100.0f;

        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);

        // Туманности прибавляются к цвету тумана, поэтому у горизонта шва нет.
        additive();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        for (Face face : FACES) {
            face.draw(matrix);
        }

        float size = 45.0f * (1.0f + 0.35f * fear);
        float pulse = 1.0f - (0.1f + 0.2f * fear) * (0.5f + 0.5f * MathHelper.sin(time * MathHelper.PI / 60.0f));

        RenderSystem.defaultBlendFunc();
        sunQuad(matrices, SUN, size, 0.0f, 1.0f);
        additive();
        sunQuad(matrices, FLARE, size * 1.25f, time * 0.015f, (0.2f + 0.7f * fear) * pulse);

        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void additive() {
        RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE,
                GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ZERO);
    }

    /** Квадрат в направлении солнца; roll вращает его вокруг луча зрения. */
    private static void sunQuad(MatrixStack matrices, Identifier texture, float half, float roll, float alpha) {
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(SUN_YAW));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(SUN_ELEVATION));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);
        quad(matrices.peek().getPositionMatrix(), texture,
                -half, half, -100.0f, 2 * half, 0.0f, 0.0f, 0.0f, -2 * half, 0.0f);
        matrices.pop();
    }

    private static void quad(Matrix4f matrix, Identifier texture, float x, float y, float z,
                             float ux, float uy, float uz, float vx, float vy, float vz) {
        RenderSystem.setShaderTexture(0, texture);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        buffer.vertex(matrix, x, y, z).texture(0.0f, 0.0f).next();
        buffer.vertex(matrix, x + vx, y + vy, z + vz).texture(0.0f, 1.0f).next();
        buffer.vertex(matrix, x + ux + vx, y + uy + vy, z + uz + vz).texture(1.0f, 1.0f).next();
        buffer.vertex(matrix, x + ux, y + uy, z + uz).texture(1.0f, 0.0f).next();
        tessellator.draw();
    }

    private record Face(Identifier texture, float x, float y, float z,
                        float ux, float uy, float uz, float vx, float vy, float vz) {
        Face(String name, float x, float y, float z, float ux, float uy, float uz, float vx, float vy, float vz) {
            this(Dreamweaver.id("textures/sky/" + name + ".png"), x, y, z, ux, uy, uz, vx, vy, vz);
        }

        void draw(Matrix4f matrix) {
            quad(matrix, texture, x, y, z, ux, uy, uz, vx, vy, vz);
        }
    }
}
