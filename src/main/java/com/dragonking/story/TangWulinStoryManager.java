package com.dragonking.story;

import com.dragonking.ModSounds;
import com.dragonking.combat.AbyssalBreachManager;
import com.dragonking.combat.AscensionPlatformManager;
import com.dragonking.combat.DragonGodTransformation;
import com.dragonking.combat.PlayerSoulState;
import com.dragonking.combat.SoulBoneSlot;
import com.dragonking.combat.SoulBoneType;
import com.dragonking.combat.SoulProgression;
import com.dragonking.combat.SoulScaleManager;
import com.dragonking.combat.SoulStateManager;
import com.dragonking.entity.AbyssalFiendEntity;
import com.dragonking.entity.DarkGoldConstructEntity;
import com.dragonking.entity.EvilSoulMasterEntity;
import com.dragonking.entity.ModEntities;
import com.dragonking.entity.StoryNpcEntity;
import com.dragonking.item.ModItems;
import com.dragonking.network.ModNetworking;
import com.dragonking.world.DouluoGeography;
import com.dragonking.world.DouluoGeography.Landmark;
import com.dragonking.world.DouluoWorldSavedState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public final class TangWulinStoryManager {
    public record DialogueChoice(String actionId, Component label) {}
    public record DialoguePayload(int npcEntityId, StoryNpcKind speaker, List<Component> lines, List<DialogueChoice> choices) {}

    private TangWulinStoryManager() {}

    public static void onPlayerJoin(ServerPlayer player) {
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        giveStarterChronicleIfMissing(player);
        if (player.serverLevel().getChunkSource().getGenerator() instanceof com.dragonking.world.DouluoChunkGenerator) {
            boolean firstPresetJoin = !story.active();
            if (firstPresetJoin) {
                state.resetFreshStoryProgression();
                giveItemIfNeeded(player, new ItemStack(Items.BREAD, 5));
                giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_BEAST_ROAST, 1));
                Vec3 spawn = Landmark.AOLAI_CITY.spawnPos();
                player.teleportTo(player.serverLevel(), spawn.x, spawn.y, spawn.z, Landmark.AOLAI_CITY.spawnYaw, 0f);
            }
            ensureZoneNpcs(player.serverLevel(), player.blockPosition());
            SoulScaleManager.syncPlayer(player, state);
            ModNetworking.sendStoryState(player);
            if (firstPresetJoin) sendIntroNarration(player, true);
            return;
        }
        SoulScaleManager.syncPlayer(player, state);
        ModNetworking.sendStoryState(player);
    }

    public static void tickPlayer(ServerPlayer player) {
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        ServerLevel level = player.serverLevel();
        if (DouluoGeography.isDouluoWorld(level) && player.tickCount % 60 == 0) {
            ensureZoneNpcs(level, player.blockPosition());
        }
        int food = player.getFoodData().getFoodLevel();
        float sat = player.getFoodData().getSaturationLevel();
        if (story.lastFoodLevel() >= 0 && (food > story.lastFoodLevel() || sat > story.lastSaturation() + 0.1f)) {
            onFoodConsumed(player);
        }
        story.recordFoodSnapshot(food, sat);
        tickTridentTrials(player, state, story);
        if (player.tickCount % 40 == 0 && story.active()) {
            evaluatePassiveMilestones(player, state, story);
            // Gear and rank can change outside story interactions.
            if (!currentGuidance(player, state).equals(story.lastSentGuidance)) {
                ModNetworking.sendStoryState(player);
            }
        }
    }

    private static void tickTridentTrials(ServerPlayer player, PlayerSoulState state, TangWulinStoryState story) {
        int trial = story.tridentTrial();
        if (!story.active() || story.chapter() != StoryChapter.CH13_SEA_GOD_TRIDENT || trial < 1 || trial >= 7
            || !player.isAlive() || !state.meditating() || !DouluoGeography.isDouluoWorld(player.serverLevel())
            || player.distanceToSqr(-340, 72, 0) > 24 * 24) {
            story.tridentMeditationTicks = 0;
            return;
        }
        if (++story.tridentMeditationTicks < 60) return;
        story.tridentMeditationTicks = 0;
        story.setTridentTrial(trial + 1);
        Component progress = trial + 1 == 7
            ? Component.translatable("story.dragonking.npc.long_yeyue.ch13_ready")
            : Component.translatable("story.dragonking.npc.long_yeyue.ch13_2", story.tridentTrial());
        player.displayClientMessage(progress, true);
        ModNetworking.sendStoryState(player);
    }

    public static void ensureZoneNpcs(ServerLevel level, BlockPos near) {
        if (!DouluoGeography.isDouluoWorld(level)) return;
        DouluoWorldSavedState saved = DouluoWorldSavedState.get(level);
        int activeChapter = resolveContextChapter(level, near);
        for (Landmark landmark : Landmark.values()) {
            double distSq = near.distToCenterSqr(landmark.centerX, landmark.centerY, landmark.centerZ);
            if (distSq > 160.0 * 160.0) continue;
            level.getChunk(landmark.centerX >> 4, landmark.centerZ >> 4);
            Vec3 lmPos = landmark.spawnPos();
            AABB sweepBox = new AABB(lmPos.x - 56, lmPos.y - 28, lmPos.z - 56, lmPos.x + 56, lmPos.y + 28, lmPos.z + 56);
            for (StoryNpcEntity present : level.getEntitiesOfClass(StoryNpcEntity.class, sweepBox, StoryNpcEntity::isAlive)) {
                StoryNpcKind pk = present.npcKind();
                if (!present.isTrialHostile() && !present.isCompanionActive()
                    && (!pk.isPresentForChapter(activeChapter)
                        || present.homePosition().distanceToSqr(pk.spawnPosForChapter(activeChapter)) > 1e-6)) {
                    present.discard();
                }
            }
            for (StoryNpcKind kind : StoryNpcKind.values()) {
                if (kind.transientBossOnly || !kind.isPresentForChapter(activeChapter)
                    || kind.landmarkForChapter(activeChapter) != landmark) continue;
                String zoneKey = "npc:" + kind.id + "@" + landmark.id;
                Vec3 home = kind.spawnPosForChapter(activeChapter);
                if (!level.areEntitiesLoaded(ChunkPos.asLong(BlockPos.containing(home)))) continue;
                AABB box = new AABB(home.x - 42, home.y - 24, home.z - 42, home.x + 42, home.y + 24, home.z + 42);
                List<StoryNpcEntity> existing = level.getEntitiesOfClass(StoryNpcEntity.class, box,
                    npc -> npc.npcKind() == kind && npc.isAlive());
                if (!existing.isEmpty() || !level.getEntitiesOfClass(StoryNpcEntity.class,
                    new AABB(near).inflate(96.0), n -> n.npcKind() == kind && n.isCompanionActive() && n.isAlive()).isEmpty()) {
                    if (!saved.isZoneNpcSpawned(zoneKey)) saved.markZoneNpcSpawned(zoneKey);
                    continue;
                }
                StoryNpcEntity npc = ModEntities.STORY_NPC.create(level);
                if (npc == null) continue;
                npc.moveTo(home.x, home.y, home.z, kind.yaw, 0f);
                npc.configureKind(kind, home);
                if (level.addFreshEntity(npc)) saved.markZoneNpcSpawned(zoneKey);
            }
        }
    }

    private static int resolveContextChapter(ServerLevel level, BlockPos near) {
        ServerPlayer nearest = null;
        double bestSq = Double.MAX_VALUE;
        for (ServerPlayer p : level.players()) {
            double d = p.blockPosition().distSqr(near);
            if (d < bestSq && d < 220.0 * 220.0) {
                bestSq = d;
                nearest = p;
            }
        }
        if (nearest == null) return 1;
        TangWulinStoryState s = SoulStateManager.state(nearest).story();
        return s.active() ? s.chapter().number : 1;
    }

    public static boolean startStory(ServerPlayer player, boolean freshLife) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        ServerLevel douluo = DouluoGeography.resolveDouluoLevel(server);
        if (douluo == null) {
            player.sendSystemMessage(Component.translatable("story.dragonking.no_dimension"));
            return false;
        }
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        if (freshLife) {
            state.resetFreshStoryProgression();
            giveItemIfNeeded(player, new ItemStack(Items.BREAD, 5));
        } else {
            story.setActive(true);
            story.unlockAolai();
            if (story.chapter() == StoryChapter.CH1_AOLAI_AWAKENING && story.forgeBaseline() == 0) {
                story.setForgeBaseline(state.forgedCount());
            }
        }
        giveStarterChronicleIfMissing(player);
        douluo.getChunk(0, 0);
        Vec3 spawn = Landmark.AOLAI_CITY.spawnPos();
        player.teleportTo(douluo, spawn.x, spawn.y, spawn.z, Landmark.AOLAI_CITY.spawnYaw, 0f);
        ensureZoneNpcs(douluo, BlockPos.containing(spawn));
        SoulProgression.syncPlayerFromStory(player);
        ModNetworking.sendState(player);
        ModNetworking.sendStoryState(player);
        sendIntroNarration(player, freshLife);
        return true;
    }

    public static boolean travelToLandmark(ServerPlayer player, Landmark landmark) {
        MinecraftServer server = player.getServer();
        if (server == null || landmark == null) return false;
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        if (!player.isCreative() && !story.isLandmarkUnlocked(landmark) && !state.trainingMode()) {
            player.displayClientMessage(Component.translatable("story.dragonking.landmark_locked",
                Component.translatable(landmark.translationKey()), landmark.unlockChapter), true);
            return false;
        }
        ServerLevel douluo = DouluoGeography.resolveDouluoLevel(server);
        if (douluo == null) return false;
        story.setActive(true);
        story.unlockLandmark(landmark);
        douluo.getChunk(landmark.centerX >> 4, landmark.centerZ >> 4);
        Vec3 dest = landmark.spawnPos();
        player.teleportTo(douluo, dest.x, dest.y, dest.z, landmark.spawnYaw, 0f);
        ensureZoneNpcs(douluo, BlockPos.containing(dest));
        douluo.playSound(null, BlockPos.containing(dest), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7f, 1.2f);
        SoulScaleManager.syncPlayer(player, state);
        ModNetworking.sendStoryState(player);
        player.displayClientMessage(Component.translatable("story.dragonking.traveled",
            Component.translatable(landmark.translationKey())), true);
        return true;
    }

    private static void sendIntroNarration(ServerPlayer player, boolean freshLife) {
        List<Component> lines = List.of(
            Component.translatable(freshLife ? "story.dragonking.intro.line1" : "story.dragonking.intro.keep1"),
            Component.translatable("story.dragonking.intro.line2"),
            Component.translatable("story.dragonking.intro.line3")
        );
        List<DialogueChoice> choices = List.of(
            new DialogueChoice("close", Component.translatable("story.dragonking.choice.start_journey"))
        );
        ModNetworking.sendStoryDialogue(player, new DialoguePayload(-1, StoryNpcKind.LANG_YUE, lines, choices));
    }

    public static void onFoodConsumed(ServerPlayer player) {
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        story.recordFoodSnapshot(player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel());
        if (!story.active()) return;
        if (story.chapter() == StoryChapter.CH1_AOLAI_AWAKENING && story.mealsEaten() < 5) {
            story.setMealsEaten(story.mealsEaten() + 1);
            if (story.mealsEaten() == 3) {
                player.sendSystemMessage(Component.translatable("story.dragonking.ch1.appetite_done"));
                player.playNotifySound(ModSounds.GOLDEN_DRAGON_ROAR, SoundSource.PLAYERS, 0.5f, 1.35f);
            }
            ModNetworking.sendStoryState(player);
            return;
        }
        if (story.hasFlag(TangWulinStoryState.FLAG_AWAKENED_SOUL) || state.bloodlineSeals() >= 1) {
            SoulStateManager.onBigAppetiteMeal(player, state);
        }
    }

    public static void onForgeCompleted(ServerPlayer player) {
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        if (!story.active()) return;
        giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 1));
        if (story.chapter() == StoryChapter.CH2_MANG_TIAN_APPRENTICE) {
            int done = Math.max(0, state.forgedCount() - story.forgeBaseline());
            if (done >= 3) {
                player.sendSystemMessage(Component.translatable("story.dragonking.ch2.forge_ready"));
            }
        }
        evaluatePassiveMilestones(player, state, story);
        ModNetworking.sendStoryState(player);
    }

    public static void onEnemyKilled(ServerPlayer player, LivingEntity killed) {
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        if (!story.active()) return;
        if (story.chapter() == StoryChapter.CH11_HAI_SHEN_CRISIS_EMPRESS && killed instanceof EvilSoulMasterEntity) {
            story.setEvilKills(story.evilKills() + 1);
            if (story.evilKills() == 2) {
                player.sendSystemMessage(Component.translatable("story.dragonking.ch11.return_yali"));
            }
            ModNetworking.sendStoryState(player);
        } else if (killed instanceof AbyssalFiendEntity) {
            if (story.chapter() == StoryChapter.CH12_BLOOD_GOD_ABYSS) {
                story.setAbyssKills(story.abyssKills() + 1);
                if (story.abyssKills() == 3) {
                    player.sendSystemMessage(Component.translatable("story.dragonking.ch12.report_cao"));
                }
            }
            grantMilitaryMerit(player, 25);
            ModNetworking.sendStoryState(player);
        }
    }

    public static void grantMilitaryMerit(ServerPlayer player, int amount) {
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        if (story.militaryRank() < 1) return;
        boolean promoted = story.awardMilitaryMerit(amount);
        player.displayClientMessage(Component.translatable("story.dragonking.military.merit_gain",
            amount, story.militaryMerit()), true);
        if (promoted) {
            player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE,
                SoundSource.PLAYERS, 0.9f, 1.35f);
            ModNetworking.sendMilestoneBanner(player, "story.dragonking.military.promoted_title",
                "story.dragonking.military." + story.militaryRank(), 0xff9e82);
        }
    }

    public static void onTrialVictory(ServerPlayer player) {
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        if (!story.active()) return;
        if (story.chapter() == StoryChapter.CH5_ASCENSION_FIRST_SEAL) {
            triggerFirstDragonSeal(player, state, story);
        }
        evaluatePassiveMilestones(player, state, story);
    }

    public static void onTrialBossVictory(ServerPlayer player, StoryNpcKind bossKind, StoryNpcEntity npc) {
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        if (bossKind == StoryNpcKind.XIE_XIE) {
            SoulProgression.awardXp(player, 60);
            giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 4));
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.XIE_XIE,
                List.of(Component.translatable("story.dragonking.xie_xie.win")),
                List.of(new DialogueChoice("close", Component.translatable("story.dragonking.choice.continue")))));
        } else if (bossKind == StoryNpcKind.WU_CHANGKONG) {
            if (!story.hasFlag(TangWulinStoryState.FLAG_DEFEATED_WU)) {
                story.addFlag(TangWulinStoryState.FLAG_DEFEATED_WU);
                SoulProgression.awardXp(player, 160);
                giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_ELIXIR, 2));
                giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 6));
                ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch4_title",
                    "story.dragonking.banner.ch4_sub", 0x9cecff);
            }
            if (story.chapter() == StoryChapter.CH4_DONGHAI_ZERO_CLASS) {
                story.setChapter(StoryChapter.CH5_ASCENSION_FIRST_SEAL);
                story.unlockDonghai();
                story.unlockLandmark(Landmark.STAR_DOU_FOREST);
                SoulProgression.syncPlayerFromStory(player);
                ModNetworking.sendStoryState(player);
            }
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.WU_CHANGKONG,
                List.of(
                    Component.translatable("story.dragonking.wu.win1"),
                    Component.translatable("story.dragonking.wu.win2")
                ),
                List.of(new DialogueChoice("close", Component.translatable("story.dragonking.choice.continue")))));
        } else if (bossKind == StoryNpcKind.YE_XINGLAN) {
            SoulProgression.awardXp(player, 120);
            giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 6));
            giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_BEAST_ROAST, 1));
            boolean atTianhai = story.chapter() == StoryChapter.CH6_TIANHAI_LEAGUE;
            if (atTianhai) {
                story.addFlag(TangWulinStoryState.FLAG_CH6_XINGLAN_WON);
                ModNetworking.sendStoryState(player);
            }
            Component line = atTianhai && !canGraduateChapter6(state)
                ? Component.translatable("story.dragonking.ye_xinglan.rank_hint", state.rank(), state.unlockedRings())
                : Component.translatable("story.dragonking.ye_xinglan.win");
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.YE_XINGLAN, List.of(line),
                List.of(new DialogueChoice("close", Component.translatable("story.dragonking.choice.continue")))));
        } else if (bossKind == StoryNpcKind.YUANEN_YEHUI) {
            SoulProgression.awardXp(player, 140);
            giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 8));
            giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_BEAST_ROAST, 2));
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.YUANEN_YEHUI,
                List.of(Component.translatable("story.dragonking.yuanen.win")),
                List.of(new DialogueChoice("close", Component.translatable("story.dragonking.choice.continue")))));
        } else if (bossKind == StoryNpcKind.MU_YE) {
            if (story.chapter().number >= StoryChapter.CH7_DEVIL_ISLAND_BODY_SECT.number) {
                story.addFlag(TangWulinStoryState.FLAG_DEFEATED_MU_YE);
            }
            SoulProgression.awardXp(player, 240);
            giveItemIfNeeded(player, new ItemStack(ModItems.WHALE_GLUE_MILLENNIUM, 2));
            giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_ELIXIR, 2));
            giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 8));
            List<DialogueChoice> ch = new ArrayList<>();
            if (story.chapter() == StoryChapter.CH7_DEVIL_ISLAND_BODY_SECT) {
                SoulProgression.awakenEmpress(player, true);
                SoulProgression.ensureStoryRankAndSeals(player, Math.max(state.rank(), 36), Math.max(state.bloodlineSeals(), 3));
                ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch7_title",
                    "story.dragonking.banner.ch7_sub", 0xffa64d);
                SoulProgression.syncPlayerFromStory(player);
                ModNetworking.sendStoryState(player);
                ch.add(new DialogueChoice("travel_ch7_arena", Component.translatable("story.dragonking.choice.to_xingluo_arena")));
                ch.add(new DialogueChoice("travel_ch8_lake", Component.translatable("story.dragonking.choice.to_sea_god_lake")));
            }
            ch.add(new DialogueChoice("close", Component.translatable("story.dragonking.choice.continue")));
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.MU_YE,
                List.of(
                    Component.translatable("story.dragonking.mu_ye.win1"),
                    Component.translatable("story.dragonking.mu_ye.win2")
                ), ch));
        } else if (bossKind == StoryNpcKind.QIANGU_DONGFENG) {
            story.addFlag(TangWulinStoryState.FLAG_DEFEATED_QIANGU);
            SoulProgression.awardXp(player, 320);
            giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_FORGED_TITANIUM, 2));
            giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 12));
            if (story.chapter() == StoryChapter.CH10_MING_DU_PAGODA_HQ) {
                ModNetworking.sendStoryState(player);
            }
            List<DialogueChoice> ch = List.of(new DialogueChoice("close", Component.translatable("story.dragonking.choice.continue")));
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.QIANGU_DONGFENG,
                List.of(Component.translatable("story.dragonking.qiangu_dongfeng.win")), ch));
        } else if (bossKind == StoryNpcKind.LONG_YUE) {
            story.addFlag(TangWulinStoryState.FLAG_DEFEATED_LONG_YUE);
            SoulProgression.awardXp(player, 300);
            giveItemIfNeeded(player, new ItemStack(ModItems.DRAGON_SEAL_CRYSTAL, 2));
            giveItemIfNeeded(player, new ItemStack(ModItems.FINE_GOLD, 2));
            giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 15));
            ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.long_yue_title",
                "story.dragonking.banner.long_yue_sub", 0xd49635);
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.LONG_YUE,
                List.of(Component.translatable("story.dragonking.long_yue.win")),
                List.of(new DialogueChoice("close", Component.translatable("story.dragonking.choice.continue")))));
        } else if (bossKind == StoryNpcKind.DRAGON_SOUL) {
            SoulProgression.awardXp(player, 320);
            giveItemIfNeeded(player, new ItemStack(ModItems.DRAGON_SEAL_CRYSTAL, 2));
            if (state.bone(SoulBoneSlot.TORSO) != SoulBoneType.MOUNTAIN_DRAGON_TORSO
                && !hasItem(player, ModItems.soulBone(SoulBoneType.MOUNTAIN_DRAGON_TORSO))) {
                giveItemIfNeeded(player, new ItemStack(ModItems.soulBone(SoulBoneType.MOUNTAIN_DRAGON_TORSO), 1));
            }
            ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.dragon_valley_title",
                "story.dragonking.banner.dragon_valley_sub", 0xe8a838);
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.DRAGON_SOUL,
                List.of(Component.translatable("story.dragonking.dragon_soul.win")),
                List.of(new DialogueChoice("close", Component.translatable("story.dragonking.choice.continue")))));
        } else if (bossKind == StoryNpcKind.JIANG_WUYUE) {
            story.addFlag(TangWulinStoryState.FLAG_DEFEATED_JIANG);
            SoulProgression.awardXp(player, 220);
            giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_ELIXIR, 2));
            giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 8));
            grantMilitaryMerit(player, 120);
            ModNetworking.sendStoryState(player);
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.JIANG_WUYUE,
                List.of(Component.translatable("story.dragonking.jiang_wuyue.win")),
                List.of(new DialogueChoice("close", Component.translatable("story.dragonking.choice.continue")))));
        } else if (bossKind == StoryNpcKind.HALUOSHA) {
            SoulProgression.awardXp(player, 280);
            giveItemIfNeeded(player, new ItemStack(ModItems.ABYSSAL_CRYSTAL, 2));
            giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 12));
            ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.haluosha_title",
                "story.dragonking.banner.haluosha_sub", 0x9c2848);
            ModNetworking.sendStoryState(player);
        } else if (bossKind == StoryNpcKind.A_RUHENG) {
            SoulProgression.awardXp(player, 240);
            giveItemIfNeeded(player, new ItemStack(ModItems.FINE_GOLD, 2));
            giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 8));
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.A_RUHENG,
                List.of(Component.translatable("story.dragonking.a_ruheng.win")),
                List.of(new DialogueChoice("close", Component.translatable("story.dragonking.choice.continue")))));
        } else if (bossKind == StoryNpcKind.DI_TIAN) {
            SoulProgression.awardXp(player, 420);
            SoulProgression.addSpiritPower(state, 150);
            giveItemIfNeeded(player, new ItemStack(ModItems.DRAGON_SEAL_CRYSTAL, 2));
            giveItemIfNeeded(player, new ItemStack(ModItems.LIFE_GOLD, 1));
            ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.di_tian_title",
                "story.dragonking.banner.di_tian_sub", 0x6468a6);
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.DI_TIAN,
                List.of(Component.translatable("story.dragonking.di_tian.win")),
                List.of(new DialogueChoice("close", Component.translatable("story.dragonking.choice.continue")))));
        } else if (bossKind == StoryNpcKind.DEMON_EMPRESS) {
            if (story.chapter().number < StoryChapter.CH14_FOUR_WORD_SILVER_SCALE.number
                || story.hasFlag(TangWulinStoryState.FLAG_CH15_OUTER_CLEARED)) return;
            story.addFlag(TangWulinStoryState.FLAG_CH15_OUTER_CLEARED);
            SoulProgression.awardXp(player, 360);
            giveItemIfNeeded(player, new ItemStack(ModItems.DRAGON_SEAL_CRYSTAL, 2));
            giveItemIfNeeded(player, new ItemStack(ModItems.LIVING_SOUL_ALLOY, 2));
            giveItemIfNeeded(player, new ItemStack(ModItems.LIFE_GOLD, 1));
            SoulProgression.ensureStoryRankAndSeals(player, Math.max(state.rank(), 96), Math.max(state.bloodlineSeals(), 17));
            ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.demon_empress_title",
                "story.dragonking.banner.demon_empress_sub", 0x7630d9);
            ModNetworking.sendStoryState(player);
        } else if (bossKind == StoryNpcKind.TANG_SAN_PROJECTION) {
            if (story.chapter() != StoryChapter.CH13_SEA_GOD_TRIDENT || story.tridentTrial() != 7) return;
            story.setTridentTrial(8);
            SoulProgression.awardXp(player, 320);
            ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.tang_san_8th_title",
                "story.dragonking.banner.tang_san_8th_sub", 0x45d6ff);
            ModNetworking.sendStoryState(player);
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.TANG_SAN_PROJECTION,
                List.of(Component.translatable("story.dragonking.tang_san.win")),
                List.of(
                    new DialogueChoice("ch13_claim_trident", Component.translatable("story.dragonking.choice.claim_trident")),
                    new DialogueChoice("close", Component.translatable("story.dragonking.choice.continue"))
                )));
        } else if (bossKind == StoryNpcKind.HOLY_GHOST_ENVOY) {
            story.setEvilKills(story.evilKills() + 2);
            SoulProgression.awardXp(player, 240);
            giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 10));
            ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.envoy_title",
                "story.dragonking.banner.envoy_sub", 0xe0284f);
            ModNetworking.sendStoryState(player);
        } else if (bossKind == StoryNpcKind.ABYSSAL_SOVEREIGN) {
            if (story.chapter() != StoryChapter.CH15_FINAL_DRAGON_DUEL
                || story.hasFlag(TangWulinStoryState.FLAG_ABYSSAL_SOVEREIGN_DEFEATED)) return;
            story.addFlag(TangWulinStoryState.FLAG_ABYSSAL_SOVEREIGN_DEFEATED);
            SoulProgression.awardXp(player, 320);
            giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 15));
            giveItemIfNeeded(player, new ItemStack(ModItems.ABYSSAL_CRYSTAL, 2));
            grantMilitaryMerit(player, 200);
            story.addFlag(TangWulinStoryState.FLAG_CH15_OUTER_CLEARED);
            SoulProgression.ensureStoryRankAndSeals(player, 96, 17);
            ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.abyss_title",
                "story.dragonking.banner.abyss_sub", 0xb55cff);
            ModNetworking.sendStoryState(player);
        } else if (bossKind == StoryNpcKind.GU_YUENA) {
            SoulProgression.awardXp(player, 500);
            SoulProgression.ensureStoryRankAndSeals(player, 99, 18);
            giveItemIfNeeded(player, new ItemStack(ModItems.DRAGON_SEAL_CRYSTAL, 2));
            giveItemIfNeeded(player, new ItemStack(ModItems.HEAVEN_FORGING_HAMMER, 1));
            if (!hasItem(player, ModItems.SILVER_DRAGON_SPEAR)) {
                giveItemIfNeeded(player, new ItemStack(ModItems.SILVER_DRAGON_SPEAR, 1));
            }
            story.setChapter(StoryChapter.EPILOGUE);
            story.unlockNorthernFront();
            ServerLevel lvl = player.serverLevel();
            for (int i = 0; i < 42; i++) {
                double a = i * (Math.PI * 2.0 / 42.0);
                lvl.sendParticles(ParticleTypes.SNOWFLAKE, player.getX() + Math.cos(a) * 3.0,
                    player.getY() + 0.8 + (i % 4) * 0.4, player.getZ() + Math.sin(a) * 3.0, 2, 0.2, 0.3, 0.2, 0.02);
            }
            ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.epilogue_title",
                "story.dragonking.banner.epilogue_sub", 0xffd966);
            SoulProgression.syncPlayerFromStory(player);
            ModNetworking.sendStoryState(player);
            ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), StoryNpcKind.GU_YUENA,
                List.of(
                    Component.translatable(story.promisedNaer()
                        ? "story.dragonking.gu_yuena.end_promised1" : "story.dragonking.gu_yuena.end1"),
                    Component.translatable("story.dragonking.gu_yuena.end2"),
                    Component.translatable("story.dragonking.gu_yuena.end3")
                ),
                List.of(
                    new DialogueChoice("epilogue_return_lake", Component.translatable("story.dragonking.choice.epilogue_lake")),
                    new DialogueChoice("close", Component.translatable("story.dragonking.choice.epilogue"))
                )));
        }
    }

    public static void onSealSuppressorConsumed(ServerPlayer player, boolean immortalHerb) {
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        if (!story.active()) return;
        if (immortalHerb) {
            if (story.chapter() == StoryChapter.CH9_ICE_FIRE_IMMORTAL_HERBS && atIceFireWell(player)) {
                advanceChapter9ToMingdu(player, state, story);
            } else if (story.chapter() == StoryChapter.CH9_ICE_FIRE_IMMORTAL_HERBS) {
                player.displayClientMessage(Component.translatable("story.dragonking.npc.long_yeyue.ch9_wait"), true);
            }
        } else {
            evaluatePassiveMilestones(player, state, story);
        }
    }

    private static boolean atIceFireWell(ServerPlayer player) {
        Landmark well = Landmark.ICE_FIRE_WELL;
        return DouluoGeography.isDouluoWorld(player.serverLevel())
            && player.distanceToSqr(well.centerX, well.centerY, well.centerZ) < 22.0 * 22.0;
    }

    private static void advanceChapter9ToMingdu(ServerPlayer player, PlayerSoulState state, TangWulinStoryState story) {
        story.addFlag(TangWulinStoryState.FLAG_ICE_FIRE_HERB);
        SoulStateManager.grantWellSpiritContract(player);
        giveItemIfNeeded(player, new ItemStack(ModItems.WHALE_GLUE_MILLENNIUM, 1));
        giveItemIfNeeded(player, new ItemStack(ModItems.LIFE_GOLD, 1));
        SoulProgression.awardXp(player, 260);
        SoulProgression.ensureStoryRankAndSeals(player, Math.max(state.rank(), 44), Math.max(state.bloodlineSeals(), 4));
        giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_ELIXIR, 2));
        story.unlockShrek();
        story.setChapter(StoryChapter.CH10_MING_DU_PAGODA_HQ);
        ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch9_title",
            "story.dragonking.banner.ch9_sub", 0xff7e4f);
        player.sendSystemMessage(Component.translatable("story.dragonking.ch9.to_mingdu"));
        SoulProgression.syncPlayerFromStory(player);
        ModNetworking.sendStoryState(player);
    }

    private static void evaluatePassiveMilestones(ServerPlayer player, PlayerSoulState state, TangWulinStoryState story) {
        if (story.chapter() == StoryChapter.CH5_ASCENSION_FIRST_SEAL && state.unlockedRings() >= 1 && state.bloodlineSeals() >= 1) {
            story.setChapter(StoryChapter.CH6_TIANHAI_LEAGUE);
            story.unlockLandmark(Landmark.SHREK_CITY);
            SoulProgression.syncPlayerFromStory(player);
            ModNetworking.sendStoryState(player);
        } else if (story.chapter() == StoryChapter.CH9_ICE_FIRE_IMMORTAL_HERBS && atIceFireWell(player)) {
            if (story.hasFlag(TangWulinStoryState.FLAG_ICE_FIRE_HERB)) {
                // Earlier saves may already have recorded herb consumption.
                advanceChapter9ToMingdu(player, state, story);
            } else if (!hasItem(player, ModItems.ICE_FIRE_IMMORTAL_HERB)
                && player.getInventory().add(new ItemStack(ModItems.ICE_FIRE_IMMORTAL_HERB))) {
                player.sendSystemMessage(Component.translatable("story.dragonking.ch9.well_discovered"));
            }
        }
    }

    private static boolean canGraduateChapter6(PlayerSoulState state) {
        return state.trainingMode() || (state.rank() >= 20 && state.unlockedRings() >= 2);
    }

    private static boolean canBreakFirstSeal(PlayerSoulState state) {
        return state.ascensionEnergy() > 0 || state.unlockedRings() >= 1 || state.trainingMode();
    }

    private static boolean canFormShrekSeven(TangWulinStoryState story, PlayerSoulState state, int equippedWord) {
        return state.trainingMode() || (equippedWord >= 1 && story.hasFlag(TangWulinStoryState.FLAG_ARMOR_CEREMONY));
    }

    private static boolean canReportToCao(TangWulinStoryState story, PlayerSoulState state) {
        return story.abyssKills() >= 3 && (story.militaryRank() >= 2 || state.trainingMode());
    }

    private static void graduateChapter6(ServerPlayer player, PlayerSoulState state, TangWulinStoryState story) {
        story.unlockShrek();
        story.setChapter(StoryChapter.CH7_DEVIL_ISLAND_BODY_SECT);
        SoulProgression.ensureStoryRankAndSeals(player, Math.max(state.rank(), 28), Math.max(state.bloodlineSeals(), 2));
        ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch6_title",
            "story.dragonking.banner.ch6_sub", 0x77e396);
        SoulProgression.syncPlayerFromStory(player);
        ModNetworking.sendStoryState(player);
    }

    private static void triggerFirstDragonSeal(ServerPlayer player, PlayerSoulState state, TangWulinStoryState story) {
        if (state.bloodlineSeals() < 1) {
            SoulProgression.ensureStoryRankAndSeals(player, Math.max(state.rank(), 15), 1);
            giveItemIfNeeded(player, new ItemStack(ModItems.DRAGON_SEAL_CRYSTAL, 1));
            giveItemIfNeeded(player, new ItemStack(ModItems.SPIRIT_RING_CORE, 1));
            story.unlockLandmark(Landmark.STAR_DOU_FOREST);
            player.serverLevel().playSound(null, player.blockPosition(), ModSounds.GOLDEN_DRAGON_ROAR, SoundSource.PLAYERS, 1f, 0.9f);
            ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch5_title",
                "story.dragonking.banner.ch5_sub", 0xffcf53);
            player.sendSystemMessage(Component.translatable("story.dragonking.ch5.seal_broken"));
        }
        if (story.chapter() == StoryChapter.CH5_ASCENSION_FIRST_SEAL) {
            story.setChapter(StoryChapter.CH6_TIANHAI_LEAGUE);
            story.unlockLandmark(Landmark.SHREK_CITY);
            SoulProgression.syncPlayerFromStory(player);
            ModNetworking.sendStoryState(player);
        }
    }

    public static void interactWithNpc(ServerPlayer player, StoryNpcEntity npc) {
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        if (!story.active()) {
            story.setActive(true);
            story.unlockAolai();
            ModNetworking.sendStoryState(player);
        }
        StoryNpcKind kind = npc.npcKind();
        if (story.chapter() == StoryChapter.CH7_DEVIL_ISLAND_BODY_SECT
            && story.hasFlag(TangWulinStoryState.FLAG_DEFEATED_MU_YE)
            && nearbyMentor(player, npc, StoryNpcKind.YUN_MING, StoryNpcKind.TANG_SECT_ELDER)) {
            story.unlockShrek();
            story.setChapter(StoryChapter.CH8_SHREK_SEVEN_MONSTERS);
            player.sendSystemMessage(Component.translatable("story.dragonking.ch7.advanced"));
            SoulProgression.syncPlayerFromStory(player);
            ModNetworking.sendStoryState(player);
        }
        List<Component> lines = new ArrayList<>();
        List<DialogueChoice> choices = new ArrayList<>();
        buildDialogue(player, state, story, npc.getId(), kind, lines, choices);
        if (npc.supportsCompanion() && story.chapter().number >= 4 && choices.size() < 4) {
            if (npc.isCompanionOf(player)) {
                choices.add(new DialogueChoice("npc_stay", Component.translatable("story.dragonking.choice.companion_stay")));
            } else if (!npc.isCompanionActive()) {
                choices.add(new DialogueChoice("npc_follow", Component.translatable("story.dragonking.choice.companion_follow")));
            }
        }
        if (choices.isEmpty()) choices.add(new DialogueChoice("close", Component.translatable("story.dragonking.choice.close")));
        ModNetworking.sendStoryDialogue(player, new DialoguePayload(npc.getId(), kind, lines, choices));
    }

    private static void buildDialogue(ServerPlayer player, PlayerSoulState state, TangWulinStoryState story,
                                      int npcId, StoryNpcKind kind, List<Component> lines, List<DialogueChoice> choices) {
        StoryChapter ch = story.chapter();
        switch (kind) {
            case TANG_ZIRAN -> {
                if (ch == StoryChapter.CH1_AOLAI_AWAKENING) {
                    lines.add(Component.translatable("story.dragonking.npc.tang_ziran.ch1_1"));
                    lines.add(Component.translatable("story.dragonking.npc.tang_ziran.ch1_2"));
                    story.addFlag(TangWulinStoryState.FLAG_TALKED_PARENTS);
                } else if (ch == StoryChapter.CH3_NAER_PROMISE) {
                    if (story.hasFlag(TangWulinStoryState.FLAG_MET_NAER)) {
                        lines.add(Component.translatable("story.dragonking.npc.tang_ziran.ch3_1"));
                        lines.add(Component.translatable("story.dragonking.npc.tang_ziran.ch3_2"));
                        choices.add(new DialogueChoice("ch3_depart_donghai", Component.translatable("story.dragonking.choice.depart_donghai")));
                    } else {
                        lines.add(Component.translatable("story.dragonking.obj.ch3_naer"));
                    }
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.tang_ziran.later"));
                }
            }
            case LANG_YUE -> {
                if (ch == StoryChapter.CH1_AOLAI_AWAKENING) {
                    lines.add(Component.translatable("story.dragonking.npc.lang_yue.ch1_1"));
                    if (story.mealsEaten() < 3) {
                        lines.add(Component.translatable("story.dragonking.npc.lang_yue.ch1_eat", story.mealsEaten()));
                        choices.add(new DialogueChoice("ch1_eat_breakfast", Component.translatable("story.dragonking.choice.eat_breakfast")));
                    } else {
                        lines.add(Component.translatable("story.dragonking.npc.lang_yue.ch1_done"));
                    }
                    story.addFlag(TangWulinStoryState.FLAG_TALKED_PARENTS);
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.lang_yue.later"));
                    choices.add(new DialogueChoice("buy_roast_meal", Component.translatable("story.dragonking.choice.buy_roast")));
                }
            }
            case LIN_XIMENG -> {
                if (ch == StoryChapter.CH1_AOLAI_AWAKENING) {
                    lines.add(Component.translatable("story.dragonking.npc.lin_ximeng.ch1_1"));
                    lines.add(Component.translatable("story.dragonking.npc.lin_ximeng.ch1_2"));
                    if (story.mealsEaten() >= 3) {
                        choices.add(new DialogueChoice("ch1_awaken_soul", Component.translatable("story.dragonking.choice.awaken_soul")));
                    } else {
                        lines.add(Component.translatable("story.dragonking.obj.ch1_eat"));
                    }
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.lin_ximeng.later"));
                }
            }
            case MANG_TIAN -> {
                if (ch == StoryChapter.CH2_MANG_TIAN_APPRENTICE) {
                    int forged = Math.max(0, state.forgedCount() - story.forgeBaseline());
                    if (!story.hasFlag(TangWulinStoryState.FLAG_MET_MANG_TIAN)) {
                        lines.add(Component.translatable("story.dragonking.npc.mang_tian.ch2_intro1"));
                        lines.add(Component.translatable("story.dragonking.npc.mang_tian.ch2_intro2"));
                        choices.add(new DialogueChoice("ch2_take_apprentice", Component.translatable("story.dragonking.choice.apprentice")));
                    } else if (forged < 3) {
                        lines.add(Component.translatable("story.dragonking.npc.mang_tian.ch2_progress", forged));
                    } else {
                        lines.add(Component.translatable("story.dragonking.npc.mang_tian.ch2_done1"));
                        lines.add(Component.translatable("story.dragonking.npc.mang_tian.ch2_done2"));
                        choices.add(new DialogueChoice("ch2_finish", Component.translatable("story.dragonking.choice.ch2_finish")));
                    }
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.mang_tian.later"));
                    choices.add(new DialogueChoice("buy_forge_ore", Component.translatable("story.dragonking.choice.buy_ore")));
                }
            }
            case CHILD_NAER -> {
                if (ch == StoryChapter.CH3_NAER_PROMISE) {
                    lines.add(Component.translatable("story.dragonking.npc.child_naer.line1"));
                    lines.add(Component.translatable("story.dragonking.npc.child_naer.line2"));
                    if (!story.hasFlag(TangWulinStoryState.FLAG_MET_NAER)) {
                        choices.add(new DialogueChoice("ch3_promise_naer", Component.translatable("story.dragonking.choice.promise_naer")));
                        choices.add(new DialogueChoice("ch3_comfort_naer", Component.translatable("story.dragonking.choice.comfort_naer")));
                    }
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.child_naer.later"));
                }
            }
            case XIE_XIE -> {
                story.addFlag(TangWulinStoryState.FLAG_MET_XIE_XIE);
                lines.add(Component.translatable(ch.number <= 6
                    ? "story.dragonking.npc.xie_xie.zero1" : "story.dragonking.npc.xie_xie.later"));
                choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.spar_xie")));
            }
            case GU_YUE -> {
                story.addFlag(TangWulinStoryState.FLAG_MET_GU_YUE);
                lines.add(Component.translatable(ch.number <= 6
                    ? "story.dragonking.npc.gu_yue.zero1" : "story.dragonking.npc.gu_yue.later"));
                lines.add(Component.translatable("story.dragonking.npc.gu_yue.zero2"));
                if (state.silverResonance()) {
                    choices.add(new DialogueChoice("dual_dragon_fusion", Component.translatable("story.dragonking.choice.dual_fusion")));
                }
            }
            case WU_CHANGKONG -> {
                if (ch == StoryChapter.CH4_DONGHAI_ZERO_CLASS) {
                    lines.add(Component.translatable("story.dragonking.npc.wu_changkong.exam1"));
                    lines.add(Component.translatable("story.dragonking.npc.wu_changkong.exam2"));
                    choices.add(new DialogueChoice("wu_start_trial", Component.translatable("story.dragonking.choice.wu_trial")));
                } else if (ch == StoryChapter.CH6_TIANHAI_LEAGUE) {
                    lines.add(Component.translatable("story.dragonking.npc.wu_changkong.ch6_check", state.rank(), state.unlockedRings()));
                    if (canGraduateChapter6(state)) {
                        choices.add(new DialogueChoice("ch6_graduate_shrek", Component.translatable("story.dragonking.choice.to_shrek")));
                    } else {
                        choices.add(new DialogueChoice("ch6_spawn_sparring", Component.translatable("story.dragonking.choice.zero_spar")));
                    }
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.wu_changkong.later"));
                    if (ch.number >= 4) {
                        choices.add(new DialogueChoice("wu_start_trial", Component.translatable("story.dragonking.choice.wu_rematch")));
                    }
                }
                choices.add(new DialogueChoice("take_soul_train", Component.translatable("story.dragonking.choice.soul_train")));
            }
            case YE_XINGLAN -> {
                if (ch == StoryChapter.CH6_TIANHAI_LEAGUE) {
                    lines.add(Component.translatable("story.dragonking.npc.ye_xinglan.ch6_1"));
                    lines.add(Component.translatable("story.dragonking.npc.ye_xinglan.ch6_2"));
                    choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.spar_xinglan")));
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.ye_xinglan.later"));
                    choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.spar_xinglan")));
                }
            }
            case PAGODA_MASTER -> {
                story.addFlag(TangWulinStoryState.FLAG_VISITED_PAGODA);
                lines.add(Component.translatable("story.dragonking.npc.pagoda_master.line1"));
                choices.add(new DialogueChoice("start_ascension_1", Component.translatable("story.dragonking.choice.ascension_1")));
                choices.add(new DialogueChoice("start_ascension_riot", Component.translatable("story.dragonking.choice.ascension_riot")));
                if (ch == StoryChapter.CH5_ASCENSION_FIRST_SEAL
                    && canBreakFirstSeal(state)) {
                    choices.add(new DialogueChoice("ch5_break_first_seal", Component.translatable("story.dragonking.choice.break_first_seal")));
                }
            }
            case MU_CHEN, MU_XI -> {
                story.addFlag(TangWulinStoryState.FLAG_VISITED_FORGE_GUILD);
                lines.add(Component.translatable("story.dragonking.npc." + kind.id + ".line1"));
                if (kind == StoryNpcKind.MU_CHEN) {
                    if (ch.number >= 5 && ch.number <= 10) {
                        choices.add(new DialogueChoice("mu_chen_support", Component.translatable("story.dragonking.choice.forge_gift")));
                    }
                    choices.add(new DialogueChoice("buy_forge_ore", Component.translatable("story.dragonking.choice.buy_ore")));
                }
            }
            case MU_YE -> {
                if (!story.hasFlag(TangWulinStoryState.FLAG_DEFEATED_MU_YE)) {
                    lines.add(Component.translatable("story.dragonking.npc.mu_ye.ch7_1"));
                    lines.add(Component.translatable("story.dragonking.npc.mu_ye.ch7_2"));
                    choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.mu_ye_trial")));
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.mu_ye.later"));
                    choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.mu_ye_rematch")));
                }
            }
            case TEEN_NAER -> {
                lines.add(Component.translatable("story.dragonking.npc.teen_naer.line1"));
                lines.add(Component.translatable("story.dragonking.npc.teen_naer.line2"));
                if (state.silverResonance()) {
                    choices.add(new DialogueChoice("dual_dragon_fusion", Component.translatable("story.dragonking.choice.dual_fusion")));
                }
            }
            case ZHEN_HUA -> {
                lines.add(Component.translatable("story.dragonking.npc.zhen_hua.line1"));
                lines.add(Component.translatable("story.dragonking.npc.zhen_hua.line2"));
                if (!story.hasFlag(TangWulinStoryState.FLAG_ZHEN_HUA_BLESSED)) {
                    choices.add(new DialogueChoice("zhen_hua_gift", Component.translatable("story.dragonking.choice.zhen_hua_gift")));
                }
                choices.add(new DialogueChoice("buy_life_gold", Component.translatable("story.dragonking.choice.buy_life_gold")));
            }
            case DI_TIAN -> {
                lines.add(Component.translatable("story.dragonking.npc.di_tian.line1"));
                lines.add(Component.translatable("story.dragonking.npc.di_tian.line2"));
                choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.di_tian_trial")));
            }
            case DRAGON_SOUL -> {
                lines.add(Component.translatable("story.dragonking.npc.dragon_soul.line1"));
                lines.add(Component.translatable("story.dragonking.npc.dragon_soul.line2"));
                choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.dragon_soul_trial")));
            }
            case A_RUHENG -> {
                lines.add(Component.translatable("story.dragonking.npc.a_ruheng.line1"));
                choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.spar_a_ruheng")));
            }
            case ZHANG_HUANYUN -> {
                lines.add(Component.translatable("story.dragonking.npc.zhang_huanyun.line1"));
                if (ch == StoryChapter.CH12_BLOOD_GOD_ABYSS && story.hasFlag(TangWulinStoryState.FLAG_ENLISTED)) {
                    choices.add(new DialogueChoice("ch12_spawn_abyss", Component.translatable("story.dragonking.choice.repel_abyss")));
                }
                choices.add(new DialogueChoice("army_redeem_mecha", Component.translatable("story.dragonking.choice.redeem_red_mecha")));
            }
            case XU_LIZHI -> {
                lines.add(Component.translatable("story.dragonking.npc.xu_lizhi.line1"));
                choices.add(new DialogueChoice("buy_roast_meal", Component.translatable("story.dragonking.choice.buy_baozi")));
            }
            case CAI_LAO -> {
                story.addFlag(TangWulinStoryState.FLAG_MET_SHREK);
                if (ch == StoryChapter.CH11_HAI_SHEN_CRISIS_EMPRESS && story.evilKills() < 2) {
                    lines.add(Component.translatable("story.dragonking.npc.cai_lao.ch11_alert"));
                    choices.add(new DialogueChoice("ch11_spawn_evil", Component.translatable("story.dragonking.choice.defend_shrek")));
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.cai_lao.line1"));
                }
            }
            case YUANEN_YEHUI -> {
                lines.add(Component.translatable("story.dragonking.npc.yuanen_yehui.line1"));
                choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.spar_yuanen")));
            }
            case LE_ZHENGYU -> lines.add(Component.translatable("story.dragonking.npc.le_zhengyu.line1"));
            case TANG_SECT_ELDER -> {
                story.addFlag(TangWulinStoryState.FLAG_VISITED_TANG_SECT);
                lines.add(Component.translatable("story.dragonking.npc.tang_sect_elder.line1"));
                if (ch == StoryChapter.CH8_SHREK_SEVEN_MONSTERS || ch == StoryChapter.CH10_MING_DU_PAGODA_HQ) {
                    choices.add(new DialogueChoice("ch8_armor_supply", Component.translatable("story.dragonking.choice.armor_supply")));
                }
                choices.add(new DialogueChoice("enter_battlenet", Component.translatable("story.dragonking.choice.battlenet")));
                choices.add(new DialogueChoice("buy_ring_core", Component.translatable("story.dragonking.choice.buy_core")));
            }
            case YUN_MING -> {
                lines.add(Component.translatable(ch == StoryChapter.CH11_HAI_SHEN_CRISIS_EMPRESS
                    ? "story.dragonking.npc.yun_ming.ch11_line1" : "story.dragonking.npc.yun_ming.line1"));
                if (ch == StoryChapter.CH8_SHREK_SEVEN_MONSTERS
                    && canFormShrekSeven(story, state, state.effectiveSetWord(player))) {
                    choices.add(new DialogueChoice("ch8_form_seven", Component.translatable("story.dragonking.choice.yun_ming_bless")));
                }
            }
            case LONG_YEYUE -> {
                if (ch == StoryChapter.CH8_SHREK_SEVEN_MONSTERS) {
                    lines.add(Component.translatable("story.dragonking.npc.long_yeyue.ch8_1"));
                    lines.add(Component.translatable("story.dragonking.npc.long_yeyue.ch8_2"));
                    if (story.hasFlag(TangWulinStoryState.FLAG_ARMOR_CEREMONY) || state.trainingMode()) {
                        choices.add(new DialogueChoice("ch8_form_seven", Component.translatable("story.dragonking.choice.form_seven")));
                    }
                } else if (ch == StoryChapter.CH9_ICE_FIRE_IMMORTAL_HERBS) {
                    lines.add(Component.translatable("story.dragonking.npc.long_yeyue.ch9_wait"));
                } else if (ch == StoryChapter.CH13_SEA_GOD_TRIDENT) {
                    int trial = story.tridentTrial();
                    lines.add(Component.translatable("story.dragonking.npc.long_yeyue.ch13_1"));
                    if (trial >= 8) {
                        choices.add(new DialogueChoice("ch13_claim_trident", Component.translatable("story.dragonking.choice.claim_trident")));
                    } else if (trial == 0) {
                        choices.add(new DialogueChoice("ch13_begin_trials", Component.translatable("story.dragonking.choice.begin_trials")));
                    } else if (trial < 7) {
                        lines.add(Component.translatable("story.dragonking.npc.long_yeyue.ch13_2", trial));
                    } else if (trial == 7) {
                        lines.add(Component.translatable("story.dragonking.npc.long_yeyue.ch13_ready"));
                    }
                } else if (ch == StoryChapter.EPILOGUE) {
                    lines.add(Component.translatable("story.dragonking.npc.long_yeyue.epilogue"));
                    choices.add(new DialogueChoice("ch15_rematch_rift", Component.translatable("story.dragonking.choice.to_north_rift")));
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.long_yeyue.later"));
                }
            }
            case LENG_YAOZHU -> {
                if (ch == StoryChapter.CH10_MING_DU_PAGODA_HQ && story.hasFlag(TangWulinStoryState.FLAG_DEFEATED_QIANGU)) {
                    lines.add(Component.translatable("story.dragonking.banner.ch10_sub"));
                    choices.add(new DialogueChoice("leng_support", Component.translatable("story.dragonking.choice.to_shrek_crisis")));
                } else if (ch == StoryChapter.CH10_MING_DU_PAGODA_HQ) {
                    lines.add(Component.translatable("story.dragonking.npc.leng_yaozhu.ch10_1"));
                    lines.add(Component.translatable("story.dragonking.npc.leng_yaozhu.ch10_2"));
                    choices.add(new DialogueChoice("leng_support", Component.translatable("story.dragonking.choice.leng_support")));
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.leng_yaozhu.later"));
                }
            }
            case QIANGU_DONGFENG -> {
                if (ch == StoryChapter.CH10_MING_DU_PAGODA_HQ && story.hasFlag(TangWulinStoryState.FLAG_DEFEATED_QIANGU)) {
                    lines.add(Component.translatable("story.dragonking.qiangu_dongfeng.win"));
                } else if (ch == StoryChapter.CH10_MING_DU_PAGODA_HQ) {
                    lines.add(Component.translatable("story.dragonking.npc.qiangu_dongfeng.ch10_1"));
                    lines.add(Component.translatable("story.dragonking.npc.qiangu_dongfeng.ch10_2"));
                    choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.challenge_qiangu")));
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.qiangu_dongfeng.later"));
                    if (ch.number >= 10) {
                        choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.rematch_qiangu")));
                    }
                }
            }
            case YALI -> {
                if (ch == StoryChapter.CH8_SHREK_SEVEN_MONSTERS) {
                    lines.add(Component.translatable("story.dragonking.npc.yali.ch8_line1"));
                    if (!story.hasFlag(TangWulinStoryState.FLAG_ARMOR_CEREMONY)) {
                        choices.add(new DialogueChoice("ch8_sea_god_date", Component.translatable("story.dragonking.choice.sea_god_date")));
                    }
                    if (canFormShrekSeven(story, state, state.effectiveSetWord(player))) {
                        choices.add(new DialogueChoice("ch8_form_seven", Component.translatable("story.dragonking.choice.hai_shen_yuan")));
                    }
                } else if (ch == StoryChapter.CH11_HAI_SHEN_CRISIS_EMPRESS) {
                    if (story.evilKills() >= 2) {
                        lines.add(Component.translatable("story.dragonking.npc.yali.ch11_after1"));
                        lines.add(Component.translatable("story.dragonking.npc.yali.ch11_after2"));
                        choices.add(new DialogueChoice("ch11_vow_empress", Component.translatable("story.dragonking.choice.vow_rebuild")));
                    } else {
                        lines.add(Component.translatable("story.dragonking.npc.yali.ch11_wait", story.evilKills()));
                    }
                } else if (ch == StoryChapter.CH14_FOUR_WORD_SILVER_SCALE) {
                    lines.add(Component.translatable("story.dragonking.npc.yali.ch14_line1"));
                    lines.add(Component.translatable("story.dragonking.npc.yali.ch14_line2"));
                    choices.add(new DialogueChoice("ch14_armor_gift", Component.translatable("story.dragonking.choice.word4_gift")));
                    if (!story.hasFlag(TangWulinStoryState.FLAG_CH15_OUTER_CLEARED)) {
                        choices.add(new DialogueChoice("ch14_spawn_demon_empress", Component.translatable("story.dragonking.choice.demon_empress")));
                    }
                    choices.add(new DialogueChoice("ch14_resonance", Component.translatable("story.dragonking.choice.silver_scale")));
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.yali.later"));
                }
            }
            case LONG_YUE -> {
                if (!story.hasFlag(TangWulinStoryState.FLAG_DEFEATED_LONG_YUE)) {
                    lines.add(Component.translatable("story.dragonking.npc.long_yue.line1"));
                    lines.add(Component.translatable("story.dragonking.npc.long_yue.line2"));
                    choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.duel_long_yue")));
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.long_yue.later"));
                    choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.duel_long_yue")));
                }
            }
            case LONG_YUXUE -> {
                if (!story.hasFlag(TangWulinStoryState.FLAG_ENLISTED)) {
                    lines.add(Component.translatable("story.dragonking.npc.long_yuxue.enlist1"));
                    lines.add(Component.translatable("story.dragonking.npc.long_yuxue.enlist2"));
                    choices.add(new DialogueChoice("army_enlist", Component.translatable("story.dragonking.choice.enlist_army")));
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.long_yuxue.status",
                        Component.translatable("story.dragonking.military." + story.militaryRank()), story.militaryMerit()));
                    choices.add(new DialogueChoice("army_patrol", Component.translatable("story.dragonking.choice.army_patrol")));
                    choices.add(new DialogueChoice("army_redeem_mecha", Component.translatable("story.dragonking.choice.redeem_red_mecha")));
                }
                choices.add(new DialogueChoice("enter_battlenet", Component.translatable("story.dragonking.choice.battlenet")));
            }
            case JIANG_WUYUE -> {
                lines.add(Component.translatable(story.hasFlag(TangWulinStoryState.FLAG_DEFEATED_JIANG)
                    ? "story.dragonking.npc.jiang_wuyue.later" : "story.dragonking.npc.jiang_wuyue.line1"));
                choices.add(new DialogueChoice("npc_start_trial", Component.translatable("story.dragonking.choice.duel_jiang")));
            }
            case ZANG_XIN -> {
                if (ch == StoryChapter.CH9_ICE_FIRE_IMMORTAL_HERBS) {
                    lines.add(Component.translatable("story.dragonking.npc.zang_xin.ch9"));
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.zang_xin.line1"));
                    choices.add(new DialogueChoice("enter_battlenet", Component.translatable("story.dragonking.choice.battlenet")));
                    choices.add(new DialogueChoice("buy_ring_core", Component.translatable("story.dragonking.choice.buy_core")));
                }
            }
            case XU_XIAOYAN -> lines.add(Component.translatable("story.dragonking.npc.xu_xiaoyan.line1"));
            case TANG_SAN_PROJECTION -> {
                if (ch == StoryChapter.CH13_SEA_GOD_TRIDENT) {
                    lines.add(Component.translatable("story.dragonking.npc.tang_san.ch13_1"));
                    lines.add(Component.translatable("story.dragonking.npc.tang_san.ch13_2", story.tridentTrial()));
                    if (story.tridentTrial() == 0) {
                        choices.add(new DialogueChoice("ch13_begin_trials", Component.translatable("story.dragonking.choice.begin_trials")));
                    }
                    if (story.tridentTrial() == 7) {
                        choices.add(new DialogueChoice("ch13_nine_trials_test", Component.translatable("story.dragonking.choice.nine_trials_test")));
                    }
                    if (story.tridentTrial() >= 8) {
                        choices.add(new DialogueChoice("ch13_claim_trident", Component.translatable("story.dragonking.choice.claim_trident")));
                    }
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.tang_san.later"));
                }
            }
            case TANG_HAO_AYIN -> {
                lines.add(Component.translatable("story.dragonking.npc.tang_hao_ayin.line1"));
                lines.add(Component.translatable("story.dragonking.npc.tang_hao_ayin.line2"));
                choices.add(new DialogueChoice("tang_hao_bless", Component.translatable("story.dragonking.choice.eternal_tree_bless")));
            }
            case CAO_DEZHI -> {
                story.addFlag(TangWulinStoryState.FLAG_BLOOD_GOD_REPORTED);
                if (ch == StoryChapter.CH12_BLOOD_GOD_ABYSS && canReportToCao(story, state)) {
                    lines.add(Component.translatable("story.dragonking.npc.cao_dezhi.done"));
                    choices.add(new DialogueChoice("ch12_advance_13", Component.translatable("story.dragonking.choice.return_lake")));
                } else if (ch == StoryChapter.CH12_BLOOD_GOD_ABYSS) {
                    lines.add(Component.translatable("story.dragonking.npc.cao_dezhi.need_merit",
                        story.abyssKills(), story.militaryMerit()));
                } else {
                    lines.add(Component.translatable("story.dragonking.npc.cao_dezhi.line1"));
                }
            }
            case XUE_YI -> {
                lines.add(Component.translatable("story.dragonking.npc.xue_yi.line1"));
                if (ch == StoryChapter.CH12_BLOOD_GOD_ABYSS && story.hasFlag(TangWulinStoryState.FLAG_ENLISTED)) {
                    choices.add(new DialogueChoice("ch12_spawn_abyss", Component.translatable("story.dragonking.choice.repel_abyss")));
                }
            }
            case GU_YUENA -> {
                if (ch.number < 14) {
                    lines.add(Component.translatable("story.dragonking.npc.gu_yuena.early"));
                } else if (ch == StoryChapter.CH14_FOUR_WORD_SILVER_SCALE) {
                    lines.add(Component.translatable("story.dragonking.npc.gu_yuena.ch14_1"));
                    lines.add(Component.translatable("story.dragonking.npc.gu_yuena.ch14_2"));
                    choices.add(new DialogueChoice("ch14_resonance", Component.translatable("story.dragonking.choice.silver_scale")));
                } else if (ch == StoryChapter.CH15_FINAL_DRAGON_DUEL) {
                    if (!story.hasFlag(TangWulinStoryState.FLAG_ABYSSAL_SOVEREIGN_DEFEATED)) {
                        lines.add(Component.translatable("story.dragonking.npc.gu_yuena.ch15_outer1"));
                        lines.add(Component.translatable("story.dragonking.npc.gu_yuena.ch15_outer2"));
                        choices.add(new DialogueChoice("ch15_outer_siege", Component.translatable("story.dragonking.choice.ch15_outer")));
                    } else {
                        lines.add(Component.translatable(story.promisedNaer()
                            ? "story.dragonking.npc.gu_yuena.duel_promised" : "story.dragonking.npc.gu_yuena.duel1"));
                        lines.add(Component.translatable("story.dragonking.npc.gu_yuena.duel2"));
                        choices.add(new DialogueChoice("gu_yuena_start_duel", Component.translatable("story.dragonking.choice.duel_gu_yuena")));
                    }
                } else {
                    lines.add(Component.translatable("story.dragonking.gu_yuena.end3"));
                    choices.add(new DialogueChoice("gu_yuena_start_duel", Component.translatable("story.dragonking.choice.duel_rematch")));
                }
            }
            default -> lines.add(Component.translatable("story.dragonking.npc.gu_yuena.early"));
        }
        ModNetworking.sendStoryState(player);
    }

    public static void handleDialogueChoice(ServerPlayer player, int npcEntityId, String actionId) {
        if ("close".equals(actionId)) return;
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        ServerLevel level = player.serverLevel();
        StoryNpcEntity npc = npcEntityId >= 0 && level.getEntity(npcEntityId) instanceof StoryNpcEntity s ? s : null;

        switch (actionId) {
            case "ch1_eat_breakfast" -> {
                if (story.chapter() != StoryChapter.CH1_AOLAI_AWAKENING || story.mealsEaten() >= 3
                    || !nearbyMentor(player, npc, StoryNpcKind.LANG_YUE)) return;
                player.getFoodData().eat(8, 0.8f);
                story.recordFoodSnapshot(player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel());
                story.setMealsEaten(3);
                SoulProgression.awardXp(player, 25);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.9f, 1.0f);
                player.displayClientMessage(Component.translatable("story.dragonking.ch1.appetite_done"), true);
            }
            case "ch1_awaken_soul" -> {
                if (story.chapter() != StoryChapter.CH1_AOLAI_AWAKENING || story.mealsEaten() < 3
                    || !nearbyMentor(player, npc, StoryNpcKind.LIN_XIMENG)) return;
                story.addFlag(TangWulinStoryState.FLAG_AWAKENED_SOUL);
                SoulProgression.ensureStoryRankAndSeals(player, Math.max(state.rank(), 3), state.bloodlineSeals());
                giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_MEDITATION_SCROLL, 1));
                giveItemIfNeeded(player, new ItemStack(ModItems.SPIRIT_FRUIT_FEAST, 2));
                giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 4));
                story.setChapter(StoryChapter.CH2_MANG_TIAN_APPRENTICE);
                story.setForgeBaseline(state.forgedCount());
                level.playSound(null, player.blockPosition(), ModSounds.GOLDEN_DRAGON_ROAR, SoundSource.PLAYERS, 0.9f, 1.15f);
                level.playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, 0.9f, 1.1f);
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 36, 0.6, 0.8, 0.6, 0.05);
                ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch1_title",
                    "story.dragonking.banner.ch1_sub", 0x6ed4ff);
                player.sendSystemMessage(Component.translatable("story.dragonking.ch1.awakened_notice"));
            }
            case "ch2_take_apprentice" -> {
                if (story.chapter() != StoryChapter.CH2_MANG_TIAN_APPRENTICE || story.hasFlag(TangWulinStoryState.FLAG_MET_MANG_TIAN)
                    || !nearbyMentor(player, npc, StoryNpcKind.MANG_TIAN)) return;
                story.addFlag(TangWulinStoryState.FLAG_MET_MANG_TIAN);
                story.setForgeBaseline(state.forgedCount());
                giveItemIfNeeded(player, new ItemStack(ModItems.IRON_FORGING_HAMMER, 1));
                giveItemIfNeeded(player, new ItemStack(ModItems.RAW_DEEP_SILVER, 8));
                giveItemIfNeeded(player, new ItemStack(Items.COAL, 8));
                player.sendSystemMessage(Component.translatable("story.dragonking.ch2.gift_received"));
            }
            case "ch2_finish" -> {
                if (story.chapter() != StoryChapter.CH2_MANG_TIAN_APPRENTICE || !story.hasFlag(TangWulinStoryState.FLAG_MET_MANG_TIAN)
                    || state.forgedCount() - story.forgeBaseline() < 3 || !nearbyMentor(player, npc, StoryNpcKind.MANG_TIAN)) return;
                story.setChapter(StoryChapter.CH3_NAER_PROMISE);
                giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 6));
                giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_BEAST_ROAST, 2));
                SoulProgression.awardXp(player, 75);
                player.sendSystemMessage(Component.translatable("story.dragonking.ch2.to_ch3"));
            }
            case "ch3_promise_naer", "ch3_comfort_naer" -> {
                if (story.chapter() != StoryChapter.CH3_NAER_PROMISE || story.hasFlag(TangWulinStoryState.FLAG_MET_NAER)
                    || !nearbyMentor(player, npc, StoryNpcKind.CHILD_NAER)) return;
                story.addFlag(TangWulinStoryState.FLAG_MET_NAER);
                story.setPromisedNaer("ch3_promise_naer".equals(actionId));
                giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_BEAST_ROAST, 2));
                player.sendSystemMessage(Component.translatable("story.dragonking.ch3.talk_ziran"));
            }
            case "ch3_depart_donghai" -> {
                if (story.chapter() != StoryChapter.CH3_NAER_PROMISE || !story.hasFlag(TangWulinStoryState.FLAG_MET_NAER)
                    || !nearbyMentor(player, npc, StoryNpcKind.TANG_ZIRAN)) return;
                story.unlockDonghai();
                story.setChapter(StoryChapter.CH4_DONGHAI_ZERO_CLASS);
                SoulProgression.awardXp(player, 140);
                giveItemIfNeeded(player, new ItemStack(ModItems.SPIRIT_RING_CORE, 1));
                giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 5));
                ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch3_title",
                    "story.dragonking.banner.ch3_sub", 0xffcd79);
                travelToLandmark(player, Landmark.DONGHAI_ACADEMY);
            }
            case "wu_start_trial", "npc_start_trial" -> {
                if (!nearbyMentor(player, npc)) return;
                StoryNpcKind kind = npc.npcKind();
                if (kind == StoryNpcKind.TANG_SAN_PROJECTION || kind == StoryNpcKind.GU_YUENA
                    || (kind == StoryNpcKind.WU_CHANGKONG && story.chapter().number < 4)
                    || (kind == StoryNpcKind.QIANGU_DONGFENG && story.chapter().number < 10)) return;
                npc.beginTrialCombat(player);
            }
            case "npc_follow" -> {
                if (story.chapter().number >= 4 && nearbyMentor(player, npc) && npc.supportsCompanion()
                    && !npc.isCompanionActive()) {
                    npc.setCompanion(player, true);
                    player.displayClientMessage(Component.translatable("story.dragonking.companion_joined",
                        Component.translatable(npc.npcKind().nameKey())), true);
                }
            }
            case "npc_stay" -> {
                if (nearbyMentor(player, npc) && npc.isCompanionOf(player)) {
                    npc.setCompanion(player, false);
                    player.displayClientMessage(Component.translatable("story.dragonking.companion_left",
                        Component.translatable(npc.npcKind().nameKey())), true);
                }
            }
            case "dual_dragon_fusion" -> DragonGodTransformation.trigger(player);
            case "start_ascension_1" -> AscensionPlatformManager.start(player, 0);
            case "start_ascension_riot" -> AscensionPlatformManager.start(player,
                com.dragonking.item.SpiritTrialTotemItem.Trial.RIOT_PLATFORM.ordinal());
            case "ch5_break_first_seal" -> {
                if (story.chapter() != StoryChapter.CH5_ASCENSION_FIRST_SEAL || !canBreakFirstSeal(state)
                    || !nearbyMentor(player, npc, StoryNpcKind.PAGODA_MASTER)) return;
                triggerFirstDragonSeal(player, state, story);
            }
            case "mu_chen_support" -> {
                if (story.chapter().number < 5 || story.chapter().number > 10 || !nearbyMentor(player, npc, StoryNpcKind.MU_CHEN)) return;
                giveItemIfNeeded(player, new ItemStack(ModItems.DEEP_SILVER_INGOT, 4));
                giveItemIfNeeded(player, new ItemStack(ModItems.STAR_MITHRIL_INGOT, 2));
                player.sendSystemMessage(Component.translatable("story.dragonking.forge_gift_received"));
            }
            case "ch6_spawn_sparring" -> {
                if (story.chapter() != StoryChapter.CH6_TIANHAI_LEAGUE || !nearbyMentor(player, npc, StoryNpcKind.WU_CHANGKONG)
                    || canGraduateChapter6(state)) return;
                for (int i = 0; i < 2; i++) {
                    DarkGoldConstructEntity construct = ModEntities.DARK_GOLD_CONSTRUCT.create(level);
                    if (construct != null) {
                        construct.moveTo(player.getX() + (i == 0 ? -3 : 3), player.getY(), player.getZ() + 4, 0f, 0f);
                        level.addFreshEntity(construct);
                    }
                }
                giveItemIfNeeded(player, new ItemStack(ModItems.SPIRIT_RING_CORE, 1));
                SoulProgression.awardXp(player, 180);
            }
            case "ch6_graduate_shrek" -> {
                if (nearbyMentor(player, npc, StoryNpcKind.WU_CHANGKONG) && story.chapter() == StoryChapter.CH6_TIANHAI_LEAGUE
                    && canGraduateChapter6(state)) {
                    graduateChapter6(player, state, story);
                    SoulProgression.awardXp(player, 180);
                    travelToLandmark(player, Landmark.SHREK_CITY);
                }
            }
            case "travel_ch7_devil" -> {
                if (story.chapter() != StoryChapter.CH7_DEVIL_ISLAND_BODY_SECT) return;
                travelToLandmark(player, Landmark.DEVIL_ISLAND);
            }
            case "travel_ch7_arena" -> {
                if ((story.chapter() != StoryChapter.CH7_DEVIL_ISLAND_BODY_SECT
                    && story.chapter() != StoryChapter.CH8_SHREK_SEVEN_MONSTERS)
                    || !story.hasFlag(TangWulinStoryState.FLAG_DEFEATED_MU_YE)) return;
                travelToLandmark(player, Landmark.XINGLUO_ARENA);
            }
            case "travel_ch8_lake" -> {
                if (story.chapter() != StoryChapter.CH8_SHREK_SEVEN_MONSTERS
                    && (story.chapter() != StoryChapter.CH7_DEVIL_ISLAND_BODY_SECT
                        || !story.hasFlag(TangWulinStoryState.FLAG_DEFEATED_MU_YE))) return;
                travelToLandmark(player, Landmark.SEA_GOD_LAKE);
            }
            case "ch8_armor_supply" -> {
                giveItemIfNeeded(player, new ItemStack(ModItems.THOUSAND_FORGED_DEEP_SILVER, 4));
                giveItemIfNeeded(player, new ItemStack(ModItems.STAR_MITHRIL_INGOT, 4));
                player.sendSystemMessage(Component.translatable("story.dragonking.ch8.materials"));
            }
            case "ch8_sea_god_date" -> {
                if (story.chapter() != StoryChapter.CH8_SHREK_SEVEN_MONSTERS
                    || story.hasFlag(TangWulinStoryState.FLAG_ARMOR_CEREMONY) || !nearbyMentor(player, npc, StoryNpcKind.YALI)) return;
                story.addFlag(TangWulinStoryState.FLAG_ARMOR_CEREMONY);
                SoulProgression.awardXp(player, 180);
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12.0;
                    level.sendParticles(new DustParticleOptions(new Vector3f(i % 2 == 0 ? 1f : .78f, i % 2 == 0 ? .84f : .92f, i % 2 == 0 ? .35f : 1f), 1.35f),
                        player.getX() + Math.cos(a) * 3.2, player.getY() + 0.6, player.getZ() + Math.sin(a) * 3.2, 2, 0.1, 0.25, 0.1, 0.0);
                }
                level.playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, 0.9f, 1.2f);
                ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.sea_god_date_title",
                    "story.dragonking.banner.sea_god_date_sub", 0xffb3e6);
                player.sendSystemMessage(Component.translatable("story.dragonking.ch8.done"));
            }
            case "ch8_form_seven" -> {
                if (story.chapter() != StoryChapter.CH8_SHREK_SEVEN_MONSTERS
                    || !nearbyMentor(player, npc, StoryNpcKind.YALI, StoryNpcKind.YUN_MING, StoryNpcKind.LONG_YEYUE)
                    || !canFormShrekSeven(story, state, state.effectiveSetWord(player))) return;
                story.addFlag(TangWulinStoryState.FLAG_ARMOR_CEREMONY);
                story.unlockShrek();
                story.setChapter(StoryChapter.CH9_ICE_FIRE_IMMORTAL_HERBS);
                SoulProgression.awardXp(player, 260);
                giveItemIfNeeded(player, new ItemStack(ModItems.WHALE_GLUE_MILLENNIUM, 1));
                giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 10));
                ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch8_title",
                    "story.dragonking.banner.ch8_sub", 0xe8ddff);
                travelToLandmark(player, Landmark.ICE_FIRE_WELL);
            }
            case "leng_support" -> {
                if (story.chapter() != StoryChapter.CH10_MING_DU_PAGODA_HQ || !nearbyMentor(player, npc, StoryNpcKind.LENG_YAOZHU)) return;
                giveItemIfNeeded(player, new ItemStack(ModItems.SPIRIT_RING_CORE, 1));
                giveItemIfNeeded(player, new ItemStack(ModItems.THOUSAND_FORGED_DEEP_SILVER, 4));
                player.sendSystemMessage(Component.translatable("story.dragonking.leng.support_done"));
                if (story.hasFlag(TangWulinStoryState.FLAG_DEFEATED_QIANGU)) {
                    story.setChapter(StoryChapter.CH11_HAI_SHEN_CRISIS_EMPRESS);
                    SoulProgression.ensureStoryRankAndSeals(player, Math.max(state.rank(), 50), Math.max(state.bloodlineSeals(), 4));
                    ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch10_title",
                        "story.dragonking.banner.ch10_sub", 0xd8a8ff);
                    travelToLandmark(player, Landmark.SHREK_CITY);
                }
            }
            case "travel_ch11_shrek" -> {
                if (story.chapter() != StoryChapter.CH11_HAI_SHEN_CRISIS_EMPRESS) return;
                travelToLandmark(player, Landmark.SHREK_CITY);
            }
            case "ch11_spawn_evil", "ch9_spawn_evil" -> {
                if (!nearbyMentor(player, npc, StoryNpcKind.CAI_LAO) || story.chapter() != StoryChapter.CH11_HAI_SHEN_CRISIS_EMPRESS
                    || story.evilKills() >= 2) return;
                int nearbyAttackers = level.getEntitiesOfClass(EvilSoulMasterEntity.class, player.getBoundingBox().inflate(24),
                    evil -> evil.isAlive() && evil.getTarget() == player).size();
                boolean spawned = false;
                for (int i = nearbyAttackers; i < 2 - story.evilKills(); i++) {
                    spawned |= AbyssalBreachManager.summonHostile(player, ModEntities.EVIL_SOUL_MASTER) != null;
                }
                if (spawned) player.sendSystemMessage(Component.translatable("story.dragonking.ch11.evil_incoming"));
            }
            case "army_enlist" -> {
                story.enlistArmy();
                giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_ELIXIR, 2));
                if (!hasItem(player, ModItems.BLACK_MECHA_CORE)) {
                    giveItemIfNeeded(player, new ItemStack(ModItems.BLACK_MECHA_CORE, 1));
                }
                SoulProgression.awardXp(player, 160);
                ModNetworking.sendMilestoneBanner(player, "story.dragonking.military.enlist_title",
                    "story.dragonking.military.enlist_sub", 0xff8a7a);
                player.sendSystemMessage(Component.translatable("story.dragonking.military.enlisted_msg"));
            }
            case "army_patrol" -> {
                for (int i = 0; i < 3; i++) {
                    AbyssalFiendEntity fiend = ModEntities.ABYSSAL_FIEND.create(level);
                    if (fiend != null) {
                        fiend.moveTo(player.getX() + (i - 1) * 3.5, player.getY(), player.getZ() - 7, 0f, 0f);
                        level.addFreshEntity(fiend);
                    }
                }
                player.sendSystemMessage(Component.translatable("story.dragonking.military.patrol_started"));
            }
            case "army_redeem_mecha" -> {
                if (story.militaryMerit() < 300 && !state.trainingMode()) {
                    player.displayClientMessage(Component.translatable("story.dragonking.military.need_merit", 300, story.militaryMerit()), true);
                } else {
                    if (!hasItem(player, ModItems.RED_MECHA_CORE)) {
                        giveItemIfNeeded(player, new ItemStack(ModItems.RED_MECHA_CORE, 1));
                    } else {
                        giveItemIfNeeded(player, new ItemStack(ModItems.ASTRAL_TITANIUM_INGOT, 3));
                        giveItemIfNeeded(player, new ItemStack(ModItems.SPIRIT_RING_CORE, 1));
                    }
                    player.sendSystemMessage(Component.translatable("story.dragonking.military.redeemed"));
                }
            }
            case "enter_battlenet" -> {
                for (int i = 0; i < 3; i++) {
                    DarkGoldConstructEntity sim = ModEntities.DARK_GOLD_CONSTRUCT.create(level);
                    if (sim != null) {
                        sim.moveTo(player.getX() + (i - 1) * 3.5, player.getY(), player.getZ() + 6, 180f, 0f);
                        level.addFreshEntity(sim);
                    }
                }
                SoulProgression.awardXp(player, 120);
                SoulProgression.addSpiritPower(state, 35);
                giveItemIfNeeded(player, new ItemStack(ModItems.DOULUO_COIN, 4));
                player.sendSystemMessage(Component.translatable("story.dragonking.battlenet.started"));
            }
            case "take_soul_train" -> {
                if (!nearbyMentor(player, npc, StoryNpcKind.WU_CHANGKONG)) return;
                Landmark dest = story.isLandmarkUnlocked(Landmark.SHREK_CITY) && player.distanceToSqr(-274, 70, 0) > 80 * 80
                    ? Landmark.SHREK_CITY
                    : (story.isLandmarkUnlocked(Landmark.DONGHAI_CITY) && player.distanceToSqr(0, 68, 260) > 80 * 80
                        ? Landmark.DONGHAI_CITY : Landmark.AOLAI_CITY);
                if (!travelToLandmark(player, dest)) return;
                if (!story.hasFlag(TangWulinStoryState.FLAG_SOUL_TRAIN_AMBUSH)) {
                    story.addFlag(TangWulinStoryState.FLAG_SOUL_TRAIN_AMBUSH);
                    ServerLevel arrival = player.serverLevel();
                    for (int i = 0; i < 2; i++) {
                        EvilSoulMasterEntity hijacker = ModEntities.EVIL_SOUL_MASTER.create(arrival);
                        if (hijacker != null) {
                            hijacker.moveTo(player.getX() + (i == 0 ? -4 : 4), player.getY(), player.getZ() + 6, 0f, 0f);
                            arrival.addFreshEntity(hijacker);
                        }
                    }
                    giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_ELIXIR, 1));
                    player.sendSystemMessage(Component.translatable("story.dragonking.soul_train.ambush"));
                } else {
                    player.sendSystemMessage(Component.translatable("story.dragonking.soul_train.arrived",
                        Component.translatable(dest.translationKey())));
                }
            }
            case "ch14_spawn_demon_empress" -> {
                if (!nearbyMentor(player, npc, StoryNpcKind.YALI) || story.chapter() != StoryChapter.CH14_FOUR_WORD_SILVER_SCALE
                    || story.hasFlag(TangWulinStoryState.FLAG_CH15_OUTER_CLEARED)
                    || !level.getEntitiesOfClass(StoryNpcEntity.class, player.getBoundingBox().inflate(50),
                        other -> other.npcKind() == StoryNpcKind.DEMON_EMPRESS && other.isTrialFor(player)).isEmpty()) return;
                StoryNpcEntity demon = ModEntities.STORY_NPC.create(level);
                if (demon == null) return;
                Vec3 at = player.position().add(6, 0, 0);
                demon.moveTo(at.x, at.y, at.z, 90f, 0f);
                demon.configureKind(StoryNpcKind.DEMON_EMPRESS, at);
                if (!level.addFreshEntity(demon)) return;
                demon.beginTrialCombat(player);
                player.sendSystemMessage(Component.translatable("story.dragonking.ch14.demon_incoming"));
            }
            case "tang_hao_bless" -> {
                if (!nearbyMentor(player, npc, StoryNpcKind.TANG_HAO_AYIN)
                    || !StoryNpcKind.TANG_HAO_AYIN.isPresentForChapter(story.chapter().number)) return;
                player.heal(player.getMaxHealth());
                SoulProgression.addSpiritPower(state, 100);
                state.clearBerserk();
                level.sendParticles(new DustParticleOptions(new Vector3f(0.32f, 0.95f, 0.62f), 1.4f),
                    player.getX(), player.getY() + 1.2, player.getZ(), 28, 1.0, 0.8, 1.0, 0.04);
                level.playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, 0.95f, 1.15f);
                player.sendSystemMessage(Component.translatable("story.dragonking.tang_hao.blessed"));
            }
            case "ch11_vow_empress", "ch9_vow_empress" -> {
                if (!nearbyMentor(player, npc, StoryNpcKind.YALI) || story.chapter() != StoryChapter.CH11_HAI_SHEN_CRISIS_EMPRESS
                    || story.evilKills() < 2) return;
                story.setVowedRebuildShrek(true);
                story.unlockNorthernFront();
                SoulProgression.awakenEmpress(player, false);
                SoulProgression.ensureStoryRankAndSeals(player, Math.max(state.rank(), 60), Math.max(state.bloodlineSeals(), 7));
                story.setChapter(StoryChapter.CH12_BLOOD_GOD_ABYSS);
                ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch11_title",
                    "story.dragonking.banner.ch11_sub", 0x42ef93);
                travelToLandmark(player, Landmark.BLOOD_GOD_FORTRESS);
            }
            case "ch12_spawn_abyss", "ch10_spawn_abyss" -> {
                if (!nearbyMentor(player, npc, StoryNpcKind.ZHANG_HUANYUN, StoryNpcKind.XUE_YI)
                    || story.chapter() != StoryChapter.CH12_BLOOD_GOD_ABYSS
                    || !story.hasFlag(TangWulinStoryState.FLAG_ENLISTED)) return;
                if (AbyssalBreachManager.start(player)) {
                    player.sendSystemMessage(Component.translatable("story.dragonking.ch12.abyss_incoming"));
                }
            }
            case "ch12_advance_13", "ch10_advance_11" -> {
                if (!nearbyMentor(player, npc, StoryNpcKind.CAO_DEZHI) || story.chapter() != StoryChapter.CH12_BLOOD_GOD_ABYSS
                    || !story.hasFlag(TangWulinStoryState.FLAG_ENLISTED) || !canReportToCao(story, state)) return;
                story.setChapter(StoryChapter.CH13_SEA_GOD_TRIDENT);
                SoulProgression.ensureStoryRankAndSeals(player, Math.max(state.rank(), 75), Math.max(state.bloodlineSeals(), 10));
                giveItemIfNeeded(player, new ItemStack(ModItems.LIFE_GOLD, 1));
                giveItemIfNeeded(player, new ItemStack(ModItems.METEOR_IRON, 2));
                ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch12_title",
                    "story.dragonking.banner.ch12_sub", 0xb55cff);
                travelToLandmark(player, Landmark.SEA_GOD_LAKE);
            }
            case "zhen_hua_gift" -> {
                story.addFlag(TangWulinStoryState.FLAG_ZHEN_HUA_BLESSED);
                giveItemIfNeeded(player, new ItemStack(ModItems.FINE_GOLD, 3));
                giveItemIfNeeded(player, new ItemStack(ModItems.METEOR_IRON, 2));
                giveItemIfNeeded(player, new ItemStack(ModItems.LIFE_GOLD, 1));
                SoulProgression.awardXp(player, 180);
                player.sendSystemMessage(Component.translatable("story.dragonking.zhen_hua.gift_done"));
            }
            case "buy_life_gold" -> {
                if (spendCoins(player, 12)) giveItemIfNeeded(player, new ItemStack(ModItems.LIFE_GOLD, 1));
                else player.displayClientMessage(Component.translatable("story.dragonking.need_coins", 12), true);
            }
            case "ch13_begin_trials" -> {
                if (!nearbyMentor(player, npc, StoryNpcKind.TANG_SAN_PROJECTION, StoryNpcKind.LONG_YEYUE)
                    || !story.active() || story.chapter() != StoryChapter.CH13_SEA_GOD_TRIDENT || story.tridentTrial() != 0) return;
                story.setTridentTrial(1);
                player.sendSystemMessage(Component.translatable("story.dragonking.ch13.trials_started", story.tridentTrial()));
            }
            case "ch13_nine_trials_test" -> {
                if (!nearbyMentor(player, npc, StoryNpcKind.TANG_SAN_PROJECTION)
                    || !story.active() || story.chapter() != StoryChapter.CH13_SEA_GOD_TRIDENT || story.tridentTrial() != 7) return;
                npc.beginTrialCombat(player);
                player.sendSystemMessage(Component.translatable("story.dragonking.ch13.nine_trial_boss"));
            }
            case "ch13_claim_trident" -> {
                if (!nearbyMentor(player, npc, StoryNpcKind.TANG_SAN_PROJECTION, StoryNpcKind.LONG_YEYUE)
                    || !story.active() || story.chapter() != StoryChapter.CH13_SEA_GOD_TRIDENT || story.tridentTrial() < 8) return;
                if (!hasItem(player, ModItems.SEA_GOD_TRIDENT)) {
                    giveItemIfNeeded(player, new ItemStack(ModItems.SEA_GOD_TRIDENT, 1));
                }
                story.setTridentTrial(9);
                story.addFlag(TangWulinStoryState.FLAG_SEA_GOD_NINE_DONE);
                SoulProgression.awardXp(player, 320);
                SoulProgression.ensureStoryRankAndSeals(player, Math.max(state.rank(), 84), Math.max(state.bloodlineSeals(), 13));
                story.setChapter(StoryChapter.CH14_FOUR_WORD_SILVER_SCALE);
                ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch13_title",
                    "story.dragonking.banner.ch13_sub", 0xffd75e);
                player.sendSystemMessage(Component.translatable("story.dragonking.ch13.trident_claimed"));
            }
            case "ch14_armor_gift" -> {
                giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_FORGED_TITANIUM, 2));
                giveItemIfNeeded(player, new ItemStack(ModItems.LIVING_SOUL_ALLOY, 2));
                giveItemIfNeeded(player, new ItemStack(ModItems.LIFE_GOLD, 1));
                giveItemIfNeeded(player, new ItemStack(ModItems.DRAGON_SEAL_CRYSTAL, 1));
                player.sendSystemMessage(Component.translatable("story.dragonking.ch14.materials"));
            }
            case "ch14_resonance", "ch11_resonance" -> {
                if (story.chapter() != StoryChapter.CH14_FOUR_WORD_SILVER_SCALE
                    || !nearbyMentor(player, npc, StoryNpcKind.YALI, StoryNpcKind.GU_YUENA)) return;
                giveItemIfNeeded(player, new ItemStack(ModItems.SILVER_DRAGON_SCALE, 1));
                DragonGodTransformation.setResonance(player, true);
                SoulProgression.ensureStoryRankAndSeals(player, Math.max(state.rank(), 92), Math.max(state.bloodlineSeals(), 16));
                story.setChapter(StoryChapter.CH15_FINAL_DRAGON_DUEL);
                ModNetworking.sendMilestoneBanner(player, "story.dragonking.banner.ch14_title",
                    "story.dragonking.banner.ch14_sub", 0x99f2ff);
                travelToLandmark(player, Landmark.ABYSSAL_RIFT);
            }
            case "ch15_outer_siege" -> {
                if (!nearbyMentor(player, npc, StoryNpcKind.GU_YUENA) || story.chapter() != StoryChapter.CH15_FINAL_DRAGON_DUEL
                    || story.hasFlag(TangWulinStoryState.FLAG_ABYSSAL_SOVEREIGN_DEFEATED)) return;
                if (!level.getEntitiesOfClass(StoryNpcEntity.class, player.getBoundingBox().inflate(50),
                    other -> other.npcKind() == StoryNpcKind.ABYSSAL_SOVEREIGN && other.isTrialFor(player)).isEmpty()) return;
                StoryNpcEntity sovereign = ModEntities.STORY_NPC.create(level);
                if (sovereign == null) return;
                Vec3 at = npc.position().add(0, 0, 7);
                sovereign.moveTo(at.x, at.y, at.z, 0f, 0f);
                sovereign.configureKind(StoryNpcKind.ABYSSAL_SOVEREIGN, at);
                if (!level.addFreshEntity(sovereign)) return;
                sovereign.beginTrialCombat(player);
                player.sendSystemMessage(Component.translatable("story.dragonking.ch15.outer_incoming"));
            }
            case "gu_yuena_start_duel" -> {
                if (!nearbyMentor(player, npc, StoryNpcKind.GU_YUENA) || !story.active()
                    || (story.chapter() != StoryChapter.EPILOGUE && (story.chapter() != StoryChapter.CH15_FINAL_DRAGON_DUEL
                    || !story.hasFlag(TangWulinStoryState.FLAG_ABYSSAL_SOVEREIGN_DEFEATED)))) return;
                SoulProgression.ensureStoryRankAndSeals(player, 98, 18);
                npc.beginTrialCombat(player);
            }
            case "epilogue_return_lake" -> {
                story.setChapter(StoryChapter.EPILOGUE);
                travelToLandmark(player, Landmark.SEA_GOD_LAKE);
            }
            case "ch15_rematch_rift" -> travelToLandmark(player, Landmark.ABYSSAL_RIFT);
            case "buy_roast_meal" -> {
                if (spendCoins(player, 3)) giveItemIfNeeded(player, new ItemStack(ModItems.SOUL_BEAST_ROAST, 2));
                else player.displayClientMessage(Component.translatable("story.dragonking.need_coins", 3), true);
            }
            case "buy_forge_ore" -> {
                if (spendCoins(player, 4)) {
                    giveItemIfNeeded(player, new ItemStack(ModItems.RAW_DEEP_SILVER, 6));
                    giveItemIfNeeded(player, new ItemStack(ModItems.STAR_MITHRIL_INGOT, 2));
                } else player.displayClientMessage(Component.translatable("story.dragonking.need_coins", 4), true);
            }
            case "buy_ring_core" -> {
                if (spendCoins(player, 8)) giveItemIfNeeded(player, new ItemStack(ModItems.SPIRIT_RING_CORE, 1));
                else player.displayClientMessage(Component.translatable("story.dragonking.need_coins", 8), true);
            }
            default -> { }
        }
        SoulProgression.syncPlayerFromStory(player);
        ModNetworking.sendState(player);
        ModNetworking.sendStoryState(player);
    }

    private static boolean nearbyMentor(ServerPlayer player, StoryNpcEntity npc, StoryNpcKind... kinds) {
        if (npc == null || !npc.isAlive() || npc.isTrialHostile() || player.distanceToSqr(npc) > 64) return false;
        for (StoryNpcKind kind : kinds) {
            if (npc.npcKind() == kind) return true;
        }
        return kinds.length == 0;
    }

    public record StoryGuidance(StoryNpcKind npc, String objectiveKey) {
        private static StoryGuidance forStep(StoryNpcKind npc, String objective) {
            return new StoryGuidance(npc, "story.dragonking.obj." + objective);
        }
    }

    public static StoryGuidance currentGuidance(ServerPlayer player, PlayerSoulState state) {
        int equippedWord = state.story().chapter() == StoryChapter.CH8_SHREK_SEVEN_MONSTERS
            ? state.effectiveSetWord(player) : 0;
        return currentGuidance(state, equippedWord);
    }

    public static StoryNpcKind currentTargetNpc(PlayerSoulState state) {
        return currentGuidance(state, state.battleArmorWord()).npc();
    }

    public static String currentObjectiveKey(PlayerSoulState state) {
        return currentGuidance(state, state.battleArmorWord()).objectiveKey();
    }

    private static StoryGuidance currentGuidance(PlayerSoulState state, int equippedWord) {
        TangWulinStoryState story = state.story();
        if (!story.active()) return StoryGuidance.forStep(StoryNpcKind.LANG_YUE, "inactive");
        return switch (story.chapter()) {
            case CH1_AOLAI_AWAKENING -> story.mealsEaten() < 3
                ? StoryGuidance.forStep(StoryNpcKind.LANG_YUE, "ch1_eat")
                : StoryGuidance.forStep(StoryNpcKind.LIN_XIMENG, "ch1_awaken");
            case CH2_MANG_TIAN_APPRENTICE -> {
                String objective;
                if (!story.hasFlag(TangWulinStoryState.FLAG_MET_MANG_TIAN)) {
                    objective = "ch2_meet";
                } else {
                    objective = state.forgedCount() - story.forgeBaseline() < 3 ? "ch2_forge" : "ch2_report";
                }
                yield StoryGuidance.forStep(StoryNpcKind.MANG_TIAN, objective);
            }
            case CH3_NAER_PROMISE -> !story.hasFlag(TangWulinStoryState.FLAG_MET_NAER)
                ? StoryGuidance.forStep(StoryNpcKind.CHILD_NAER, "ch3_naer")
                : StoryGuidance.forStep(StoryNpcKind.TANG_ZIRAN, "ch3_depart");
            case CH4_DONGHAI_ZERO_CLASS -> StoryGuidance.forStep(StoryNpcKind.WU_CHANGKONG, "ch4_wu");
            case CH5_ASCENSION_FIRST_SEAL -> StoryGuidance.forStep(StoryNpcKind.PAGODA_MASTER,
                canBreakFirstSeal(state) ? "ch5_first_seal" : "ch5_pagoda");
            case CH6_TIANHAI_LEAGUE -> story.hasFlag(TangWulinStoryState.FLAG_CH6_XINGLAN_WON) || canGraduateChapter6(state)
                ? StoryGuidance.forStep(StoryNpcKind.WU_CHANGKONG, "ch6_graduate")
                : StoryGuidance.forStep(StoryNpcKind.YE_XINGLAN, "ch6_xinglan");
            case CH7_DEVIL_ISLAND_BODY_SECT -> story.hasFlag(TangWulinStoryState.FLAG_DEFEATED_MU_YE)
                ? StoryGuidance.forStep(StoryNpcKind.TANG_SECT_ELDER, "ch7_sea_god")
                : StoryGuidance.forStep(StoryNpcKind.MU_YE, "ch7_muye");
            case CH8_SHREK_SEVEN_MONSTERS -> {
                if (equippedWord < 1 && !state.trainingMode()) {
                    yield StoryGuidance.forStep(StoryNpcKind.TANG_SECT_ELDER, "ch8_armor");
                }
                yield story.hasFlag(TangWulinStoryState.FLAG_ARMOR_CEREMONY)
                    ? StoryGuidance.forStep(StoryNpcKind.LONG_YEYUE, "ch8_seven")
                    : StoryGuidance.forStep(StoryNpcKind.YALI, "ch8_reunion");
            }
            case CH9_ICE_FIRE_IMMORTAL_HERBS -> StoryGuidance.forStep(StoryNpcKind.ZANG_XIN, "ch9_herbs");
            case CH10_MING_DU_PAGODA_HQ -> story.hasFlag(TangWulinStoryState.FLAG_DEFEATED_QIANGU)
                ? StoryGuidance.forStep(StoryNpcKind.LENG_YAOZHU, "ch10_leng")
                : StoryGuidance.forStep(StoryNpcKind.QIANGU_DONGFENG, "ch10_qiangu");
            case CH11_HAI_SHEN_CRISIS_EMPRESS -> story.evilKills() < 2
                ? StoryGuidance.forStep(StoryNpcKind.CAI_LAO, "ch11_defend")
                : StoryGuidance.forStep(StoryNpcKind.YALI, "ch11_yali");
            case CH12_BLOOD_GOD_ABYSS -> {
                if (!story.hasFlag(TangWulinStoryState.FLAG_ENLISTED)) {
                    yield StoryGuidance.forStep(StoryNpcKind.LONG_YUXUE, "ch12_enlist");
                }
                yield canReportToCao(story, state)
                    ? StoryGuidance.forStep(StoryNpcKind.CAO_DEZHI, "ch12_cao")
                    : StoryGuidance.forStep(StoryNpcKind.ZHANG_HUANYUN, "ch12_abyss");
            }
            case CH13_SEA_GOD_TRIDENT -> StoryGuidance.forStep(StoryNpcKind.TANG_SAN_PROJECTION, switch (story.tridentTrial()) {
                case 0 -> "ch13_trident";
                case 7 -> "ch13_duel";
                case 8, 9 -> "ch13_claim";
                default -> "ch13_meditate";
            });
            case CH14_FOUR_WORD_SILVER_SCALE -> StoryGuidance.forStep(StoryNpcKind.YALI, "ch14_resonance");
            case CH15_FINAL_DRAGON_DUEL -> StoryGuidance.forStep(StoryNpcKind.GU_YUENA,
                story.hasFlag(TangWulinStoryState.FLAG_ABYSSAL_SOVEREIGN_DEFEATED) ? "ch15_gu_yuena" : "ch15_duel");
            case EPILOGUE -> StoryGuidance.forStep(StoryNpcKind.GU_YUENA, "epilogue");
        };
    }

    public static void recordSentGuidance(TangWulinStoryState story, StoryGuidance guidance) {
        story.lastSentGuidance = guidance;
    }

    private static boolean spendCoins(ServerPlayer player, int amount) {
        int total = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(ModItems.DOULUO_COIN)) total += st.getCount();
        }
        if (total < amount) return false;
        int remain = amount;
        for (int i = 0; i < inv.getContainerSize() && remain > 0; i++) {
            ItemStack st = inv.getItem(i);
            if (!st.is(ModItems.DOULUO_COIN)) continue;
            int take = Math.min(remain, st.getCount());
            st.shrink(take);
            remain -= take;
        }
        return true;
    }

    private static void giveStarterChronicleIfMissing(ServerPlayer player) {
        if (!hasItem(player, ModItems.STORY_CHRONICLE)) {
            giveItemIfNeeded(player, new ItemStack(ModItems.STORY_CHRONICLE));
        }
    }

    private static boolean hasItem(ServerPlayer player, net.minecraft.world.item.Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) return true;
        }
        return false;
    }

    private static void giveItemIfNeeded(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemStack remaining = stack.copy();
        player.getInventory().add(remaining);
        if (!remaining.isEmpty()) player.drop(remaining, false);
    }
}
