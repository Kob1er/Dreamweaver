package com.dreamweaver.core;

import com.dreamweaver.dimension.ArchitectSealBlock;
import com.dreamweaver.dimension.DreamAltarBlock;
import com.dreamweaver.dimension.DreamCatcherBlock;
import com.dreamweaver.dimension.DreamEchoBlock;
import com.dreamweaver.dimension.PaleBloomBlock;
import com.dreamweaver.dimension.PhantomWallBlock;
import com.dreamweaver.dimension.RiftFloorBlock;
import com.dreamweaver.dimension.UpflowBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.piston.PistonBehavior;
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

    public static final Block SHARD_ORE = register("shard_ore", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE)
            .strength(3.0f)
            .requiresTool()
            .luminance(state -> 4)
            .sounds(BlockSoundGroup.DEEPSLATE)));

    public static final Block DREAM_ALTAR = register("dream_altar", new DreamAltarBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE)
            .strength(3.0f, 6.0f)
            .luminance(state -> state.get(DreamAltarBlock.CHARGES) * 3)
            .sounds(BlockSoundGroup.AMETHYST_BLOCK)));

    public static final Block DREAM_CATCHER = register("dream_catcher", new DreamCatcherBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.BROWN)
            .breakInstantly()
            .noCollision()
            .nonOpaque()
            .sounds(BlockSoundGroup.WOOL)));

    public static final Block DREAM_EYE = register("dream_eye", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.LIGHT_GRAY)
            .strength(1.0f)
            .luminance(state -> 5)
            .sounds(BlockSoundGroup.SCULK)));

    public static final Block DREAM_UPFLOW = register("dream_upflow", new UpflowBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE)
            .noCollision()
            .nonOpaque()
            .replaceable()
            .dropsNothing()
            .luminance(state -> 3)
            .sounds(BlockSoundGroup.WET_GRASS)));

    public static final Block DREAM_ROOT = register("dream_root", new PillarBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.DARK_CRIMSON)
            .strength(2.0f)
            .sounds(BlockSoundGroup.WOOD)));

    public static final Block NIGHTMARE_ROOT = register("nightmare_root", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.DARK_RED)
            .strength(25.0f, 1200.0f)
            .luminance(state -> 10)
            .sounds(BlockSoundGroup.SCULK)));

    public static final Block PALE_BLOOM = register("pale_bloom", new PaleBloomBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.WHITE)
            .breakInstantly()
            .noCollision()
            .nonOpaque()
            .offset(AbstractBlock.OffsetType.XZ)
            .pistonBehavior(PistonBehavior.DESTROY)
            .luminance(state -> 8)
            .sounds(BlockSoundGroup.GRASS)));

    public static final Block ARCHITECT_SEAL = register("architect_seal", new ArchitectSealBlock(
            AbstractBlock.Settings.create()
                    .mapColor(MapColor.PURPLE)
                    .strength(-1.0f, 3600000.0f)
                    .dropsNothing()
                    .luminance(state -> state.get(ArchitectSealBlock.SPENT) ? 3 : 12)
                    .sounds(BlockSoundGroup.AMETHYST_BLOCK)));

    /** Временные блоки боя: без предметов, убираются сами. */
    public static final Block RIFT_FLOOR = Registry.register(Registries.BLOCK, Dreamweaver.id("rift_floor"),
            new RiftFloorBlock(AbstractBlock.Settings.create()
                    .mapColor(MapColor.PURPLE)
                    .strength(-1.0f, 3600000.0f)
                    .dropsNothing()
                    .nonOpaque()
                    .luminance(state -> state.get(RiftFloorBlock.OPEN) ? 0 : 6)
                    .sounds(BlockSoundGroup.DEEPSLATE)));

    public static final Block PHANTOM_WALL = Registry.register(Registries.BLOCK, Dreamweaver.id("phantom_wall"),
            new PhantomWallBlock(AbstractBlock.Settings.create()
                    .mapColor(MapColor.PURPLE)
                    .strength(0.4f)
                    .dropsNothing()
                    .nonOpaque()
                    .luminance(state -> 5)
                    .sounds(BlockSoundGroup.GLASS)));

    /** Без предмета: появляется только во сне и не ломается. */
    public static final Block DREAM_ECHO = Registry.register(Registries.BLOCK, Dreamweaver.id("dream_echo"),
            new DreamEchoBlock(AbstractBlock.Settings.create()
                    .mapColor(MapColor.PURPLE)
                    .strength(-1.0f, 3600000.0f)
                    .dropsNothing()
                    .luminance(state -> 12)
                    .sounds(BlockSoundGroup.AMETHYST_BLOCK)));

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
