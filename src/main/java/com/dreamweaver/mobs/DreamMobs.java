package com.dreamweaver.mobs;

import com.dreamweaver.core.Dreamweaver;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Регистрация мобов. */
public final class DreamMobs {
    public static final EntityType<SomnambulaEntity> SOMNAMBULA = Registry.register(
            Registries.ENTITY_TYPE, Dreamweaver.id("somnambula"),
            EntityType.Builder.create(SomnambulaEntity::new, SpawnGroup.MONSTER)
                    .setDimensions(0.6f, 2.2f)
                    .maxTrackingRange(8)
                    .build("somnambula"));

    public static final Item SOMNAMBULA_EGG = Registry.register(Registries.ITEM,
            Dreamweaver.id("somnambula_spawn_egg"),
            new SpawnEggItem(SOMNAMBULA, 0x2A2238, 0xC9BCAC, new Item.Settings()));

    public static void register() {
        FabricDefaultAttributeRegistry.register(SOMNAMBULA, SomnambulaEntity.createAttributes());
        Noise.register();
        DreamSpawner.register();
    }

    /** Только для CI: создаёт моба, даёт ему услышать звук и проверяет добычу. */
    public static void selfTest(MinecraftServer server) {
        ServerWorld world = server.getOverworld();
        SomnambulaEntity mob = SOMNAMBULA.create(world);
        if (mob == null || mob.getMaxHealth() < 29.0f) {
            throw new IllegalStateException("Somnambula is not registered correctly");
        }
        mob.refreshPositionAndAngles(new BlockPos(0, 100, 0), 0.0f, 0.0f);
        mob.hear(new BlockPos(5, 100, 5), null, 1.0f);
        if (mob.getMode() != SomnambulaEntity.LISTEN) {
            throw new IllegalStateException("Somnambula does not react to noise");
        }
        mob.discard();
        if (server.getLootManager().getLootTable(Dreamweaver.id("entities/somnambula")) == LootTable.EMPTY) {
            throw new IllegalStateException("Somnambula loot table is not loaded");
        }
    }

    private DreamMobs() {
    }
}
