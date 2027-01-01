package com.dreamweaver.core;

import com.dreamweaver.mobs.DreamMobs;
import com.dreamweaver.dimension.DreamSatchelItem;
import com.dreamweaver.dimension.PalePetalItem;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Rarity;

public final class DreamItems {
    public static final Item DREAM_SHARD = Registry.register(
            Registries.ITEM, Dreamweaver.id("dream_shard"), new Item(new Item.Settings()));

    public static final Item DREAM_SATCHEL = Registry.register(Registries.ITEM, Dreamweaver.id("dream_satchel"),
            new DreamSatchelItem(new Item.Settings().maxCount(1)));

    public static final Item PALE_PETAL = Registry.register(Registries.ITEM, Dreamweaver.id("pale_petal"),
            new PalePetalItem(new Item.Settings()));

    /** Награда за Архитектора; двери начнёт открывать на этапе артефактов. */
    public static final Item OBLIVION_KEY = Registry.register(Registries.ITEM, Dreamweaver.id("oblivion_key"),
            new Item(new Item.Settings().maxCount(1).rarity(Rarity.EPIC)));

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
                        entries.add(DreamBlocks.SHARD_ORE);
                        entries.add(DreamBlocks.DREAM_ALTAR);
                        entries.add(DreamBlocks.DREAM_CATCHER);
                        entries.add(DreamBlocks.DREAM_EYE);
                        entries.add(DreamBlocks.DREAM_UPFLOW);
                        entries.add(DreamBlocks.DREAM_ROOT);
                        entries.add(DreamBlocks.NIGHTMARE_ROOT);
                        entries.add(DreamBlocks.PALE_BLOOM);
                        entries.add(PALE_PETAL);
                        entries.add(OBLIVION_KEY);
                        entries.add(DreamBlocks.ARCHITECT_SEAL);
                        entries.add(DreamMobs.SOMNAMBULA_EGG);
                        entries.add(DreamMobs.LIK_EGG);
                        entries.add(DreamMobs.SHEPTUN_EGG);
                        entries.add(DreamMobs.SHADOW_EGG);
                        entries.add(DreamMobs.ARCHITECT_EGG);
                    })
                    .build());

    /** Вызов загружает класс и выполняет регистрацию. */
    public static void init() {
    }

    private DreamItems() {
    }
}
