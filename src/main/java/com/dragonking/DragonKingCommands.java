package com.dragonking;

import com.dragonking.combat.AscensionPlatformManager;
import com.dragonking.combat.AbyssalBreachManager;
import com.dragonking.combat.DragonGodTransformation;

import com.dragonking.combat.SoulStateManager;
import com.dragonking.combat.PlayerSoulState;
import com.dragonking.combat.SoulProgression;
import com.dragonking.combat.SpiritSoulKind;
import com.dragonking.item.BattleArmorHelper;
import com.dragonking.combat.RingAgeTier;
import com.dragonking.combat.RingSlot;
import com.dragonking.combat.SoulRealm;
import com.dragonking.combat.SoulBoneType;
import com.dragonking.entity.DarkGoldConstructEntity;
import com.dragonking.entity.BreachHostileEntity;
import com.dragonking.entity.ModEntities;
import com.dragonking.entity.SpiritRingOrbEntity;
import com.dragonking.entity.beast.BeastSummoning;
import com.dragonking.entity.beast.SpiritBeastEntity;
import com.dragonking.forge.BlacksmithRank;
import com.dragonking.item.ModItems;
import com.dragonking.network.ModNetworking;
import com.dragonking.story.StoryChapter;
import com.dragonking.story.TangWulinStoryManager;
import com.dragonking.world.DouluoGeography.Landmark;
import com.dragonking.worldgen.ModWorldgen;
import com.dragonking.worldgen.ShrineFeature;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

final class DragonKingCommands {
    private static final String[] TIERS = {"white", "yellow", "purple", "black", "red", "green_gold", "orange_gold", "bloodline_gold"};
    private static final DynamicCommandExceptionType UNKNOWN_TIER = new DynamicCommandExceptionType(
        tier -> Component.translatable("command.dragonking.unknown_tier", tier));
    private static final DynamicCommandExceptionType UNKNOWN_BEAST = new DynamicCommandExceptionType(
        species -> Component.translatable("command.dragonking.beast_unknown", species));
    private static final Map<String, EntityType<? extends SpiritBeastEntity>> BEASTS = Map.ofEntries(
        Map.entry("nether_wolf", ModEntities.NETHER_WOLF),
        Map.entry("mandala_serpent", ModEntities.MANDALA_SERPENT),
        Map.entry("frost_rhino", ModEntities.FROST_RHINO),
        Map.entry("thunder_vine", ModEntities.THUNDER_VINE),
        Map.entry("dark_gold_bear", ModEntities.DARK_GOLD_BEAR),
        Map.entry("crimson_wyrm", ModEntities.CRIMSON_WYRM),
        Map.entry("man_faced_spider", ModEntities.MAN_FACED_SPIDER),
        Map.entry("emerald_falcon", ModEntities.EMERALD_FALCON),
        Map.entry("blood_bat", ModEntities.BLOOD_BAT),
        Map.entry("ice_jade_scorpion", ModEntities.ICE_JADE_SCORPION),
        Map.entry("demon_white_shark", ModEntities.DEMON_WHITE_SHARK),
        Map.entry("earth_king_scorpion", ModEntities.EARTH_KING_SCORPION),
        Map.entry("verdant_kirin", ModEntities.VERDANT_KIRIN),
        Map.entry("titan_ape", ModEntities.TITAN_APE),
        Map.entry("azure_bull_python", ModEntities.AZURE_BULL_PYTHON),
        Map.entry("shadow_evil_tiger", ModEntities.SHADOW_EVIL_TIGER));
    static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
            dispatcher.register(Commands.literal("dragonking")
                .executes(context -> {
                    context.getSource().sendSuccess(() -> Component.translatable("command.dragonking.help"), false);
                    return 1;
                })
                .then(Commands.literal("dummy").executes(context -> spawn(context.getSource().getPlayerOrException())))
                .then(Commands.literal("breach").executes(context ->
                    AbyssalBreachManager.start(context.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("silver").requires(source -> source.hasPermission(2))
                    .then(Commands.argument("enabled", BoolArgumentType.bool()).executes(context -> {
                        boolean enabled = BoolArgumentType.getBool(context, "enabled");
                        DragonGodTransformation.setResonance(context.getSource().getPlayerOrException(), enabled);
                        context.getSource().sendSuccess(() -> Component.translatable(enabled
                            ? "command.dragonking.silver_on" : "command.dragonking.silver_off"), false);
                        return 1;
                    })))
                .then(Commands.literal("summon_hostile").requires(source -> source.hasPermission(2))
                    .then(Commands.literal("evil_soul_master").executes(context ->
                        summonHostile(context.getSource(), ModEntities.EVIL_SOUL_MASTER)))
                    .then(Commands.literal("abyssal_fiend").executes(context ->
                        summonHostile(context.getSource(), ModEntities.ABYSSAL_FIEND))))
                .then(Commands.literal("reset").executes(context ->
                    SoulStateManager.reset(context.getSource().getPlayerOrException(), false) ? 1 : 0))
                .then(ringCommand())
                .then(orbCommand())
                .then(beastCommand())
                .then(Commands.literal("awaken")
                    .executes(context -> awaken(context.getSource(), false))
                    .then(Commands.literal("false").executes(context -> awaken(context.getSource(), false)))
                    .then(Commands.literal("true").requires(source -> source.hasPermission(2))
                        .executes(context -> awaken(context.getSource(), true))))
                .then(Commands.literal("spiritpower").requires(source -> source.hasPermission(2))
                    .then(Commands.argument("amount", IntegerArgumentType.integer(0, PlayerSoulState.MAX_SPIRIT_POWER)).executes(context -> {
                        SoulStateManager.setSpiritPower(context.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(context, "amount"));
                        return 1;
                    })))
                .then(Commands.literal("core").requires(source -> source.hasPermission(2))
                    .then(Commands.argument("cores", IntegerArgumentType.integer(0, 3)).executes(context -> {
                        SoulStateManager.setSoulCores(context.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(context, "cores"));
                        return 1;
                    })))
                .then(Commands.literal("ascension").requires(source -> source.hasPermission(2))
                    .then(Commands.argument("amount", IntegerArgumentType.integer(1)).executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        int gained = SoulStateManager.grantAscensionEnergy(player, IntegerArgumentType.getInteger(context, "amount"));
                        int total = SoulStateManager.state(player).ascensionEnergy();
                        context.getSource().sendSuccess(() ->
                            Component.translatable("command.dragonking.ascension", gained, total), false);
                        return 1;
                    })))
                .then(Commands.literal("blacksmith").requires(source -> source.hasPermission(2))
                    .then(Commands.argument("rank", IntegerArgumentType.integer(1, BlacksmithRank.MAX_RANK)).executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        BlacksmithRank rank = BlacksmithRank.byLevel(IntegerArgumentType.getInteger(context, "rank"));
                        SoulStateManager.setBlacksmithRank(player, rank);
                        context.getSource().sendSuccess(() -> Component.translatable("command.dragonking.blacksmith",
                            Component.translatable(rank.key()), rank.requiredCount()), false);
                        return 1;
                    })))
                .then(Commands.literal("shrine").requires(source -> source.hasPermission(2))
                    .then(Commands.literal("awakening").executes(context ->
                        placeShrine(context.getSource(), ModWorldgen.AWAKENING_SHRINE, "awakening_shrine")))
                    .then(Commands.literal("altar").executes(context ->
                        placeShrine(context.getSource(), ModWorldgen.BEAST_ALTAR, "beast_altar"))))
                .then(boneCommand())
                .then(spiritCommand())
                .then(trialCommand())
                .then(storyCommand())
                .then(travelCommand())
                .then(Commands.literal("spear").requires(source -> source.hasPermission(2)).executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.GOLDEN_DRAGON_SPEAR));
                    context.getSource().sendSuccess(() -> Component.translatable("command.dragonking.spear"), false);
                    return 1;
                }))
                .then(Commands.literal("armor").requires(source -> source.hasPermission(2))
                    .then(Commands.argument("word", IntegerArgumentType.integer(0, 4)).executes(context -> {
                        int word = IntegerArgumentType.getInteger(context, "word");
                        SoulStateManager.setBattleArmorWord(context.getSource().getPlayerOrException(), word);
                        context.getSource().sendSuccess(() -> word == 0
                            ? Component.translatable("command.dragonking.armor_clear")
                            : Component.translatable("command.dragonking.armor_equip", BattleArmorHelper.setName(word)), false);
                        return 1;
                    })))
                .then(Commands.literal("rank").requires(source -> source.hasPermission(2))
                    .then(Commands.argument("rank", IntegerArgumentType.integer(1, SoulRealm.MAX_RANK)).executes(context -> {
                        SoulStateManager.setRank(context.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(context, "rank"));
                        return 1;
                    })))
                .then(Commands.literal("seal").requires(source -> source.hasPermission(2))
                    .then(Commands.argument("seals", IntegerArgumentType.integer(0, 18)).executes(context -> {
                        SoulStateManager.setSeals(context.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(context, "seals"));
                        return 1;
                    })))
                .then(Commands.literal("clearrings").requires(source -> source.hasPermission(2)).executes(context -> {
                    SoulStateManager.clearRings(context.getSource().getPlayerOrException());
                    context.getSource().sendSuccess(() -> Component.translatable("command.dragonking.rings_cleared"), false);
                    return 1;
                }))
                .then(Commands.literal("training")
                    .executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        SoulStateManager.setTraining(player, !SoulStateManager.state(player).trainingMode());
                        return 1;
                    })
                    .then(Commands.argument("enabled", BoolArgumentType.bool()).executes(context -> {
                        SoulStateManager.setTraining(context.getSource().getPlayerOrException(), BoolArgumentType.getBool(context, "enabled"));
                        return 1;
                    })))));
    }

    private static int summonHostile(CommandSourceStack source, EntityType<? extends BreachHostileEntity> type)
        throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (player.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
            source.sendFailure(Component.translatable("breach.dragonking.peaceful"));
            return 0;
        }
        BreachHostileEntity mob = AbyssalBreachManager.summonHostile(player, type);
        if (mob == null) {
            source.sendFailure(Component.translatable("command.dragonking.hostile_no_space"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.dragonking.hostile_spawned", mob.getDisplayName()), false);
        return 1;
    }

    private static int awaken(CommandSourceStack source, boolean force) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (SoulProgression.awakenEmpress(player, force)) return 1;
        source.sendFailure(Component.translatable(SoulStateManager.state(player).empressAwakened()
            ? "progression.dragonking.empress_already_awakened" : "progression.dragonking.empress_requirements"));
        return 0;
    }

    private static int placeShrine(CommandSourceStack source, ShrineFeature shrine, String name) {
        Vec3 ahead = Vec3.directionFromRotation(0, source.getRotation().y).scale(8);
        BlockPos location = BlockPos.containing(source.getPosition().add(ahead));
        Component label = Component.translatable("worldgen.dragonking." + name);
        if (!shrine.placeForCommand(source.getLevel(), location)) {
            source.sendFailure(Component.translatable("command.dragonking.shrine.terrain", label));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.dragonking.shrine.placed", label, location.getX(), location.getZ()), false);
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> storyCommand() {
        return Commands.literal("story")
            .executes(context -> {
                ModNetworking.openChronicle(context.getSource().getPlayerOrException());
                return 1;
            })
            .then(Commands.literal("start").executes(context ->
                TangWulinStoryManager.startStory(context.getSource().getPlayerOrException(), false) ? 1 : 0))
            .then(Commands.literal("reset").executes(context ->
                TangWulinStoryManager.startStory(context.getSource().getPlayerOrException(), true) ? 1 : 0))
            .then(Commands.literal("chapter").requires(source -> source.hasPermission(2))
                .then(Commands.argument("chapter", IntegerArgumentType.integer(1, 16)).executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    StoryChapter ch = StoryChapter.byNumber(IntegerArgumentType.getInteger(context, "chapter"));
                    PlayerSoulState state = SoulStateManager.state(player);
                    state.story().setActive(true);
                    state.story().setChapter(ch);
                    if (ch.number >= 4) state.story().unlockDonghai();
                    if (ch.number >= 7) state.story().unlockShrek();
                    if (ch.number >= 12) state.story().unlockNorthernFront();
                    TangWulinStoryManager.travelToLandmark(player, ch.landmark);
                    SoulProgression.syncPlayerFromStory(player);
                    ModNetworking.sendStoryState(player);
                    return 1;
                })));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> travelCommand() {
        var cmd = Commands.literal("travel");
        for (Landmark lm : Landmark.values()) {
            cmd.then(Commands.literal(lm.id).executes(context ->
                TangWulinStoryManager.travelToLandmark(context.getSource().getPlayerOrException(), lm) ? 1 : 0));
        }
        return cmd;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> spiritCommand() {
        var command = Commands.literal("spirit").executes(context ->
            SoulStateManager.cycleSpirit(context.getSource().getPlayerOrException()) ? 1 : 0);
        for (SpiritSoulKind kind : SpiritSoulKind.values()) {
            command.then(Commands.literal(kind.id()).executes(context ->
                SoulStateManager.summonSpirit(context.getSource().getPlayerOrException(), kind) ? 1 : 0));
        }
        return command;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> trialCommand() {
        return Commands.literal("trial")
            .then(Commands.literal("start").then(Commands.argument("tier",
                IntegerArgumentType.integer(1, com.dragonking.item.SpiritTrialTotemItem.Trial.values().length))
                .executes(context -> AscensionPlatformManager.start(context.getSource().getPlayerOrException(),
                    IntegerArgumentType.getInteger(context, "tier") - 1) ? 1 : 0)))
            .then(Commands.literal("stop").executes(context -> {
                if (AscensionPlatformManager.stop(context.getSource().getPlayerOrException(), false)) return 1;
                context.getSource().sendFailure(Component.translatable("trial.dragonking.inactive"));
                return 0;
            }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> boneCommand() {
        var command = Commands.literal("bone").requires(source -> source.hasPermission(2))
            .then(Commands.literal("clear").executes(context -> {
                SoulStateManager.clearBones(context.getSource().getPlayerOrException());
                context.getSource().sendSuccess(() -> Component.translatable("command.dragonking.bones_cleared"), false);
                return 1;
            }));
        for (SoulBoneType type : SoulBoneType.values()) {
            if (type == SoulBoneType.NONE) continue;
            command.then(Commands.literal(type.id).executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                if (!SoulStateManager.fuseBone(player, type)) {
                    context.getSource().sendFailure(Component.translatable("soul_bone.dragonking.already_fused",
                        Component.translatable(type.key)));
                    return 0;
                }
                return 1;
            }));
        }
        return command;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> ringCommand() {
        return Commands.literal("ring").requires(source -> source.hasPermission(2))
            .then(Commands.argument("slot", IntegerArgumentType.integer(1, RingSlot.COUNT))
                .then(Commands.argument("years", IntegerArgumentType.integer(1))
                    .executes(context -> setRing(context, false, false))
                    .then(tierArgument().executes(context -> setRing(context, true, false)).then(thunderArgument(true)))
                    .then(thunderArgument(false))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> thunderArgument(boolean explicitTier) {
        return Commands.literal("thunder").then(Commands.argument("affinity", BoolArgumentType.bool())
            .executes(context -> setRing(context, explicitTier, BoolArgumentType.getBool(context, "affinity"))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> orbCommand() {
        return Commands.literal("orb").requires(source -> source.hasPermission(2))
            .then(Commands.argument("years", IntegerArgumentType.integer(1)).executes(context -> spawnOrb(context, false))
                .then(tierArgument().executes(context -> spawnOrb(context, true))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> beastCommand() {
        return Commands.literal("beast").requires(source -> source.hasPermission(2))
            .then(Commands.argument("species", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(BEASTS.keySet(), builder))
                .executes(context -> spawnBeast(context, 0))
                .then(Commands.argument("years", IntegerArgumentType.integer(10, SpiritBeastEntity.MAX_AGE))
                    .executes(context -> spawnBeast(context, IntegerArgumentType.getInteger(context, "years")))));
    }

    private static int spawnBeast(CommandContext<CommandSourceStack> context, int years) throws CommandSyntaxException {
        String species = StringArgumentType.getString(context, "species");
        EntityType<? extends SpiritBeastEntity> type = BEASTS.get(species);
        if (type == null) throw UNKNOWN_BEAST.create(species);
        CommandSourceStack source = context.getSource();
        if (source.getLevel().getDifficulty() == Difficulty.PEACEFUL) {
            source.sendFailure(Component.translatable("trial.dragonking.peaceful"));
            return 0;
        }
        SpiritBeastEntity beast = BeastSummoning.summon(source.getLevel(), type, source.getPosition(),
            source.getRotation().y, 6, years);
        if (beast == null) {
            source.sendFailure(Component.translatable("command.dragonking.beast_no_space"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.dragonking.beast_spawned", beast.getDisplayName()), false);
        return 1;
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> tierArgument() {
        return Commands.argument("tier", StringArgumentType.word())
            .suggests((context, builder) -> SharedSuggestionProvider.suggest(TIERS, builder));
    }

    private static RingSlot commandRing(CommandContext<CommandSourceStack> context, boolean explicitTier, boolean thunder)
        throws CommandSyntaxException {
        int years = IntegerArgumentType.getInteger(context, "years");
        RingAgeTier tier = RingAgeTier.fromYears(years);
        if (explicitTier) {
            String id = StringArgumentType.getString(context, "tier");
            tier = RingAgeTier.byNameOrDefault(id);
            if (tier == RingAgeTier.NONE) throw UNKNOWN_TIER.create(id);
        }
        return new RingSlot(tier, years, "progression.dragonking.origin_command", thunder);
    }

    private static int setRing(CommandContext<CommandSourceStack> context, boolean explicitTier, boolean thunder)
        throws CommandSyntaxException {
        int slot = IntegerArgumentType.getInteger(context, "slot");
        RingSlot ring = commandRing(context, explicitTier, thunder);
        SoulStateManager.setRing(context.getSource().getPlayerOrException(), slot - 1, ring);
        context.getSource().sendSuccess(() -> Component.translatable("command.dragonking.ring_set", slot, ring.years()), false);
        return 1;
    }

    private static int spawnOrb(CommandContext<CommandSourceStack> context, boolean explicitTier) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        RingSlot ring = commandRing(context, explicitTier, false);
        Vec3 position = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(3)).add(0, .8, 0);
        if (SpiritRingOrbEntity.spawn(player.serverLevel(), position, ring) == null) return 0;
        context.getSource().sendSuccess(() -> Component.translatable("command.dragonking.orb_spawned", ring.years()), false);
        return 1;
    }

    private static int spawn(ServerPlayer player) {
        if (player.isSpectator() || !player.serverLevel().getEntitiesOfClass(DarkGoldConstructEntity.class,
            player.getBoundingBox().inflate(16)).isEmpty()) {
            player.displayClientMessage(Component.translatable("command.dragonking.dummy_limit"), true);
            return 0;
        }
        Vec3 facing = Vec3.directionFromRotation(0, player.getYRot());
        DarkGoldConstructEntity dummy = ModEntities.DARK_GOLD_CONSTRUCT.create(player.serverLevel());
        if (dummy == null) return 0;
        for (int distance = 4; distance >= 2; distance--) {
            Vec3 position = SoulStateManager.ground(player, player.position().add(facing.scale(distance)));
            dummy.moveTo(position.x, position.y, position.z, player.getYRot() + 180, 0);
            if (player.serverLevel().noCollision(dummy, dummy.getBoundingBox()) && player.serverLevel().addFreshEntity(dummy)) {
                player.displayClientMessage(Component.translatable("command.dragonking.dummy"), true);
                return 1;
            }
        }
        player.displayClientMessage(Component.translatable("command.dragonking.dummy_space"), true);
        return 0;
    }
}
