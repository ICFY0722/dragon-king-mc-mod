package com.dragonking.entity.beast;

import com.dragonking.entity.ModSpawns;
import com.dragonking.world.DouluoGeography;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public final class SpiritBeastEcologySpawner {
    private static final int INTERVAL = 60;
    private static final int ATTEMPTS = 8;
    private static final int VICINITY = 72;
    private static final int PLAYER_CAP = 9;
    private static final int SHARED_CAP_PER_PLAYER = 8;
    private static final int MIN_HORIZONTAL_DISTANCE = 28;
    private static final int MAX_HORIZONTAL_DISTANCE = 60;

    private SpiritBeastEcologySpawner() {}

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % INTERVAL != 0) return;
        populateNearPlayers(server.overworld());
        ServerLevel douluo = DouluoGeography.resolveDouluoLevel(server);
        if (douluo != null && douluo != server.overworld()) populateNearPlayers(douluo);
    }

    private static void populateNearPlayers(ServerLevel level) {
        if (!spawningEnabled(level)) return;
        var players = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator()).toList();
        if (players.isEmpty()) return;
        var seen = new HashSet<SpiritBeastEntity>();
        var counts = new HashMap<ServerPlayer, Integer>();
        for (ServerPlayer player : players) {
            var nearby = beastsNear(level, player);
            counts.put(player, nearby.size());
            seen.addAll(nearby);
        }
        int population = seen.size();
        int cap = players.size() * SHARED_CAP_PER_PLAYER;
        RandomSource random = level.getRandom();
        int first = random.nextInt(players.size());
        for (int offset = 0; offset < players.size() && population < cap; offset++) {
            ServerPlayer player = players.get((first + offset) % players.size());
            if (counts.get(player) >= PLAYER_CAP) continue;
            var beast = tryNearPlayer(level, player, counts, random);
            if (beast == null) continue;
            population++;
            counts.replaceAll((nearby, count) -> beast.distanceToSqr(nearby) <= VICINITY * VICINITY ? count + 1 : count);
        }
    }

    private static List<SpiritBeastEntity> beastsNear(ServerLevel level, ServerPlayer player) {
        return level.getEntitiesOfClass(SpiritBeastEntity.class, new AABB(player.blockPosition()).inflate(VICINITY),
            beast -> beast.isAlive() && beast.distanceToSqr(player) <= VICINITY * VICINITY);
    }

    private static SpiritBeastEntity tryNearPlayer(ServerLevel level, ServerPlayer player, Map<ServerPlayer, Integer> counts,
                                                  RandomSource random) {
        BlockPos origin = player.blockPosition();
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int distance = MIN_HORIZONTAL_DISTANCE + 1 + random.nextInt(MAX_HORIZONTAL_DISTANCE - MIN_HORIZONTAL_DISTANCE - 1);
            BlockPos column = origin.offset((int) Math.round(Math.cos(angle) * distance), 0,
                (int) Math.round(Math.sin(angle) * distance));
            if (!validSite(level, MobSpawnType.NATURAL, column) || !level.isNaturalSpawningAllowed(column)
                || !level.hasChunksAt(column.offset(-12, 0, -12), column.offset(12, 0, 12))) continue;

            BlockPos site = origin.getY() < 54 && random.nextInt(3) != 0 ? caveSite(level, column, random) : null;
            if (site == null) site = surfaceSite(level, column);
            if (Vec3.atBottomCenterOf(site).distanceToSqr(player.position()) > (VICINITY - 6) * (VICINITY - 6)) continue;
            var beast = createBeast(level, site, MobSpawnType.NATURAL, random);
            if (beast != null && !beast.isInWall() && !crowdsPlayer(beast, counts) && level.addFreshEntity(beast)) return beast;
        }
        return null;
    }

    private static boolean crowdsPlayer(SpiritBeastEntity beast, Map<ServerPlayer, Integer> counts) {
        for (var entry : counts.entrySet()) {
            double distance = beast.distanceToSqr(entry.getKey());
            if (distance < 24 * 24 || (distance <= VICINITY * VICINITY && entry.getValue() >= PLAYER_CAP)) return true;
        }
        return false;
    }

    public static void populateNewChunk(WorldGenRegion region) {
        if (!spawningEnabled(region.getLevel())) return;
        var center = region.getCenter();
        RandomSource random = region.getRandom();
        var occupied = new ArrayList<AABB>(3);
        int attempts = 1 + random.nextInt(3);
        for (int attempt = 0; attempt < attempts; attempt++) {
            if (random.nextFloat() >= .26f) continue;
            var column = new BlockPos(center.getBlockX(7 + random.nextInt(2)), region.getSeaLevel(),
                center.getBlockZ(7 + random.nextInt(2)));
            if (!validSite(region, MobSpawnType.CHUNK_GENERATION, column)) continue;
            var beast = createBeast(region, surfaceSite(region, column), MobSpawnType.CHUNK_GENERATION, random);
            if (beast == null) continue;
            AABB bounds = beast.getBoundingBox();
            if (occupied.stream().noneMatch(bounds::intersects) && region.addFreshEntity(beast)) occupied.add(bounds);
        }
    }

    private static boolean spawningEnabled(ServerLevel level) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
    }

    private static BlockPos surfaceSite(ServerLevelAccessor level, BlockPos column) {
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        if (surface.getY() - 3 >= level.getMinBuildHeight() && isWater(level, surface.below())
            && isWater(level, surface.below(2)) && isWater(level, surface.below(3))) {
            return surface.getY() - 4 >= level.getMinBuildHeight() && isWater(level, surface.below(4))
                ? surface.below(3) : surface.below(2);
        }
        return surface;
    }

    private static BlockPos caveSite(ServerLevelAccessor level, BlockPos column, RandomSource random) {
        int ceiling = Math.min(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()) - 5,
            column.getY() + random.nextInt(13) - 4);
        for (int height = ceiling; height >= Math.max(level.getMinBuildHeight() + 1, ceiling - 16); height--) {
            BlockPos site = new BlockPos(column.getX(), height, column.getZ());
            if (level.getBlockState(site).isAir() && level.getBlockState(site.above()).isAir()
                && level.getBlockState(site.below()).isFaceSturdy(level, site.below(), Direction.UP)) return site;
        }
        return null;
    }

    private static boolean isWater(ServerLevelAccessor level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    private static boolean validSite(ServerLevelAccessor level, MobSpawnType reason, BlockPos pos) {
        return !level.isOutsideBuildHeight(pos) && level.getWorldBorder().isWithinBounds(pos)
            && !DouluoGeography.isNaturalUrbanSpawnBlocked(true, reason, pos);
    }

    private static SpiritBeastEntity createBeast(ServerLevelAccessor level, BlockPos site, MobSpawnType reason, RandomSource random) {
        if (!validSite(level, reason, site)) return null;
        var biome = level.getBiome(site).unwrapKey().orElse(null);
        if (biome == null) return null;
        var type = ModSpawns.pickBeast(biome, isWater(level, site), random);
        if (type == null || !NaturalSpawner.isSpawnPositionOk(SpawnPlacements.getPlacementType(type), level, site, type)
            || !SpawnPlacements.checkSpawnRules(type, level, reason, site, random)) return null;

        SpiritBeastEntity beast = type.create(level.getLevel());
        if (beast == null) return null;
        float yaw = random.nextFloat() * 360;
        BlockPos spawnPos = site;
        if (beast.isFlyingBeast() && level.canSeeSky(site)) {
            BlockPos sky = site.above(3 + random.nextInt(4));
            if (validSite(level, reason, sky)) {
                beast.moveTo(sky, yaw, 0);
                if (beast.checkSpawnObstruction(level)) spawnPos = sky;
            }
        }
        beast.moveTo(spawnPos, yaw, 0);
        if (!beast.checkSpawnObstruction(level)) return null;
        beast.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), reason, null, null);
        return level.noCollision(beast, beast.getBoundingBox()) ? beast : null;
    }
}
