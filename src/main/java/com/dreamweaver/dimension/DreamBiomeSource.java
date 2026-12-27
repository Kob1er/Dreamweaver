package com.dreamweaver.dimension;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;

import java.util.stream.Stream;

/** Берёт карту биомов обычного мира и переводит каждый в один из биомов сна. */
public final class DreamBiomeSource extends BiomeSource {
    public static final Codec<DreamBiomeSource> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("parent").forGetter((DreamBiomeSource s) -> s.parent),
            Biome.REGISTRY_CODEC.fieldOf("plains").forGetter((DreamBiomeSource s) -> s.plains),
            Biome.REGISTRY_CODEC.fieldOf("woods").forGetter((DreamBiomeSource s) -> s.woods),
            Biome.REGISTRY_CODEC.fieldOf("peaks").forGetter((DreamBiomeSource s) -> s.peaks),
            Biome.REGISTRY_CODEC.fieldOf("sea").forGetter((DreamBiomeSource s) -> s.sea)
    ).apply(instance, DreamBiomeSource::new));

    private final BiomeSource parent;
    private final RegistryEntry<Biome> plains;
    private final RegistryEntry<Biome> woods;
    private final RegistryEntry<Biome> peaks;
    private final RegistryEntry<Biome> sea;

    public DreamBiomeSource(BiomeSource parent, RegistryEntry<Biome> plains, RegistryEntry<Biome> woods,
                            RegistryEntry<Biome> peaks, RegistryEntry<Biome> sea) {
        this.parent = parent;
        this.plains = plains;
        this.woods = woods;
        this.peaks = peaks;
        this.sea = sea;
    }

    @Override
    protected Codec<? extends BiomeSource> getCodec() {
        return CODEC;
    }

    @Override
    protected Stream<RegistryEntry<Biome>> biomeStream() {
        return Stream.of(plains, woods, peaks, sea);
    }

    @Override
    public RegistryEntry<Biome> getBiome(int x, int y, int z, MultiNoiseUtil.MultiNoiseSampler noise) {
        RegistryEntry<Biome> original = parent.getBiome(x, y, z, noise);
        if (original.isIn(BiomeTags.IS_OCEAN) || original.isIn(BiomeTags.IS_RIVER)) {
            return sea;
        }
        if (original.isIn(BiomeTags.IS_MOUNTAIN) || original.isIn(BiomeTags.IS_HILL)) {
            return peaks;
        }
        if (original.isIn(BiomeTags.IS_FOREST) || original.isIn(BiomeTags.IS_TAIGA)
                || original.isIn(BiomeTags.IS_JUNGLE)) {
            return woods;
        }
        return plains;
    }
}
