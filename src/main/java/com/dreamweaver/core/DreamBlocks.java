package com.dreamweaver.core;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.PillarBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;

public final class DreamBlocks {
    public static final Block DREAM_SLATE = register("dream_slate", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.DEEPSLATE_GRAY)
            .strength(2.0f, 6.0f)
            .requiresTool()
            .sounds(BlockSoundGroup.DEEPSLATE)));

    public static final Block ASH_MOSS = register("ash_moss", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.LIGHT_GRAY)
            .strength(0.5f)
            .sounds(BlockSoundGroup.MOSS_BLOCK)));

    public static final Block DREAM_LOG = register("dream_log", new PillarBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.LIGHT_GRAY)
            .strength(2.0f)
            .sounds(BlockSoundGroup.WOOD)));

    public static final Block DREAM_LEAVES = register("dream_leaves", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE)
            .strength(0.2f)
            .sounds(BlockSoundGroup.GRASS)));

    private static Block register(String name, Block block) {
        Registry.register(Registries.BLOCK, Dreamweaver.id(name), block);
        Registry.register(Registries.ITEM, Dreamweaver.id(name), new BlockItem(block, new Item.Settings()));
        return block;
    }

    /** Вызов загружает класс и выполняет регистрацию. */
    public static void init() {
    }

    private DreamBlocks() {
    }
}
