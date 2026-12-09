package com.dragonking.story;

import com.dragonking.world.DouluoGeography.Landmark;
import net.minecraft.nbt.CompoundTag;

public final class TangWulinStoryState {
    public static final int FLAG_TALKED_PARENTS = 1 << 0;
    public static final int FLAG_AWAKENED_SOUL = 1 << 1;
    public static final int FLAG_MET_MANG_TIAN = 1 << 2;
    public static final int FLAG_MET_NAER = 1 << 3;
    public static final int FLAG_MET_XIE_XIE = 1 << 4;
    public static final int FLAG_MET_GU_YUE = 1 << 5;
    public static final int FLAG_DEFEATED_WU = 1 << 6;
    public static final int FLAG_VISITED_PAGODA = 1 << 7;
    public static final int FLAG_VISITED_FORGE_GUILD = 1 << 8;
    public static final int FLAG_MET_SHREK = 1 << 9;
    public static final int FLAG_VISITED_TANG_SECT = 1 << 10;
    public static final int FLAG_ARMOR_CEREMONY = 1 << 11;
    public static final int FLAG_BLOOD_GOD_REPORTED = 1 << 12;
    public static final int FLAG_DEFEATED_MU_YE = 1 << 13;
    public static final int FLAG_ICE_FIRE_HERB = 1 << 14;
    public static final int FLAG_DEFEATED_QIANGU = 1 << 15;
    public static final int FLAG_ENLISTED = 1 << 16;
    public static final int FLAG_DEFEATED_JIANG = 1 << 17;
    public static final int FLAG_DEFEATED_LONG_YUE = 1 << 18;
    public static final int FLAG_TANG_SAN_BLESS = 1 << 19;
    public static final int FLAG_SOUL_TRAIN_AMBUSH = 1 << 20;
    public static final int FLAG_ZHEN_HUA_BLESSED = 1 << 21;
    public static final int FLAG_SEA_GOD_NINE_DONE = 1 << 22;
    public static final int FLAG_CH15_OUTER_CLEARED = 1 << 23;
    public static final int FLAG_SIXTH_SEAL_SPEAR = 1 << 24;
    public static final int FLAG_ABYSSAL_SOVEREIGN_DEFEATED = 1 << 25;
    public static final int FLAG_CH6_XINGLAN_WON = 1 << 26;

    TangWulinStoryManager.StoryGuidance lastSentGuidance;

    private boolean active;
    private StoryChapter chapter = StoryChapter.CH1_AOLAI_AWAKENING;
    private int flags;
    private int unlockedLandmarks;
    private int mealsEaten;
    private int forgeBaseline;
    private int evilKills;
    private int abyssKills;
    private int militaryRank;
    private int militaryMerit;
    private int tridentTrial;
    int tridentMeditationTicks;
    private boolean promisedNaer;
    private boolean vowedRebuildShrek;
    private int lastFoodLevel = -1;
    private float lastSaturation = -1f;

    public boolean active() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public StoryChapter chapter() { return chapter; }
    public void setChapter(StoryChapter chapter) { this.chapter = chapter; }

    public int flags() { return flags; }
    public boolean hasFlag(int bit) { return (flags & bit) != 0; }
    public void addFlag(int bit) { flags |= bit; }
    public void setFlags(int flags) { this.flags = flags; }

    public int unlockedLandmarks() { return unlockedLandmarks; }
    public void setUnlockedLandmarks(int mask) { this.unlockedLandmarks = mask; }
    public boolean isLandmarkUnlocked(Landmark landmark) {
        return (unlockedLandmarks & (1 << landmark.ordinal())) != 0;
    }
    public void unlockLandmark(Landmark landmark) {
        unlockedLandmarks |= (1 << landmark.ordinal());
    }

    public int mealsEaten() { return mealsEaten; }
    public void setMealsEaten(int meals) { this.mealsEaten = Math.max(0, meals); }

    public int forgeBaseline() { return forgeBaseline; }
    public void setForgeBaseline(int baseline) { this.forgeBaseline = Math.max(0, baseline); }

    public int evilKills() { return evilKills; }
    public void setEvilKills(int kills) { this.evilKills = Math.max(0, kills); }

    public int abyssKills() { return abyssKills; }
    public void setAbyssKills(int kills) { this.abyssKills = Math.max(0, kills); }

    public int militaryRank() { return militaryRank; }
    public int militaryMerit() { return militaryMerit; }
    public int tridentTrial() { return tridentTrial; }
    public void setTridentTrial(int stage) { tridentTrial = Math.max(0, Math.min(9, stage)); }
    public void enlistArmy() {
        flags |= FLAG_ENLISTED;
        if (militaryRank < 1) militaryRank = 1;
    }

    public boolean awardMilitaryMerit(int amount) {
        if (amount <= 0) return false;
        if (militaryRank < 1) return false;
        militaryMerit += amount;
        int prev = militaryRank;
        int next = militaryMerit >= 700 ? 6
            : militaryMerit >= 480 ? 5
            : militaryMerit >= 300 ? 4
            : militaryMerit >= 160 ? 3
            : militaryMerit >= 60 ? 2 : 1;
        militaryRank = Math.max(militaryRank, next);
        return militaryRank > prev;
    }

    public boolean promisedNaer() { return promisedNaer; }
    public void setPromisedNaer(boolean promised) { this.promisedNaer = promised; }

    public boolean vowedRebuildShrek() { return vowedRebuildShrek; }
    public void setVowedRebuildShrek(boolean vowed) { this.vowedRebuildShrek = vowed; }

    public int lastFoodLevel() { return lastFoodLevel; }
    public float lastSaturation() { return lastSaturation; }
    public void recordFoodSnapshot(int food, float saturation) {
        this.lastFoodLevel = food;
        this.lastSaturation = saturation;
    }

    public void resetFresh() {
        active = true;
        chapter = StoryChapter.CH1_AOLAI_AWAKENING;
        flags = 0;
        unlockedLandmarks = 0;
        unlockAolai();
        mealsEaten = 0;
        forgeBaseline = 0;
        evilKills = 0;
        abyssKills = 0;
        militaryRank = 0;
        militaryMerit = 0;
        tridentTrial = tridentMeditationTicks = 0;
        promisedNaer = false;
        vowedRebuildShrek = false;
    }

    public void unlockAolai() {
        unlockLandmark(Landmark.AOLAI_CITY);
        unlockLandmark(Landmark.RED_MOUNTAIN_ACADEMY);
        unlockLandmark(Landmark.MANG_TIAN_SMITHY);
    }

    public void unlockDonghai() {
        unlockAolai();
        unlockLandmark(Landmark.DONGHAI_CITY);
        unlockLandmark(Landmark.DONGHAI_ACADEMY);
        unlockLandmark(Landmark.DONGHAI_SPIRIT_PAGODA);
        unlockLandmark(Landmark.DONGHAI_FORGE_GUILD);
        unlockLandmark(Landmark.STAR_DOU_FOREST);
    }

    public void unlockShrek() {
        unlockDonghai();
        unlockLandmark(Landmark.SHREK_CITY);
        unlockLandmark(Landmark.SEA_GOD_LAKE);
        unlockLandmark(Landmark.TANG_SECT_HALL);
        unlockLandmark(Landmark.DEVIL_ISLAND);
        unlockLandmark(Landmark.XINGLUO_ARENA);
        unlockLandmark(Landmark.ICE_FIRE_WELL);
        unlockLandmark(Landmark.DRAGON_VALLEY);
        unlockLandmark(Landmark.MING_DU_PAGODA);
    }

    public void unlockNorthernFront() {
        unlockShrek();
        unlockLandmark(Landmark.BLOOD_GOD_FORTRESS);
        unlockLandmark(Landmark.ABYSSAL_RIFT);
    }

    public float ageBodyScale() {
        return active ? chapter.bodyScale : 1.0f;
    }

    public void write(CompoundTag tag) {
        tag.putBoolean("Active", active);
        tag.putInt("Chapter", chapter.number);
        tag.putInt("Flags", flags);
        tag.putBoolean("SovereignGateTracked", true);
        tag.putInt("Landmarks", unlockedLandmarks);
        tag.putInt("Meals", mealsEaten);
        tag.putInt("ForgeBase", forgeBaseline);
        tag.putInt("EvilKills", evilKills);
        tag.putInt("AbyssKills", abyssKills);
        tag.putInt("MilitaryRank", militaryRank);
        tag.putInt("MilitaryMerit", militaryMerit);
        tag.putInt("TridentTrial", tridentTrial);
        tag.putBoolean("PromisedNaer", promisedNaer);
        tag.putBoolean("VowedShrek", vowedRebuildShrek);
    }

    public void read(CompoundTag tag) {
        active = tag.getBoolean("Active");
        chapter = StoryChapter.byNumber(tag.contains("Chapter") ? tag.getInt("Chapter") : 1);
        flags = tag.getInt("Flags");
        if (!tag.contains("SovereignGateTracked") && chapter == StoryChapter.CH15_FINAL_DRAGON_DUEL
            && hasFlag(FLAG_CH15_OUTER_CLEARED)) addFlag(FLAG_ABYSSAL_SOVEREIGN_DEFEATED);
        unlockedLandmarks = tag.getInt("Landmarks");
        if (active && unlockedLandmarks == 0) unlockAolai();
        mealsEaten = Math.max(0, tag.getInt("Meals"));
        forgeBaseline = Math.max(0, tag.getInt("ForgeBase"));
        evilKills = Math.max(0, tag.getInt("EvilKills"));
        abyssKills = Math.max(0, tag.getInt("AbyssKills"));
        militaryRank = Math.max(0, Math.min(6, tag.getInt("MilitaryRank")));
        militaryMerit = Math.max(0, tag.getInt("MilitaryMerit"));
        tridentTrial = Math.max(0, Math.min(9, tag.getInt("TridentTrial")));
        tridentMeditationTicks = 0;
        promisedNaer = tag.getBoolean("PromisedNaer");
        vowedRebuildShrek = tag.getBoolean("VowedShrek");
    }
}
