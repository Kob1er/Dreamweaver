package com.dreamweaver.mobs;

import com.dreamweaver.core.DreamTags;
import com.dreamweaver.core.Dreamweaver;
import com.dreamweaver.state.Tension;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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

    public static final EntityType<LikEntity> LIK = Registry.register(
            Registries.ENTITY_TYPE, Dreamweaver.id("lik"),
            EntityType.Builder.create(LikEntity::new, SpawnGroup.MONSTER)
                    .setDimensions(0.6f, 2.8f)
                    .maxTrackingRange(8)
                    .build("lik"));

    public static final Item LIK_EGG = Registry.register(Registries.ITEM, Dreamweaver.id("lik_spawn_egg"),
            new SpawnEggItem(LIK, 0xD9D6D0, 0x2B2730, new Item.Settings()));

    public static final EntityType<SheptunEntity> SHEPTUN = Registry.register(
            Registries.ENTITY_TYPE, Dreamweaver.id("sheptun"),
            EntityType.Builder.create(SheptunEntity::new, SpawnGroup.MONSTER)
                    .setDimensions(0.6f, 0.9f)
                    .maxTrackingRange(8)
                    .build("sheptun"));

    public static final Item SHEPTUN_EGG = Registry.register(Registries.ITEM,
            Dreamweaver.id("sheptun_spawn_egg"),
            new SpawnEggItem(SHEPTUN, 0x3A2E4E, 0xB090F0, new Item.Settings()));

    public static final EntityType<ShadowEntity> SHADOW = Registry.register(
            Registries.ENTITY_TYPE, Dreamweaver.id("shadow"),
            EntityType.Builder.create(ShadowEntity::new, SpawnGroup.MONSTER)
                    .setDimensions(0.9f, 1.0f)
                    .maxTrackingRange(8)
                    .build("shadow"));

    public static final Item SHADOW_EGG = Registry.register(Registries.ITEM,
            Dreamweaver.id("shadow_spawn_egg"),
            new SpawnEggItem(SHADOW, 0x0C0A12, 0xE8E6F4, new Item.Settings()));

    public static final EntityType<ArchitectEntity> ARCHITECT = Registry.register(
            Registries.ENTITY_TYPE, Dreamweaver.id("architect"),
            EntityType.Builder.create(ArchitectEntity::new, SpawnGroup.MONSTER)
                    .setDimensions(1.1f, 3.2f)
                    .maxTrackingRange(10)
                    .build("architect"));

    public static final Item ARCHITECT_EGG = Registry.register(Registries.ITEM,
            Dreamweaver.id("architect_spawn_egg"),
            new SpawnEggItem(ARCHITECT, 0x1B1030, 0xC9A0FF, new Item.Settings()));

    public static void register() {
        FabricDefaultAttributeRegistry.register(ARCHITECT, ArchitectEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SHADOW, ShadowEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SHEPTUN, SheptunEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SOMNAMBULA, SomnambulaEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(LIK, LikEntity.createAttributes());
        Noise.register();
        DreamSpawner.register();
        ShadowSpawner.register();
        Leak.register();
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
        LikEntity lik = LIK.create(world);
        if (lik == null || lik.getMaxHealth() < 39.0f) {
            throw new IllegalStateException("Lik is not registered correctly");
        }
        lik.setStance(LikEntity.STRIKE_STANCE);
        lik.discard();
        SheptunEntity sheptun = SHEPTUN.create(world);
        if (sheptun == null || sheptun.getMaxHealth() > 11.0f) {
            throw new IllegalStateException("Sheptun is not registered correctly");
        }
        sheptun.discard();
        ShadowEntity shadow = SHADOW.create(world);
        if (shadow == null || shadow.getMaxHealth() < 23.0f) {
            throw new IllegalStateException("Shadow is not registered correctly");
        }
        shadow.discard();
        if (!new ItemStack(Items.DIAMOND).isIn(DreamTags.TENSION_MEDIUM) || Tension.tier(85.0f) != 3) {
            throw new IllegalStateException("Tension is not configured");
        }
        ArchitectEntity architect = ARCHITECT.create(world);
        if (architect == null || architect.getMaxHealth() < 199.0f) {
            throw new IllegalStateException("Architect is not registered correctly");
        }
        architect.discard();
        for (String table : new String[] {"entities/architect", "entities/shadow", "entities/lik", "entities/sheptun", "blocks/pale_bloom"}) {
            if (server.getLootManager().getLootTable(Dreamweaver.id(table)) == LootTable.EMPTY) {
                throw new IllegalStateException("Loot table is not loaded: " + table);
            }
        }
    }

    private DreamMobs() {
    }
}
