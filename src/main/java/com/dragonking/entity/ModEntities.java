package com.dragonking.entity;

import com.dragonking.DragonKingMod;
import com.dragonking.entity.beast.CrestedPhoenixSerpentEntity;
import com.dragonking.entity.beast.DemonEyeTreeEntity;
import com.dragonking.entity.beast.DreamIcewormEntity;
import com.dragonking.entity.beast.EmeraldSwanEntity;
import com.dragonking.entity.beast.EvilOrcaKingEntity;
import com.dragonking.entity.beast.GoldenCrocodileEntity;
import com.dragonking.entity.beast.GoldenSaintTigerEntity;
import com.dragonking.entity.beast.ThousandTonAntEntity;
import com.dragonking.entity.beast.ThreeHeadedMastiffEntity;
import com.dragonking.entity.beast.TitanSnowDemonEntity;
import com.dragonking.entity.beast.EarthKingScorpionEntity;
import com.dragonking.entity.beast.VerdantKirinEntity;
import com.dragonking.entity.beast.TitanApeEntity;
import com.dragonking.entity.beast.AzureBullPythonEntity;
import com.dragonking.entity.beast.ShadowEvilTigerEntity;
import com.dragonking.entity.beast.BloodBatEntity;
import com.dragonking.entity.beast.CrimsonWyrmEntity;
import com.dragonking.entity.beast.DarkGoldBearEntity;
import com.dragonking.entity.beast.DemonWhiteSharkEntity;
import com.dragonking.entity.beast.EmeraldFalconEntity;
import com.dragonking.entity.beast.FrostRhinoEntity;
import com.dragonking.entity.beast.IceJadeScorpionEntity;
import com.dragonking.entity.beast.ManFacedSpiderEntity;
import com.dragonking.entity.beast.MandalaSerpentEntity;
import com.dragonking.entity.beast.NetherWolfEntity;
import com.dragonking.entity.beast.SpiritBeastEntity;
import com.dragonking.entity.beast.ThunderVineEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class ModEntities {
    public static final EntityType<EvilSoulMasterEntity> EVIL_SOUL_MASTER = Registry.register(
        BuiltInRegistries.ENTITY_TYPE, DragonKingMod.id("evil_soul_master"),
        EntityType.Builder.of(EvilSoulMasterEntity::new, MobCategory.MONSTER).sized(.72f, 2.02f)
            .build(DragonKingMod.id("evil_soul_master").toString()));
    public static final EntityType<AbyssalFiendEntity> ABYSSAL_FIEND = Registry.register(
        BuiltInRegistries.ENTITY_TYPE, DragonKingMod.id("abyssal_fiend"),
        EntityType.Builder.of(AbyssalFiendEntity::new, MobCategory.MONSTER).sized(1.15f, 2.55f).fireImmune()
            .build(DragonKingMod.id("abyssal_fiend").toString()));
    public static final TagKey<EntityType<?>> SPIRIT_BEASTS = TagKey.create(Registries.ENTITY_TYPE, DragonKingMod.id("spirit_beasts"));
    public static final EntityType<DarkGoldConstructEntity> DARK_GOLD_CONSTRUCT = Registry.register(
        BuiltInRegistries.ENTITY_TYPE, DragonKingMod.id("dark_gold_construct"),
        EntityType.Builder.of(DarkGoldConstructEntity::new, MobCategory.MISC).sized(1.20f, 2.65f)
            .clientTrackingRange(8).build("dragonking:dark_gold_construct"));
    public static final EntityType<StoryNpcEntity> STORY_NPC = Registry.register(
        BuiltInRegistries.ENTITY_TYPE, DragonKingMod.id("story_npc"),
        EntityType.Builder.of(StoryNpcEntity::new, MobCategory.MISC).sized(0.6f, 1.8f)
            .clientTrackingRange(10).build("dragonking:story_npc"));
    public static final EntityType<BlueSilverSpikeEntity> BLUE_SILVER_SPIKE = Registry.register(
        BuiltInRegistries.ENTITY_TYPE, DragonKingMod.id("blue_silver_spike"),
        EntityType.Builder.<BlueSilverSpikeEntity>of(BlueSilverSpikeEntity::new, MobCategory.MISC).sized(.40f, 3.0f)
            .clientTrackingRange(8).updateInterval(2).noSave().fireImmune().build("dragonking:blue_silver_spike"));

    public static final EntityType<SpiritRingOrbEntity> SPIRIT_RING_ORB = Registry.register(
        BuiltInRegistries.ENTITY_TYPE, DragonKingMod.id("spirit_ring_orb"),
        EntityType.Builder.<SpiritRingOrbEntity>of(SpiritRingOrbEntity::new, MobCategory.MISC).sized(.95f, .85f)
            .clientTrackingRange(8).updateInterval(2).fireImmune().build("dragonking:spirit_ring_orb"));

    public static final EntityType<SpiritSoulEntity> SPIRIT_SOUL = Registry.register(
        BuiltInRegistries.ENTITY_TYPE, DragonKingMod.id("spirit_soul"),
        EntityType.Builder.of(SpiritSoulEntity::new, MobCategory.MISC).sized(1.15f, 1.2f)
            .clientTrackingRange(8).updateInterval(2).noSave().noSummon().fireImmune().build("dragonking:spirit_soul"));

    public static final EntityType<NetherWolfEntity> NETHER_WOLF = beast("nether_wolf", NetherWolfEntity::new, 1.05f, 1.1f);
    public static final EntityType<MandalaSerpentEntity> MANDALA_SERPENT = beast("mandala_serpent", MandalaSerpentEntity::new, .95f, 1.15f);
    public static final EntityType<FrostRhinoEntity> FROST_RHINO = beast("frost_rhino", FrostRhinoEntity::new, 1.55f, 1.65f);
    public static final EntityType<ThunderVineEntity> THUNDER_VINE = beast("thunder_vine", ThunderVineEntity::new, 1.15f, 1.8f);
    public static final EntityType<DarkGoldBearEntity> DARK_GOLD_BEAR = beast("dark_gold_bear", DarkGoldBearEntity::new, 1.65f, 1.65f);
    public static final EntityType<CrimsonWyrmEntity> CRIMSON_WYRM = registerBeast("crimson_wyrm",
        EntityType.Builder.of(CrimsonWyrmEntity::new, MobCategory.MONSTER).sized(1.85f, 2.65f).fireImmune());
    public static final EntityType<ManFacedSpiderEntity> MAN_FACED_SPIDER =
        beast("man_faced_spider", ManFacedSpiderEntity::new, 1.35f, .95f);
    public static final EntityType<EmeraldFalconEntity> EMERALD_FALCON =
        beast("emerald_falcon", EmeraldFalconEntity::new, .95f, 1.0f);
    public static final EntityType<BloodBatEntity> BLOOD_BAT =
        beast("blood_bat", BloodBatEntity::new, .85f, .90f);
    public static final EntityType<IceJadeScorpionEntity> ICE_JADE_SCORPION =
        beast("ice_jade_scorpion", IceJadeScorpionEntity::new, 1.35f, 1.05f);
    public static final EntityType<DemonWhiteSharkEntity> DEMON_WHITE_SHARK =
        beast("demon_white_shark", DemonWhiteSharkEntity::new, 1.95f, 1.05f);
    public static final EntityType<EarthKingScorpionEntity> EARTH_KING_SCORPION =
        registerBeast("earth_king_scorpion", EntityType.Builder.of(EarthKingScorpionEntity::new, MobCategory.MONSTER)
            .sized(1.60f, 1.15f).fireImmune());
    public static final EntityType<VerdantKirinEntity> VERDANT_KIRIN =
        beast("verdant_kirin", VerdantKirinEntity::new, 1.45f, 1.75f);
    public static final EntityType<TitanApeEntity> TITAN_APE =
        beast("titan_ape", TitanApeEntity::new, 2.15f, 2.85f);
    public static final EntityType<AzureBullPythonEntity> AZURE_BULL_PYTHON =
        beast("azure_bull_python", AzureBullPythonEntity::new, 2.10f, 2.35f);
    public static final EntityType<ShadowEvilTigerEntity> SHADOW_EVIL_TIGER =
        beast("shadow_evil_tiger", ShadowEvilTigerEntity::new, 1.85f, 1.75f);
    public static final EntityType<CrestedPhoenixSerpentEntity> CRESTED_PHOENIX_SERPENT =
        beast("crested_phoenix_serpent", CrestedPhoenixSerpentEntity::new, .95f, .90f);
    public static final EntityType<ThreeHeadedMastiffEntity> THREE_HEADED_MASTIFF =
        registerBeast("three_headed_mastiff", EntityType.Builder.of(ThreeHeadedMastiffEntity::new, MobCategory.MONSTER)
            .sized(1.55f, 1.55f).fireImmune());
    public static final EntityType<DemonEyeTreeEntity> DEMON_EYE_TREE =
        beast("demon_eye_tree", DemonEyeTreeEntity::new, 1.65f, 2.85f);
    public static final EntityType<GoldenSaintTigerEntity> GOLDEN_SAINT_TIGER =
        beast("golden_saint_tiger", GoldenSaintTigerEntity::new, 1.45f, 1.35f);
    public static final EntityType<TitanSnowDemonEntity> TITAN_SNOW_DEMON =
        beast("titan_snow_demon", TitanSnowDemonEntity::new, 2.05f, 2.75f);
    public static final EntityType<ThousandTonAntEntity> THOUSAND_TON_ANT =
        beast("thousand_ton_ant", ThousandTonAntEntity::new, 1.50f, 1.15f);
    public static final EntityType<EmeraldSwanEntity> EMERALD_SWAN =
        beast("emerald_swan", EmeraldSwanEntity::new, 1.20f, 1.15f);
    public static final EntityType<EvilOrcaKingEntity> EVIL_ORCA_KING =
        beast("evil_orca_king", EvilOrcaKingEntity::new, 2.15f, 1.35f);
    public static final EntityType<GoldenCrocodileEntity> GOLDEN_CROCODILE =
        beast("golden_crocodile", GoldenCrocodileEntity::new, 1.70f, .95f);
    public static final EntityType<DreamIcewormEntity> DREAM_ICEWORM =
        beast("dream_iceworm", DreamIcewormEntity::new, 1.35f, .75f);

    private static <T extends SpiritBeastEntity> EntityType<T> beast(String id, EntityType.EntityFactory<T> factory,
                                                                     float width, float height) {
        return registerBeast(id, EntityType.Builder.of(factory, MobCategory.MONSTER).sized(width, height));
    }

    private static <T extends SpiritBeastEntity> EntityType<T> registerBeast(String id, EntityType.Builder<T> builder) {
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, DragonKingMod.id(id),
            builder.clientTrackingRange(8).build(DragonKingMod.id(id).toString()));
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(EVIL_SOUL_MASTER, EvilSoulMasterEntity.attributes());
        FabricDefaultAttributeRegistry.register(ABYSSAL_FIEND, AbyssalFiendEntity.attributes());
        FabricDefaultAttributeRegistry.register(DARK_GOLD_CONSTRUCT, DarkGoldConstructEntity.attributes());
        FabricDefaultAttributeRegistry.register(STORY_NPC, StoryNpcEntity.attributes());
        FabricDefaultAttributeRegistry.register(NETHER_WOLF, SpiritBeastEntity.beastAttributes(NetherWolfEntity.SIGHT, NetherWolfEntity.SPEED, .08));
        FabricDefaultAttributeRegistry.register(MANDALA_SERPENT, SpiritBeastEntity.beastAttributes(MandalaSerpentEntity.SIGHT, MandalaSerpentEntity.SPEED, .12));
        FabricDefaultAttributeRegistry.register(FROST_RHINO, SpiritBeastEntity.beastAttributes(12, FrostRhinoEntity.SPEED, .82));
        FabricDefaultAttributeRegistry.register(THUNDER_VINE, SpiritBeastEntity.beastAttributes(ThunderVineEntity.SIGHT, ThunderVineEntity.SPEED, .25));
        FabricDefaultAttributeRegistry.register(DARK_GOLD_BEAR, SpiritBeastEntity.beastAttributes(DarkGoldBearEntity.SIGHT, DarkGoldBearEntity.SPEED, .62));
        FabricDefaultAttributeRegistry.register(CRIMSON_WYRM, SpiritBeastEntity.beastAttributes(CrimsonWyrmEntity.SIGHT, CrimsonWyrmEntity.SPEED, .78));
        FabricDefaultAttributeRegistry.register(MAN_FACED_SPIDER,
            SpiritBeastEntity.beastAttributes(ManFacedSpiderEntity.SIGHT, ManFacedSpiderEntity.SPEED, .12));
        FabricDefaultAttributeRegistry.register(EMERALD_FALCON,
            SpiritBeastEntity.beastAttributes(EmeraldFalconEntity.SIGHT, EmeraldFalconEntity.SPEED, .10)
                .add(Attributes.FLYING_SPEED, EmeraldFalconEntity.SPEED));
        FabricDefaultAttributeRegistry.register(BLOOD_BAT,
            SpiritBeastEntity.beastAttributes(BloodBatEntity.SIGHT, BloodBatEntity.SPEED, .05)
                .add(Attributes.FLYING_SPEED, BloodBatEntity.SPEED));
        FabricDefaultAttributeRegistry.register(ICE_JADE_SCORPION,
            SpiritBeastEntity.beastAttributes(IceJadeScorpionEntity.SIGHT, IceJadeScorpionEntity.SPEED, .65));
        FabricDefaultAttributeRegistry.register(DEMON_WHITE_SHARK,
            SpiritBeastEntity.beastAttributes(DemonWhiteSharkEntity.SIGHT, DemonWhiteSharkEntity.SPEED, .42));
        FabricDefaultAttributeRegistry.register(EARTH_KING_SCORPION,
            SpiritBeastEntity.beastAttributes(EarthKingScorpionEntity.SIGHT, EarthKingScorpionEntity.SPEED, .75));
        FabricDefaultAttributeRegistry.register(VERDANT_KIRIN,
            SpiritBeastEntity.beastAttributes(VerdantKirinEntity.SIGHT, VerdantKirinEntity.SPEED, .32));
        FabricDefaultAttributeRegistry.register(TITAN_APE,
            SpiritBeastEntity.beastAttributes(TitanApeEntity.SIGHT, TitanApeEntity.SPEED, .90));
        FabricDefaultAttributeRegistry.register(AZURE_BULL_PYTHON,
            SpiritBeastEntity.beastAttributes(AzureBullPythonEntity.SIGHT, AzureBullPythonEntity.SPEED, .85));
        FabricDefaultAttributeRegistry.register(SHADOW_EVIL_TIGER,
            SpiritBeastEntity.beastAttributes(ShadowEvilTigerEntity.SIGHT, ShadowEvilTigerEntity.SPEED, .78));
        FabricDefaultAttributeRegistry.register(CRESTED_PHOENIX_SERPENT,
            SpiritBeastEntity.beastAttributes(CrestedPhoenixSerpentEntity.SIGHT, CrestedPhoenixSerpentEntity.SPEED, .14));
        FabricDefaultAttributeRegistry.register(THREE_HEADED_MASTIFF,
            SpiritBeastEntity.beastAttributes(ThreeHeadedMastiffEntity.SIGHT, ThreeHeadedMastiffEntity.SPEED, .55));
        FabricDefaultAttributeRegistry.register(DEMON_EYE_TREE,
            SpiritBeastEntity.beastAttributes(DemonEyeTreeEntity.SIGHT, DemonEyeTreeEntity.SPEED, .92));
        FabricDefaultAttributeRegistry.register(GOLDEN_SAINT_TIGER,
            SpiritBeastEntity.beastAttributes(GoldenSaintTigerEntity.SIGHT, GoldenSaintTigerEntity.SPEED, .62));
        FabricDefaultAttributeRegistry.register(TITAN_SNOW_DEMON,
            SpiritBeastEntity.beastAttributes(TitanSnowDemonEntity.SIGHT, TitanSnowDemonEntity.SPEED, .94));
        FabricDefaultAttributeRegistry.register(THOUSAND_TON_ANT,
            SpiritBeastEntity.beastAttributes(ThousandTonAntEntity.SIGHT, ThousandTonAntEntity.SPEED, .88));
        FabricDefaultAttributeRegistry.register(EMERALD_SWAN,
            SpiritBeastEntity.beastAttributes(EmeraldSwanEntity.SIGHT, EmeraldSwanEntity.SPEED, .25)
                .add(Attributes.FLYING_SPEED, EmeraldSwanEntity.SPEED));
        FabricDefaultAttributeRegistry.register(EVIL_ORCA_KING,
            SpiritBeastEntity.beastAttributes(EvilOrcaKingEntity.SIGHT, EvilOrcaKingEntity.SPEED, .72));
        FabricDefaultAttributeRegistry.register(GOLDEN_CROCODILE,
            SpiritBeastEntity.beastAttributes(GoldenCrocodileEntity.SIGHT, GoldenCrocodileEntity.SPEED, .78));
        FabricDefaultAttributeRegistry.register(DREAM_ICEWORM,
            SpiritBeastEntity.beastAttributes(DreamIcewormEntity.SIGHT, DreamIcewormEntity.SPEED, .35));
    }
}
