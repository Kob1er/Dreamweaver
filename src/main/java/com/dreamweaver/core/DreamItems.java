package com.dreamweaver.core;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

public final class DreamItems {
    public static final Item DREAM_SHARD = Registry.register(
            Registries.ITEM, Dreamweaver.id("dream_shard"), new Item(new Item.Settings()));

    public static final ItemGroup GROUP = Registry.register(
            Registries.ITEM_GROUP, Dreamweaver.id("main"), FabricItemGroup.builder()
                    .icon(() -> new ItemStack(DREAM_SHARD))
                    .displayName(Text.translatable("itemGroup.dreamweaver"))
                    .entries((context, entries) -> {
                        entries.add(DREAM_SHARD);
                        entries.add(DreamBlocks.DREAM_SLATE);
                        entries.add(DreamBlocks.ASH_MOSS);
                        entries.add(DreamBlocks.DREAM_LOG);
                        entries.add(DreamBlocks.DREAM_LEAVES);
                    })
                    .build());

    /** Вызов загружает класс и выполняет регистрацию. */
    public static void init() {
    }

    private DreamItems() {
    }
}
