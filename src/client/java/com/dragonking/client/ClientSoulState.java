package com.dragonking.client;

import com.dragonking.combat.CastPhase;
import com.dragonking.client.screen.MartialSoulScreen;
import com.dragonking.client.screen.StoryChronicleScreen;
import com.dragonking.client.screen.StoryDialogueScreen;
import com.dragonking.combat.PlayerSoulState;
import com.dragonking.combat.RingAgeTier;
import com.dragonking.combat.RingSlot;
import net.minecraft.ChatFormatting;
import com.dragonking.combat.SoulBoneSlot;
import com.dragonking.combat.SoulRealm;
import com.dragonking.combat.SoulSkillRegistry;
import com.dragonking.combat.SoulSkillRegistry.Skill;
import com.dragonking.combat.SoulSkillRegistry.System;
import com.dragonking.combat.SpiritSoulKind;
import com.dragonking.combat.TangSectArt;
import com.dragonking.network.ModNetworking;
import com.dragonking.network.ModNetworking.MilestoneBanner;
import com.dragonking.network.ModNetworking.OwnerState;
import com.dragonking.network.ModNetworking.StorySync;
import com.dragonking.network.ModNetworking.TrialState;
import com.dragonking.network.ModNetworking.ViewCast;
import com.dragonking.network.ModNetworking.Visual;
import com.dragonking.story.TangWulinStoryManager.DialoguePayload;
import com.dragonking.world.DouluoGeography.Landmark;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public final class ClientSoulState {
    public static final int VISUAL_LINGER_END = 136;

    private record Timed(Visual visual, int received) {}
    private record VisualCast(ViewCast cast, int started) {}

    private static final Map<Integer, Timed> visuals = new HashMap<>();
    private static final Map<Integer, VisualCast> visualCasts = new HashMap<>();
    private static ClientLevel level;
    private static int clock;
    private static int stateReceived;
    private static OwnerState resources = defaults();
    private static TrialState trial = TrialState.INACTIVE;
    private static StorySync story = StorySync.INACTIVE;
    private static MilestoneBanner banner;
    private static int bannerTicks;
    private static int trialReceived;
    private static float soulFill = 1, previousSoulFill = 1;
    private static float bloodlineFill = 1, previousBloodlineFill = 1;

    private static OwnerState defaults() {
        int rank = PlayerSoulState.STARTING_RANK;
        float soul = 100 + 4f * rank;
        return new OwnerState(soul, soul, 100, 100, rank, 0, SoulRealm.xpForNextRank(rank),
            0, 0, false, false, 0, -1, System.BLUE_SILVER, 0, new int[SoulSkillRegistry.COUNT],
            SoulSkillRegistry.defaultHotbar(), 0, RingSlot.emptySlots(), new byte[SoulBoneSlot.COUNT], SpiritSoulKind.NONE, "", 0, 0,
            new byte[4], true, false, 0, 0, (byte) 0, new int[TangSectArt.COUNT], false, 0, false, 0, 0, 0, 0, 0, 0, 0);
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.STATE, (client, handler, buf, response) -> {
            OwnerState incoming = ModNetworking.readState(buf);
            client.execute(() -> {
                resources = incoming;
                stateReceived = clock;
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.VISUAL, (client, handler, buf, response) -> {
            Visual visual = ModNetworking.readVisual(buf);
            client.execute(() -> {
                checkLevel(client);
                if (level != null && visual.dimension().equals(level.dimension().location())) {
                    visuals.put(visual.playerId(), new Timed(visual, clock));
                    rememberVisualCast(visual.playerId(), visual.cast());
                }
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.TRIAL_STATE, (client, handler, buf, response) -> {
            TrialState incoming = ModNetworking.readTrialState(buf);
            client.execute(() -> {
                checkLevel(client);
                if (client.level != null) {
                    trial = incoming;
                    trialReceived = clock;
                }
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.OPEN_PANEL, (client, handler, buf, response) ->
            client.execute(() -> {
                if (client.player != null && client.screen == null) client.setScreen(new MartialSoulScreen());
            }));
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.OPEN_CHRONICLE, (client, handler, buf, response) ->
            client.execute(() -> {
                if (client.player != null) client.setScreen(new StoryChronicleScreen());
            }));
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.STORY_STATE, (client, handler, buf, response) -> {
            StorySync incoming = ModNetworking.readStoryState(buf);
            client.execute(() -> story = incoming);
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.STORY_DIALOGUE, (client, handler, buf, response) -> {
            DialoguePayload payload = ModNetworking.readStoryDialogue(buf);
            client.execute(() -> {
                if (client.player != null) client.setScreen(new StoryDialogueScreen(payload));
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.MILESTONE_BANNER, (client, handler, buf, response) -> {
            MilestoneBanner incoming = ModNetworking.readMilestoneBanner(buf);
            client.execute(() -> {
                banner = incoming;
                bannerTicks = 96;
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            visuals.clear();
            visualCasts.clear();
            level = null;
            resources = defaults();
            trial = TrialState.INACTIVE;
            story = StorySync.INACTIVE;
            banner = null;
            bannerTicks = 0;
            stateReceived = clock;
            previousSoulFill = soulFill = previousBloodlineFill = bloodlineFill = 1;
        });
    }

    public static void tick(Minecraft client) {
        clock++;
        if (bannerTicks > 0) bannerTicks--;
        previousSoulFill = soulFill;
        previousBloodlineFill = bloodlineFill;
        soulFill = Mth.lerp(.32f, soulFill, resources.soul() / resources.soulMax());
        bloodlineFill = Mth.lerp(.32f, bloodlineFill, resources.bloodline() / resources.bloodlineMax());
        checkLevel(client);
        if (level != null && clock % 20 == 0) {
            visuals.entrySet().removeIf(entry -> clock - entry.getValue().received > 60 && level.getEntity(entry.getKey()) == null);
            visualCasts.entrySet().removeIf(entry -> clock - entry.getValue().started >= VISUAL_LINGER_END
                || level.getEntity(entry.getKey()) == null);
        }
    }

    private static void checkLevel(Minecraft client) {
        if (level == client.level) return;
        visuals.clear();
        visualCasts.clear();
        trial = TrialState.INACTIVE;
        level = client.level;
    }

    private static void rememberVisualCast(int playerId, ViewCast cast) {
        VisualCast previous = visualCasts.get(playerId);
        if (cast == null) {
            if (previous != null && previous.cast.tick() < CastPhase.IMPACT.tick) visualCasts.remove(playerId);
            return;
        }
        int started = clock - cast.tick();
        if (previous != null && previous.cast.sequence() == cast.sequence()) {
            if (cast.tick() < previous.cast.tick()) return;
            started = Math.min(started, previous.started);
        }
        visualCasts.put(playerId, new VisualCast(cast, started));
    }

    public static OwnerState resources() { return resources; }
    public static StorySync story() { return story; }
    public static MilestoneBanner banner() { return bannerTicks > 0 ? banner : null; }
    public static int bannerTicks() { return bannerTicks; }

    public static void startStory(boolean freshLife) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.STORY_START).writeBoolean(freshLife);
        send(buf);
    }

    public static void travelToLandmark(Landmark landmark) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.STORY_TRAVEL).writeByte(landmark.ordinal());
        send(buf);
    }

    public static void sendStoryChoice(int npcEntityId, String actionId) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.STORY_CHOICE);
        buf.writeVarInt(npcEntityId);
        buf.writeUtf(actionId, 64);
        send(buf);
    }

    public static boolean trialActive() { return trial.active(); }
    public static Vec3 trialCenter() { return trial.center(); }
    public static float trialRadius() { return trial.radius(); }
    public static int trialWave() { return trial.wave(); }
    public static int trialTicks() { return Math.max(0, trial.ticksLeft() - (clock - trialReceived)); }

    public static float soulFill(float partial) { return Mth.lerp(partial, previousSoulFill, soulFill); }

    public static float bloodlineFill(float partial) { return Mth.lerp(partial, previousBloodlineFill, bloodlineFill); }

    public static boolean canCast(Skill skill) { return resources.canCast(skill); }

    public static Skill selectedSkill() { return SoulSkillRegistry.get(resources.system(), resources.slot()); }

    public static Skill hotbarSkill(int index) { return SoulSkillRegistry.byId(resources.hotbar()[index]); }

    public static Component unlockLabel(Skill skill, boolean compact) {
        if (canCast(skill)) return Component.translatable("screen.dragonking.unlocked");
        if (compact) {
            return Component.translatable(skill.system() == System.BLUE_SILVER
                ? "combat.dragonking.badge.ring" : "combat.dragonking.badge.seal", skill.unlockLevel());
        }
        return Component.translatable(skill.system() == System.BLUE_SILVER
            ? "combat.dragonking.need_ring" : "progression.dragonking.need_seals", skill.unlockLevel());
    }

    public static int absorptionRemaining() {
        return Math.max(0, resources.absorbingTicks() - (clock - stateReceived));
    }

    public static int cooldown(Skill skill) {
        return Math.max(0, resources.skillCooldowns()[SoulSkillRegistry.indexOf(skill.id())] - (clock - stateReceived));
    }

    public static int cooldown(TangSectArt art) {
        return Math.max(0, resources.tangCooldowns()[art.ordinal()] - (clock - stateReceived));
    }

    public static Visual visual(Player player) {
        Timed timed = visuals.get(player.getId());
        return timed == null ? null : timed.visual;
    }

    public static float age(Player player, float partial) {
        Timed timed = visuals.get(player.getId());
        return timed == null || timed.visual.cast() == null ? CastPhase.END
            : timed.visual.cast().tick() + clock - timed.received + partial;
    }

    public static ViewCast visualCast(Player player) {
        VisualCast timed = visualCasts.get(player.getId());
        return timed == null || clock - timed.started >= VISUAL_LINGER_END ? null : timed.cast;
    }

    public static float visualAge(Player player, float partial) {
        VisualCast timed = visualCasts.get(player.getId());
        return timed == null ? VISUAL_LINGER_END : clock - timed.started + partial;
    }

    public static boolean claw(Player player) {
        Timed timed = visuals.get(player.getId());
        return timed != null && timed.visual.clawTicks() > clock - timed.received;
    }

    public static boolean blueActive(Player player) {
        Timed timed = visuals.get(player.getId());
        return timed != null && timed.visual.blueTicks() > clock - timed.received;
    }

    public static float counterTicks(Player player, float partial) {
        Timed timed = visuals.get(player.getId());
        return timed == null ? 0 : Math.max(0, timed.visual.counterTicks() - (clock - timed.received) - partial);
    }

    public static Vec3 position(Player player, float partial) {
        return new Vec3(player.xOld, player.yOld, player.zOld).lerp(player.position(), partial);
    }

    public static ViewCast localCast() {
        Player player = Minecraft.getInstance().player;
        Visual visual = player == null ? null : visual(player);
        return visual == null ? null : visual.cast();
    }

    public static void castHotbar(int index) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.CAST).writeByte(index);
        send(buf);
    }

    public static void castCounterpart(int index) {
        Skill base = hotbarSkill(index);
        if (base == null) return;
        System other = base.system() == System.BLUE_SILVER ? System.GOLDEN_DRAGON : System.BLUE_SILVER;
        Skill paired = SoulSkillRegistry.get(other, base.slot());
        if (paired != null) cast(paired);
    }

    public static Component switchDualSystem() {
        System other = resources.system() == System.BLUE_SILVER ? System.GOLDEN_DRAGON : System.BLUE_SILVER;
        Skill target = SoulSkillRegistry.get(other, resources.slot());
        select(other, target.slot());
        return Component.translatable("combat.dragonking.selected", Component.translatable(target.key("name")));
    }

    public static void cast(Skill skill) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.CAST_SKILL);
        buf.writeUtf(skill.id(), SoulSkillRegistry.ID_LENGTH);
        send(buf);
    }

    public static void equip(int index, Skill skill) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.EQUIP_HOTBAR).writeByte(index);
        buf.writeUtf(skill.id(), SoulSkillRegistry.ID_LENGTH);
        send(buf);
    }

    public static Component cycleSkill() {
        int start = SoulSkillRegistry.indexOf(selectedSkill().id());
        for (int offset = 1; offset <= SoulSkillRegistry.COUNT; offset++) {
            Skill skill = SoulSkillRegistry.byIndex((start + offset) % SoulSkillRegistry.COUNT);
            if (!canCast(skill)) continue;
            select(skill.system(), skill.slot());
            return Component.translatable("combat.dragonking.selected", Component.translatable(skill.key("name")));
        }
        return Component.translatable("combat.dragonking.none_unlocked");
    }

    public static void select(System system, int slot) {
        resources = resources.withSelection(system, slot);
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.SELECT).writeByte(system.ordinal()).writeByte(slot);
        send(buf);
    }

    public static void armorJumpInput(boolean held) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.ARMOR_JUMP).writeBoolean(held);
        send(buf);
    }

    public static void meditate() {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.MEDITATE);
        send(buf);
    }

    public static void condenseSoulCore() {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.CONDENSE_CORE);
        send(buf);
    }

    public static void triggerDragonGod() {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.TRIGGER_DRAGON_GOD);
        send(buf);
    }

    public static void castTangArt(int ordinal) {
        if (ordinal != -1 && !TangSectArt.validOrdinal(ordinal)) return;
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.CAST_TANG_ART).writeByte(ordinal);
        send(buf);
    }

    public static void selectTangArt(int ordinal) {
        if (!TangSectArt.validOrdinal(ordinal) || !TangSectArt.byOrdinal(ordinal).unlocked(resources.rank(), resources.training())) return;
        resources = resources.withTangSelection(ordinal);
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.SELECT_TANG_ART).writeByte(ordinal);
        send(buf);
    }

    public static Component cycleTangArt() {
        int start = resources.selectedTangArt();
        for (int offset = 1; offset <= TangSectArt.COUNT; offset++) {
            TangSectArt art = TangSectArt.byOrdinal((start + offset) % TangSectArt.COUNT);
            if (!art.unlocked(resources.rank(), resources.training())) continue;
            selectTangArt(art.ordinal());
            return Component.translatable("tang_art.dragonking.selected", Component.translatable(art.key()));
        }
        return Component.translatable("tang_art.dragonking.none_unlocked");
    }

    public static void toggleBattleArmor() {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.TOGGLE_BATTLE_ARMOR);
        send(buf);
    }

    public static void extractBattleArmor() {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.EXTRACT_BATTLE_ARMOR);
        send(buf);
    }

    public static void ascendRing(int slot) {
        if (slot < 0 || slot >= RingSlot.COUNT) return;
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.ASCEND_RING).writeByte(slot);
        send(buf);
    }

    public static void unequipBone(SoulBoneSlot slot) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.UNEQUIP_BONE).writeByte(slot.ordinal());
        send(buf);
    }

    public static void summonSpirit(SpiritSoulKind kind) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.SUMMON_SPIRIT).writeByte((byte) kind.ordinal());
        send(buf);
    }

    public static void contractSpirit(SpiritSoulKind kind) {
        sendSpiritAction(ModNetworking.CONTRACT_SPIRIT, kind);
    }

    public static void ascendSpiritBond(SpiritSoulKind kind) {
        sendSpiritAction(ModNetworking.ASCEND_SPIRIT_BOND, kind);
    }

    private static void sendSpiritAction(int action, SpiritSoulKind kind) {
        if (kind == SpiritSoulKind.NONE) return;
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(action).writeByte(kind.ordinal());
        send(buf);
    }

    public static void cycleSpirit() {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.SUMMON_SPIRIT).writeByte(-1);
        send(buf);
    }

    public static void reset() {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeByte(ModNetworking.RESET);
        send(buf);
    }

    public static int orbTargetSlot(int years) {
        if (years <= 0) return -1;
        RingSlot[] rings = resources.rings();
        for (int i = 0; i < rings.length; i++) if (!rings[i].occupied()) return i;
        int weakest = 0;
        for (int i = 1; i < rings.length; i++) if (rings[i].years() < rings[weakest].years()) weakest = i;
        return years > rings[weakest].years() ? weakest : -1;
    }

    public static int orbSafeLimit(int slot) {
        if (slot < 0) return 0;
        if (resources.training()) return Integer.MAX_VALUE;
        return RingAgeTier.safeAgeLimit(slot, resources.rank(), resources.bloodlineSeals(),
            resources.battleArmorWord(), resources.spiritPower(), resources.whaleGlueBonus());
    }

    public static Component orbTitle(RingSlot ring) {
        var title = Component.translatable("progression.dragonking.orb_title",
            Component.translatable(ring.tier().key()), ring.originName(), ring.years())
            .withStyle(style -> style.withColor(ring.tier().highlightColor));
        if (ring.thunderAffinity()) title.append(Component.literal(" ⚡").withStyle(ChatFormatting.AQUA));
        return title;
    }

    public static Component orbStatus(RingSlot ring, boolean claimed) {
        if (claimed) return Component.translatable("progression.dragonking.orb_claimed_short").withStyle(ChatFormatting.GOLD);
        if (resources.training()) return Component.translatable("progression.dragonking.orb_safe_training").withStyle(ChatFormatting.GREEN);
        int slot = orbTargetSlot(ring.years());
        if (slot < 0) return Component.translatable("progression.dragonking.orb_full_weaker").withStyle(ChatFormatting.GRAY);
        int safeLimit = orbSafeLimit(slot);
        if (ring.years() <= safeLimit) {
            return Component.translatable("progression.dragonking.orb_safe_absorb", slot + 1, safeLimit).withStyle(ChatFormatting.GREEN);
        }
        return Component.translatable("progression.dragonking.orb_risky_absorb", ring.years() - safeLimit, safeLimit)
            .withStyle(ChatFormatting.RED);
    }

    private static void send(FriendlyByteBuf buf) {
        if (ClientPlayNetworking.canSend(ModNetworking.REQUEST)) ClientPlayNetworking.send(ModNetworking.REQUEST, buf);
        else buf.release();
    }
}
