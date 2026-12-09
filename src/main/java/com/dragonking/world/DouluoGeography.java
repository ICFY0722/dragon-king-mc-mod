package com.dragonking.world;

import com.dragonking.DragonKingMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class DouluoGeography {
    public static final ResourceKey<Level> DOULUO_DIMENSION = ResourceKey.create(Registries.DIMENSION,
        DragonKingMod.id("douluo_continent"));
    public static final int SEA_LEVEL = 63;
    public static final int LAKE_LEVEL = 69;

    public enum Landmark {
        AOLAI_CITY("aolai_city", 0, 68, 0, 0.5, 69.0, 2.5, 165f, 62, 1),
        RED_MOUNTAIN_ACADEMY("red_mountain_academy", 30, 68, -20, 22.5, 69.0, -16.5, -135f, 22, 1),
        MANG_TIAN_SMITHY("mang_tian_smithy", -22, 68, 22, -16.5, 69.0, 17.5, 135f, 18, 2),
        DONGHAI_CITY("donghai_city", 0, 68, 260, 0.5, 69.0, 250.5, 0f, 68, 4),
        DONGHAI_ACADEMY("donghai_academy", -24, 68, 256, -15.5, 69.0, 256.5, 90f, 26, 4),
        DONGHAI_SPIRIT_PAGODA("donghai_pagoda", 32, 68, 248, 24.5, 69.0, 248.5, -90f, 18, 5),
        DONGHAI_FORGE_GUILD("donghai_forge_guild", -26, 68, 298, -26.5, 69.0, 290.5, 0f, 18, 5),
        SHREK_CITY("shrek_city", -274, 70, 0, -264.5, 71.0, 0.5, 90f, 40, 7),
        SEA_GOD_LAKE("sea_god_lake", -344, 71, 0, -327.5, 72.0, 0.5, 90f, 52, 7),
        TANG_SECT_HALL("tang_sect_hall", -320, 70, 70, -320.5, 71.0, 60.5, 0f, 24, 7),
        STAR_DOU_FOREST("star_dou_forest", -155, 70, 128, -135.5, 71.0, 128.5, 90f, 44, 5),
        DEVIL_ISLAND("devil_island", -465, 69, 0, -445.5, 70.0, 0.5, 90f, 38, 7),
        XINGLUO_ARENA("xingluo_arena", -465, 70, 140, -445.5, 71.0, 140.5, 90f, 44, 7),
        ICE_FIRE_WELL("ice_fire_well", -155, 70, -145, -136.5, 71.0, -145.5, 90f, 38, 9),
        MING_DU_PAGODA("ming_du_pagoda", -220, 69, 260, -200.5, 70.0, 260.5, 90f, 44, 10),
        DRAGON_VALLEY("dragon_valley", 35, 72, -265, 35.5, 73.0, -236.5, 180f, 44, 7),
        BLOOD_GOD_FORTRESS("blood_god_fortress", -320, 84, -290, -320.5, 85.0, -276.5, 180f, 36, 12),
        ABYSSAL_RIFT("abyssal_rift", -320, 74, -372, -320.5, 85.0, -346.5, 180f, 48, 12);

        public final String id;
        public final int centerX;
        public final int centerY;
        public final int centerZ;
        public final double spawnX;
        public final double spawnY;
        public final double spawnZ;
        public final float spawnYaw;
        public final int radius;
        public final int unlockChapter;

        Landmark(String id, int centerX, int centerY, int centerZ, double spawnX, double spawnY, double spawnZ,
                 float spawnYaw, int radius, int unlockChapter) {
            this.id = id;
            this.centerX = centerX;
            this.centerY = centerY;
            this.centerZ = centerZ;
            this.spawnX = spawnX;
            this.spawnY = spawnY;
            this.spawnZ = spawnZ;
            this.spawnYaw = spawnYaw;
            this.radius = radius;
            this.unlockChapter = unlockChapter;
        }

        public String translationKey() {
            return "landmark.dragonking." + id;
        }

        public Vec3 spawnPos() {
            return new Vec3(spawnX, spawnY, spawnZ);
        }

        public static Landmark byId(String id) {
            for (Landmark landmark : values()) {
                if (landmark.id.equals(id)) return landmark;
            }
            return null;
        }
    }

    public static final List<ResourceKey<Biome>> POSSIBLE_BIOMES = List.of(
        Biomes.PLAINS, Biomes.MEADOW, Biomes.BEACH, Biomes.OCEAN, Biomes.DEEP_OCEAN,
        Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.DARK_FOREST, Biomes.JUNGLE, Biomes.FLOWER_FOREST, Biomes.CHERRY_GROVE,
        Biomes.STONY_PEAKS, Biomes.SNOWY_PLAINS, Biomes.SNOWY_TAIGA, Biomes.JAGGED_PEAKS, Biomes.DEEP_DARK
    );

    private DouluoGeography() {}

    public static boolean isDouluoWorld(ServerLevel level) {
        if (level == null) return false;
        return level.dimension().equals(DOULUO_DIMENSION)
            || level.getChunkSource().getGenerator() instanceof DouluoChunkGenerator;
    }

    public static ServerLevel resolveDouluoLevel(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (overworld.getChunkSource().getGenerator() instanceof DouluoChunkGenerator) {
            return overworld;
        }
        return server.getLevel(DOULUO_DIMENSION);
    }

    public static boolean isRoad(int x, int z) {
        // Road 1: Aolai City (0, 56) -> Donghai City (0, 200)
        if (Math.abs(x) <= 2 && z >= 52 && z <= 205) return true;
        // Road 2: Aolai City (-56, 0) -> Shrek Gate (-236, 0)
        if (Math.abs(z) <= 2 && x <= -52 && x >= -240) return true;
        // Road 3: Shrek Inner North (-320, -48) -> Blood God Fortress (-320, -256)
        if (Math.abs(x + 320) <= 2 && z <= -46 && z >= -258) return true;
        // Road 4: Star Dou Forest trail (-155, 2 -> 92)
        if (Math.abs(x + 155) <= 2 && z >= 2 && z <= 92) return true;
        // Road 5: Donghai -> Mingdu Spirit Pagoda HQ (-180 -> -52, z = 260)
        if (Math.abs(z - 260) <= 2 && x >= -180 && x <= -52) return true;
        // Road 6: Northern Highway -> Ice-Fire Well (-320 -> -190, z = -145)
        if (Math.abs(z + 145) <= 2 && x >= -320 && x <= -188) return true;
        // Road 7: Sea God Island West Sea Bridge -> Devil Island (-430 -> -360, z = 0)
        if (Math.abs(z) <= 2 && x >= -430 && x <= -358) return true;
        // Road 8: Ice-Fire Well -> Dragon Valley (-117..35 at z = -145, then z = -225..-145 at x = 35)
        if (Math.abs(z + 145) <= 2 && x >= -117 && x <= 35) return true;
        if (Math.abs(x - 35) <= 2 && z >= -225 && z <= -145) return true;
        // Road 9: Devil Island -> Xingluo Colosseum South Bridge (x = -465, z = 38..96)
        if (Math.abs(x + 465) <= 2 && z >= 38 && z <= 96) return true;
        // Causeway connecting Shrek Courtyard (-290, 0) -> Sea God Island (-327, 0)
        return Math.abs(z) <= 2 && x <= -285 && x >= -332;
    }

    public static boolean isProtectedUrbanArea(int x, int z) {
        if (isRoad(x, z)) return true;
        // The fortress walls and corner towers extend beyond the landmark's circular border.
        if (x >= -352 && x <= -288 && z >= -320 && z <= -260) return true;
        for (Landmark landmark : Landmark.values()) {
            long dx = (long) x - landmark.centerX;
            long dz = (long) z - landmark.centerZ;
            // Protect the Lake of Life shrine and its causeway while leaving the forest wild.
            if (landmark == Landmark.STAR_DOU_FOREST && dx >= 0 && dx <= 36 && Math.abs(dz) <= 7) return true;
            int radius = landmark == Landmark.STAR_DOU_FOREST ? 10 : landmark.radius + 3;
            if (Math.abs(dx) <= radius && Math.abs(dz) <= radius && dx * dx + dz * dz <= radius * radius) return true;
        }
        return false;
    }

    public static boolean isNaturalUrbanSpawnBlocked(ServerLevel level, MobSpawnType reason, BlockPos pos) {
        return isNaturalUrbanSpawnBlocked(isDouluoWorld(level), reason, pos);
    }

    public static boolean isNaturalUrbanSpawnBlocked(boolean douluoWorld, MobSpawnType reason, BlockPos pos) {
        return douluoWorld && (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION
            || reason == MobSpawnType.PATROL) && isProtectedUrbanArea(pos.getX(), pos.getZ());
    }

    public static int surfaceHeight(int x, int z) {
        // Urban pads & Sea God Lake carved cleanly with smooth transitions
        if (Math.hypot(x - Landmark.AOLAI_CITY.centerX, z - Landmark.AOLAI_CITY.centerZ) <= Landmark.AOLAI_CITY.radius) {
            return Landmark.AOLAI_CITY.centerY;
        }
        if (Math.hypot(x - Landmark.DONGHAI_CITY.centerX, z - Landmark.DONGHAI_CITY.centerZ) <= Landmark.DONGHAI_CITY.radius) {
            return Landmark.DONGHAI_CITY.centerY;
        }
        if (Math.hypot(x - Landmark.SHREK_CITY.centerX, z - Landmark.SHREK_CITY.centerZ) <= Landmark.SHREK_CITY.radius) {
            return Landmark.SHREK_CITY.centerY;
        }
        if (Math.hypot(x - Landmark.TANG_SECT_HALL.centerX, z - Landmark.TANG_SECT_HALL.centerZ) <= Landmark.TANG_SECT_HALL.radius) {
            return Landmark.TANG_SECT_HALL.centerY;
        }
        double starDouDist = Math.hypot(x - Landmark.STAR_DOU_FOREST.centerX, z - Landmark.STAR_DOU_FOREST.centerZ);
        if (starDouDist <= 6.0) return 70;
        if (starDouDist <= 22.0) {
            if (Math.abs(z - 128) <= 2 && x >= -150 && x <= -122) return 70;
            return 63;
        }
        if (starDouDist <= Landmark.STAR_DOU_FOREST.radius) return 70;
        double seaGodDist = Math.hypot(x - Landmark.SEA_GOD_LAKE.centerX, z - Landmark.SEA_GOD_LAKE.centerZ);
        if (seaGodDist <= 18.0) {
            return 71;
        }
        if (seaGodDist <= 48.0) {
            if (Math.abs(z) <= 2 && x >= -332 && x <= -285) {
                return 70; // Stone arched causeway above lake surface
            }
            double ringFactor = Mth.clamp((48.0 - seaGodDist) / 10.0, 0.0, 1.0);
            return (int) Math.round(70.0 - 9.0 * ringFactor);
        }
        if (Math.hypot(x - Landmark.MING_DU_PAGODA.centerX, z - Landmark.MING_DU_PAGODA.centerZ) <= Landmark.MING_DU_PAGODA.radius) {
            return Landmark.MING_DU_PAGODA.centerY;
        }
        if (Math.hypot(x - Landmark.DRAGON_VALLEY.centerX, z - Landmark.DRAGON_VALLEY.centerZ) <= Landmark.DRAGON_VALLEY.radius) {
            return Landmark.DRAGON_VALLEY.centerY;
        }
        double iceFireDist = Math.hypot(x - Landmark.ICE_FIRE_WELL.centerX, z - Landmark.ICE_FIRE_WELL.centerZ);
        if (iceFireDist <= 15.0) {
            if (Math.abs(x + 155) <= 1 || Math.abs(z + 145) <= 1) return 70;
            return 66; // Twin pool basin
        }
        if (iceFireDist <= Landmark.ICE_FIRE_WELL.radius) return Landmark.ICE_FIRE_WELL.centerY;

        double devilDist = Math.hypot(x - Landmark.DEVIL_ISLAND.centerX, z - Landmark.DEVIL_ISLAND.centerZ);
        if (devilDist <= Landmark.DEVIL_ISLAND.radius) return Landmark.DEVIL_ISLAND.centerY;
        if (devilDist <= 66.0) {
            if ((Math.abs(z) <= 2 && x >= -430 && x <= -358) || (Math.abs(x + 465) <= 2 && z >= 38 && z <= 96)) return 70;
            return 54; // Protective ocean strait surrounding Devil Island
        }
        double xingluoDist = Math.hypot(x - Landmark.XINGLUO_ARENA.centerX, z - Landmark.XINGLUO_ARENA.centerZ);
        if (xingluoDist <= Landmark.XINGLUO_ARENA.radius) return Landmark.XINGLUO_ARENA.centerY;
        if (xingluoDist <= 68.0) {
            if (Math.abs(x + 465) <= 2 && z >= 38 && z <= 96) return 70;
            return 54;
        }
        if (Math.abs(x + 465) <= 3 && z >= 36 && z <= 98) return 70;
        if (Math.hypot(x - Landmark.BLOOD_GOD_FORTRESS.centerX, z - Landmark.BLOOD_GOD_FORTRESS.centerZ)
            <= Landmark.BLOOD_GOD_FORTRESS.radius) {
            return Landmark.BLOOD_GOD_FORTRESS.centerY;
        }
        double abyssDist = Math.hypot(x - Landmark.ABYSSAL_RIFT.centerX, z - Landmark.ABYSSAL_RIFT.centerZ);
        if (abyssDist <= Landmark.ABYSSAL_RIFT.radius) {
            if (abyssDist <= 18.0) return 75;
            double rim = Math.sin((abyssDist - 18.0) / (Landmark.ABYSSAL_RIFT.radius - 18.0) * Math.PI);
            return (int) Math.round(76.0 + rim * 12.0);
        }

        // Graded roads keep travel smooth
        if (Math.abs(x) <= 4 && z >= 50 && z <= 208) return 68;
        if (Math.abs(z) <= 4 && x <= -50 && x >= -242) {
            double t = Mth.clamp((-x - 50.0) / 192.0, 0.0, 1.0);
            return (int) Math.round(Mth.lerp(t, 68.0, 70.0));
        }
        if (Math.abs(x + 320) <= 4 && z <= -45 && z >= -262) {
            double t = Mth.clamp((-z - 45.0) / 217.0, 0.0, 1.0);
            return (int) Math.round(Mth.lerp(t, 70.0, 84.0));
        }
        if (Math.abs(x + 155) <= 4 && z >= 0 && z <= 94) return 70;
        if (Math.abs(z - 260) <= 4 && x >= -182 && x <= -50) return 68;
        if (Math.abs(z + 145) <= 4 && x >= -322 && x <= -186) {
            double t = Mth.clamp((x + 320.0) / 134.0, 0.0, 1.0);
            return (int) Math.round(Mth.lerp(t, 76.0, 70.0));
        }
        if (Math.abs(z) <= 3 && x >= -432 && x <= -356) return 70;
        if (Math.abs(z + 145) <= 4 && x >= -119 && x <= 37) return 70;
        if (Math.abs(x - 35) <= 4 && z >= -227 && z <= -145) {
            double t = Mth.clamp((-z - 145.0) / 82.0, 0.0, 1.0);
            return (int) Math.round(Mth.lerp(t, 70.0, 72.0));
        }

        // Base continental terrain height
        double base = 69.0;
        // Northward polar elevation gradient
        if (z < -120) {
            double northT = Mth.clamp((-z - 120.0) / 210.0, 0.0, 1.0);
            base += northT * 16.0;
        }
        // Inland Shrek plateau gentle rise
        if (x < -120 && z >= -140) {
            base += 1.5;
        }
        // Scenic rolling noise
        double hill = Math.sin(x * 0.019) * Math.cos(z * 0.017) * 5.0
            + Math.sin((x + z) * 0.043) * 2.5
            + Math.cos((x - z) * 0.085) * 1.1;

        // Damp hills smoothly near landmarks & roads
        double urbanDamp = urbanDamping(x, z);
        double height = base + hill * urbanDamp;

        // Eastern Coastline drop to Eastern Sea (x > 82)
        if (x > 74) {
            double coastT = Mth.clamp((x - 74.0) / 48.0, 0.0, 1.0);
            double smoothCoast = coastT * coastT * (3.0 - 2.0 * coastT);
            double seaDepth = x > 220 ? 40.0 : 49.0;
            height = Mth.lerp(smoothCoast, height, seaDepth + Math.sin(x * 0.06) * Math.cos(z * 0.06) * 2.5);
        }

        return Mth.clamp((int) Math.round(height), 36, 132);
    }

    private static double urbanDamping(int x, int z) {
        double d = 1.0;
        for (Landmark lm : Landmark.values()) {
            double dist = Math.hypot(x - lm.centerX, z - lm.centerZ);
            double fadeStart = lm.radius;
            double fadeEnd = lm.radius + 26.0;
            if (dist < fadeEnd) {
                double f = Mth.clamp((dist - fadeStart) / (fadeEnd - fadeStart), 0.0, 1.0);
                d = Math.min(d, f * f * (3.0 - 2.0 * f));
            }
        }
        if (Math.abs(x) <= 18 && z >= 50 && z <= 208) d = Math.min(d, Math.abs(x) / 18.0);
        if (Math.abs(z) <= 18 && x <= -50 && x >= -242) d = Math.min(d, Math.abs(z) / 18.0);
        if (Math.abs(x + 320) <= 18 && z <= -45 && z >= -262) d = Math.min(d, Math.abs(x + 320) / 18.0);
        if (Math.abs(x + 155) <= 16 && z >= 0 && z <= 94) d = Math.min(d, Math.abs(x + 155) / 16.0);
        if (Math.abs(z - 260) <= 16 && x >= -182 && x <= -50) d = Math.min(d, Math.abs(z - 260) / 16.0);
        if (Math.abs(z + 145) <= 16 && x >= -322 && x <= -186) d = Math.min(d, Math.abs(z + 145) / 16.0);
        if (Math.abs(z + 145) <= 16 && x >= -119 && x <= 37) d = Math.min(d, Math.abs(z + 145) / 16.0);
        if (Math.abs(x - 35) <= 16 && z >= -227 && z <= -145) d = Math.min(d, Math.abs(x - 35) / 16.0);
        return d;
    }

    public static ResourceKey<Biome> biomeKeyAt(int x, int z) {
        if (x >= 175) return Biomes.DEEP_OCEAN;
        if (x >= 112) return Biomes.OCEAN;
        if (x >= 84 && z >= -160) return Biomes.BEACH;

        double abyssDist = Math.hypot(x - Landmark.ABYSSAL_RIFT.centerX, z - Landmark.ABYSSAL_RIFT.centerZ);
        if (abyssDist <= 64.0) return Biomes.DEEP_DARK;

        double devilDist = Math.hypot(x - Landmark.DEVIL_ISLAND.centerX, z - Landmark.DEVIL_ISLAND.centerZ);
        if (devilDist <= Landmark.DEVIL_ISLAND.radius) return Biomes.STONY_PEAKS;
        if (devilDist <= 68.0) return Biomes.OCEAN;

        double xingluoDist = Math.hypot(x - Landmark.XINGLUO_ARENA.centerX, z - Landmark.XINGLUO_ARENA.centerZ);
        if (xingluoDist <= Landmark.XINGLUO_ARENA.radius) return Biomes.MEADOW;
        if (xingluoDist <= 68.0) return Biomes.OCEAN;

        double iceFireDist = Math.hypot(x - Landmark.ICE_FIRE_WELL.centerX, z - Landmark.ICE_FIRE_WELL.centerZ);
        if (iceFireDist <= 56.0) return Biomes.FLOWER_FOREST;

        if (Math.hypot(x - Landmark.DRAGON_VALLEY.centerX, z - Landmark.DRAGON_VALLEY.centerZ) <= 56.0) return Biomes.JAGGED_PEAKS;

        if (Math.hypot(x - Landmark.MING_DU_PAGODA.centerX, z - Landmark.MING_DU_PAGODA.centerZ) <= 58.0) return Biomes.PLAINS;

        if (z <= -240) {
            return Math.abs(x + 320) > 120 ? Biomes.JAGGED_PEAKS : Biomes.SNOWY_PLAINS;
        }
        if (z <= -155) {
            return Biomes.SNOWY_TAIGA;
        }

        double seaGodDist = Math.hypot(x - Landmark.SEA_GOD_LAKE.centerX, z - Landmark.SEA_GOD_LAKE.centerZ);
        if (seaGodDist <= 62.0) return Biomes.CHERRY_GROVE;

        double starDouDist = Math.hypot(x - Landmark.STAR_DOU_FOREST.centerX, z - Landmark.STAR_DOU_FOREST.centerZ);
        if (starDouDist <= 85.0) {
            return starDouDist <= 38.0 ? Biomes.JUNGLE : Biomes.DARK_FOREST;
        }

        if (x <= -140 && z >= -150 && z <= 140) {
            if (Math.hypot(x + 274, z) <= 44.0) return Biomes.MEADOW;
            if (z < -60) return Biomes.DARK_FOREST;
            return (Math.abs(x + z) % 90 < 35) ? Biomes.BIRCH_FOREST : Biomes.FOREST;
        }

        if (z >= 150 && x <= 84) {
            return Math.hypot(x, z - 260) <= 75.0 ? Biomes.PLAINS : Biomes.BIRCH_FOREST;
        }
        return (x < -45 && z > -60 && z < 80) ? Biomes.FOREST : Biomes.PLAINS;
    }

    public static int waterLevelAt(int x, int z) {
        double seaGodDist = Math.hypot(x - Landmark.SEA_GOD_LAKE.centerX, z - Landmark.SEA_GOD_LAKE.centerZ);
        if (seaGodDist <= 50.0) {
            return LAKE_LEVEL;
        }
        double starDouDist = Math.hypot(x - Landmark.STAR_DOU_FOREST.centerX, z - Landmark.STAR_DOU_FOREST.centerZ);
        if (starDouDist <= 24.0) {
            return LAKE_LEVEL;
        }
        double iceFireDist = Math.hypot(x - Landmark.ICE_FIRE_WELL.centerX, z - Landmark.ICE_FIRE_WELL.centerZ);
        if (iceFireDist <= 16.0) {
            return 69;
        }
        double devilDist = Math.hypot(x - Landmark.DEVIL_ISLAND.centerX, z - Landmark.DEVIL_ISLAND.centerZ);
        if (devilDist > Landmark.DEVIL_ISLAND.radius && devilDist <= 68.0) {
            return SEA_LEVEL;
        }
        return SEA_LEVEL;
    }

    public static String regionDisplayKey(int x, int z) {
        for (Landmark lm : Landmark.values()) {
            double dist = Math.hypot(x - lm.centerX, z - lm.centerZ);
            if (dist <= lm.radius + 8.0) return lm.translationKey();
        }
        if (x >= 112) return "region.dragonking.east_sea";
        if (z <= -160) return "region.dragonking.far_north";
        if (x <= -130) return "region.dragonking.central_plains";
        return "region.dragonking.donghai_coast";
    }

    public static int treeWeightAt(int x, int z) {
        if (isProtectedUrbanArea(x, z)) return 0;
        var biome = biomeKeyAt(x, z);
        if (biome.equals(Biomes.FOREST) || biome.equals(Biomes.DARK_FOREST)
            || biome.equals(Biomes.BIRCH_FOREST) || biome.equals(Biomes.JUNGLE)) return 20;
        if (biome.equals(Biomes.SNOWY_TAIGA) || biome.equals(Biomes.CHERRY_GROVE)) return 14;
        if (biome.equals(Biomes.PLAINS) || biome.equals(Biomes.MEADOW)) return 4;
        return 0;
    }
}
