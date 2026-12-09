package com.dragonking.entity;

import com.dragonking.entity.beast.SpiritBeastEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static com.dragonking.entity.ModSpawns.Habitat.*;
import static net.minecraft.world.entity.SpawnPlacements.Type.*;

public final class ModSpawns {
    enum Habitat {
        FOREST(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.DARK_FOREST, Biomes.JUNGLE, Biomes.BAMBOO_JUNGLE,
            Biomes.SPARSE_JUNGLE, Biomes.TAIGA, Biomes.WINDSWEPT_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST,
            Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA),
        MEADOW(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.FLOWER_FOREST, Biomes.CHERRY_GROVE,
            Biomes.MEADOW, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU),
        NORTH(Biomes.SNOWY_PLAINS, Biomes.SNOWY_TAIGA, Biomes.ICE_SPIKES, Biomes.FROZEN_PEAKS, Biomes.JAGGED_PEAKS,
            Biomes.GROVE, Biomes.SNOWY_SLOPES, Biomes.SNOWY_BEACH, Biomes.FROZEN_RIVER),
        HIGHLAND(Biomes.STONY_PEAKS, Biomes.JAGGED_PEAKS, Biomes.BADLANDS, Biomes.WOODED_BADLANDS, Biomes.ERODED_BADLANDS,
            Biomes.DESERT, Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_SAVANNA, Biomes.STONY_SHORE),
        WETLAND(Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.RIVER, Biomes.BEACH),
        CAVE(Biomes.LUSH_CAVES, Biomes.DRIPSTONE_CAVES),
        DARK(Biomes.DEEP_DARK),
        OCEAN(Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN, Biomes.LUKEWARM_OCEAN,
            Biomes.DEEP_LUKEWARM_OCEAN, Biomes.WARM_OCEAN, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN),
        COAST(Biomes.BEACH, Biomes.STONY_SHORE, Biomes.OCEAN, Biomes.COLD_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.WARM_OCEAN);

        private final Set<ResourceKey<Biome>> biomes;

        @SafeVarargs
        Habitat(ResourceKey<Biome>... biomes) {
            this.biomes = Set.of(biomes);
        }
    }

    private record BeastSpawn(EntityType<? extends SpiritBeastEntity> type, int weight, int groupMax,
                              SpawnPlacements.Type placement, Habitat[] habitats) {
        boolean matches(ResourceKey<Biome> biome) {
            return Arrays.stream(habitats).anyMatch(habitat -> habitat.biomes.contains(biome));
        }

        boolean acceptsMedium(boolean water) {
            return placement == NO_RESTRICTIONS || placement == (water ? IN_WATER : ON_GROUND);
        }
    }

    private static final List<BeastSpawn> BEASTS = List.of(
        ground(ModEntities.NETHER_WOLF, 45, 3, FOREST, MEADOW),
        ground(ModEntities.MANDALA_SERPENT, 38, 3, FOREST, WETLAND),
        ground(ModEntities.FROST_RHINO, 30, 2, NORTH, MEADOW),
        ground(ModEntities.THUNDER_VINE, 26, 2, FOREST, MEADOW, HIGHLAND, WETLAND, CAVE),
        ground(ModEntities.DARK_GOLD_BEAR, 15, 1, FOREST),
        ground(ModEntities.CRIMSON_WYRM, 10, 1, HIGHLAND),
        ground(ModEntities.MAN_FACED_SPIDER, 28, 2, FOREST, WETLAND, CAVE),
        ground(ModEntities.EMERALD_FALCON, 34, 3, FOREST, MEADOW, NORTH, HIGHLAND, COAST),
        ground(ModEntities.BLOOD_BAT, 34, 3, FOREST, HIGHLAND, WETLAND, CAVE, DARK),
        ground(ModEntities.ICE_JADE_SCORPION, 21, 2, NORTH),
        new BeastSpawn(ModEntities.DEMON_WHITE_SHARK, 38, 2, IN_WATER, new Habitat[]{OCEAN, COAST}),
        ground(ModEntities.EARTH_KING_SCORPION, 23, 2, HIGHLAND, CAVE, DARK),
        ground(ModEntities.VERDANT_KIRIN, 12, 1, FOREST, MEADOW),
        ground(ModEntities.TITAN_APE, 10, 1, FOREST),
        new BeastSpawn(ModEntities.AZURE_BULL_PYTHON, 14, 1, NO_RESTRICTIONS, new Habitat[]{FOREST, WETLAND, COAST}),
        ground(ModEntities.SHADOW_EVIL_TIGER, 12, 1, FOREST, DARK),
        ground(ModEntities.CRESTED_PHOENIX_SERPENT, 40, 3, FOREST, MEADOW),
        ground(ModEntities.THREE_HEADED_MASTIFF, 13, 1, HIGHLAND),
        ground(ModEntities.DEMON_EYE_TREE, 16, 1, FOREST, WETLAND, CAVE),
        ground(ModEntities.GOLDEN_SAINT_TIGER, 23, 2, MEADOW, HIGHLAND),
        ground(ModEntities.TITAN_SNOW_DEMON, 12, 1, NORTH),
        ground(ModEntities.THOUSAND_TON_ANT, 27, 3, FOREST, HIGHLAND),
        ground(ModEntities.EMERALD_SWAN, 32, 3, FOREST, MEADOW, WETLAND),
        new BeastSpawn(ModEntities.EVIL_ORCA_KING, 16, 1, IN_WATER, new Habitat[]{OCEAN, COAST}),
        new BeastSpawn(ModEntities.GOLDEN_CROCODILE, 34, 2, NO_RESTRICTIONS, new Habitat[]{WETLAND, COAST}),
        ground(ModEntities.DREAM_ICEWORM, 35, 3, NORTH)
    );

    private ModSpawns() {}

    public static void register() {
        addHostile(ModEntities.EVIL_SOUL_MASTER, 6, Biomes.DARK_FOREST, Biomes.BADLANDS, Biomes.DEEP_DARK);
        addHostile(ModEntities.ABYSSAL_FIEND, 3, Biomes.DEEP_DARK);
        for (BeastSpawn spawn : BEASTS) {
            registerBeastPlacement(spawn.type(), spawn.placement());
            BiomeModifications.addSpawn(context -> spawn.matches(context.getBiomeKey()), MobCategory.MONSTER,
                spawn.type(), spawn.weight(), 1, spawn.groupMax());
        }
    }

    private static <T extends SpiritBeastEntity> void registerBeastPlacement(EntityType<T> type, SpawnPlacements.Type placement) {
        SpawnPlacements.SpawnPredicate<T> predicate = switch (placement) {
            case IN_WATER -> SpiritBeastEntity::checkWaterBeastSpawnRules;
            case NO_RESTRICTIONS -> SpiritBeastEntity::checkAmphibiousBeastSpawnRules;
            default -> SpiritBeastEntity::checkBeastSpawnRules;
        };
        SpawnPlacements.register(type, placement, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, predicate);
    }

    public static List<EntityType<? extends SpiritBeastEntity>> beastTypes(ResourceKey<Biome> biome, boolean water) {
        return BEASTS.stream().filter(spawn -> spawn.acceptsMedium(water) && spawn.matches(biome)).map(BeastSpawn::type).toList();
    }

    public static EntityType<? extends SpiritBeastEntity> pickBeast(ResourceKey<Biome> biome, boolean water, RandomSource random) {
        var candidates = BEASTS.stream().filter(spawn -> spawn.acceptsMedium(water) && spawn.matches(biome)).toList();
        if (candidates.isEmpty()) return null;
        int roll = random.nextInt(candidates.stream().mapToInt(BeastSpawn::weight).sum());
        for (BeastSpawn candidate : candidates) {
            roll -= candidate.weight();
            if (roll < 0) return candidate.type();
        }
        throw new IllegalStateException("No weighted spirit beast selected");
    }

    private static BeastSpawn ground(EntityType<? extends SpiritBeastEntity> type, int weight, int groupMax, Habitat... habitats) {
        return new BeastSpawn(type, weight, groupMax, ON_GROUND, habitats);
    }

    @SafeVarargs
    private static <T extends Monster> void addHostile(EntityType<T> type, int weight, ResourceKey<Biome>... biomes) {
        SpawnPlacements.register(type, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (mob, level, reason, pos, random) -> level.getLevel().dimension().equals(Level.END)
                ? level.getDifficulty() != Difficulty.PEACEFUL && Monster.checkMobSpawnRules(mob, level, reason, pos, random)
                : Monster.checkMonsterSpawnRules(mob, level, reason, pos, random));
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(biomes), MobCategory.MONSTER, type, weight, 1, 1);
    }

}
