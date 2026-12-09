package com.dragonking.item;

import com.dragonking.DragonKingMod;
import com.dragonking.block.ModBlocks;
import com.dragonking.combat.RingAgeTier;
import com.dragonking.combat.RingSlot;
import com.dragonking.combat.SoulBoneType;
import com.dragonking.entity.ModEntities;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;

public final class ModItems {
    public static final ResourceKey<CreativeModeTab> TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, DragonKingMod.id("dragonking_tab"));
    public static final Item SPIRIT_RING_CORE = register("spirit_ring_core", new SpiritRingCoreItem(new Item.Properties().stacksTo(16)));
    public static final Item DRAGON_SEAL_CRYSTAL = register("dragon_seal_crystal", new DragonSealCrystalItem(new Item.Properties()));
    public static final Item SOUL_MEDITATION_SCROLL = register("soul_meditation_scroll", new SoulMeditationScrollItem(new Item.Properties().stacksTo(1)));
    public static final Item SOUL_ELIXIR = register("soul_elixir", new SoulElixirItem(new Item.Properties().stacksTo(16)));
    public static final Item BEAST_SOUL_CRYSTAL = register("beast_soul_crystal", new Item(new Item.Properties()));
    public static final Item EVIL_SOUL_CORE = register("evil_soul_core", new EvilSoulCoreItem(new Item.Properties()));
    public static final Item ABYSSAL_CRYSTAL = register("abyssal_crystal", new AbyssalCrystalItem(new Item.Properties()));
    public static final Item SILVER_DRAGON_SCALE = register("silver_dragon_scale",
        new SilverDragonScaleItem(new Item.Properties().fireResistant().stacksTo(1)));
    public static final Item SPIRIT_TRIAL_TOTEM = register("spirit_trial_totem",
        new SpiritTrialTotemItem(new Item.Properties().stacksTo(16)));
    public static final Item STORY_CHRONICLE = register("story_chronicle",
        new StoryChronicleItem(new Item.Properties().stacksTo(1)));
    public static final Item DOULUO_COIN = register("douluo_coin", new Item(new Item.Properties().stacksTo(64)));
    public static final Item SOUL_BEAST_ROAST = register("soul_beast_roast",
        new DouluoGourmetItem(10, 1.25f, 15f, 20f, 0, "item.dragonking.soul_beast_roast.guide"));
    public static final Item SPIRIT_FRUIT_FEAST = register("spirit_fruit_feast",
        new DouluoGourmetItem(8, 1.1f, 25f, 8f, 15, "item.dragonking.spirit_fruit_feast.guide"));
    public static final Item WHALE_GLUE_MILLENNIUM = register("whale_glue_millennium",
        new SealSuppressorItem(400, 1, 20, 60, false, "item.dragonking.whale_glue_millennium.guide"));
    public static final Item ICE_FIRE_IMMORTAL_HERB = register("ice_fire_immortal_herb",
        new SealSuppressorItem(0, 2, 120, 150, true, "item.dragonking.ice_fire_immortal_herb.guide"));
    public static final Item DARK_GOLD_CONSTRUCT_SPAWN_EGG = register("dark_gold_construct_spawn_egg",
        new SpawnEggItem(ModEntities.DARK_GOLD_CONSTRUCT, 0x29252d, 0xdba635, new Item.Properties()));
    public static final Item EVIL_SOUL_MASTER_SPAWN_EGG = egg("evil_soul_master", ModEntities.EVIL_SOUL_MASTER, 0x211725, 0xd42c46);
    public static final Item ABYSSAL_FIEND_SPAWN_EGG = egg("abyssal_fiend", ModEntities.ABYSSAL_FIEND, 0x272044, 0xab62e8);
    public static final Item NETHER_WOLF_SPAWN_EGG = egg("nether_wolf", ModEntities.NETHER_WOLF, 0x332944, 0xd4a6ee);
    public static final Item MANDALA_SERPENT_SPAWN_EGG = egg("mandala_serpent", ModEntities.MANDALA_SERPENT, 0x17463c, 0xce5088);
    public static final Item FROST_RHINO_SPAWN_EGG = egg("frost_rhino", ModEntities.FROST_RHINO, 0xc5e0e7, 0x5e8eb5);
    public static final Item THUNDER_VINE_SPAWN_EGG = egg("thunder_vine", ModEntities.THUNDER_VINE, 0x4a386d, 0x80eaff);
    public static final Item DARK_GOLD_BEAR_SPAWN_EGG = egg("dark_gold_bear", ModEntities.DARK_GOLD_BEAR, 0x2d252b, 0xd8a448);
    public static final Item CRIMSON_WYRM_SPAWN_EGG = egg("crimson_wyrm", ModEntities.CRIMSON_WYRM, 0x822b3f, 0xf27d45);
    public static final Item MAN_FACED_SPIDER_SPAWN_EGG =
        egg("man_faced_spider", ModEntities.MAN_FACED_SPIDER, 0x3c223d, 0xe67f93);
    public static final Item EMERALD_FALCON_SPAWN_EGG =
        egg("emerald_falcon", ModEntities.EMERALD_FALCON, 0x19664e, 0xedc75c);
    public static final Item BLOOD_BAT_SPAWN_EGG =
        egg("blood_bat", ModEntities.BLOOD_BAT, 0x391a30, 0xdf3762);
    public static final Item ICE_JADE_SCORPION_SPAWN_EGG =
        egg("ice_jade_scorpion", ModEntities.ICE_JADE_SCORPION, 0x207e79, 0xa0fae1);
    public static final Item DEMON_WHITE_SHARK_SPAWN_EGG =
        egg("demon_white_shark", ModEntities.DEMON_WHITE_SHARK, 0x344d6e, 0xe6f3f5);
    public static final Item EARTH_KING_SCORPION_SPAWN_EGG =
        egg("earth_king_scorpion", ModEntities.EARTH_KING_SCORPION, 0x292228, 0xf76526);
    public static final Item VERDANT_KIRIN_SPAWN_EGG =
        egg("verdant_kirin", ModEntities.VERDANT_KIRIN, 0x286747, 0xd6ed76);
    public static final Item TITAN_APE_SPAWN_EGG =
        egg("titan_ape", ModEntities.TITAN_APE, 0x2c2930, 0xdd7646);
    public static final Item AZURE_BULL_PYTHON_SPAWN_EGG =
        egg("azure_bull_python", ModEntities.AZURE_BULL_PYTHON, 0x165279, 0x64e9ef);
    public static final Item SHADOW_EVIL_TIGER_SPAWN_EGG =
        egg("shadow_evil_tiger", ModEntities.SHADOW_EVIL_TIGER, 0x23192d, 0xda386a);
    public static final Item CRESTED_PHOENIX_SERPENT_SPAWN_EGG =
        egg("crested_phoenix_serpent", ModEntities.CRESTED_PHOENIX_SERPENT, 0x2f6b3e, 0xff4938);
    public static final Item THREE_HEADED_MASTIFF_SPAWN_EGG =
        egg("three_headed_mastiff", ModEntities.THREE_HEADED_MASTIFF, 0x2c0e14, 0xff5a22);
    public static final Item DEMON_EYE_TREE_SPAWN_EGG =
        egg("demon_eye_tree", ModEntities.DEMON_EYE_TREE, 0x261d2b, 0x89ff54);
    public static final Item GOLDEN_SAINT_TIGER_SPAWN_EGG =
        egg("golden_saint_tiger", ModEntities.GOLDEN_SAINT_TIGER, 0xebac2e, 0xfff3c2);
    public static final Item TITAN_SNOW_DEMON_SPAWN_EGG =
        egg("titan_snow_demon", ModEntities.TITAN_SNOW_DEMON, 0xd8effa, 0x3b84bf);
    public static final Item THOUSAND_TON_ANT_SPAWN_EGG =
        egg("thousand_ton_ant", ModEntities.THOUSAND_TON_ANT, 0x16382b, 0x4de896);
    public static final Item EMERALD_SWAN_SPAWN_EGG =
        egg("emerald_swan", ModEntities.EMERALD_SWAN, 0x1f8c66, 0xb8ffdf);
    public static final Item EVIL_ORCA_KING_SPAWN_EGG =
        egg("evil_orca_king", ModEntities.EVIL_ORCA_KING, 0x161923, 0xe8edf5);
    public static final Item GOLDEN_CROCODILE_SPAWN_EGG =
        egg("golden_crocodile", ModEntities.GOLDEN_CROCODILE, 0x8c6318, 0xffd54f);
    public static final Item DREAM_ICEWORM_SPAWN_EGG =
        egg("dream_iceworm", ModEntities.DREAM_ICEWORM, 0xeff8ff, 0xf2c84b);
    public static final Item RAW_DEEP_SILVER = material("raw_deep_silver");
    public static final Item RAW_STAR_MITHRIL = material("raw_star_mithril");
    public static final Item RAW_ASTRAL_TITANIUM = material("raw_astral_titanium");
    public static final Item DEEP_SILVER_INGOT = material("deep_silver_ingot");
    public static final Item STAR_MITHRIL_INGOT = material("star_mithril_ingot");
    public static final Item ASTRAL_TITANIUM_INGOT = material("astral_titanium_ingot");
    public static final Item THOUSAND_FORGED_DEEP_SILVER = material("thousand_forged_deep_silver");
    public static final Item SPIRIT_FORGED_STAR_MITHRIL = material("spirit_forged_star_mithril");
    public static final Item LIVING_SOUL_ALLOY = material("living_soul_alloy");
    public static final Item FINE_GOLD = forgeMaterial("fine_gold", new Item.Properties());
    public static final Item METEOR_IRON = forgeMaterial("meteor_iron", new Item.Properties());
    public static final Item LIFE_GOLD = forgeMaterial("life_gold", new Item.Properties().fireResistant());
    public static final Item SOUL_FORGED_TITANIUM = material("soul_forged_titanium");
    public static final Item HEAVEN_FORGED_DRAGON_GOLD = material("heaven_forged_dragon_gold");
    public static final Item BLACK_MECHA_CORE = register("black_mecha_core", new DouluoMechaCoreItem(1));
    public static final Item RED_MECHA_CORE = register("red_mecha_core", new DouluoMechaCoreItem(2));
    public static final Item DRAGON_KING_MECHA_CORE = register("dragon_king_mecha_core", new DouluoMechaCoreItem(3));
    public static final Item ZHUGE_CROSSBOW = register("zhuge_crossbow",
        new TangHiddenWeaponItem(TangHiddenWeaponItem.WeaponKind.ZHUGE_CROSSBOW));
    public static final Item RAIN_OF_PEAR_BLOSSOMS = register("rain_of_pear_blossoms",
        new TangHiddenWeaponItem(TangHiddenWeaponItem.WeaponKind.RAIN_OF_PEAR_BLOSSOMS));
    public static final Item BUDDHA_FURY_TANG_LOTUS = register("buddha_fury_tang_lotus",
        new TangHiddenWeaponItem(TangHiddenWeaponItem.WeaponKind.BUDDHA_LOTUS));
    public static final Item SEA_GOD_TRIDENT = register("sea_god_trident", new SeaGodTridentItem());
    public static final Item GOLDEN_DRAGON_SPEAR = register("golden_dragon_spear", new GoldenDragonSpearItem());
    public static final Item SILVER_DRAGON_SPEAR = register("silver_dragon_spear",
        new CanonSpearItem(CanonSpearItem.Kind.SILVER_DRAGON));
    public static final Item QINGTIAN_SPEAR = register("qingtian_spear",
        new CanonSpearItem(CanonSpearItem.Kind.QINGTIAN));
    private static final Map<SoulBoneType, Item> SOUL_BONES = registerSoulBones();

    public static final Item IRON_FORGING_HAMMER = register("iron_forging_hammer", new ForgingHammerItem(450, 6, -2.9f, 1));
    public static final Item HEAVEN_FORGING_HAMMER = register("heaven_forging_hammer", new ForgingHammerItem(1800, 10, -2.6f, 2));

    private static final List<Item> FORGING_ITEMS = List.of(
        blockItem(ModBlocks.DEEP_SILVER_ORE), blockItem(ModBlocks.DEEPSLATE_DEEP_SILVER_ORE),
        blockItem(ModBlocks.STAR_MITHRIL_ORE), blockItem(ModBlocks.DEEPSLATE_STAR_MITHRIL_ORE),
        blockItem(ModBlocks.ASTRAL_TITANIUM_ORE), blockItem(ModBlocks.SPIRIT_FORGE),
        RAW_DEEP_SILVER, RAW_STAR_MITHRIL, RAW_ASTRAL_TITANIUM, DEEP_SILVER_INGOT, STAR_MITHRIL_INGOT, ASTRAL_TITANIUM_INGOT,
        FINE_GOLD, METEOR_IRON, LIFE_GOLD,
        THOUSAND_FORGED_DEEP_SILVER, SPIRIT_FORGED_STAR_MITHRIL, LIVING_SOUL_ALLOY, SOUL_FORGED_TITANIUM, HEAVEN_FORGED_DRAGON_GOLD);
    private static final List<BattleArmorItem> BATTLE_ARMOR = registerBattleArmor();

    private static final List<Item> SPAWN_EGGS = List.of(DARK_GOLD_CONSTRUCT_SPAWN_EGG, EVIL_SOUL_MASTER_SPAWN_EGG,
        ABYSSAL_FIEND_SPAWN_EGG, NETHER_WOLF_SPAWN_EGG,
        MANDALA_SERPENT_SPAWN_EGG, FROST_RHINO_SPAWN_EGG, THUNDER_VINE_SPAWN_EGG, DARK_GOLD_BEAR_SPAWN_EGG,
        CRIMSON_WYRM_SPAWN_EGG, MAN_FACED_SPIDER_SPAWN_EGG, EMERALD_FALCON_SPAWN_EGG, BLOOD_BAT_SPAWN_EGG,
        ICE_JADE_SCORPION_SPAWN_EGG, DEMON_WHITE_SHARK_SPAWN_EGG, EARTH_KING_SCORPION_SPAWN_EGG,
        VERDANT_KIRIN_SPAWN_EGG, TITAN_APE_SPAWN_EGG, AZURE_BULL_PYTHON_SPAWN_EGG, SHADOW_EVIL_TIGER_SPAWN_EGG,
        CRESTED_PHOENIX_SERPENT_SPAWN_EGG, THREE_HEADED_MASTIFF_SPAWN_EGG, DEMON_EYE_TREE_SPAWN_EGG,
        GOLDEN_SAINT_TIGER_SPAWN_EGG, TITAN_SNOW_DEMON_SPAWN_EGG, THOUSAND_TON_ANT_SPAWN_EGG,
        EMERALD_SWAN_SPAWN_EGG, EVIL_ORCA_KING_SPAWN_EGG, GOLDEN_CROCODILE_SPAWN_EGG, DREAM_ICEWORM_SPAWN_EGG);

    private ModItems() {}

    private static Item register(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, DragonKingMod.id(name), item);
    }

    private static Item egg(String name, EntityType<? extends Mob> type, int shell, int spots) {
        return register(name + "_spawn_egg", new SpawnEggItem(type, shell, spots, new Item.Properties()));
    }

    private static Item material(String name) { return register(name, new Item(new Item.Properties())); }

    private static Item forgeMaterial(String name, Item.Properties properties) {
        return register(name, new Item(properties) {
            @Override
            public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
                tooltip.add(Component.translatable(getDescriptionId() + ".guide"));
            }
        });
    }

    private static Map<SoulBoneType, Item> registerSoulBones() {
        Map<SoulBoneType, Item> items = new EnumMap<>(SoulBoneType.class);
        for (SoulBoneType type : SoulBoneType.values()) {
            if (type != SoulBoneType.NONE) items.put(type, register("soul_bone_" + type.id, new SoulBoneItem(type)));
        }
        return items;
    }

    public static Item soulBone(SoulBoneType type) { return SOUL_BONES.get(type); }

    private static Item blockItem(Block block) {
        BlockItem item = Registry.register(BuiltInRegistries.ITEM, BuiltInRegistries.BLOCK.getKey(block),
            new BlockItem(block, new Item.Properties()));
        item.registerBlocks(Item.BY_BLOCK, item);
        return item;
    }

    private static List<BattleArmorItem> registerBattleArmor() {
        List<BattleArmorItem> armor = new ArrayList<>();
        for (BattleArmorMaterial material : BattleArmorMaterial.values()) {
            for (ArmorItem.Type type : ArmorItem.Type.values()) {
                var item = new BattleArmorItem(material, type, new Item.Properties().fireResistant());
                register(material.getName() + "_" + type.getName(), item);
                armor.add(item);
            }
        }
        return List.copyOf(armor);
    }

    public static List<BattleArmorItem> battleArmorSet(int word) {
        return BATTLE_ARMOR.stream().filter(piece -> piece.word() == word).toList();
    }

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB, FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.dragonking"))
            .icon(() -> new ItemStack(SPIRIT_RING_CORE))
            .displayItems((parameters, entries) -> {
                entries.accept(core(30, RingAgeTier.WHITE_10));
                entries.accept(core(420, RingAgeTier.YELLOW_100));
                entries.accept(core(3500, RingAgeTier.PURPLE_1K));
                entries.accept(core(25000, RingAgeTier.BLACK_10K));
                entries.accept(core(100000, RingAgeTier.RED_100K));
                entries.accept(core(100000, RingAgeTier.GREEN_GOLD));
                entries.accept(core(250000, RingAgeTier.ORANGE_GOLD));
                entries.accept(SpiritRingCoreItem.create(new RingSlot(RingAgeTier.RED_100K, 120000,
                    "progression.dragonking.origin_thunder", true)));
                entries.accept(DRAGON_SEAL_CRYSTAL);
                entries.accept(SOUL_MEDITATION_SCROLL);
                entries.accept(SOUL_ELIXIR);
                entries.accept(BEAST_SOUL_CRYSTAL);
                entries.accept(EVIL_SOUL_CORE);
                entries.accept(ABYSSAL_CRYSTAL);
                entries.accept(SPIRIT_TRIAL_TOTEM);
                entries.accept(STORY_CHRONICLE);
                entries.accept(DOULUO_COIN);
                entries.accept(SOUL_BEAST_ROAST);
                entries.accept(SPIRIT_FRUIT_FEAST);
                entries.accept(WHALE_GLUE_MILLENNIUM);
                entries.accept(ICE_FIRE_IMMORTAL_HERB);
                entries.accept(GOLDEN_DRAGON_SPEAR);
                entries.accept(SEA_GOD_TRIDENT);
                entries.accept(SILVER_DRAGON_SPEAR);
                entries.accept(QINGTIAN_SPEAR);
                entries.accept(ZHUGE_CROSSBOW);
                entries.accept(RAIN_OF_PEAR_BLOSSOMS);
                entries.accept(BUDDHA_FURY_TANG_LOTUS);
                entries.accept(BLACK_MECHA_CORE);
                entries.accept(RED_MECHA_CORE);
                entries.accept(DRAGON_KING_MECHA_CORE);
                entries.accept(SILVER_DRAGON_SCALE);
                entries.accept(IRON_FORGING_HAMMER);
                entries.accept(HEAVEN_FORGING_HAMMER);
                SOUL_BONES.values().forEach(entries::accept);
                BATTLE_ARMOR.forEach(entries::accept);
                FORGING_ITEMS.forEach(entries::accept);
                SPAWN_EGGS.forEach(entries::accept);
            }).build());
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (!(player instanceof ServerPlayer serverPlayer) || !player.isCreative()
                || (!stack.is(EVIL_SOUL_CORE) && !stack.is(ABYSSAL_CRYSTAL))) return InteractionResultHolder.pass(stack);
            // These reagents must be consumed even when vanilla would restore the creative stack.
            var result = stack.use(level, player, hand);
            if (result.getResult().consumesAction()) {
                player.setItemInHand(hand, stack.isEmpty() ? ItemStack.EMPTY : stack);
                serverPlayer.inventoryMenu.broadcastChanges();
            }
            return result;
        });
    }

    public static void unlockRecipes(ServerPlayer player) {
        player.awardRecipesByKey(player.serverLevel().getRecipeManager().getRecipeIds()
            .filter(id -> DragonKingMod.ID.equals(id.getNamespace())).toArray(ResourceLocation[]::new));
    }

    private static ItemStack core(int years, RingAgeTier tier) {
        return SpiritRingCoreItem.create(new RingSlot(tier, years, "progression.dragonking.origin_refined", false));
    }
}
