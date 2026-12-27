package com.dreamweaver.core;

import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.world.gen.structure.Structure;

public final class DreamTags {
    /** Что можно вынести из сна в Котомке. */
    public static final TagKey<Item> CAN_EXIT = TagKey.of(RegistryKeys.ITEM, Dreamweaver.id("can_exit"));
    public static final TagKey<Item> ALTAR_FUEL = TagKey.of(RegistryKeys.ITEM, Dreamweaver.id("altar_fuel"));
    /** Структуры, рядом с которыми сон проваливается. */
    public static final TagKey<Structure> RIFT_POINTS =
            TagKey.of(RegistryKeys.STRUCTURE, Dreamweaver.id("rift_points"));

    private DreamTags() {
    }
}
