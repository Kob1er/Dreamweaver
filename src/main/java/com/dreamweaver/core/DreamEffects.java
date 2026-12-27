package com.dreamweaver.core;

import com.dreamweaver.dimension.DistortionEffect;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class DreamEffects {
    public static final StatusEffect DISTORTION = Registry.register(
            Registries.STATUS_EFFECT, Dreamweaver.id("distortion"), new DistortionEffect());

    /** Вызов загружает класс и выполняет регистрацию. */
    public static void init() {
    }

    private DreamEffects() {
    }
}
