package com.dragonking.combat;

import com.dragonking.combat.SoulSkillRegistry.Combat;
import com.dragonking.combat.SoulSkillRegistry.Buff;
import com.dragonking.combat.SoulSkillRegistry.Skill;
import com.dragonking.combat.SoulSkillRegistry.System;
import com.dragonking.forge.BlacksmithRank;
import com.dragonking.item.BattleArmorHelper;
import com.dragonking.item.BattleArmorItem;
import com.dragonking.story.TangWulinStoryState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.UUID;

public final class PlayerSoulState {
    public static final int CAPACITY = 100;
    public static final int STARTING_RANK = 3;
    public static final int MAX_SPIRIT_POWER = 20_000;
    public static final int DRAGON_GOD_DURATION = 240;
    public static final int DRAGON_GOD_COOLDOWN = 700;
    public static final int DRAGON_GOD_COST = 40;
    private static final int HAMMER_WINDOW_TICKS = 90;
    float soulPower = 100 + STARTING_RANK * 4f;
    float bloodlinePower = CAPACITY;
    System activeSystem = System.BLUE_SILVER;
    int selectedSlot;
    final int[] skillCooldowns = new int[SoulSkillRegistry.COUNT];
    final String[] hotbar = SoulSkillRegistry.defaultHotbar();
    int goldenDomainTicks, overlordTicks, natureTicks, trueFormTicks;
    int invincibleTicks, berserkTicks, trueDragonTicks, waterfallTicks;
    int counterCooldown, mountainGravityCooldown;
    float tyrantCharge;
    Vec3 domainCenter = Vec3.ZERO;
    Vec3 natureCenter = Vec3.ZERO;
    Cast cast;
    int castSequence;
    int goldenClawTicks;
    int blueSilverActiveTicks;
    boolean trainingMode;
    boolean welcomeSent;
    int rank = STARTING_RANK;
    boolean empressAwakened;
    boolean silverResonance;
    int dragonGodTicks;
    int dragonGodCooldown;
    int dragonGodElement;
    long dragonGodProcTick = Long.MIN_VALUE;
    long naturalBreachAfter;
    int spiritPower;
    int soulCores;
    byte selectedTangArt = (byte) TangSectArt.XUAN_TIAN_GONG.ordinal();
    final int[] tangCooldowns = new int[TangSectArt.COUNT];
    boolean jadeHandActive;
    int ghostDodgeTicks;
    int xuanTianTicks;
    int sealTribulationTicks;
    int soulXp;
    int ascensionEnergy;
    int forgedCount;
    int highestForgedWord;
    int bloodlineSeals;
    int whaleGlueBonus;
    int sealStabilizerCharges;
    static final int ARMOR_SAVE_COOLDOWN_TICKS = 600;
    int armorSaveCooldown;
    int battleArmorWord;
    final ItemStack[] armorVault = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
    boolean battleArmorManifested = true;
    private int hammerStacks;
    private long hammerWindowUntil = Long.MIN_VALUE;
    boolean grantedArmorFlight;
    boolean armorLiftUsed;
    boolean armorGliding;
    long armorJumpUntil = Long.MIN_VALUE;
    boolean meditating;
    boolean bottleneckReminded;
    int meditationTicks;
    RingAbsorption.Channel absorption;
    SpiritSoulKind summonedSpirit = SpiritSoulKind.NONE;
    int spiritContractMask;
    UUID activeSpirit;
    UUID spiritCombatTarget;
    long spiritCombatUntil;
    final RingSlot[] rings = RingSlot.emptySlots();
    final SoulBoneType[] soulBones = new SoulBoneType[SoulBoneSlot.COUNT];
    MobEffectInstance boneNightVision;
    MobEffectInstance boneJumpBoost;
    int spiritEvolution;
    int bloodlineBerserkTicks;
    int mechaTier;
    int mechaCooldown;
    com.dragonking.item.BattleArmorHelper.ForgeTrait lastForgedTrait = com.dragonking.item.BattleArmorHelper.ForgeTrait.NONE;
    private final TangWulinStoryState story = new TangWulinStoryState();

    public PlayerSoulState() {
        Arrays.fill(soulBones, SoulBoneType.NONE);
    }

    public TangWulinStoryState story() { return story; }
    public float storyScale() { return story.ageBodyScale(); }
    public void setRankDirect(int rank) { this.rank = Mth.clamp(rank, 1, SoulRealm.MAX_RANK); }
    public void resetFreshStoryProgression() {
        rank = 1;
        soulXp = 0;
        ascensionEnergy = 0;
        forgedCount = 0;
        highestForgedWord = 0;
        spiritPower = 0;
        soulCores = 0;
        selectedTangArt = (byte) TangSectArt.XUAN_TIAN_GONG.ordinal();
        bloodlineSeals = 0;
        whaleGlueBonus = 0;
        sealStabilizerCharges = 0;
        armorSaveCooldown = 0;
        battleArmorWord = 0;
        Arrays.fill(armorVault, ItemStack.EMPTY);
        battleArmorManifested = true;
        empressAwakened = false;
        silverResonance = false;
        trainingMode = false;
        Arrays.fill(rings, RingSlot.EMPTY);
        Arrays.fill(soulBones, SoulBoneType.NONE);
        summonedSpirit = SpiritSoulKind.NONE;
        spiritContractMask = 0;
        activeSpirit = null;
        spiritEvolution = 0;
        bloodlineBerserkTicks = 0;
        mechaTier = 0;
        mechaCooldown = 0;
        lastForgedTrait = com.dragonking.item.BattleArmorHelper.ForgeTrait.NONE;
        reset();
        story.resetFresh();
    }

    public int rank() { return rank; }
    public boolean empressAwakened() { return empressAwakened; }
    public void setEmpressAwakened(boolean awakened) { empressAwakened = awakened; }
    public boolean silverResonance() { return silverResonance; }
    public int dragonGodTicks() { return dragonGodTicks; }
    public int dragonGodCooldown() { return dragonGodCooldown; }

    void clearDragonGod() {
        dragonGodTicks = 0;
        dragonGodElement = 0;
        dragonGodProcTick = Long.MIN_VALUE;
    }

    int advanceDragonGodElement() {
        int current = dragonGodElement;
        dragonGodElement = (dragonGodElement + 1) % 7;
        return current;
    }
    public int spiritPower() { return spiritPower; }
    public void setSpiritPower(int power) { spiritPower = Mth.clamp(power, 0, MAX_SPIRIT_POWER); }
    public int soulCores() { return soulCores; }
    public void setSoulCores(int cores) { soulCores = Mth.clamp(cores, 0, 3); }
    public byte selectedTangArt() { return selectedTangArt; }
    public void setSelectedTangArt(int ordinal) { selectedTangArt = (byte) TangSectArt.byOrdinal(ordinal).ordinal(); }
    public int tangCooldown(TangSectArt art) { return tangCooldowns[art.ordinal()]; }
    public void setTangCooldown(TangSectArt art, int ticks) { tangCooldowns[art.ordinal()] = Mth.clamp(ticks, 0, art.cooldownTicks()); }
    public boolean jadeHandActive() { return jadeHandActive; }
    public void setJadeHandActive(boolean active) { jadeHandActive = active; }
    public int ghostDodgeTicks() { return ghostDodgeTicks; }
    public void setGhostDodgeTicks(int ticks) { ghostDodgeTicks = Mth.clamp(ticks, 0, 40); }
    public int xuanTianTicks() { return xuanTianTicks; }
    public void setXuanTianTicks(int ticks) { xuanTianTicks = Mth.clamp(ticks, 0, 240); }
    public int blueSilverStage() {
        return blueSilverStage(empressAwakened, bloodlineSeals, spiritContractMask, soulCores, silverResonance);
    }
    public static int blueSilverStage(boolean empress, int seals, int contractMask, int cores, boolean silverResonance) {
        if (empress && (cores >= 3 || seals >= 17 || silverResonance)) return 3;
        if (empress) return 2;
        if (seals >= 1 || SpiritSoulKind.JIN_YU.contracted(contractMask)) return 1;
        return 0;
    }
    public int sealTribulationTicks() { return sealTribulationTicks; }
    public void setSealTribulationTicks(int ticks) { sealTribulationTicks = Mth.clamp(ticks, 0, 40); }
    public int soulXp() { return soulXp; }
    public int ascensionEnergy() { return ascensionEnergy; }
    public int forgedCount() { return forgedCount; }
    public int highestForgedWord() { return highestForgedWord; }
    public void recordForgedWord(int word) { highestForgedWord = Math.max(highestForgedWord, Mth.clamp(word, 0, 4)); }
    public BlacksmithRank blacksmithRank() { return BlacksmithRank.effectiveRank(forgedCount, highestForgedWord); }
    public int xpToNext() { return rank == SoulRealm.MAX_RANK ? 0 : SoulRealm.xpForNextRank(rank); }
    public int bloodlineSeals() { return bloodlineSeals; }
    public int whaleGlueBonus() { return whaleGlueBonus; }
    public void addWhaleGlueBonus(int bonus) { whaleGlueBonus = Mth.clamp(whaleGlueBonus + bonus, 0, 12_000); }
    public int sealStabilizerCharges() { return sealStabilizerCharges; }
    public void addSealStabilizers(int charges) { sealStabilizerCharges = Mth.clamp(sealStabilizerCharges + charges, 0, 18); }
    public boolean consumeSealStabilizer() {
        if (sealStabilizerCharges <= 0) return false;
        sealStabilizerCharges--;
        return true;
    }
    public int spiritEvolution() { return spiritEvolution; }
    public void setSpiritEvolution(int stage) { spiritEvolution = Mth.clamp(stage, 0, 3); }
    public int bloodlineBerserkTicks() { return bloodlineBerserkTicks; }
    public void triggerBerserk(int ticks) { bloodlineBerserkTicks = Math.max(bloodlineBerserkTicks, Mth.clamp(ticks, 0, 240)); }
    public void clearBerserk() { bloodlineBerserkTicks = 0; }
    public int mechaTier() { return mechaTier; }
    public void setMechaTier(int tier) { mechaTier = Mth.clamp(tier, 0, 3); }
    public int mechaCooldown() { return mechaCooldown; }
    public void setMechaCooldown(int ticks) { mechaCooldown = Math.max(0, ticks); }
    public com.dragonking.item.BattleArmorHelper.ForgeTrait lastForgedTrait() { return lastForgedTrait; }
    public void setLastForgedTrait(com.dragonking.item.BattleArmorHelper.ForgeTrait trait) {
        lastForgedTrait = trait == null ? com.dragonking.item.BattleArmorHelper.ForgeTrait.NONE : trait;
    }
    public int armorSaveCooldown() { return armorSaveCooldown; }
    public void setArmorSaveCooldown(int ticks) { armorSaveCooldown = Mth.clamp(ticks, 0, ARMOR_SAVE_COOLDOWN_TICKS); }
    public int battleArmorWord() { return battleArmorWord; }
    public int hammerStacks() { return hammerStacks; }
    public void setHammerStacks(int stacks) { hammerStacks = Mth.clamp(stacks, 0, 81); }
    public long hammerWindowUntil() { return hammerWindowUntil; }
    public void setHammerWindowUntil(long until) { hammerWindowUntil = until; }
    public int activeHammerStacks(long now) { return now <= hammerWindowUntil ? hammerStacks : 0; }

    int recordHammerStrike(long now) {
        setHammerStacks(activeHammerStacks(now) + 1);
        hammerWindowUntil = now + HAMMER_WINDOW_TICKS;
        return hammerStacks;
    }

    int consumeHammerSmash(long now) {
        int stacks = activeHammerStacks(now);
        setHammerStacks(stacks >= 81 ? 0 : stacks >= 18 ? stacks - 9 : stacks >= 9 ? 0 : stacks + 2);
        hammerWindowUntil = hammerStacks == 0 ? Long.MIN_VALUE : now + HAMMER_WINDOW_TICKS;
        return stacks;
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

    public ItemStack vaultArmor(EquipmentSlot slot) {
        return slot.getType() == EquipmentSlot.Type.ARMOR ? armorVault[slot.getIndex()] : ItemStack.EMPTY;
    }

    public int vaultWord(EquipmentSlot slot) {
        return vaultArmor(slot).getItem() instanceof BattleArmorItem armor ? armor.word() : 0;
    }

    public boolean hasVaultArmor() {
        for (ItemStack stack : armorVault) if (!stack.isEmpty()) return true;
        return false;
    }

    public boolean battleArmorManifested() { return battleArmorManifested; }

    public int effectiveSlotWord(Player player, EquipmentSlot slot) {
        return Math.max(BattleArmorHelper.slotWord(player, slot), battleArmorManifested ? vaultWord(slot) : 0);
    }

    public int effectiveSetWord(Player player) {
        int word = 4;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.ARMOR) word = Math.min(word, effectiveSlotWord(player, slot));
        }
        return word;
    }

    public int resonantSetWord(Player player) {
        return Math.min(effectiveSetWord(player), armorWordLimit(player));
    }

    int armorWordLimit(Player player) {
        return trainingMode || player.isCreative() ? 4 : BattleArmorHelper.maxBearableWord(rank);
    }

    public String effectiveCustomName(Player player) {
        if (effectiveSetWord(player) == 4) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                if (BattleArmorHelper.slotWord(player, slot) == 4) {
                    String equipped = BattleArmorHelper.customWordName(player.getItemBySlot(slot));
                    if (!equipped.isEmpty()) return equipped;
                }
                if (battleArmorManifested && vaultWord(slot) == 4) {
                    String vaulted = BattleArmorHelper.customWordName(vaultArmor(slot));
                    if (!vaulted.isEmpty()) return vaulted;
                }
            }
            return "";
        }
        String name = BattleArmorHelper.equippedCustomWordName(player);
        if (!name.isEmpty() || !battleArmorManifested) return name;
        name = BattleArmorHelper.customWordName(vaultArmor(EquipmentSlot.CHEST));
        if (!name.isEmpty()) return name;
        for (ItemStack stack : armorVault) {
            name = BattleArmorHelper.customWordName(stack);
            if (!name.isEmpty()) return name;
        }
        return "";
    }
    public boolean meditating() { return meditating; }
    public int absorbingTicks() { return absorption == null ? 0 : absorption.ticks; }
    public int absorbingTargetEntityId() { return absorption == null || absorption.orb == null ? -1 : absorption.orb.getId(); }
    public RingSlot ring(int index) { return rings[index]; }
    public SpiritSoulKind summonedSpirit() { return summonedSpirit; }
    public int spiritContractMask() { return spiritContractMask; }
    public UUID activeSpirit() { return activeSpirit; }

    public SoulBoneType bone(SoulBoneSlot slot) { return soulBones[slot.ordinal()]; }

    public void setBone(SoulBoneSlot slot, SoulBoneType type) {
        if (type != SoulBoneType.NONE && type.slot != slot) throw new IllegalArgumentException("Wrong soul bone slot");
        soulBones[slot.ordinal()] = type;
    }

    public SoulBoneType externalBone() { return bone(SoulBoneSlot.EXTERNAL); }

    public int boneCount() {
        int count = 0;
        for (SoulBoneType bone : soulBones) if (bone != SoulBoneType.NONE) count++;
        return count;
    }

    public float maxSoulPower() { return 100f + rank * 4f + unlockedRings() * 12f + battleArmorWord * 30f + soulCores * 35f; }
    public float maxBloodlinePower() { return 100f + bloodlineSeals * 15f + battleArmorWord * 25f + soulCores * 25f; }
    public float soulCapacity() { return trainingMode ? CAPACITY : maxSoulPower(); }
    public float bloodlineCapacity() { return trainingMode ? CAPACITY : maxBloodlinePower(); }

    public int unlockedRings() { return RingSlot.countOccupied(rings); }

    public int firstEmptySlot() {
        for (int i = 0; i < rings.length; i++) if (!rings[i].occupied()) return i;
        return -1;
    }

    public int absorptionSlot(int years) {
        if (years <= 0) return -1;
        int empty = firstEmptySlot();
        if (empty >= 0) return empty;
        int weakest = 0;
        for (int i = 1; i < rings.length; i++) if (rings[i].years() < rings[weakest].years()) weakest = i;
        return years > rings[weakest].years() ? weakest : -1;
    }

    public boolean canCast(Skill skill) {
        return trainingMode || SoulSkillRegistry.meetsRequirement(skill, rings, bloodlineSeals);
    }

    public float skillCost(Skill skill) {
        return skillCost(skill, trainingMode, rings, buffMask());
    }

    public int skillCooldown(Skill skill) {
        return skillCooldown(skill, trainingMode, rings, battleArmorWord, buffMask(), bone(SoulBoneSlot.HEAD));
    }

    public int skillCooldown(Player player, Skill skill) {
        int duration = skillCooldown(skill);
        int traitCd = Math.min(25, vaultTraitCooldownBonus(player));
        return traitCd > 0 ? Math.max(1, Math.round(duration * (1f - traitCd / 100f))) : duration;
    }

    public float skillDamage(Skill skill) {
        return skillDamage(skill, trainingMode, rings, battleArmorWord, rank, bloodlineSeals, buffMask(),
            bone(SoulBoneSlot.LEFT_ARM), externalBone(), empressAwakened, blueSilverStage()) * (dragonGodTicks > 0 ? 1.25f : 1f);
    }

    public static float skillCost(Skill skill, boolean training, RingSlot[] rings, int mask) {
        if (skill.system() != System.BLUE_SILVER) return skill.cost();
        float cost = skill.cost() * (!training && rings[6].occupied() ? .80f : 1f);
        return Buff.TRUE_FORM.active(mask) ? cost * .60f : cost;
    }

    public static int skillCooldown(Skill skill, boolean training, RingSlot[] rings, int armor, int mask, SoulBoneType head) {
        float reduction = armor * .05f;
        if (!training) reduction += (rings[4].occupied() ? .10f : 0) + (rings[6].occupied() ? .20f : 0);
        float duration = skill.cooldownTicks() * (1 - reduction);
        if (head == SoulBoneType.WISDOM_SKULL) duration *= .88f;
        return Math.round(skill.system() == System.GOLDEN_DRAGON && Buff.TRUE_DRAGON.active(mask) ? duration * .5f : duration);
    }

    public static float skillDamage(Skill skill, boolean training, RingSlot[] rings, int armorWord, int rank, int seals, int mask,
                                    SoulBoneType leftArm, SoulBoneType external) {
        return skillDamage(skill, training, rings, armorWord, rank, seals, mask, leftArm, external, false);
    }

    public static float skillDamage(Skill skill, boolean training, RingSlot[] rings, int armorWord, int rank, int seals, int mask,
                                    SoulBoneType leftArm, SoulBoneType external, boolean empressAwakened) {
        return skillDamage(skill, training, rings, armorWord, rank, seals, mask, leftArm, external,
            empressAwakened, empressAwakened ? 2 : (seals >= 1 ? 1 : 0));
    }

    public static float skillDamage(Skill skill, boolean training, RingSlot[] rings, int armorWord, int rank, int seals, int mask,
                                    SoulBoneType leftArm, SoulBoneType external, boolean empressAwakened, int blueSilverStage) {
        float power = skill.minecraftDamage() * (1 + BattleArmorHelper.skillBonus(armorWord) / 100f);
        boolean blue = skill.system() == System.BLUE_SILVER;
        if (blue && !training) {
            if (blueSilverStage == 0) power *= 0.85f;
            else if (blueSilverStage == 2) power *= 1.12f;
            else if (blueSilverStage >= 3) power *= 1.22f;
        }
        if (blue && Buff.OVERLORD.active(mask)) power *= 1.15f;
        if (blue && Buff.TRUE_FORM.active(mask)) power *= 1.5f;
        if (leftArm == SoulBoneType.TITAN_LEFT_ARM) power *= 1.15f;
        if (external == SoulBoneType.DARK_GOLD_TERROR_CLAWS && skill.id().equals("dg-1")) power *= 1.30f;
        if (training) return power;
        int years = blue ? rings[skill.slot()].years() : seals * 1000;
        float ringMultiplier = years > 0 ? RingAgeTier.powerMultiplier(years) : 1f;
        float thunderAwakening = skill.id().equals("bs-9") && rings[8].occupied() ? 1.45f : 1f;
        return power * (1 + rank * .012f) * ringMultiplier * (1 + seals * .04f) * thunderAwakening;
    }

    public int partialArmorBonusPercent(Player player) {
        if (battleArmorWord > 0) return BattleArmorHelper.skillBonus(battleArmorWord);
        int pieces = 0;
        if (player != null) pieces = Math.max(pieces, BattleArmorHelper.partialPieceCount(player));
        if (battleArmorManifested) {
            int vaultPieces = 0;
            for (ItemStack s : armorVault) if (!s.isEmpty()) vaultPieces++;
            pieces = Math.max(pieces, vaultPieces);
        }
        return pieces * 3;
    }

    private int vaultTraitSum(Player player, java.util.function.ToIntFunction<Player> wornLookup,
                              java.util.function.ToIntFunction<BattleArmorHelper.ForgeTrait> traitStat) {
        int pct = player != null ? wornLookup.applyAsInt(player) : 0;
        if (battleArmorManifested) {
            int vPct = 0;
            for (ItemStack s : armorVault) vPct += traitStat.applyAsInt(BattleArmorHelper.forgeTrait(s));
            pct = Math.max(pct, vPct);
        }
        return pct;
    }

    public int vaultTraitSkillBonus(Player player) {
        return vaultTraitSum(player, BattleArmorHelper::traitSkillBonus, t -> t.skillPct);
    }

    public int vaultTraitGuardBonus(Player player) {
        return vaultTraitSum(player, BattleArmorHelper::traitGuardBonus, t -> t.guardPct);
    }

    public int vaultTraitRegenBonus(Player player) {
        return vaultTraitSum(player, BattleArmorHelper::traitRegenBonus, t -> t.regenPct);
    }

    public int vaultTraitCooldownBonus(Player player) {
        return vaultTraitSum(player, BattleArmorHelper::traitCooldownBonus, t -> t.cdPct);
    }

    public boolean trainingMode() { return trainingMode; }
    public float soulPower() { return soulPower; }
    public float bloodlinePower() { return bloodlinePower; }
    public System activeSystem() { return activeSystem; }
    public int selectedSlot() { return selectedSlot; }
    public int cooldown(int index) { return skillCooldowns[index]; }
    public int cooldown(Skill skill) { return cooldown(SoulSkillRegistry.indexOf(skill.id())); }
    public String equippedSkill(int index) { return hotbar[index]; }
    public Vec3 domainCenter() { return domainCenter; }
    public Vec3 natureCenter() { return natureCenter; }
    public int counterTicks() { return counterCooldown; }
    public int buffMask() {
        return (goldenDomainTicks > 0 ? Buff.GOLDEN_DOMAIN.bit() : 0)
            | (overlordTicks > 0 ? Buff.OVERLORD.bit() : 0)
            | (natureTicks > 0 ? Buff.NATURE.bit() : 0)
            | (trueFormTicks > 0 ? Buff.TRUE_FORM.bit() : 0)
            | (invincibleTicks > 0 ? Buff.INVINCIBLE.bit() : 0)
            | (berserkTicks > 0 ? Buff.BERSERK.bit() : 0)
            | (trueDragonTicks > 0 ? Buff.TRUE_DRAGON.bit() : 0)
            | (waterfallTicks > 0 ? Buff.WATERFALL.bit() : 0);
    }
    public int goldenClawTicks() { return goldenClawTicks; }
    public int blueSilverActiveTicks() { return blueSilverActiveTicks; }
    public Cast cast() { return cast; }

    void clearBuffs() {
        goldenDomainTicks = overlordTicks = natureTicks = trueFormTicks = 0;
        invincibleTicks = berserkTicks = trueDragonTicks = waterfallTicks = counterCooldown = mountainGravityCooldown = 0;
        tyrantCharge = 0;
        domainCenter = natureCenter = Vec3.ZERO;
    }

    void reset() {
        cast = null;
        clearDragonGod();
        hammerStacks = 0;
        hammerWindowUntil = Long.MIN_VALUE;
        goldenClawTicks = 0;
        blueSilverActiveTicks = 0;
        soulPower = soulCapacity();
        bloodlinePower = bloodlineCapacity();
        Arrays.fill(skillCooldowns, 0);
        clearTangEffects();
        sealTribulationTicks = 0;
        clearBuffs();
    }

    void clearTangEffects() {
        Arrays.fill(tangCooldowns, 0);
        jadeHandActive = false;
        ghostDodgeTicks = 0;
        xuanTianTicks = 0;
    }

    public void write(CompoundTag tag) {
        tag.putFloat("Soul", soulPower);
        tag.putFloat("Bloodline", bloodlinePower);
        tag.putInt("System", activeSystem.ordinal());
        tag.putInt("Slot", selectedSlot);
        tag.putBoolean("Training", trainingMode);
        tag.putBoolean("WelcomeSent", welcomeSent);
        tag.putInt("Rank", rank);
        tag.putBoolean("EmpressAwakened", empressAwakened);
        tag.putBoolean("SilverResonance", silverResonance);
        tag.putInt("DragonGodCooldown", dragonGodCooldown);
        tag.putLong("NaturalBreachAfter", naturalBreachAfter);
        tag.putInt("SpiritPower", spiritPower);
        tag.putInt("SoulCores", soulCores);
        tag.putByte("SelectedTangArt", selectedTangArt);
        tag.putIntArray("TangCooldowns", tangCooldowns.clone());
        tag.putBoolean("JadeHandActive", jadeHandActive);
        tag.putInt("GhostDodgeTicks", ghostDodgeTicks);
        tag.putInt("XuanTianTicks", xuanTianTicks);
        tag.putInt("SealTribulationTicks", sealTribulationTicks);
        tag.putInt("SoulXp", soulXp);
        tag.putInt("AscensionEnergy", ascensionEnergy);
        tag.putInt("ForgedCount", forgedCount);
        tag.putInt("HighestForgedWord", highestForgedWord);
        tag.putInt("BloodlineSeals", bloodlineSeals);
        tag.putInt("WhaleGlueBonus", whaleGlueBonus);
        tag.putInt("SealStabilizers", sealStabilizerCharges);
        tag.putInt("BattleArmorWord", battleArmorWord);
        tag.putInt("ArmorSaveCooldown", armorSaveCooldown);
        CompoundTag savedArmor = new CompoundTag();
        for (int i = 0; i < armorVault.length; i++) {
            if (!armorVault[i].isEmpty()) savedArmor.put(Integer.toString(i), armorVault[i].save(new CompoundTag()));
        }
        tag.put("ArmorVault", savedArmor);
        tag.putBoolean("BattleArmorManifested", battleArmorManifested);
        tag.putBoolean("GrantedArmorFlight", grantedArmorFlight);
        tag.putString("SummonedSpirit", summonedSpirit.id());
        tag.putInt("SpiritContracts", spiritContractMask);
        tag.putInt("SpiritEvolution", spiritEvolution);
        tag.putInt("BerserkTicks", bloodlineBerserkTicks);
        tag.putInt("MechaTier", mechaTier);
        tag.putString("LastForgeTrait", lastForgedTrait.id);
        if (activeSpirit != null) tag.putUUID("ActiveSpirit", activeSpirit);
        else tag.remove("ActiveSpirit");
        CompoundTag savedRings = new CompoundTag();
        for (int i = 0; i < rings.length; i++) if (rings[i].occupied()) savedRings.put(Integer.toString(i), rings[i].write());
        tag.put("Rings", savedRings);
        CompoundTag savedBones = new CompoundTag();
        for (SoulBoneSlot slot : SoulBoneSlot.values()) {
            if (bone(slot) != SoulBoneType.NONE) savedBones.putString(slot.name(), bone(slot).id);
        }
        tag.put("SoulBones", savedBones);
        int[] savedCooldowns = skillCooldowns.clone();
        if (cast != null && cast.tick < CastPhase.RECOVERY.tick) {
            int index = SoulSkillRegistry.indexOf(cast.skillId);
            savedCooldowns[index] = Math.max(savedCooldowns[index], cast.cooldownTicks);
        }
        tag.putIntArray("SkillCooldowns", savedCooldowns);
        CompoundTag savedHotbar = new CompoundTag();
        for (int i = 0; i < hotbar.length; i++) savedHotbar.putString(Integer.toString(i), hotbar[i]);
        tag.put("Hotbar", savedHotbar);
        CompoundTag savedStory = new CompoundTag();
        story.write(savedStory);
        tag.put("TangWulinStory", savedStory);
    }

    public void read(CompoundTag tag) {
        boolean savedRank = tag.contains("Rank", Tag.TAG_ANY_NUMERIC);
        rank = savedRank ? Mth.clamp(tag.getInt("Rank"), 1, SoulRealm.MAX_RANK) : STARTING_RANK;
        empressAwakened = tag.contains("EmpressAwakened") ? tag.getBoolean("EmpressAwakened") : savedRank && rank >= 30;
        silverResonance = tag.getBoolean("SilverResonance");
        dragonGodCooldown = Mth.clamp(tag.getInt("DragonGodCooldown"), 0, DRAGON_GOD_COOLDOWN);
        naturalBreachAfter = Math.max(0, tag.getLong("NaturalBreachAfter"));
        setSpiritPower(tag.getInt("SpiritPower"));
        setSoulCores(tag.getInt("SoulCores"));
        setSelectedTangArt(tag.contains("SelectedTangArt", Tag.TAG_ANY_NUMERIC)
            ? tag.getInt("SelectedTangArt") : TangSectArt.XUAN_TIAN_GONG.ordinal());
        soulXp = Mth.clamp(tag.getInt("SoulXp"), 0, xpToNext());
        ascensionEnergy = (int) Mth.clamp(tag.getLong("AscensionEnergy"), 0L, Integer.MAX_VALUE);
        forgedCount = (int) Mth.clamp(tag.getLong("ForgedCount"), 0L, Integer.MAX_VALUE);
        highestForgedWord = tag.contains("HighestForgedWord")
            ? Mth.clamp(tag.getInt("HighestForgedWord"), 0, 4)
            : (forgedCount >= 60 ? 4 : forgedCount >= 42 ? 3 : forgedCount >= 18 ? 2 : 1);
        bloodlineSeals = Mth.clamp(tag.getInt("BloodlineSeals"), 0, 18);
        whaleGlueBonus = Mth.clamp(tag.getInt("WhaleGlueBonus"), 0, 12_000);
        sealStabilizerCharges = Mth.clamp(tag.getInt("SealStabilizers"), 0, 18);
        battleArmorWord = Mth.clamp(tag.getInt("BattleArmorWord"), 0, 4);
        setArmorSaveCooldown(tag.getInt("ArmorSaveCooldown"));
        battleArmorManifested = !tag.contains("BattleArmorManifested", Tag.TAG_BYTE) || tag.getBoolean("BattleArmorManifested");
        CompoundTag savedArmor = tag.getCompound("ArmorVault");
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ARMOR) continue;
            int index = slot.getIndex();
            ItemStack stored = ItemStack.of(savedArmor.getCompound(Integer.toString(index)));
            armorVault[index] = stored.getItem() instanceof BattleArmorItem armor && armor.getEquipmentSlot() == slot
                ? stored.copyWithCount(1) : ItemStack.EMPTY;
        }
        grantedArmorFlight = tag.getBoolean("GrantedArmorFlight");
        welcomeSent = tag.getBoolean("WelcomeSent");
        trainingMode = tag.getBoolean("Training");
        CompoundTag savedRings = tag.getCompound("Rings");
        for (int i = 0; i < rings.length; i++) rings[i] = RingSlot.read(savedRings.getCompound(Integer.toString(i)));
        summonedSpirit = SpiritSoulKind.byId(tag.getString("SummonedSpirit"));
        spiritContractMask = tag.getInt("SpiritContracts");
        spiritEvolution = Mth.clamp(tag.getInt("SpiritEvolution"), 0, 3);
        bloodlineBerserkTicks = Mth.clamp(tag.getInt("BerserkTicks"), 0, 240);
        mechaTier = Mth.clamp(tag.getInt("MechaTier"), 0, 3);
        lastForgedTrait = com.dragonking.item.BattleArmorHelper.ForgeTrait.byId(tag.getString("LastForgeTrait"));
        if (!tag.contains("SpiritContracts")) {
            for (SpiritSoulKind kind : SpiritSoulKind.values()) {
                if (kind == summonedSpirit || kind.unlocked(this)) spiritContractMask |= kind.bit();
            }
        }
        if (!summonedSpirit.unlocked(this)) summonedSpirit = SpiritSoulKind.NONE;
        activeSpirit = summonedSpirit != SpiritSoulKind.NONE && tag.hasUUID("ActiveSpirit") ? tag.getUUID("ActiveSpirit") : null;
        spiritCombatTarget = null;
        spiritCombatUntil = 0;
        CompoundTag savedBones = tag.getCompound("SoulBones");
        for (SoulBoneSlot slot : SoulBoneSlot.values()) {
            SoulBoneType type = SoulBoneType.byId(savedBones.getString(slot.name()));
            setBone(slot, type.slot == slot ? type : SoulBoneType.NONE);
        }
        reset();
        int[] savedTangCooldowns = tag.getIntArray("TangCooldowns");
        for (int i = 0; i < Math.min(savedTangCooldowns.length, tangCooldowns.length); i++) {
            setTangCooldown(TangSectArt.byOrdinal(i), savedTangCooldowns[i]);
        }
        jadeHandActive = tag.getBoolean("JadeHandActive");
        setGhostDodgeTicks(tag.getInt("GhostDodgeTicks"));
        setXuanTianTicks(tag.getInt("XuanTianTicks"));
        setSealTribulationTicks(tag.getInt("SealTribulationTicks"));
        meditating = false;
        meditationTicks = 0;
        bottleneckReminded = false;
        absorption = null;
        soulPower = readPower(tag, "Soul", soulCapacity());
        bloodlinePower = readPower(tag, "Bloodline", bloodlineCapacity());
        activeSystem = tag.getInt("System") == 1 ? System.GOLDEN_DRAGON : System.BLUE_SILVER;
        selectedSlot = Mth.clamp(tag.getInt("Slot"), 0, 8);
        if (tag.contains("SkillCooldowns", Tag.TAG_INT_ARRAY)) {
            int[] stored = tag.getIntArray("SkillCooldowns");
            for (int i = 0; i < Math.min(stored.length, skillCooldowns.length); i++) {
                skillCooldowns[i] = Mth.clamp(stored[i], 0, SoulSkillRegistry.byIndex(i).cooldownTicks());
            }
        } else {
            int[] stored = tag.getIntArray("Cooldowns");
            for (int i = 0; i < Math.min(stored.length, Combat.COUNT); i++) {
                Skill skill = SoulSkillRegistry.combat(Combat.byId(i));
                skillCooldowns[SoulSkillRegistry.indexOf(skill.id())] = Mth.clamp(stored[i], 0, skill.cooldownTicks());
            }
        }
        CompoundTag savedHotbar = tag.getCompound("Hotbar");
        String[] defaults = SoulSkillRegistry.defaultHotbar();
        for (int i = 0; i < hotbar.length; i++) {
            String id = savedHotbar.getString(Integer.toString(i));
            hotbar[i] = SoulSkillRegistry.byId(id) == null ? defaults[i] : id;
        }
        story.read(tag.getCompound("TangWulinStory"));
        if (story.hasFlag(TangWulinStoryState.FLAG_ICE_FIRE_HERB)) spiritContractMask |= SpiritSoulKind.QILUO_TULIP.bit();
    }

    private static float readPower(CompoundTag tag, String key, float capacity) {
        float saved = tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getFloat(key) : capacity;
        return Float.isFinite(saved) ? Mth.clamp(saved, 0, capacity) : capacity;
    }

    public static final class Cast {
        public final Combat combat;
        public final String skillId;
        final int cooldownTicks;
        public final int sequence;
        public final ResourceKey<Level> dimension;
        public final Vec3 origin;
        public final Vec3 forward;
        final boolean spearEmpowered;
        public final UUID target;
        public Vec3 focus;
        public Vec3 ground;
        public int tick;

        Cast(Skill skill, int cooldownTicks, int sequence, ResourceKey<Level> dimension, Vec3 origin, Vec3 forward,
             UUID target, Vec3 focus, Vec3 ground, boolean spearEmpowered) {
            this.combat = skill.style();
            this.skillId = skill.id();
            this.cooldownTicks = cooldownTicks;
            this.sequence = sequence;
            this.dimension = dimension;
            this.origin = origin;
            this.forward = forward;
            this.spearEmpowered = spearEmpowered;
            this.target = target;
            this.focus = focus;
            this.ground = ground;
        }
    }
}
