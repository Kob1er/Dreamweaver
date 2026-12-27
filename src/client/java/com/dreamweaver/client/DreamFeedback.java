package com.dreamweaver.client;

import com.dreamweaver.core.DreamEffects;
import com.dreamweaver.dimension.DreamDimension;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;

/** Сердцебиение при низкой Ясности и покачивание камеры при Искажении. */
public final class DreamFeedback {
    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player != null && !client.isPaused() && client.player.age % 30 == 0
                    && DreamDimension.isDream(client.player.getWorld())
                    && ClientDreamState.getClarity() < DreamHud.LOW_CLARITY) {
                client.player.playSound(SoundEvents.ENTITY_WARDEN_HEARTBEAT, 0.6f, 1.0f);
            }
        });
    }

    /** Отклонение камеры в градусах: 2 секунды из каждых 12. */
    public static float sway(Entity focused, float tickDelta) {
        if (!(focused instanceof LivingEntity living) || !living.hasStatusEffect(DreamEffects.DISTORTION)) {
            return 0.0f;
        }
        int phase = living.age % 240;
        if (phase >= 40) {
            return 0.0f;
        }
        float progress = (phase + tickDelta) / 40.0f;
        // Уважает ванильную настройку силы эффектов искажения.
        float scale = MinecraftClient.getInstance().options.getDistortionEffectScale().getValue().floatValue();
        return MathHelper.sin(progress * MathHelper.PI * 4) * MathHelper.sin(progress * MathHelper.PI) * 2.5f * scale;
    }

    private DreamFeedback() {
    }
}
