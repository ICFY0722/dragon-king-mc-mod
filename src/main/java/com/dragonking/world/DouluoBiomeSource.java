package com.dragonking.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

public final class DouluoBiomeSource extends BiomeSource {
    public static final Codec<DouluoBiomeSource> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        RegistryOps.retrieveGetter(Registries.BIOME)
    ).apply(instance, DouluoBiomeSource::new));

    private final HolderGetter<Biome> biomes;
    private final Map<ResourceKey<Biome>, Holder<Biome>> cache = new ConcurrentHashMap<>();

    public DouluoBiomeSource(HolderGetter<Biome> biomes) {
        this.biomes = biomes;
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return DouluoGeography.POSSIBLE_BIOMES.stream().map(this::resolve);
    }

    private Holder<Biome> resolve(ResourceKey<Biome> key) {
        return cache.computeIfAbsent(key, biomes::getOrThrow);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        int blockX = (quartX << 2) + 2;
        int blockZ = (quartZ << 2) + 2;
        return resolve(DouluoGeography.biomeKeyAt(blockX, blockZ));
    }
}
