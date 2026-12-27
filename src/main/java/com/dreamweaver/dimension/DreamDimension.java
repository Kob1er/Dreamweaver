package com.dreamweaver.dimension;

import com.dreamweaver.core.Dreamweaver;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;

public final class DreamDimension {
    public static final RegistryKey<World> WORLD = RegistryKey.of(RegistryKeys.WORLD, Dreamweaver.id("dream"));

    public static boolean isDream(World world) {
        return world.getRegistryKey() == WORLD;
    }

    public static void register() {
        Registry.register(Registries.BIOME_SOURCE, Dreamweaver.id("dream"), DreamBiomeSource.CODEC);
        Registry.register(Registries.FEATURE, Dreamweaver.id("reshape"),
                new ReshapeFeature(DefaultFeatureConfig.CODEC));
        Registry.register(Registries.FEATURE, Dreamweaver.id("floating_island"),
                new FloatingIslandFeature(DefaultFeatureConfig.CODEC));
        Registry.register(Registries.FEATURE, Dreamweaver.id("inverted_tree"),
                new InvertedTreeFeature(DefaultFeatureConfig.CODEC));
        feature("rift", new RiftFeature(DefaultFeatureConfig.CODEC));
        feature("spire", new SpireFeature(DefaultFeatureConfig.CODEC));
        feature("uprooted", new UprootedFeature(DefaultFeatureConfig.CODEC));
        feature("upflow", new UpflowFeature(DefaultFeatureConfig.CODEC));
        feature("ribcage", new RibcageFeature(DefaultFeatureConfig.CODEC));
        feature("inverted_tower", new InvertedKeepFeature(DefaultFeatureConfig.CODEC, false));
        feature("inverted_castle", new InvertedKeepFeature(DefaultFeatureConfig.CODEC, true));
        DreamSleep.register();
        DreamTravel.register();
        DreamDimensionCommands.register();
    }

    private static void feature(String name, Feature<DefaultFeatureConfig> feature) {
        Registry.register(Registries.FEATURE, Dreamweaver.id(name), feature);
    }

    private DreamDimension() {
    }
}
