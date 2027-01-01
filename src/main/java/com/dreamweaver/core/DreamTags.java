package com.dreamweaver.core;

import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.world.gen.structure.Structure;

public final class DreamTags {
    /** Что можно вынести из сна в Котомке. */
    public static final TagKey<Item> CAN_EXIT = TagKey.of(RegistryKeys.ITEM, Dreamweaver.id("can_exit"));
    /** Добыча, натягивающая завесу: на 3 и на 10 за штуку. */
    public static final TagKey<Item> TENSION_MEDIUM =
            TagKey.of(RegistryKeys.ITEM, Dreamweaver.id("tension_medium"));
    public static final TagKey<Item> TENSION_HEAVY =
            TagKey.of(RegistryKeys.ITEM, Dreamweaver.id("tension_heavy"));
    public static final TagKey<Item> ALTAR_FUEL = TagKey.of(RegistryKeys.ITEM, Dreamweaver.id("altar_fuel"));
    /** Структуры, рядом с которыми сон проваливается. */
    public static final TagKey<Structure> RIFT_POINTS =
            TagKey.of(RegistryKeys.STRUCTURE, Dreamweaver.id("rift_points"));

    private DreamTags() {
    }
}
