package com.dragonking.world;

import com.dragonking.entity.beast.SpiritBeastEcologySpawner;
import com.dragonking.block.ModBlocks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class DouluoChunkGenerator extends ChunkGenerator {
    public static final Codec<DouluoChunkGenerator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
    ).apply(instance, DouluoChunkGenerator::new));

    private static final int MIN_Y = -64;
    private static final int GEN_DEPTH = 384;

    public DouluoChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes,
                             StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        SpiritBeastEcologySpawner.populateNewChunk(region);
    }

    @Override
    public int getGenDepth() {
        return GEN_DEPTH;
    }

    @Override
    public int getSeaLevel() {
        return DouluoGeography.SEA_LEVEL;
    }

    @Override
    public int getMinY() {
        return MIN_Y;
    }

    @Override
    public int getSpawnHeight(LevelHeightAccessor level) {
        return 69;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState random,
                                                      StructureManager structures, ChunkAccess chunk) {
        ChunkPos pos = chunk.getPos();
        int minX = pos.getMinBlockX();
        int minZ = pos.getMinBlockZ();
        int minY = Math.max(MIN_Y, chunk.getMinBuildHeight());
        int maxY = Math.min(MIN_Y + GEN_DEPTH - 1, chunk.getMaxBuildHeight() - 1);
        Heightmap oceanFloor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap worldSurface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int lx = 0; lx < 16; lx++) {
            int wx = minX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = minZ + lz;
                int groundY = DouluoGeography.surfaceHeight(wx, wz);
                int waterY = DouluoGeography.waterLevelAt(wx, wz);
                ResourceKey<Biome> biome = DouluoGeography.biomeKeyAt(wx, wz);
                int topY = Math.max(groundY, waterY);

                for (int y = minY; y <= Math.min(topY, maxY); y++) {
                    BlockState state = blockForColumn(wx, y, wz, groundY, waterY, biome);
                    cursor.set(lx, y, lz);
                    chunk.setBlockState(cursor, state, false);
                    oceanFloor.update(lx, y, lz, state);
                    worldSurface.update(lx, y, lz, state);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        ChunkPos pos = chunk.getPos();
        int minX = pos.getMinBlockX();
        int minZ = pos.getMinBlockZ();
        RandomSource random = RandomSource.create(pos.toLong() ^ 0x5EED2026L);

        // Stamp city/road/landmark surface & features overlapping this chunk during worldgen
        DouluoLandmarkPlacer.stampChunkDuringGen(level, pos);

        // Scatter natural flora & trees strictly outside urban & road protection boxes
        for (int i = 0; i < 6; i++) {
            int wx = minX + 2 + random.nextInt(12);
            int wz = minZ + 2 + random.nextInt(12);
            if (DouluoGeography.isProtectedUrbanArea(wx, wz)) continue;
            int weight = DouluoGeography.treeWeightAt(wx, wz);
            if (weight <= 0 || random.nextInt(100) >= weight) continue;
            int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz) - 1;
            if (groundY <= DouluoGeography.SEA_LEVEL) continue;
            BlockPos base = new BlockPos(wx, groundY, wz);
            BlockState soil = level.getBlockState(base);
            if (!soil.is(Blocks.GRASS_BLOCK) && !soil.is(Blocks.SNOW_BLOCK)) continue;
            placeNaturalTree(level, base.above(), DouluoGeography.biomeKeyAt(wx, wz), random);
        }

        for (int i = 0; i < 18; i++) {
            int wx = minX + random.nextInt(16);
            int wz = minZ + random.nextInt(16);
            if (DouluoGeography.isProtectedUrbanArea(wx, wz)) continue;
            int groundY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz);
            if (groundY <= DouluoGeography.SEA_LEVEL + 1) continue;
            BlockPos place = new BlockPos(wx, groundY, wz);
            if (!level.getBlockState(place).isAir()) continue;
            BlockState below = level.getBlockState(place.below());
            if (!below.is(Blocks.GRASS_BLOCK)) continue;
            ResourceKey<Biome> biome = DouluoGeography.biomeKeyAt(wx, wz);
            if (biome.equals(Biomes.CHERRY_GROVE)) {
                level.setBlock(place, random.nextInt(3) == 0 ? Blocks.PINK_PETALS.defaultBlockState() : Blocks.GRASS.defaultBlockState(), 2);
            } else if (!biome.equals(Biomes.SNOWY_PLAINS) && !biome.equals(Biomes.DEEP_DARK)) {
                Block deco = random.nextInt(6) == 0
                    ? (random.nextBoolean() ? Blocks.AZURE_BLUET : Blocks.CORNFLOWER)
                    : Blocks.GRASS;
                level.setBlock(place, deco.defaultBlockState(), 2);
            }
        }
    }

    private static void placeNaturalTree(WorldGenLevel level, BlockPos base, ResourceKey<Biome> biome, RandomSource random) {
        Block log = Blocks.OAK_LOG;
        Block leaves = Blocks.OAK_LEAVES;
        if (biome.equals(Biomes.BIRCH_FOREST)) {
            log = Blocks.BIRCH_LOG;
            leaves = Blocks.BIRCH_LEAVES;
        } else if (biome.equals(Biomes.SNOWY_TAIGA) || biome.equals(Biomes.SNOWY_PLAINS)) {
            log = Blocks.SPRUCE_LOG;
            leaves = Blocks.SPRUCE_LEAVES;
        } else if (biome.equals(Biomes.CHERRY_GROVE)) {
            log = Blocks.CHERRY_LOG;
            leaves = Blocks.CHERRY_LEAVES;
        } else if (biome.equals(Biomes.DARK_FOREST) || biome.equals(Biomes.JUNGLE)) {
            log = biome.equals(Biomes.JUNGLE) ? Blocks.JUNGLE_LOG : Blocks.DARK_OAK_LOG;
            leaves = biome.equals(Biomes.JUNGLE) ? Blocks.JUNGLE_LEAVES : Blocks.DARK_OAK_LEAVES;
        }
        int height = biome.equals(Biomes.JUNGLE) ? 7 + random.nextInt(5) : 4 + random.nextInt(3);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (DouluoGeography.isProtectedUrbanArea(base.getX() + dx, base.getZ() + dz)) return;
            }
        }
        for (int y = 0; y < height; y++) {
            cursor.set(base.getX(), base.getY() + y, base.getZ());
            if (level.getBlockState(cursor).canBeReplaced()) level.setBlock(cursor, log.defaultBlockState(), 2);
        }
        for (int dy = -2; dy <= 1; dy++) {
            int r = dy == 1 ? 1 : 2;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) == r && Math.abs(dz) == r && (dy == -2 || random.nextBoolean())) continue;
                    cursor.set(base.getX() + dx, base.getY() + height + dy, base.getZ() + dz);
                    if (level.getBlockState(cursor).isAir()) level.setBlock(cursor, leaves.defaultBlockState(), 2);
                }
            }
        }
    }

    private static BlockState blockForColumn(int x, int y, int z, int groundY, int waterY, ResourceKey<Biome> biome) {
        if (y == MIN_Y) return Blocks.BEDROCK.defaultBlockState();
        if (y > groundY) {
            return y <= waterY ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        if (y == groundY) {
            if (groundY < waterY && !biome.equals(Biomes.DEEP_DARK)) {
                return biome.equals(Biomes.CHERRY_GROVE) ? Blocks.CLAY.defaultBlockState() : Blocks.SAND.defaultBlockState();
            }
            if (biome.equals(Biomes.BEACH) || biome.equals(Biomes.OCEAN) || biome.equals(Biomes.DEEP_OCEAN)) {
                return Blocks.SAND.defaultBlockState();
            }
            if (biome.equals(Biomes.DEEP_DARK)) {
                return Math.floorMod(x * 31 + z * 17, 7) == 0 ? Blocks.SCULK.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState();
            }
            if (biome.equals(Biomes.SNOWY_PLAINS) || biome.equals(Biomes.SNOWY_TAIGA) || biome.equals(Biomes.JAGGED_PEAKS)) {
                return Blocks.SNOW_BLOCK.defaultBlockState();
            }
            return Blocks.GRASS_BLOCK.defaultBlockState();
        }
        if (y >= groundY - 3) {
            if (biome.equals(Biomes.BEACH) || biome.equals(Biomes.OCEAN) || biome.equals(Biomes.DEEP_OCEAN)) {
                return Blocks.SANDSTONE.defaultBlockState();
            }
            if (biome.equals(Biomes.DEEP_DARK)) return Blocks.DEEPSLATE.defaultBlockState();
            if (biome.equals(Biomes.SNOWY_PLAINS) || biome.equals(Biomes.JAGGED_PEAKS)) return Blocks.PACKED_ICE.defaultBlockState();
            return Blocks.DIRT.defaultBlockState();
        }
        int oreRoll = oreHash(x, y, z);
        if (y >= -48 && y <= groundY - 14 && !DouluoGeography.isProtectedUrbanArea(x, z)) {
            double cave = Math.sin(x * 0.085) * Math.cos(z * 0.085) + Math.sin((y + x * 0.3) * 0.14);
            if (cave > 1.38) {
                if (y <= -38) return Blocks.LAVA.defaultBlockState();
                return Blocks.CAVE_AIR.defaultBlockState();
            }
        }
        if (y < 0) {
            if (oreRoll == 1 && y < -8) return ModBlocks.DEEPSLATE_STAR_MITHRIL_ORE.defaultBlockState();
            if (oreRoll == 2) return ModBlocks.DEEPSLATE_DEEP_SILVER_ORE.defaultBlockState();
            if (oreRoll == 3 && y < -20) return ModBlocks.ASTRAL_TITANIUM_ORE.defaultBlockState();
            if (oreRoll == 4 && y < -16) return Blocks.DIAMOND_ORE.defaultBlockState();
            if (oreRoll == 5) return Blocks.DEEPSLATE_IRON_ORE.defaultBlockState();
            return Blocks.DEEPSLATE.defaultBlockState();
        }
        if (oreRoll == 1 && y < 38) return ModBlocks.STAR_MITHRIL_ORE.defaultBlockState();
        if (oreRoll == 2 && y < 50) return ModBlocks.DEEP_SILVER_ORE.defaultBlockState();
        if (oreRoll == 3 && y < 22) return ModBlocks.ASTRAL_TITANIUM_ORE.defaultBlockState();
        if (oreRoll == 5) return Blocks.IRON_ORE.defaultBlockState();
        if (oreRoll == 6 && y < 32) return Blocks.GOLD_ORE.defaultBlockState();
        if (oreRoll == 7) return Blocks.COAL_ORE.defaultBlockState();
        return Blocks.STONE.defaultBlockState();
    }

    private static int oreHash(int x, int y, int z) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        h ^= (h >>> 15);
        return Math.floorMod(h, 190);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types types, LevelHeightAccessor level, RandomState random) {
        int groundY = DouluoGeography.surfaceHeight(x, z);
        if (types == Heightmap.Types.OCEAN_FLOOR || types == Heightmap.Types.OCEAN_FLOOR_WG) {
            return groundY + 1;
        }
        return Math.max(groundY, DouluoGeography.waterLevelAt(x, z)) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        int minY = level.getMinBuildHeight();
        int height = level.getHeight();
        BlockState[] column = new BlockState[height];
        int groundY = DouluoGeography.surfaceHeight(x, z);
        int waterY = DouluoGeography.waterLevelAt(x, z);
        ResourceKey<Biome> biome = DouluoGeography.biomeKeyAt(x, z);
        for (int i = 0; i < height; i++) {
            int y = minY + i;
            column[i] = y > Math.max(groundY, waterY) ? Blocks.AIR.defaultBlockState() : blockForColumn(x, y, z, groundY, waterY, biome);
        }
        return new NoiseColumn(minY, column);
    }

    @Override
    public void addDebugScreenInfo(List<String> lines, RandomState random, BlockPos pos) {
        lines.add("Douluo Region: " + DouluoGeography.regionDisplayKey(pos.getX(), pos.getZ()));
    }
}
