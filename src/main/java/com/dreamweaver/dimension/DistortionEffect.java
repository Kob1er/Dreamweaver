package com.dreamweaver.dimension;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/** Искажение: ложные звуки, которые слышит только пострадавший. */
public final class DistortionEffect extends StatusEffect {
    public DistortionEffect() {
        super(StatusEffectCategory.HARMFUL, 0x4A3A8C);
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return duration % 80 == 0;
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
