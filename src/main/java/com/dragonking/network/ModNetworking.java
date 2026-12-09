package com.dragonking.network;

import com.dragonking.DragonKingMod;
import com.dragonking.combat.DragonGodTransformation;
import com.dragonking.combat.PlayerSoulState;
import com.dragonking.combat.RingAgeTier;
import com.dragonking.combat.RingSlot;
import com.dragonking.combat.SoulBoneSlot;
import com.dragonking.combat.SoulBoneType;
import com.dragonking.combat.SoulRealm;
import com.dragonking.combat.SoulSkillRegistry;
import com.dragonking.combat.PlayerSoulState.Cast;
import com.dragonking.combat.SoulSkillRegistry.Combat;
import com.dragonking.combat.SoulSkillRegistry.Buff;
import com.dragonking.combat.SoulSkillRegistry.Skill;
import com.dragonking.combat.SoulSkillRegistry.System;
import com.dragonking.combat.SoulStateManager;
import com.dragonking.combat.SpiritSoulKind;
import com.dragonking.combat.TangSectArt;
import com.dragonking.forge.BlacksmithRank;
import com.dragonking.item.BattleArmorHelper;
import com.dragonking.menu.SpiritForgeMenu;
import com.dragonking.story.StoryChapter;
import com.dragonking.story.StoryNpcKind;
import com.dragonking.story.TangWulinStoryManager;
import com.dragonking.story.TangWulinStoryManager.DialogueChoice;
import com.dragonking.story.TangWulinStoryManager.DialoguePayload;
import com.dragonking.story.TangWulinStoryState;
import com.dragonking.world.DouluoGeography;
import com.dragonking.world.DouluoGeography.Landmark;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class ModNetworking {
    public static final ResourceLocation REQUEST = DragonKingMod.id("request");
    public static final ResourceLocation STATE = DragonKingMod.id("state");
    public static final ResourceLocation VISUAL = DragonKingMod.id("visual");
    public static final ResourceLocation TRIAL_STATE = DragonKingMod.id("trial_state");
    public static final int CAST = 0;
    public static final int SELECT = 1;
    public static final int RESET = 2;
    public static final int MEDITATE = 3;
    public static final int ARMOR_JUMP = 4;
    public static final int CAST_SKILL = 5;
    public static final int EQUIP_HOTBAR = 6;
    public static final int SUMMON_SPIRIT = 7;
    public static final int ENGRAVE_ARMOR = 8;
    public static final int ASCEND_RING = 9;
    public static final int UNEQUIP_BONE = 10;
    public static final int TOGGLE_BATTLE_ARMOR = 11;
    public static final int EXTRACT_BATTLE_ARMOR = 12;
    public static final int CONDENSE_CORE = 13;
    public static final int CAST_TANG_ART = 14;
    public static final int SELECT_TANG_ART = 15;
    public static final int CONTRACT_SPIRIT = 16;
    public static final int ASCEND_SPIRIT_BOND = 17;
    public static final int TRIGGER_DRAGON_GOD = 18;
    public static final int STORY_START = 19;
    public static final int STORY_TRAVEL = 20;
    public static final int STORY_CHOICE = 21;
    public static final ResourceLocation OPEN_PANEL = DragonKingMod.id("open_panel");
    public static final ResourceLocation OPEN_CHRONICLE = DragonKingMod.id("open_chronicle");
    public static final ResourceLocation STORY_STATE = DragonKingMod.id("story_state");
    public static final ResourceLocation STORY_DIALOGUE = DragonKingMod.id("story_dialogue");
    public static final ResourceLocation MILESTONE_BANNER = DragonKingMod.id("milestone_banner");
    public static final ResourceLocation BEAST_TREMOR = DragonKingMod.id("beast_tremor");
    public static final ResourceLocation HAMMER_SMASH = DragonKingMod.id("hammer_smash");
    public static final ResourceLocation DAMAGE_POPUP = DragonKingMod.id("damage_popup");
    public static final ResourceLocation INSPECT_TARGET = DragonKingMod.id("inspect_target");
    private static final int VAULT_SLOTS = 4;
    private static final int VAULT_MANIFESTED = 1 << 12;

    public static void sendDamagePopup(ServerPlayer attacker, LivingEntity target, float amount, int colorRgb) {
        DamagePopup popup = new DamagePopup(target.getX(), target.getY() + target.getBbHeight() * .85,
            target.getZ(), amount, colorRgb);
        sendDamagePopup(attacker, popup);
        for (ServerPlayer observer : PlayerLookup.tracking(target)) {
            if (observer != attacker) sendDamagePopup(observer, popup);
        }
    }

    private static void sendDamagePopup(ServerPlayer recipient, DamagePopup popup) {
        if (!ServerPlayNetworking.canSend(recipient, DAMAGE_POPUP)) return;
        FriendlyByteBuf buffer = PacketByteBufs.create();
        writeDamagePopup(buffer, popup);
        ServerPlayNetworking.send(recipient, DAMAGE_POPUP, buffer);
    }

    static void writeDamagePopup(FriendlyByteBuf buffer, DamagePopup popup) {
        buffer.writeDouble(popup.x()).writeDouble(popup.y()).writeDouble(popup.z());
        buffer.writeFloat(popup.amount()).writeInt(popup.color());
    }

    public static DamagePopup readDamagePopup(FriendlyByteBuf buffer) {
        return new DamagePopup(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
            buffer.readFloat(), buffer.readInt());
    }

    public record DamagePopup(double x, double y, double z, float amount, int color) {}

    public static void sendInspectTarget(ServerPlayer player, LivingEntity target) {
        if (!ServerPlayNetworking.canSend(player, INSPECT_TARGET)) return;
        FriendlyByteBuf buffer = PacketByteBufs.create();
        buffer.writeVarInt(target.getId());
        ServerPlayNetworking.send(player, INSPECT_TARGET, buffer);
    }

    public static void sendHammerSmash(ServerPlayer player) {
        sendHammerSmash(player, player);
        for (ServerPlayer observer : PlayerLookup.tracking(player)) sendHammerSmash(observer, player);
    }

    private static void sendHammerSmash(ServerPlayer observer, ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(observer, HAMMER_SMASH)) return;
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeResourceLocation(player.level().dimension().location());
        buf.writeVarInt(player.getId());
        ServerPlayNetworking.send(observer, HAMMER_SMASH, buf);
    }

    public static void sendBeastTremor(ServerPlayer player, float strength) {
        if (ServerPlayNetworking.canSend(player, BEAST_TREMOR)) {
            FriendlyByteBuf buffer = PacketByteBufs.create();
            buffer.writeFloat(strength);
            ServerPlayNetworking.send(player, BEAST_TREMOR, buffer);
        }
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(REQUEST, (server, player, handler, buffer, response) -> {
            if (!buffer.isReadable()) return;
            int action = buffer.readUnsignedByte();
            switch (action) {
                case CAST -> {
                    if (buffer.readableBytes() != 1) return;
                    int index = buffer.readUnsignedByte();
                    if (index < SoulSkillRegistry.HOTBAR_SIZE) server.execute(() -> SoulStateManager.castHotbar(player, index));
                }
                case CAST_SKILL, EQUIP_HOTBAR -> {
                    if (buffer.readableBytes() != SoulSkillRegistry.ID_LENGTH + (action == CAST_SKILL ? 1 : 2)) return;
                    int index = action == EQUIP_HOTBAR ? buffer.readUnsignedByte() : 0;
                    if (index >= SoulSkillRegistry.HOTBAR_SIZE) return;
                    Skill skill;
                    try {
                        skill = SoulSkillRegistry.byId(buffer.readUtf(SoulSkillRegistry.ID_LENGTH));
                    } catch (IndexOutOfBoundsException | DecoderException malformed) {
                        return;
                    }
                    if (skill == null || buffer.isReadable()) return;
                    if (action == CAST_SKILL) server.execute(() -> SoulStateManager.requestCast(player, skill));
                    else server.execute(() -> SoulStateManager.equipHotbar(player, index, skill));
                }
                case SELECT -> {
                    if (buffer.readableBytes() != 2) return;
                    int system = buffer.readUnsignedByte();
                    int slot = buffer.readUnsignedByte();
                    if (system <= 1 && slot < 9) server.execute(() -> SoulStateManager.select(player, System.values()[system], slot));
                }
                case RESET -> {
                    if (!buffer.isReadable()) server.execute(() -> SoulStateManager.reset(player, true));
                }
                case MEDITATE -> {
                    if (!buffer.isReadable()) server.execute(() -> SoulStateManager.toggleMeditation(player));
                }
                case ARMOR_JUMP -> {
                    if (buffer.readableBytes() != 1) return;
                    boolean held = buffer.readBoolean();
                    server.execute(() -> SoulStateManager.armorJumpInput(player, held));
                }
                case SUMMON_SPIRIT -> {
                    if (buffer.readableBytes() != 1) return;
                    int ordinal = buffer.readByte();
                    if (ordinal == -1) server.execute(() -> SoulStateManager.cycleSpirit(player));
                    else if (SpiritSoulKind.validOrdinal(ordinal)) {
                        server.execute(() -> SoulStateManager.summonSpirit(player, SpiritSoulKind.byOrdinal(ordinal)));
                    }
                }
                case CONTRACT_SPIRIT, ASCEND_SPIRIT_BOND -> {
                    if (buffer.readableBytes() != 1) return;
                    SpiritSoulKind kind = SpiritSoulKind.byOrdinal(buffer.readUnsignedByte());
                    if (kind == SpiritSoulKind.NONE) return;
                    if (action == CONTRACT_SPIRIT) server.execute(() -> SoulStateManager.contractSpirit(player, kind));
                    else server.execute(() -> SoulStateManager.ascendSpiritBond(player, kind));
                }
                case ENGRAVE_ARMOR -> {
                    int menuId;
                    String input;
                    try {
                        menuId = buffer.readVarInt();
                        input = buffer.readUtf(BattleArmorHelper.MAX_WORD_NAME_UTF16_LENGTH);
                    } catch (RuntimeException malformed) {
                        return;
                    }
                    if (buffer.isReadable()) return;
                    String name = BattleArmorHelper.sanitizeWordName(input);
                    if (name.isEmpty()) return;
                    server.execute(() -> {
                        if (player.containerMenu instanceof SpiritForgeMenu menu && menu.containerId == menuId) {
                            menu.engrave(player, name);
                        }
                    });
                }
                case ASCEND_RING -> {
                    if (buffer.readableBytes() != 1) return;
                    int slot = buffer.readUnsignedByte();
                    if (slot < RingSlot.COUNT) server.execute(() -> SoulStateManager.ascendRing(player, slot));
                }
                case UNEQUIP_BONE -> {
                    if (buffer.readableBytes() != 1) return;
                    int ordinal = buffer.readUnsignedByte();
                    SoulBoneSlot[] slots = SoulBoneSlot.values();
                    if (ordinal < slots.length) server.execute(() -> SoulStateManager.unequipBone(player, slots[ordinal]));
                }
                case TOGGLE_BATTLE_ARMOR -> {
                    if (!buffer.isReadable()) server.execute(() -> SoulStateManager.toggleBattleArmor(player));
                }
                case EXTRACT_BATTLE_ARMOR -> {
                    if (!buffer.isReadable()) server.execute(() -> SoulStateManager.extractVaultArmor(player));
                }
                case CONDENSE_CORE -> {
                    if (!buffer.isReadable()) server.execute(() -> SoulStateManager.condenseSoulCore(player));
                }
                case TRIGGER_DRAGON_GOD -> {
                    if (!buffer.isReadable()) server.execute(() -> DragonGodTransformation.trigger(player));
                }
                case CAST_TANG_ART, SELECT_TANG_ART -> {
                    if (buffer.readableBytes() != 1) return;
                    int ordinal = buffer.readByte();
                    if (action == CAST_TANG_ART && (ordinal == -1 || TangSectArt.validOrdinal(ordinal))) {
                        server.execute(() -> SoulStateManager.castTangArt(player, ordinal));
                    } else if (action == SELECT_TANG_ART && TangSectArt.validOrdinal(ordinal)) {
                        server.execute(() -> SoulStateManager.selectTangArt(player, ordinal));
                    }
                }
                case STORY_START -> {
                    if (buffer.readableBytes() != 1) return;
                    boolean freshLife = buffer.readBoolean();
                    server.execute(() -> TangWulinStoryManager.startStory(player, freshLife));
                }
                case STORY_TRAVEL -> {
                    if (buffer.readableBytes() != 1) return;
                    int ordinal = buffer.readUnsignedByte();
                    Landmark[] landmarks = Landmark.values();
                    if (ordinal < landmarks.length) {
                        server.execute(() -> TangWulinStoryManager.travelToLandmark(player, landmarks[ordinal]));
                    }
                }
                case STORY_CHOICE -> {
                    int npcId;
                    String choiceId;
                    try {
                        npcId = buffer.readVarInt();
                        choiceId = buffer.readUtf(64);
                    } catch (RuntimeException malformed) {
                        return;
                    }
                    if (buffer.isReadable()) return;
                    server.execute(() -> TangWulinStoryManager.handleDialogueChoice(player, npcId, choiceId));
                }
                default -> { }
            }
        });
    }

    public static void sendState(ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(player, STATE)) return;
        PlayerSoulState state = SoulStateManager.state(player);
        FriendlyByteBuf buf = PacketByteBufs.create();
        writeState(buf, state, state.effectiveCustomName(player));
        ServerPlayNetworking.send(player, STATE, buf);
    }

    static void writeState(FriendlyByteBuf buf, PlayerSoulState state, String customArmorName) {
        buf.writeFloat(state.soulPower()).writeFloat(state.soulCapacity());
        buf.writeFloat(state.bloodlinePower()).writeFloat(state.bloodlineCapacity());
        buf.writeVarInt(state.rank()).writeVarInt(state.soulXp()).writeVarInt(state.xpToNext());
        buf.writeByte(state.bloodlineSeals()).writeByte(state.battleArmorWord());
        buf.writeBoolean(state.trainingMode()).writeBoolean(state.meditating());
        buf.writeVarInt(state.absorbingTicks()).writeVarInt(state.absorbingTargetEntityId());
        buf.writeByte(state.activeSystem().ordinal()).writeByte(state.selectedSlot());
        for (int i = 0; i < SoulSkillRegistry.COUNT; i++) buf.writeVarInt(state.cooldown(i));
        for (int i = 0; i < SoulSkillRegistry.HOTBAR_SIZE; i++) buf.writeUtf(state.equippedSkill(i), SoulSkillRegistry.ID_LENGTH);
        buf.writeByte(state.buffMask());
        for (int i = 0; i < RingSlot.COUNT; i++) {
            RingSlot ring = state.ring(i);
            buf.writeByte(ring.tier().ordinal());
            buf.writeVarInt(ring.years())
                .writeUtf(ring.beastKey(), RingSlot.MAX_BEAST_KEY_LENGTH).writeBoolean(ring.thunderAffinity());
        }
        for (SoulBoneSlot slot : SoulBoneSlot.values()) buf.writeByte(state.bone(slot).ordinal());
        buf.writeByte(state.summonedSpirit().ordinal());
        buf.writeUtf(customArmorName, BattleArmorHelper.MAX_WORD_NAME_UTF16_LENGTH);
        buf.writeVarInt(state.ascensionEnergy()).writeVarInt(state.forgedCount());
        short vaultMask = packVault(state);
        for (int i = 0; i < VAULT_SLOTS; i++) buf.writeByte((vaultMask >> (3 * i)) & 7);
        buf.writeBoolean(state.battleArmorManifested());
        buf.writeBoolean(state.empressAwakened()).writeShort(state.spiritPower()).writeByte(state.soulCores());
        buf.writeByte(state.selectedTangArt());
        for (TangSectArt art : TangSectArt.values()) buf.writeByte(state.tangCooldown(art));
        buf.writeBoolean(state.jadeHandActive());
        buf.writeInt(state.spiritContractMask());
        buf.writeBoolean(state.silverResonance()).writeShort(state.dragonGodTicks()).writeShort(state.dragonGodCooldown());
        buf.writeByte(state.spiritEvolution()).writeShort(state.bloodlineBerserkTicks()).writeByte(state.mechaTier());
        buf.writeByte(state.highestForgedWord());
        buf.writeVarInt(state.whaleGlueBonus());
    }

    public static void sendTrialState(ServerPlayer player, TrialState state) {
        if (!ServerPlayNetworking.canSend(player, TRIAL_STATE)) return;
        FriendlyByteBuf buf = PacketByteBufs.create();
        writeTrialState(buf, state);
        ServerPlayNetworking.send(player, TRIAL_STATE, buf);
    }

    static void writeTrialState(FriendlyByteBuf buf, TrialState state) {
        buf.writeBoolean(state.active());
        writeVector(buf, state.center());
        buf.writeFloat(state.radius()).writeInt(state.wave()).writeInt(state.ticksLeft());
    }

    public static TrialState readTrialState(FriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        Vec3 center = readVector(buf);
        return new TrialState(active, center, buf.readFloat(), buf.readInt(), buf.readInt());
    }

    public record TrialState(boolean active, Vec3 center, float radius, int wave, int ticksLeft) {
        public static final TrialState INACTIVE = new TrialState(false, Vec3.ZERO, 0, 0, 0);
    }

    public static void openPanel(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, OPEN_PANEL)) {
            ServerPlayNetworking.send(player, OPEN_PANEL, PacketByteBufs.create());
        }
    }

    public static void openChronicle(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, OPEN_CHRONICLE)) {
            ServerPlayNetworking.send(player, OPEN_CHRONICLE, PacketByteBufs.create());
        }
    }

    public static void sendStoryState(ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(player, STORY_STATE)) return;
        PlayerSoulState state = SoulStateManager.state(player);
        TangWulinStoryState story = state.story();
        StoryChapter chapter = story.chapter();
        boolean inDouluo = DouluoGeography.isDouluoWorld(player.serverLevel());
        var guidance = TangWulinStoryManager.currentGuidance(player, state);
        StoryNpcKind targetNpc = guidance.npc();
        Vec3 guide = targetNpc.spawnPosForChapter(chapter.number);
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(story.active());
        buf.writeByte(chapter.number);
        buf.writeInt(story.flags());
        buf.writeInt(story.unlockedLandmarks());
        buf.writeVarInt(story.mealsEaten());
        buf.writeVarInt(Math.max(0, state.forgedCount() - story.forgeBaseline()));
        buf.writeVarInt(story.evilKills());
        buf.writeVarInt(story.abyssKills());
        buf.writeBoolean(inDouluo);
        buf.writeByte(targetNpc.ordinal());
        buf.writeUtf(guidance.objectiveKey(), 96);
        buf.writeDouble(guide.x).writeDouble(guide.y).writeDouble(guide.z);
        buf.writeByte(story.militaryRank());
        buf.writeVarInt(story.militaryMerit());
        buf.writeByte(story.tridentTrial());
        ServerPlayNetworking.send(player, STORY_STATE, buf);
        TangWulinStoryManager.recordSentGuidance(story, guidance);
    }

    public static StorySync readStoryState(FriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        StoryChapter chapter = StoryChapter.byNumber(buf.readUnsignedByte());
        int flags = buf.readInt();
        int unlockedLandmarks = buf.readInt();
        int mealsEaten = buf.readVarInt();
        int forgeDone = buf.readVarInt();
        int evilKills = buf.readVarInt();
        int abyssKills = buf.readVarInt();
        boolean inDouluo = buf.readBoolean();
        StoryNpcKind targetNpc = StoryNpcKind.byOrdinal(buf.readUnsignedByte());
        String objectiveKey = buf.readUtf(96);
        double gx = buf.readDouble();
        double gy = buf.readDouble();
        double gz = buf.readDouble();
        int militaryRank = buf.isReadable() ? Math.min(6, buf.readUnsignedByte()) : 0;
        int militaryMerit = buf.isReadable() ? Math.max(0, buf.readVarInt()) : 0;
        int tridentTrial = buf.isReadable() ? Math.min(9, buf.readUnsignedByte()) : 0;
        return new StorySync(active, chapter, flags, unlockedLandmarks, mealsEaten, forgeDone, evilKills, abyssKills,
            inDouluo, targetNpc, objectiveKey, gx, gy, gz, militaryRank, militaryMerit, tridentTrial);
    }

    public record StorySync(boolean active, StoryChapter chapter, int flags, int unlockedLandmarks,
                            int mealsEaten, int forgeDone, int evilKills, int abyssKills, boolean inDouluo,
                            StoryNpcKind targetNpc, String objectiveKey, double guideX, double guideY, double guideZ,
                            int militaryRank, int militaryMerit, int tridentTrial) {
        public static final StorySync INACTIVE = new StorySync(false, StoryChapter.CH1_AOLAI_AWAKENING, 0, 0,
            0, 0, 0, 0, false, StoryNpcKind.LANG_YUE, "story.dragonking.obj.inactive", 0, 69, 0, 0, 0, 0);

        public boolean isLandmarkUnlocked(Landmark lm) {
            return (unlockedLandmarks & (1 << lm.ordinal())) != 0;
        }
    }

    public static void sendMilestoneBanner(ServerPlayer player, String titleKey, String subKey, int accentColor) {
        if (!ServerPlayNetworking.canSend(player, MILESTONE_BANNER)) return;
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeUtf(titleKey, 96).writeUtf(subKey, 128).writeInt(accentColor);
        ServerPlayNetworking.send(player, MILESTONE_BANNER, buf);
    }

    public static MilestoneBanner readMilestoneBanner(FriendlyByteBuf buf) {
        return new MilestoneBanner(buf.readUtf(96), buf.readUtf(128), buf.readInt());
    }

    public record MilestoneBanner(String titleKey, String subKey, int accentColor) {}

    public static void sendStoryDialogue(ServerPlayer player, DialoguePayload payload) {
        if (!ServerPlayNetworking.canSend(player, STORY_DIALOGUE)) return;
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(payload.npcEntityId());
        buf.writeByte(payload.speaker().ordinal());
        buf.writeByte(Math.min(12, payload.lines().size()));
        for (int i = 0; i < Math.min(12, payload.lines().size()); i++) {
            buf.writeComponent(payload.lines().get(i));
        }
        buf.writeByte(Math.min(4, payload.choices().size()));
        for (int i = 0; i < Math.min(4, payload.choices().size()); i++) {
            DialogueChoice choice = payload.choices().get(i);
            buf.writeUtf(choice.actionId(), 64);
            buf.writeComponent(choice.label());
        }
        ServerPlayNetworking.send(player, STORY_DIALOGUE, buf);
    }

    public static DialoguePayload readStoryDialogue(FriendlyByteBuf buf) {
        int npcId = buf.readVarInt();
        StoryNpcKind speaker = StoryNpcKind.byOrdinal(buf.readUnsignedByte());
        int lineCount = buf.readUnsignedByte();
        List<Component> lines = new ArrayList<>(lineCount);
        for (int i = 0; i < lineCount; i++) lines.add(buf.readComponent());
        int choiceCount = buf.readUnsignedByte();
        List<DialogueChoice> choices = new ArrayList<>(choiceCount);
        for (int i = 0; i < choiceCount; i++) choices.add(new DialogueChoice(buf.readUtf(64), buf.readComponent()));
        return new DialoguePayload(npcId, speaker, lines, choices);
    }

    public static OwnerState readState(FriendlyByteBuf buf) {
        float soul = buf.readFloat();
        float soulMax = buf.readFloat();
        float bloodline = buf.readFloat();
        float bloodlineMax = buf.readFloat();
        int rank = buf.readVarInt();
        int soulXp = buf.readVarInt();
        int xpToNext = buf.readVarInt();
        int seals = buf.readUnsignedByte();
        int armor = buf.readUnsignedByte();
        boolean training = buf.readBoolean();
        boolean meditating = buf.readBoolean();
        int absorbingTicks = buf.readVarInt();
        int absorbingOrbId = buf.readVarInt();
        System system = System.values()[buf.readUnsignedByte()];
        int slot = buf.readUnsignedByte();
        int[] cooldowns = new int[SoulSkillRegistry.COUNT];
        for (int i = 0; i < cooldowns.length; i++) cooldowns[i] = buf.readVarInt();
        String[] hotbar = new String[SoulSkillRegistry.HOTBAR_SIZE];
        for (int i = 0; i < hotbar.length; i++) hotbar[i] = buf.readUtf(SoulSkillRegistry.ID_LENGTH);
        int buffMask = buf.readUnsignedByte();
        RingSlot[] rings = new RingSlot[RingSlot.COUNT];
        for (int i = 0; i < rings.length; i++) {
            rings[i] = new RingSlot(RingAgeTier.byOrdinal(buf.readUnsignedByte()), buf.readVarInt(),
                buf.readUtf(RingSlot.MAX_BEAST_KEY_LENGTH), buf.readBoolean());
        }
        byte[] bones = new byte[SoulBoneSlot.COUNT];
        if (buf.readableBytes() >= bones.length) buf.readBytes(bones);
        SpiritSoulKind spirit = buf.isReadable() ? SpiritSoulKind.byOrdinal(buf.readUnsignedByte()) : SpiritSoulKind.NONE;
        String customArmorName = buf.isReadable() ? buf.readUtf(BattleArmorHelper.MAX_WORD_NAME_UTF16_LENGTH) : "";
        int ascensionEnergy = buf.isReadable() ? Math.max(0, buf.readVarInt()) : 0;
        int forgedCount = buf.isReadable() ? Math.max(0, buf.readVarInt()) : 0;
        byte[] vaultWords = new byte[VAULT_SLOTS];
        boolean battleArmorManifested = true;
        if (buf.readableBytes() >= VAULT_SLOTS + 1) {
            buf.readBytes(vaultWords);
            battleArmorManifested = buf.readBoolean();
        }
        boolean empressAwakened = rank >= 30;
        int spiritPower = 0;
        int soulCores = 0;
        byte selectedTangArt = 0;
        int[] tangCooldowns = new int[TangSectArt.COUNT];
        boolean jadeHandActive = false;
        if (buf.isReadable(6 + TangSectArt.COUNT)) {
            empressAwakened = buf.readBoolean();
            spiritPower = Math.min(PlayerSoulState.MAX_SPIRIT_POWER, buf.readUnsignedShort());
            soulCores = Math.min(3, buf.readUnsignedByte());
            selectedTangArt = (byte) TangSectArt.byOrdinal(buf.readUnsignedByte()).ordinal();
            for (TangSectArt art : TangSectArt.values()) {
                tangCooldowns[art.ordinal()] = Math.min(art.cooldownTicks(), buf.readUnsignedByte());
            }
            jadeHandActive = buf.readBoolean();
        }
        int spiritContractMask = buf.isReadable(Integer.BYTES) ? buf.readInt() : 0;
        boolean silverResonance = buf.isReadable() && buf.readBoolean();
        int dragonGodTicks = readDragonGodTicks(buf);
        int dragonGodCooldown = buf.isReadable(Short.BYTES)
            ? Math.min(PlayerSoulState.DRAGON_GOD_COOLDOWN, buf.readUnsignedShort()) : 0;
        int spiritEvolution = buf.isReadable() ? Math.min(3, buf.readUnsignedByte()) : 0;
        int bloodlineBerserkTicks = buf.isReadable(Short.BYTES) ? Math.min(240, buf.readUnsignedShort()) : 0;
        int mechaTier = buf.isReadable() ? Math.min(3, buf.readUnsignedByte()) : 0;
        int highestForgedWord = buf.isReadable() ? Math.min(4, buf.readUnsignedByte()) : 0;
        int whaleGlueBonus = buf.isReadable() ? Math.max(0, Math.min(12_000, buf.readVarInt())) : 0;
        return new OwnerState(soul, soulMax, bloodline, bloodlineMax, rank, soulXp, xpToNext, seals, armor, training,
            meditating, absorbingTicks, absorbingOrbId, system, slot, cooldowns, hotbar, buffMask, rings, bones, spirit,
            customArmorName, ascensionEnergy, forgedCount, vaultWords, battleArmorManifested, empressAwakened, spiritPower,
            soulCores, selectedTangArt, tangCooldowns, jadeHandActive, spiritContractMask, silverResonance, dragonGodTicks,
            dragonGodCooldown, spiritEvolution, bloodlineBerserkTicks, mechaTier, highestForgedWord, whaleGlueBonus);
    }

    public static void sendVisual(ServerPlayer observer, ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(observer, VISUAL)) return;
        PlayerSoulState state = SoulStateManager.state(player);
        FriendlyByteBuf buf = PacketByteBufs.create();
        writeVisual(buf, player.level().dimension().location(), player.getId(), state);
        ServerPlayNetworking.send(observer, VISUAL, buf);
    }

    static void writeVisual(FriendlyByteBuf buf, ResourceLocation dimension, int playerId, PlayerSoulState state) {
        Cast cast = state.cast();
        buf.writeResourceLocation(dimension);
        buf.writeVarInt(playerId);
        buf.writeByte(state.activeSystem().ordinal());
        buf.writeByte(state.selectedSlot());
        buf.writeVarInt(state.goldenClawTicks());
        buf.writeVarInt(state.blueSilverActiveTicks());
        buf.writeBoolean(cast != null);
        if (cast != null) {
            buf.writeVarInt(cast.sequence);
            buf.writeByte(cast.combat.ordinal());
            buf.writeUtf(cast.skillId, SoulSkillRegistry.ID_LENGTH);
            buf.writeByte(cast.tick);
            writeVector(buf, cast.origin);
            writeVector(buf, cast.forward);
            writeVector(buf, cast.focus);
            writeVector(buf, cast.ground);
        }
        buf.writeVarInt(state.rank()).writeByte(state.bloodlineSeals()).writeByte(state.battleArmorWord());
        buf.writeBoolean(state.trainingMode()).writeBoolean(state.meditating());
        buf.writeVarInt(state.absorbingTicks()).writeVarInt(state.absorbingTargetEntityId());
        for (int i = 0; i < RingSlot.COUNT; i++) buf.writeByte(state.ring(i).tier().ordinal());
        int mask = state.buffMask();
        buf.writeByte(mask);
        if (Buff.GOLDEN_DOMAIN.active(mask)) writeVector(buf, state.domainCenter());
        if (Buff.NATURE.active(mask)) writeVector(buf, state.natureCenter());
        buf.writeByte(state.counterTicks());
        buf.writeByte(state.externalBone().ordinal());
        buf.writeShort(packVault(state));
        buf.writeBoolean(state.empressAwakened()).writeBoolean(state.jadeHandActive()).writeByte(state.ghostDodgeTicks());
        buf.writeBoolean(state.silverResonance()).writeShort(state.dragonGodTicks());
        buf.writeByte(state.spiritEvolution()).writeShort(state.bloodlineBerserkTicks()).writeByte(state.mechaTier());
    }

    private static short packVault(PlayerSoulState state) {
        int mask = state.battleArmorManifested() ? VAULT_MANIFESTED : 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.ARMOR) mask |= (state.vaultWord(slot) & 7) << (3 * slot.getIndex());
        }
        return (short) mask;
    }

    public static void broadcastVisual(ServerPlayer player) {
        sendVisual(player, player);
        for (ServerPlayer observer : PlayerLookup.tracking(player)) sendVisual(observer, player);
    }

    public static Visual readVisual(FriendlyByteBuf buf) {
        ResourceLocation dimension = buf.readResourceLocation();
        int player = buf.readVarInt();
        System system = System.values()[buf.readUnsignedByte()];
        int slot = buf.readUnsignedByte();
        int claw = buf.readVarInt();
        int blue = buf.readVarInt();
        ViewCast cast = buf.readBoolean() ? new ViewCast(buf.readVarInt(), Combat.byId(buf.readUnsignedByte()),
            buf.readUtf(SoulSkillRegistry.ID_LENGTH), buf.readUnsignedByte(),
            readVector(buf), readVector(buf), readVector(buf), readVector(buf)) : null;
        int rank = buf.readVarInt();
        int seals = buf.readUnsignedByte();
        int armor = buf.readUnsignedByte();
        boolean training = buf.readBoolean();
        boolean meditating = buf.readBoolean();
        int ticks = buf.readVarInt();
        int orb = buf.readVarInt();
        RingAgeTier[] tiers = new RingAgeTier[RingSlot.COUNT];
        for (int i = 0; i < tiers.length; i++) tiers[i] = RingAgeTier.byOrdinal(buf.readUnsignedByte());
        int mask = buf.readUnsignedByte();
        Vec3 domain = Buff.GOLDEN_DOMAIN.active(mask) ? readVector(buf) : Vec3.ZERO;
        Vec3 nature = Buff.NATURE.active(mask) ? readVector(buf) : Vec3.ZERO;
        int counterTicks = buf.readUnsignedByte();
        byte externalBone = buf.isReadable() ? buf.readByte() : 0;
        short vaultMask = buf.readableBytes() >= Short.BYTES ? buf.readShort() : 0;
        boolean empressAwakened = buf.isReadable() ? buf.readBoolean() : rank >= 30;
        boolean jadeHandActive = buf.isReadable() && buf.readBoolean();
        int ghostDodgeTicks = buf.isReadable() ? Math.min(40, buf.readUnsignedByte()) : 0;
        boolean silverResonance = buf.isReadable() && buf.readBoolean();
        int dragonGodTicks = readDragonGodTicks(buf);
        int spiritEvolution = buf.isReadable() ? Math.min(3, buf.readUnsignedByte()) : 0;
        int bloodlineBerserkTicks = buf.isReadable(Short.BYTES) ? Math.min(240, buf.readUnsignedShort()) : 0;
        int mechaTier = buf.isReadable() ? Math.min(3, buf.readUnsignedByte()) : 0;
        return new Visual(dimension, player, system, slot, claw, blue, cast, rank, seals, armor, training, meditating, ticks, orb,
            tiers, mask, domain, nature, counterTicks, externalBone, vaultMask, empressAwakened, jadeHandActive, ghostDodgeTicks,
            silverResonance, dragonGodTicks, spiritEvolution, bloodlineBerserkTicks, mechaTier);
    }

    private static int readDragonGodTicks(FriendlyByteBuf buf) {
        return buf.isReadable(Short.BYTES) ? Math.min(PlayerSoulState.DRAGON_GOD_DURATION, buf.readUnsignedShort()) : 0;
    }

    public record OwnerState(float soul, float soulMax, float bloodline, float bloodlineMax, int rank, int soulXp,
                             int xpToNext, int bloodlineSeals, int battleArmorWord, boolean training, boolean meditating,
                             int absorbingTicks, int absorbingOrbId, System system, int slot, int[] skillCooldowns,
                             String[] hotbar, int buffMask, RingSlot[] rings, byte[] bones, SpiritSoulKind summonedSpirit,
                             String customArmorName, int ascensionEnergy, int forgedCount, byte[] vaultWords,
                             boolean battleArmorManifested, boolean empressAwakened, int spiritPower, int soulCores,
                             byte selectedTangArt, int[] tangCooldowns, boolean jadeHandActive, int spiritContractMask,
                             boolean silverResonance, int dragonGodTicks, int dragonGodCooldown,
                             int spiritEvolution, int bloodlineBerserkTicks, int mechaTier, int highestForgedWord,
                             int whaleGlueBonus) {
        public OwnerState withSelection(System system, int slot) {
            return new OwnerState(soul, soulMax, bloodline, bloodlineMax, rank, soulXp, xpToNext, bloodlineSeals, battleArmorWord,
                training, meditating, absorbingTicks, absorbingOrbId, system, slot, skillCooldowns, hotbar, buffMask, rings, bones,
                summonedSpirit, customArmorName, ascensionEnergy, forgedCount, vaultWords, battleArmorManifested,
                empressAwakened, spiritPower, soulCores, selectedTangArt, tangCooldowns, jadeHandActive, spiritContractMask,
                silverResonance, dragonGodTicks, dragonGodCooldown, spiritEvolution, bloodlineBerserkTicks, mechaTier,
                highestForgedWord, whaleGlueBonus);
        }

        public OwnerState withTangSelection(int ordinal) {
            return new OwnerState(soul, soulMax, bloodline, bloodlineMax, rank, soulXp, xpToNext, bloodlineSeals, battleArmorWord,
                training, meditating, absorbingTicks, absorbingOrbId, system, slot, skillCooldowns, hotbar, buffMask, rings, bones,
                summonedSpirit, customArmorName, ascensionEnergy, forgedCount, vaultWords, battleArmorManifested,
                empressAwakened, spiritPower, soulCores, (byte) ordinal, tangCooldowns, jadeHandActive, spiritContractMask,
                silverResonance, dragonGodTicks, dragonGodCooldown, spiritEvolution, bloodlineBerserkTicks, mechaTier,
                highestForgedWord, whaleGlueBonus);
        }

        public int vaultPieceCount() {
            int count = 0;
            for (byte word : vaultWords) if (word > 0) count++;
            return count;
        }

        public boolean hasVaultArmor() { return vaultPieceCount() > 0; }

        public BlacksmithRank blacksmithRank() { return BlacksmithRank.effectiveRank(forgedCount, highestForgedWord); }

        public RingAgeTier[] tiers() {
            RingAgeTier[] result = new RingAgeTier[rings.length];
            for (int i = 0; i < rings.length; i++) result[i] = rings[i].tier();
            return result;
        }

        public int unlockedRings() { return RingSlot.countOccupied(rings); }

        public SoulBoneType bone(SoulBoneSlot slot) { return SoulBoneType.forSlot(bones[slot.ordinal()], slot); }

        public SoulBoneType equippedExternalBone() { return bone(SoulBoneSlot.EXTERNAL); }

        public int boneCount() {
            int count = 0;
            for (SoulBoneSlot slot : SoulBoneSlot.values()) if (bone(slot) != SoulBoneType.NONE) count++;
            return count;
        }

        public boolean hasPeakRing() {
            for (RingSlot slot : rings) {
                if (slot != null && slot.occupied() && (slot.years() >= 100_000
                    || slot.tier() == RingAgeTier.RED_100K || slot.tier() == RingAgeTier.GREEN_GOLD
                    || slot.tier() == RingAgeTier.ORANGE_GOLD)) {
                    return true;
                }
            }
            return false;
        }

        public boolean bottleneck() {
            return rank < SoulRealm.MAX_RANK && (coreBottleneck() || rank >= SoulRealm.maxAllowedRank(unlockedRings())
                || (rank >= 99 && !SoulRealm.canAscendGod(training, soulCores, spiritPower, hasPeakRing())));
        }

        public boolean coreBottleneck() { return SoulRealm.atCoreGate(rank, unlockedRings(), soulCores); }

        public boolean canCast(Skill skill) {
            return training || SoulSkillRegistry.meetsRequirement(skill, rings, bloodlineSeals);
        }

        public float skillCost(Skill skill) { return PlayerSoulState.skillCost(skill, training, rings, buffMask); }
        public int skillCooldown(Skill skill) {
            return PlayerSoulState.skillCooldown(skill, training, rings, battleArmorWord, buffMask, bone(SoulBoneSlot.HEAD));
        }
        public float skillDamage(Skill skill) {
            return PlayerSoulState.skillDamage(skill, training, rings, battleArmorWord, rank, bloodlineSeals, buffMask,
                bone(SoulBoneSlot.LEFT_ARM), equippedExternalBone(), empressAwakened,
                PlayerSoulState.blueSilverStage(empressAwakened, bloodlineSeals, spiritContractMask, soulCores, silverResonance))
                * (dragonGodTicks > 0 ? 1.25f : 1f);
        }
    }

    public record Visual(ResourceLocation dimension, int playerId, System system, int slot, int clawTicks, int blueTicks,
                         ViewCast cast, int rank, int bloodlineSeals, int battleArmorWord, boolean training, boolean meditating,
                         int absorbingTicks, int absorbingOrbId, RingAgeTier[] tiers, int buffMask,
                         Vec3 domainCenter, Vec3 natureCenter, int counterTicks, byte externalBone, short vaultMask,
                         boolean empressAwakened, boolean jadeHandActive, int ghostDodgeTicks,
                         boolean silverResonance, int dragonGodTicks,
                         int spiritEvolution, int bloodlineBerserkTicks, int mechaTier) {
        public SoulBoneType equippedExternalBone() { return SoulBoneType.forSlot(externalBone, SoulBoneSlot.EXTERNAL); }

        public boolean battleArmorManifested() { return (vaultMask & VAULT_MANIFESTED) != 0; }

        public int vaultWord(EquipmentSlot slot) {
            return slot.getType() == EquipmentSlot.Type.ARMOR ? Math.min(4, (vaultMask >> (3 * slot.getIndex())) & 7) : 0;
        }
    }

    public record ViewCast(int sequence, Combat combat, String skillId, int tick, Vec3 origin, Vec3 forward, Vec3 focus, Vec3 ground) {
        public ViewCast(int sequence, Combat combat, int tick, Vec3 origin, Vec3 forward, Vec3 focus, Vec3 ground) {
            this(sequence, combat, SoulSkillRegistry.combat(combat).id(), tick, origin, forward, focus, ground);
        }
    }

    private static void writeVector(FriendlyByteBuf buf, Vec3 vec) {
        buf.writeDouble(vec.x).writeDouble(vec.y).writeDouble(vec.z);
    }

    private static Vec3 readVector(FriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }
}
