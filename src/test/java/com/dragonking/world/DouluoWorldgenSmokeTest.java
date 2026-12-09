package com.dragonking.world;

import com.dragonking.block.ModBlocks;
import com.dragonking.combat.PlayerSoulState;
import com.dragonking.combat.RingAgeTier;
import com.dragonking.combat.RingSlot;
import com.dragonking.entity.ModEntities;
import com.dragonking.entity.ModSpawns;
import com.dragonking.entity.SpiritRingOrbEntity;
import com.dragonking.entity.beast.SpiritBeastEntity;
import com.dragonking.item.ModItems;
import com.dragonking.story.StoryChapter;
import com.dragonking.story.StoryNpcKind;
import com.dragonking.story.TangWulinStoryManager;
import com.dragonking.story.TangWulinStoryState;
import com.mojang.serialization.Lifecycle;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class DouluoWorldgenSmokeTest {
    private DouluoWorldgenSmokeTest() {}

    public static void main(String[] args) throws ReflectiveOperationException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // The standalone entry point does not load fluid tags from vanilla data packs.
        BuiltInRegistries.FLUID.bindTags(Map.of(
            FluidTags.WATER, List.of(BuiltInRegistries.FLUID.wrapAsHolder(Fluids.WATER),
                BuiltInRegistries.FLUID.wrapAsHolder(Fluids.FLOWING_WATER)),
            FluidTags.LAVA, List.of(BuiltInRegistries.FLUID.wrapAsHolder(Fluids.LAVA),
                BuiltInRegistries.FLUID.wrapAsHolder(Fluids.FLOWING_LAVA))));
        var vanillaBiomes = VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME);
        Registry<Biome> biomes = new MappedRegistry<>(Registries.BIOME, Lifecycle.stable());
        for (var key : DouluoGeography.POSSIBLE_BIOMES) {
            Registry.register(biomes, key, vanillaBiomes.getOrThrow(key).value());
        }
        biomes.freeze();

        verifyAolaiSign(biomes);
        var biomeSource = new DouluoBiomeSource(biomes.asLookup());
        verifyLandmarkBiomes(biomeSource);
        verifyAbyssalRiftArrival();
        registerStampBlocksAndItems();
        ModSpawns.register();
        verifyUrbanSpawnProtection();
        verifyWildSpawnPlacements(new DouluoChunkGenerator(biomeSource));
        verifyNaturalAgeCeilings();
        verifySpiritRingOrbs();
        verifyLandmarkArchitecture(new LandmarkChunks(biomes));
        verifyStoryGuidance();
        System.out.println("Douluo worldgen smoke test passed.");
    }

    private static void verifyAolaiSign(Registry<Biome> biomes) {
        BlockPos pos = new BlockPos(-15, 72, -7);
        ChunkPos chunkPos = new ChunkPos(pos);
        require(chunkPos.equals(new ChunkPos(-1, -1)), "Tang family sign must be in the reported crash chunk");
        ProtoChunk chunk = new ProtoChunk(chunkPos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384), biomes, null);
        WallSignBlock block = (WallSignBlock) Blocks.OAK_WALL_SIGN;
        var state = block.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH);
        chunk.setBlockState(pos, state, false);
        SignBlockEntity sign = (SignBlockEntity) block.newBlockEntity(pos, state);
        chunk.setBlockEntity(sign);
        require(!sign.hasLevel(), "Expected a detached worldgen sign");

        CompoundTag existing = new CompoundTag();
        SignText back = new SignText().setMessage(0, Component.literal("Back"));
        existing.put("back_text", SignText.DIRECT_CODEC.encodeStart(NbtOps.INSTANCE, back).result().orElseThrow());
        existing.putBoolean("is_waxed", true);
        sign.load(existing);

        String title = "傲来城 · 唐家";
        String subtitle = "唐孜然  琅玥";
        DouluoLandmarkPlacer.writeSignText(sign, DyeColor.YELLOW, title, subtitle);
        require(!sign.hasLevel(), "Worldgen text initialization should leave the sign detached");
        requireText(sign, title, subtitle);

        CompoundTag saved = chunk.getBlockEntityNbtForSaving(pos);
        require(saved != null && saved.contains("front_text", Tag.TAG_COMPOUND), "ProtoChunk must save front_text");
        require(saved.getCompound("front_text").equals(sign.saveWithFullMetadata().getCompound("front_text")),
            "ProtoChunk must save the same front text as the block entity");
        var restored = BlockEntity.loadStatic(pos, chunk.getBlockState(pos), saved);
        require(restored instanceof SignBlockEntity, "Saved block entity must reload as a sign");
        requireText((SignBlockEntity) restored, title, subtitle);
    }

    private static void requireText(SignBlockEntity sign, String title, String subtitle) {
        SignText front = sign.getFrontText();
        require(front.getColor() == DyeColor.YELLOW && front.hasGlowingText(), "Sign style was lost");
        for (boolean filtered : new boolean[]{false, true}) {
            require(front.getMessage(0, filtered).getString().isEmpty(), "First line must be blank");
            require(front.getMessage(1, filtered).getString().equals(title), "Second line must contain the title");
            require(front.getMessage(2, filtered).getString().equals(subtitle), "Third line must contain the subtitle");
            require(front.getMessage(3, filtered).getString().isEmpty(), "Fourth line must be blank");
        }
        require(sign.getBackText().getMessage(0, false).getString().equals("Back"), "Back text was lost");
        require(sign.isWaxed(), "Wax state was lost");
    }

    private static void verifyLandmarkBiomes(DouluoBiomeSource source) {
        for (var landmark : DouluoGeography.Landmark.values()) {
            verifyBiome(source, new BlockPos(landmark.centerX, landmark.centerY, landmark.centerZ));
            verifyBiome(source, BlockPos.containing(landmark.spawnPos()));
        }
    }

    private static void verifyBiome(DouluoBiomeSource source, BlockPos pos) {
        int quartX = pos.getX() >> 2;
        int quartZ = pos.getZ() >> 2;
        var expected = DouluoGeography.biomeKeyAt((quartX << 2) + 2, (quartZ << 2) + 2);
        require(source.getNoiseBiome(quartX, pos.getY() >> 2, quartZ, null).is(expected),
            "Unexpected biome at " + pos);
    }

    private static void verifyAbyssalRiftArrival() {
        BlockPos pos = BlockPos.containing(DouluoGeography.Landmark.ABYSSAL_RIFT.spawnPos());
        require(pos.getY() == DouluoGeography.surfaceHeight(pos.getX(), pos.getZ()) + 1,
            "Abyssal Rift arrival must be directly above the rim");
    }

    private static void verifyUrbanSpawnProtection() {
        var sanctuaries = List.of(DouluoGeography.Landmark.AOLAI_CITY, DouluoGeography.Landmark.DONGHAI_ACADEMY,
            DouluoGeography.Landmark.SHREK_CITY, DouluoGeography.Landmark.SEA_GOD_LAKE,
            DouluoGeography.Landmark.BLOOD_GOD_FORTRESS, DouluoGeography.Landmark.STAR_DOU_FOREST);
        for (var sanctuary : sanctuaries) {
            BlockPos pos = BlockPos.containing(sanctuary.spawnPos());
            for (MobSpawnType reason : MobSpawnType.values()) {
                boolean ambient = reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION
                    || reason == MobSpawnType.PATROL;
                require(DouluoGeography.isNaturalUrbanSpawnBlocked(true, reason, pos) == ambient,
                    sanctuary + " spawn protection disagrees for " + reason);
                require(!DouluoGeography.isNaturalUrbanSpawnBlocked(false, reason, pos),
                    "Coordinates in other worlds must stay open for " + reason);
            }
        }
        require(DouluoGeography.isNaturalUrbanSpawnBlocked(true, MobSpawnType.NATURAL, new BlockPos(-352, 85, -320)),
            "The Fortress corner tower must be protected");
        require(DouluoGeography.isNaturalUrbanSpawnBlocked(true, MobSpawnType.NATURAL, new BlockPos(0, 120, 0)),
            "Urban protection must cover natural flyers above the town");
        BlockPos forest = new BlockPos(-155, 71, 157);
        require(DouluoGeography.biomeKeyAt(forest.getX(), forest.getZ()).equals(Biomes.JUNGLE),
            "Star Dou must have a wild jungle habitat");
        require(!DouluoGeography.isNaturalUrbanSpawnBlocked(true, MobSpawnType.NATURAL, forest),
            "Wild jungle outside the sanctuary must be open");
        BlockPos abyssalFringe = new BlockPos(-263, 85, -372);
        require(DouluoGeography.biomeKeyAt(abyssalFringe.getX(), abyssalFringe.getZ()).equals(Biomes.DEEP_DARK)
            && !DouluoGeography.isNaturalUrbanSpawnBlocked(true, MobSpawnType.NATURAL, abyssalFringe),
            "Abyssal Fiends need a Deep Dark habitat outside the sanctuary");
    }

    private static void verifyWildSpawnPlacements(DouluoChunkGenerator generator) {
        for (var type : List.of(ModEntities.ICE_JADE_SCORPION, ModEntities.CRIMSON_WYRM, ModEntities.VERDANT_KIRIN,
                ModEntities.TITAN_APE, ModEntities.SHADOW_EVIL_TIGER, ModEntities.ABYSSAL_FIEND,
                ModEntities.CRESTED_PHOENIX_SERPENT, ModEntities.THREE_HEADED_MASTIFF, ModEntities.DEMON_EYE_TREE,
                ModEntities.GOLDEN_SAINT_TIGER, ModEntities.TITAN_SNOW_DEMON, ModEntities.THOUSAND_TON_ANT,
                ModEntities.EMERALD_SWAN, ModEntities.DREAM_ICEWORM)) {
            require(SpawnPlacements.getPlacementType(type) == SpawnPlacements.Type.ON_GROUND
                && SpawnPlacements.getHeightmapType(type) == Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                type.getDescriptionId() + " must have a ground placement");
        }
        var python = ModEntities.AZURE_BULL_PYTHON;
        require(SpawnPlacements.getPlacementType(python) == SpawnPlacements.Type.NO_RESTRICTIONS
            && SpawnPlacements.getHeightmapType(python) == Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            "Azure Bull Python must choose a placement based on the site");

        int x = -260;
        int z = -240;
        int ground = DouluoGeography.surfaceHeight(x, z);
        var height = LevelHeightAccessor.create(-64, 384);
        var column = generator.getBaseColumn(x, z, height, null);
        BlockPos pos = new BlockPos(x, ground + 1, z);
        BlockState snow = column.getBlock(ground);
        BlockState ice = column.getBlock(ground - 1);
        require(snow.is(Blocks.SNOW_BLOCK) && ice.is(Blocks.PACKED_ICE), "Test column must contain generated snow and ice");
        var random = RandomSource.create(42);
        require(SpiritBeastEntity.belowLocalBeastCap(null, pos), "Proxy terrain must not require a live population");
        var dry = spawnTerrain(at -> at.getY() < pos.getY() ? snow : Blocks.AIR.defaultBlockState());
        for (var type : List.of(ModEntities.CRESTED_PHOENIX_SERPENT, ModEntities.THREE_HEADED_MASTIFF,
                ModEntities.DEMON_EYE_TREE, ModEntities.GOLDEN_SAINT_TIGER, ModEntities.TITAN_SNOW_DEMON,
                ModEntities.THOUSAND_TON_ANT, ModEntities.EMERALD_SWAN, ModEntities.DREAM_ICEWORM)) {
            require(NaturalSpawner.isSpawnPositionOk(SpawnPlacements.Type.ON_GROUND, dry, pos, type)
                && SpawnPlacements.checkSpawnRules(type, dry, MobSpawnType.NATURAL, pos, random),
                type.getDescriptionId() + " rejected valid ground");
        }
        var water = spawnTerrain(at -> Blocks.WATER.defaultBlockState());
        var orca = ModEntities.EVIL_ORCA_KING;
        require(SpawnPlacements.getPlacementType(orca) == SpawnPlacements.Type.IN_WATER
            && SpawnPlacements.getHeightmapType(orca) == Heightmap.Types.MOTION_BLOCKING_NO_LEAVES
            && NaturalSpawner.isSpawnPositionOk(SpawnPlacements.Type.IN_WATER, water, pos, orca)
            && SpawnPlacements.checkSpawnRules(orca, water, MobSpawnType.NATURAL, pos, random)
            && !SpawnPlacements.checkSpawnRules(orca, dry, MobSpawnType.NATURAL, pos, random),
            "Evil Orca King must spawn only in water");
        for (BlockState floor : List.of(snow, ice)) {
            var level = spawnTerrain(at -> at.getY() < pos.getY() ? floor : Blocks.AIR.defaultBlockState());
            var scorpion = ModEntities.ICE_JADE_SCORPION;
            require(NaturalSpawner.isSpawnPositionOk(SpawnPlacements.getPlacementType(scorpion), level, pos, scorpion)
                && Mob.checkMobSpawnRules(scorpion, level, MobSpawnType.NATURAL, pos, random)
                && SpawnPlacements.checkSpawnRules(scorpion, level, MobSpawnType.STRUCTURE, pos, random),
                "Ice Jade Scorpion cannot spawn above " + floor);
        }

        var amphibiousSites = Map.of(new BlockPos(-155, 71, 157), SpawnPlacements.Type.ON_GROUND,
            new BlockPos(-155, 67, 147), SpawnPlacements.Type.IN_WATER);
        for (var site : amphibiousSites.entrySet()) {
            BlockPos candidate = site.getKey();
            var placement = site.getValue();
            var terrain = generator.getBaseColumn(candidate.getX(), candidate.getZ(), height, null);
            var level = spawnTerrain(at -> terrain.getBlock(at.getY()));
            require(!DouluoGeography.isNaturalUrbanSpawnBlocked(true, MobSpawnType.NATURAL, candidate)
                && NaturalSpawner.isSpawnPositionOk(placement, level, candidate, python)
                && SpawnPlacements.checkSpawnRules(python, level, MobSpawnType.NATURAL, candidate, random),
                "Azure Bull Python must accept " + placement);
            var crocodile = ModEntities.GOLDEN_CROCODILE;
            require(SpawnPlacements.getPlacementType(crocodile) == SpawnPlacements.Type.NO_RESTRICTIONS
                && SpawnPlacements.getHeightmapType(crocodile) == Heightmap.Types.MOTION_BLOCKING_NO_LEAVES
                && SpawnPlacements.checkSpawnRules(crocodile, level, MobSpawnType.NATURAL, candidate, random),
                "Golden Crocodile must accept " + placement);
        }
        var lava = spawnTerrain(at -> Blocks.LAVA.defaultBlockState());
        var openAir = spawnTerrain(at -> Blocks.AIR.defaultBlockState());
        var obstructedWater = spawnTerrain(at -> at.equals(pos) ? Blocks.WATER.defaultBlockState()
            : Blocks.STONE.defaultBlockState());
        for (var level : List.of(lava, openAir, obstructedWater)) {
            require(!SpawnPlacements.checkSpawnRules(python, level, MobSpawnType.NATURAL, pos, random),
                "Azure Bull Python must reject unsuitable terrain");
            require(!SpawnPlacements.checkSpawnRules(ModEntities.GOLDEN_CROCODILE, level, MobSpawnType.NATURAL, pos, random),
                "Golden Crocodile must reject unsuitable terrain");
        }
    }

    private static ServerLevelAccessor spawnTerrain(Function<BlockPos, BlockState> blocks) {
        var border = new WorldBorder();
        return (ServerLevelAccessor) Proxy.newProxyInstance(ServerLevelAccessor.class.getClassLoader(),
            new Class<?>[]{ServerLevelAccessor.class}, (proxy, method, args) -> switch (method.getName()) {
                case "getBlockState" -> blocks.apply((BlockPos) args[0]);
                case "getFluidState" -> blocks.apply((BlockPos) args[0]).getFluidState();
                case "getWorldBorder" -> border;
                case "getDifficulty" -> Difficulty.NORMAL;
                case "getLevel" -> null;
                case "getBiome" -> net.minecraft.core.Holder.direct(BiomeFixture.PLAINS);
                default -> throw new UnsupportedOperationException(method.getName());
            });
    }

    private static final class BiomeFixture {
        private static final Biome PLAINS = VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS).value();
    }

    private static void verifyNaturalAgeCeilings() throws ReflectiveOperationException {
        var ceiling = SpiritBeastEntity.class.getDeclaredMethod("naturalAgeCeiling", int.class, double.class, RandomSource.class);
        ceiling.setAccessible(true);
        var random = RandomSource.create(42);
        int apexRolls = 0;
        for (int i = 0; i < 512; i++) {
            int local = (int) ceiling.invoke(null, SpiritBeastEntity.MAX_AGE, 0.0, random);
            require(local == 99_999 || local == SpiritBeastEntity.MAX_AGE, "Unexpected natural age ceiling");
            if (local == SpiritBeastEntity.MAX_AGE) apexRolls++;
        }
        require(apexRolls > 0 && apexRolls < 100, "Early apex beasts must stay rare and possible");
        require((int) ceiling.invoke(null, SpiritBeastEntity.MAX_AGE, 1.0, random) == SpiritBeastEntity.MAX_AGE,
            "Distant wild spawns must have their full age range");
    }

    private static void verifySpiritRingOrbs() throws ReflectiveOperationException {
        var readOrb = SpiritRingOrbEntity.class.getDeclaredMethod("readAdditionalSaveData", CompoundTag.class);
        var writeOrb = SpiritRingOrbEntity.class.getDeclaredMethod("addAdditionalSaveData", CompoundTag.class);
        readOrb.setAccessible(true);
        writeOrb.setAccessible(true);
        var orb = new SpiritRingOrbEntity(ModEntities.SPIRIT_RING_ORB, null);
        require(orb.isPickable() && orb.getBbWidth() >= .9f && orb.getBbHeight() >= .8f,
            "Spirit Ring orb must present a comfortable click target");
        require(orb.absorbingBy() == -1, "New orbs must be unclaimed");
        Map<EntityType<? extends SpiritBeastEntity>, Integer> beastAges = Map.ofEntries(
            Map.entry(ModEntities.NETHER_WOLF, 15), Map.entry(ModEntities.MANDALA_SERPENT, 90),
            Map.entry(ModEntities.FROST_RHINO, 180), Map.entry(ModEntities.THUNDER_VINE, 900),
            Map.entry(ModEntities.DARK_GOLD_BEAR, 400), Map.entry(ModEntities.CRIMSON_WYRM, 15_000),
            Map.entry(ModEntities.MAN_FACED_SPIDER, 400), Map.entry(ModEntities.EMERALD_FALCON, 120),
            Map.entry(ModEntities.BLOOD_BAT, 60), Map.entry(ModEntities.ICE_JADE_SCORPION, 800),
            Map.entry(ModEntities.DEMON_WHITE_SHARK, 1_000), Map.entry(ModEntities.EARTH_KING_SCORPION, 1_200),
            Map.entry(ModEntities.VERDANT_KIRIN, 3_000), Map.entry(ModEntities.TITAN_APE, 8_000),
            Map.entry(ModEntities.AZURE_BULL_PYTHON, 12_000), Map.entry(ModEntities.SHADOW_EVIL_TIGER, 15_000),
            Map.entry(ModEntities.CRESTED_PHOENIX_SERPENT, 600), Map.entry(ModEntities.THREE_HEADED_MASTIFF, 10_000),
            Map.entry(ModEntities.DEMON_EYE_TREE, 100_000), Map.entry(ModEntities.GOLDEN_SAINT_TIGER, 500),
            Map.entry(ModEntities.TITAN_SNOW_DEMON, 300_000), Map.entry(ModEntities.THOUSAND_TON_ANT, 3_000),
            Map.entry(ModEntities.EMERALD_SWAN, 3_000), Map.entry(ModEntities.EVIL_ORCA_KING, 12_000),
            Map.entry(ModEntities.GOLDEN_CROCODILE, 400), Map.entry(ModEntities.DREAM_ICEWORM, 350_000));
        var roster = new HashSet<EntityType<?>>();
        for (var biome : DouluoGeography.POSSIBLE_BIOMES) {
            var land = ModSpawns.beastTypes(biome, false);
            var water = ModSpawns.beastTypes(biome, true);
            require(land.size() + water.size() >= 2, "Missing spirit beast diversity in " + biome.location());
            roster.addAll(land);
            roster.addAll(water);
        }
        require(roster.equals(beastAges.keySet()), "Douluo biomes must cover all 26 spirit beasts");
        require(ModSpawns.beastTypes(Biomes.DEEP_OCEAN, true).contains(ModEntities.EVIL_ORCA_KING)
            && ModSpawns.beastTypes(Biomes.ICE_SPIKES, false).contains(ModEntities.DREAM_ICEWORM)
            && ModSpawns.beastTypes(Biomes.MANGROVE_SWAMP, true).contains(ModEntities.GOLDEN_CROCODILE)
            && ModSpawns.beastTypes(Biomes.BAMBOO_JUNGLE, false).contains(ModEntities.DEMON_EYE_TREE),
            "Vanilla biomes must keep the matching Douluo rosters");
        var deepOcean = ModSpawns.beastTypes(Biomes.DEEP_OCEAN, true);
        var random = RandomSource.create(42);
        for (int sample = 0; sample < 32; sample++) {
            require(deepOcean.contains(ModSpawns.pickBeast(Biomes.DEEP_OCEAN, true, random))
                && ModSpawns.pickBeast(Biomes.DEEP_OCEAN, false, random) == null,
                "Weighted ocean rolls must respect the spawn medium");
        }
        for (var entry : beastAges.entrySet()) {
            var type = entry.getKey();
            int years = entry.getValue();
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            require(type.getDescriptionId().equals("entity.dragonking." + id.getPath()), "Wrong ring origin for " + id);
            var egg = SpawnEggItem.byId(type);
            require(egg != null && BuiltInRegistries.ITEM.getKey(egg).getPath().equals(id.getPath() + "_spawn_egg"),
                "Missing registered spawn egg for " + id);
            RingAgeTier tier = type == ModEntities.VERDANT_KIRIN ? RingAgeTier.GREEN_GOLD : RingAgeTier.fromYears(years);
            boolean thunder = type == ModEntities.THUNDER_VINE || type == ModEntities.SHADOW_EVIL_TIGER;
            var expected = new RingSlot(tier, years, type.getDescriptionId(), thunder);
            var tag = new CompoundTag();
            tag.put("Ring", expected.write());
            tag.putInt("Life", 12);
            readOrb.invoke(orb, tag);
            var replica = new SpiritRingOrbEntity(ModEntities.SPIRIT_RING_ORB, null);
            replica.getEntityData().assignValues(orb.getEntityData().getNonDefaultValues());
            require(orb.ring().equals(expected) && replica.ring().equals(expected) && replica.absorbingBy() == -1,
                "Orb synced data changed for " + id);
            var saved = new CompoundTag();
            writeOrb.invoke(orb, saved);
            require(saved.equals(tag), "Orb save data changed for " + id);
            require((orb.ring().years() <= RingAgeTier.safeAgeLimit(0, 10, 0, 0)) == (years <= 500),
                "First-ring safety mismatch for " + id);
        }
        require(RingAgeTier.safeAgeLimit(0, 10, 0, 0, 0, 400) == 900,
            "Whale glue must raise the safety limit at the ring-age boundary");
    }

    private static void registerStampBlocksAndItems() throws ReflectiveOperationException {
        // Standalone Java main skips Fabric's registry initialization window.
        var frozen = MappedRegistry.class.getDeclaredField("frozen");
        var holders = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
        frozen.setAccessible(true);
        holders.setAccessible(true);
        var registries = List.of(BuiltInRegistries.BLOCK, BuiltInRegistries.ITEM, BuiltInRegistries.ENTITY_TYPE)
            .stream().map(MappedRegistry.class::cast).toList();
        for (var registry : registries) {
            frozen.setBoolean(registry, false);
            holders.set(registry, new IdentityHashMap<>());
        }
        try {
            ModBlocks.register();
            require(BuiltInRegistries.ITEM.getKey(ModItems.STORY_CHRONICLE).getPath().equals("story_chronicle"),
                "Landmark chest items must be registered");
        } finally {
            for (var registry : registries) registry.freeze();
        }
    }

    private static void verifyLandmarkArchitecture(LandmarkChunks world) {
        for (DouluoGeography.Landmark landmark : DouluoGeography.Landmark.values()) {
            verifyStandingSpace(world, landmark.spawnPos(), landmark.name());
        }
        for (StoryNpcKind npc : StoryNpcKind.values()) {
            verifyStandingSpace(world, npc.spawnPos(), npc.name());
            for (StoryChapter chapter : StoryChapter.values()) {
                verifyStandingSpace(world, npc.spawnPosForChapter(chapter.number), npc.name() + " in " + chapter.name());
            }
        }
        require(StoryNpcKind.QIANGU_DONGFENG.spawnPos().equals(new Vec3(-216.5, 70, 260.5)),
            "Qiangu Dongfeng must stand off the central sanctuary aisle");
        require(StoryNpcKind.GU_YUENA.spawnPosForChapter(15).equals(new Vec3(-320.5, 76, -368.5)),
            "Gu Yuena must stand in front of the pedestal");
        verifyStandingSpace(world, new Vec3(-339.5, 72, 0.5), "trident meditation spot");

        var sign = (SignBlockEntity) world.chunk(-15, -7).getBlockEntity(new BlockPos(-15, 72, -7));
        require(sign != null && !sign.hasLevel() && sign.getFrontText().getMessage(1, false).getString().contains("唐家"),
            "Aolai should stamp its sign directly into a ProtoChunk");
        var chest = (ChestBlockEntity) world.chunk(-20, -18).getBlockEntity(new BlockPos(-20, 69, -18));
        require(chest != null && chest.getItem(3).is(ModItems.STORY_CHRONICLE), "Tang family chest loot was lost");
        verifyBlock(world, -22, 69, 22, ModBlocks.SPIRIT_FORGE);
        verifyBlock(world, -19, 74, -21, Blocks.RED_BED);
        verifyBlock(world, -16, 74, -21, Blocks.LIGHT_BLUE_BED);
        verifyBlock(world, -10, 74, -21, Blocks.WHITE_BED);
        verifyFlight(world, -21, 68, -11, 5, Direction.NORTH, Blocks.SPRUCE_STAIRS);
        verifyStandingSpace(world, new Vec3(-20.5, 74, -16.5), "Tang home landing");
        verifyPagodaStairs(world, 32, 68, 248, 2);
        verifyPagodaStairs(world, -220, 69, 260, 3);

        verifyBlock(world, -23, 78, -15, Blocks.DARK_OAK_STAIRS);
        verifyBlock(world, 29, 91, -20, Blocks.GOLD_BLOCK);
        verifyBlock(world, -32, 69, 20, Blocks.GLASS);
        verifyBlock(world, -52, 70, 239, Blocks.CYAN_STAINED_GLASS_PANE);
        verifyBlock(world, -28, 69, 240, Blocks.STONE_BRICK_WALL);
        verifyBlock(world, 19, 77, 248, Blocks.QUARTZ_STAIRS);
        verifyBlock(world, -45, 76, 285, Blocks.WAXED_CUT_COPPER_STAIRS);
        verifyBlock(world, -226, 101, 260, Blocks.QUARTZ_STAIRS);
        verifyBlock(world, -284, 74, -20, Blocks.PRISMARINE_BRICKS);
        verifyBlock(world, -280, 69, 7, Blocks.WATER);
        verifyBlock(world, -343, 79, 0, Blocks.DARK_OAK_STAIRS);
        verifyBlock(world, -328, 77, 69, Blocks.SOUL_LANTERN);
        verifyBlock(world, -155, 79, 128, Blocks.EMERALD_BLOCK);
        verifyBlock(world, -488, 77, 0, Blocks.DEEPSLATE_TILE_STAIRS);
        verifyBlock(world, 35, 85, -268, Blocks.BONE_BLOCK);
        verifyBlock(world, -498, 71, 140, Blocks.AIR);
        verifyBlock(world, -498, 76, 140, Blocks.CHISELED_QUARTZ_BLOCK);
        verifyBlock(world, -346, 93, -309, Blocks.DEEPSLATE_BRICK_WALL);
        verifyBlock(world, -320, 91, -274, Blocks.IRON_BARS);
        verifyBlock(world, -320, 76, -372, Blocks.CRYING_OBSIDIAN);
        verifyBlock(world, -163, 69, -140, Blocks.LAVA);
        verifyBlock(world, -147, 69, -140, Blocks.WATER);
        for (int y = 70; y < 100; y++) {
            verifyBlock(world, -163, y, -140, Blocks.AIR);
            verifyBlock(world, -147, y, -140, Blocks.AIR);
        }
    }

    private static void verifyStandingSpace(LandmarkChunks world, Vec3 spawn, String label) {
        BlockPos feet = BlockPos.containing(spawn);
        BlockPos floor = feet.below();
        require(spawn.y == feet.getY(), label + " must stand at an integral Y");
        BlockState floorState = world.state(floor);
        require(floorState.isFaceSturdy(EmptyBlockGetter.INSTANCE, floor, Direction.UP),
            label + " has no solid floor at " + floor + ": " + floorState);
        for (int i = 0; i < 3; i++) {
            BlockPos at = feet.above(i);
            BlockState state = world.state(at);
            require(state.isAir(), label + " is blocked at " + at + ": " + state);
        }
    }

    private static void verifyPagodaStairs(LandmarkChunks world, int cx, int y, int cz, int flights) {
        for (int flight = 0; flight < flights; flight++) {
            boolean eastbound = flight % 2 == 0;
            verifyFlight(world, eastbound ? cx - 4 : cx + 3, y + flight * 8, cz + (eastbound ? 3 : -3),
                8, eastbound ? Direction.EAST : Direction.WEST, Blocks.QUARTZ_STAIRS);
            int landingX = eastbound ? cx + 4 : cx - 5;
            for (int z = cz - 3; z <= cz + 3; z++) {
                verifyStandingSpace(world, new Vec3(landingX + 0.5, y + (flight + 1) * 8 + 1, z + 0.5), "pagoda landing");
            }
        }
    }

    private static void verifyFlight(LandmarkChunks world, int x, int y, int z, int rise, Direction uphill, Block stairs) {
        for (int step = 0; step < rise; step++) {
            BlockPos tread = new BlockPos(x, y + step + 1, z).relative(uphill, step);
            require(world.state(tread).is(stairs) && world.state(tread).getValue(StairBlock.FACING) == uphill,
                "Missing or reversed stair at " + tread);
            for (int clearance = 1; clearance <= 3; clearance++) {
                BlockPos space = tread.above(clearance);
                require(world.state(space).isAir(), "Obstructed stairs at " + space);
            }
        }
    }

    private static void verifyBlock(LandmarkChunks world, int x, int y, int z, Block expected) {
        BlockPos pos = new BlockPos(x, y, z);
        require(world.state(pos).is(expected), "Expected " + expected + " at " + pos + ", got " + world.state(pos));
    }

    private static void verifyStoryGuidance() {
        var state = new PlayerSoulState();
        var story = state.story();
        verifyGuide(state, StoryNpcKind.LANG_YUE, "inactive");
        story.setActive(true);
        for (StoryChapter chapter : StoryChapter.values()) {
            story.setChapter(chapter);
            require(TangWulinStoryManager.currentTargetNpc(state).isPresentForChapter(chapter.number),
                "Unavailable target for " + chapter);
        }
        story.setChapter(StoryChapter.CH1_AOLAI_AWAKENING);
        verifyGuide(state, StoryNpcKind.LANG_YUE, "ch1_eat");
        story.setMealsEaten(3);
        verifyGuide(state, StoryNpcKind.LIN_XIMENG, "ch1_awaken");
        story.setChapter(StoryChapter.CH2_MANG_TIAN_APPRENTICE);
        verifyGuide(state, StoryNpcKind.MANG_TIAN, "ch2_meet");
        story.addFlag(TangWulinStoryState.FLAG_MET_MANG_TIAN);
        verifyGuide(state, StoryNpcKind.MANG_TIAN, "ch2_forge");
        var data = new CompoundTag();
        state.write(data);
        data.putInt("ForgedCount", 3);
        state.read(data);
        verifyGuide(state, StoryNpcKind.MANG_TIAN, "ch2_report");
        story.setChapter(StoryChapter.CH3_NAER_PROMISE);
        verifyGuide(state, StoryNpcKind.CHILD_NAER, "ch3_naer");
        story.addFlag(TangWulinStoryState.FLAG_MET_NAER);
        verifyGuide(state, StoryNpcKind.TANG_ZIRAN, "ch3_depart");
        story.setChapter(StoryChapter.CH5_ASCENSION_FIRST_SEAL);
        verifyGuide(state, StoryNpcKind.PAGODA_MASTER, "ch5_pagoda");
        state.write(data);
        data.putInt("AscensionEnergy", 1);
        state.read(data);
        verifyGuide(state, StoryNpcKind.PAGODA_MASTER, "ch5_first_seal");
        story.setChapter(StoryChapter.CH6_TIANHAI_LEAGUE);
        verifyGuide(state, StoryNpcKind.YE_XINGLAN, "ch6_xinglan");
        story.addFlag(TangWulinStoryState.FLAG_CH6_XINGLAN_WON);
        verifyGuide(state, StoryNpcKind.WU_CHANGKONG, "ch6_graduate");
        story.setChapter(StoryChapter.CH7_DEVIL_ISLAND_BODY_SECT);
        verifyGuide(state, StoryNpcKind.MU_YE, "ch7_muye");
        story.addFlag(TangWulinStoryState.FLAG_DEFEATED_MU_YE);
        verifyGuide(state, StoryNpcKind.TANG_SECT_ELDER, "ch7_sea_god");
        story.setChapter(StoryChapter.CH8_SHREK_SEVEN_MONSTERS);
        verifyGuide(state, StoryNpcKind.TANG_SECT_ELDER, "ch8_armor");
        state.write(data);
        data.putInt("BattleArmorWord", 1);
        state.read(data);
        verifyGuide(state, StoryNpcKind.YALI, "ch8_reunion");
        story.addFlag(TangWulinStoryState.FLAG_ARMOR_CEREMONY);
        verifyGuide(state, StoryNpcKind.LONG_YEYUE, "ch8_seven");
        story.setChapter(StoryChapter.CH10_MING_DU_PAGODA_HQ);
        verifyGuide(state, StoryNpcKind.QIANGU_DONGFENG, "ch10_qiangu");
        story.addFlag(TangWulinStoryState.FLAG_DEFEATED_QIANGU);
        verifyGuide(state, StoryNpcKind.LENG_YAOZHU, "ch10_leng");
        story.setChapter(StoryChapter.CH11_HAI_SHEN_CRISIS_EMPRESS);
        verifyGuide(state, StoryNpcKind.CAI_LAO, "ch11_defend");
        story.setEvilKills(2);
        verifyGuide(state, StoryNpcKind.YALI, "ch11_yali");
        story.setChapter(StoryChapter.CH12_BLOOD_GOD_ABYSS);
        verifyGuide(state, StoryNpcKind.LONG_YUXUE, "ch12_enlist");
        story.enlistArmy();
        verifyGuide(state, StoryNpcKind.ZHANG_HUANYUN, "ch12_abyss");
        story.setAbyssKills(3);
        story.awardMilitaryMerit(200);
        verifyGuide(state, StoryNpcKind.CAO_DEZHI, "ch12_cao");
        story.setChapter(StoryChapter.CH13_SEA_GOD_TRIDENT);
        verifyGuide(state, StoryNpcKind.TANG_SAN_PROJECTION, "ch13_trident");
        story.setTridentTrial(1);
        verifyGuide(state, StoryNpcKind.TANG_SAN_PROJECTION, "ch13_meditate");
        story.setTridentTrial(7);
        verifyGuide(state, StoryNpcKind.TANG_SAN_PROJECTION, "ch13_duel");
        story.setTridentTrial(8);
        verifyGuide(state, StoryNpcKind.TANG_SAN_PROJECTION, "ch13_claim");
        story.setChapter(StoryChapter.CH14_FOUR_WORD_SILVER_SCALE);
        verifyGuide(state, StoryNpcKind.YALI, "ch14_resonance");
        story.setChapter(StoryChapter.CH15_FINAL_DRAGON_DUEL);
        verifyGuide(state, StoryNpcKind.GU_YUENA, "ch15_duel");
        story.addFlag(TangWulinStoryState.FLAG_ABYSSAL_SOVEREIGN_DEFEATED);
        verifyGuide(state, StoryNpcKind.GU_YUENA, "ch15_gu_yuena");
    }

    private static void verifyGuide(PlayerSoulState state, StoryNpcKind expected, String objective) {
        require(TangWulinStoryManager.currentTargetNpc(state) == expected, "Unexpected NPC for " + objective);
        require(TangWulinStoryManager.currentObjectiveKey(state).equals("story.dragonking.obj." + objective),
            "Unexpected objective for " + expected);
    }

    private static final class LandmarkChunks {
        private final Registry<Biome> biomes;
        private final Map<ChunkPos, ProtoChunk> chunks = new HashMap<>();

        private LandmarkChunks(Registry<Biome> biomes) {
            this.biomes = biomes;
        }

        private ProtoChunk chunk(int x, int z) {
            return chunks.computeIfAbsent(new ChunkPos(x >> 4, z >> 4), this::stamp);
        }

        private BlockState state(BlockPos pos) {
            return chunk(pos.getX(), pos.getZ()).getBlockState(pos);
        }

        private ProtoChunk stamp(ChunkPos owner) {
            ProtoChunk chunk = new ProtoChunk(owner, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384), biomes, null);
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int x = owner.getMinBlockX(); x <= owner.getMaxBlockX(); x++) {
                for (int z = owner.getMinBlockZ(); z <= owner.getMaxBlockZ(); z++) {
                    int ground = DouluoGeography.surfaceHeight(x, z);
                    int water = DouluoGeography.waterLevelAt(x, z);
                    for (int y = 55; y <= Math.max(ground, water); y++) {
                        BlockState state = y <= ground ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState();
                        chunk.setBlockState(cursor.set(x, y, z), state, false);
                    }
                }
            }
            var level = (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),
                new Class<?>[]{WorldGenLevel.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getMinBuildHeight" -> chunk.getMinBuildHeight();
                    case "getMaxBuildHeight" -> chunk.getMaxBuildHeight();
                    case "setBlock" -> {
                        BlockPos pos = (BlockPos) args[0];
                        require(new ChunkPos(pos).equals(owner), "Landmark wrote outside " + owner + " at " + pos);
                        BlockState newState = (BlockState) args[1];
                        BlockState oldState = chunk.setBlockState(pos, newState, false);
                        if (!newState.is(oldState.getBlock())) chunk.removeBlockEntity(pos);
                        yield true;
                    }
                    case "getBlockEntity" -> {
                        BlockPos pos = (BlockPos) args[0];
                        require(new ChunkPos(pos).equals(owner), "Block entity requested outside " + owner + " at " + pos);
                        BlockEntity entity = chunk.getBlockEntity(pos);
                        BlockState state = chunk.getBlockState(pos);
                        if (entity == null && state.getBlock() instanceof EntityBlock block) {
                            entity = block.newBlockEntity(pos, state);
                            if (entity != null) chunk.setBlockEntity(entity);
                        }
                        yield entity;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
            DouluoLandmarkPlacer.stampChunkDuringGen(level, owner);
            return chunk;
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
