package com.dreamweaver.core;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** Звуки мода. Эмбиент биомов подключается по тем же именам прямо из JSON биомов. */
public final class DreamSounds {
    public static final SoundEvent WHISPER = register("whisper");
    public static final SoundEvent KNOCK = register("knock");
    public static final SoundEvent BELL_FAR = register("bell_far");
    public static final SoundEvent RISER = register("riser");
    public static final SoundEvent STEP = register("step");
    public static final SoundEvent CREAK = register("creak");
    public static final SoundEvent UPFLOW = register("upflow");
    public static final SoundEvent FAKE_HISS = register("fake.hiss");
    public static final SoundEvent FAKE_GLASS = register("fake.glass");
    public static final SoundEvent FAKE_MOAN = register("fake.moan");

    public static final SoundEvent VILLAGE_BELL = register("village.bell");
    public static final SoundEvent VILLAGE_HUM = register("village.hum");
    public static final SoundEvent ROOT_HEARTBEAT = register("root.heartbeat");
    public static final SoundEvent ROOT_SCREAM = register("root.scream");
    public static final SoundEvent CLEANSE = register("village.cleanse");

    public static final SoundEvent SOMNAMBULA_AMBIENT = register("somnambula.ambient");
    public static final SoundEvent SOMNAMBULA_ALERT = register("somnambula.alert");
    public static final SoundEvent SOMNAMBULA_SCREAM = register("somnambula.scream");
    public static final SoundEvent SOMNAMBULA_STEP = register("somnambula.step");
    public static final SoundEvent SOMNAMBULA_HURT = register("somnambula.hurt");
    public static final SoundEvent SOMNAMBULA_DEATH = register("somnambula.death");

    public static final SoundEvent LIK_MOVE = register("lik.move");
    public static final SoundEvent LIK_NOTICE = register("lik.notice");
    public static final SoundEvent LIK_STRIKE = register("lik.strike");
    public static final SoundEvent LIK_HURT = register("lik.hurt");
    public static final SoundEvent LIK_DEATH = register("lik.death");

    public static final SoundEvent LIK_TAP = register("lik.tap");
    public static final SoundEvent SHEPTUN_IDLE = register("sheptun.idle");
    public static final SoundEvent SHEPTUN_LAUGH = register("sheptun.laugh");
    public static final SoundEvent SHEPTUN_HURT = register("sheptun.hurt");
    public static final SoundEvent SHEPTUN_DEATH = register("sheptun.death");

    public static final SoundEvent VEIL = register("veil.thin");
    public static final SoundEvent SHADOW_EMERGE = register("shadow.emerge");
    public static final SoundEvent SHADOW_IDLE = register("shadow.idle");
    public static final SoundEvent SHADOW_ATTACK = register("shadow.attack");
    public static final SoundEvent SHADOW_HURT = register("shadow.hurt");
    public static final SoundEvent SHADOW_DISSOLVE = register("shadow.dissolve");

    public static final SoundEvent ARCHITECT_AMBIENT = register("architect.ambient");
    public static final SoundEvent ARCHITECT_CAST = register("architect.cast");
    public static final SoundEvent ARCHITECT_COLLAPSE = register("architect.collapse");
    public static final SoundEvent ARCHITECT_WALL = register("architect.wall");
    public static final SoundEvent ARCHITECT_GRAVITY = register("architect.gravity");
    public static final SoundEvent ARCHITECT_ROAR = register("architect.roar");
    public static final SoundEvent ARCHITECT_HURT = register("architect.hurt");
    public static final SoundEvent ARCHITECT_DEATH = register("architect.death");

    static {
        for (String biome : new String[] {"plains", "woods", "peaks", "sea"}) {
            register("ambient." + biome);
        }
        register("ambient.additions");
        register("ambient.mood");
    }

    /** Вызов загружает класс и выполняет регистрацию. */
    public static void init() {
    }

    private static SoundEvent register(String name) {
        Identifier id = Dreamweaver.id(name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    private DreamSounds() {
    }
}
