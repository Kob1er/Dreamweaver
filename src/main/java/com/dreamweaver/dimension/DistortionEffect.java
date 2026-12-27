package com.dreamweaver.dimension;

import com.dreamweaver.core.DreamEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/** Искажение: ложные звуки, которые слышит только пострадавший. */
public final class DistortionEffect extends StatusEffect {
    public DistortionEffect() {
        super(StatusEffectCategory.HARMFUL, 0x4A3A8C);
    }

    /** Повторное Искажение сильнее и дольше предыдущего (до четырёх ступеней). */
    static void apply(ServerPlayerEntity player) {
        StatusEffectInstance current = player.getStatusEffect(DreamEffects.DISTORTION);
        int amplifier = current == null ? 0 : Math.min(current.getAmplifier() + 1, 3);
        int duration = 2400 * (amplifier + 1);
        player.addStatusEffect(new StatusEffectInstance(DreamEffects.DISTORTION, duration, amplifier,
                false, false, true));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, duration, 0, false, false, true));
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        // Чем сильнее Искажение, тем чаще звуки: раз в 4, 3, 2 и 1 секунду.
        return duration % (80 - 20 * Math.min(amplifier, 3)) == 0;
    }

    @Override
    public void applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (entity instanceof ServerPlayerEntity player) {
            SoundEvent[] sounds = {
                    SoundEvents.ENTITY_CREEPER_PRIMED,
                    SoundEvents.BLOCK_GLASS_BREAK,
                    SoundEvents.ENTITY_ZOMBIE_AMBIENT
            };
            SoundEvent sound = sounds[player.getRandom().nextInt(sounds.length)];
            player.playSound(sound, SoundCategory.HOSTILE, 0.8f, 1.0f);
        }
    }
}
