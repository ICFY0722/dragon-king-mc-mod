package com.dragonking.worldgen;

import com.dragonking.DragonKingMod;
import com.dragonking.world.DouluoBiomeSource;
import com.dragonking.world.DouluoChunkGenerator;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;

public final class ModWorldgen {
    public static final AwakeningShrineFeature AWAKENING_SHRINE = new AwakeningShrineFeature();
    public static final BeastAltarFeature BEAST_ALTAR = new BeastAltarFeature();

    private ModWorldgen() {}

    public static void register() {
        Registry.register(BuiltInRegistries.BIOME_SOURCE, DragonKingMod.id("douluo_continent"), DouluoBiomeSource.CODEC);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, DragonKingMod.id("douluo_continent"), DouluoChunkGenerator.CODEC);
        addOre("deep_silver_ore");
        addOre("star_mithril_ore");
        addOre("astral_titanium_ore");
        addShrine("awakening_shrine", AWAKENING_SHRINE, Biomes.PLAINS, Biomes.FOREST, Biomes.BIRCH_FOREST,
            Biomes.MEADOW, Biomes.SUNFLOWER_PLAINS);
        addShrine("beast_altar", BEAST_ALTAR, Biomes.DARK_FOREST, Biomes.JUNGLE, Biomes.OLD_GROWTH_PINE_TAIGA,
            Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.JAGGED_PEAKS, Biomes.STONY_PEAKS);
    }

    private static void addOre(String name) {
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
            ResourceKey.create(Registries.PLACED_FEATURE, DragonKingMod.id(name)));
    }

    @SafeVarargs
    private static void addShrine(String name, ShrineFeature feature, ResourceKey<Biome>... biomes) {
        var id = DragonKingMod.id(name);
        Registry.register(BuiltInRegistries.FEATURE, id, feature);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(biomes), GenerationStep.Decoration.SURFACE_STRUCTURES,
            ResourceKey.create(Registries.PLACED_FEATURE, id));
    }
}
