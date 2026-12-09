package com.dragonking.combat;

import java.util.Locale;

public enum RingAgeTier {
    NONE(0x000000, 0x000000, 0x000000, 0, "none"),
    WHITE_10(0xf2f6ff, 0xffffff, 0x9bb2d4, 10, "white_10"),
    YELLOW_100(0xffde4a, 0xfff8cc, 0xc98816, 100, "yellow_100"),
    PURPLE_1K(0xb44aff, 0xf2caff, 0x6215ad, 1000, "purple_1k"),
    BLACK_10K(0x282138, 0x9c8ec7, 0x100c1a, 10000, "black_10k"),
    RED_100K(0xff203c, 0xffd0d8, 0xb8122d, 100000, "red_100k"),
    GREEN_GOLD(0x38f59a, 0xffe27a, 0x168f73, 100000, "green_gold"),
    ORANGE_GOLD(0xffad26, 0xfff2b3, 0xe36522, 200000, "orange_gold"),
    BLOODLINE_GOLD(0xffcd46, 0xfff3ba, 0xd47818, 10000, "bloodline_gold");

    private static final RingAgeTier[] TIERS = values();
    private static final int[] SAFE_AGES = {500, 1000, 2500, 6000, 15000, 35000, 80000, 120000, 1000000};

    public final int coreColor;
    public final int highlightColor;
    public final int auraColor;
    public final int minYears;
    public final String id;

    RingAgeTier(int coreColor, int highlightColor, int auraColor, int minYears, String id) {
        this.coreColor = coreColor;
        this.highlightColor = highlightColor;
        this.auraColor = auraColor;
        this.minYears = minYears;
        this.id = id;
    }

    public String key() { return "ring.dragonking." + id; }

    public static RingAgeTier fromYears(int years) {
        if (years >= ORANGE_GOLD.minYears) return ORANGE_GOLD;
        if (years >= RED_100K.minYears) return RED_100K;
        if (years >= BLACK_10K.minYears) return BLACK_10K;
        if (years >= PURPLE_1K.minYears) return PURPLE_1K;
        if (years >= YELLOW_100.minYears) return YELLOW_100;
        return WHITE_10;
    }

    public static RingAgeTier byNameOrDefault(String id) {
        if (id == null) return NONE;
        return switch (id.toLowerCase(Locale.ROOT)) {
            case "white", "white_10" -> WHITE_10;
            case "yellow", "yellow_100" -> YELLOW_100;
            case "purple", "purple_1k" -> PURPLE_1K;
            case "black", "black_10k" -> BLACK_10K;
            case "red", "red_100k" -> RED_100K;
            case "green_gold" -> GREEN_GOLD;
            case "orange_gold" -> ORANGE_GOLD;
            case "bloodline_gold" -> BLOODLINE_GOLD;
            default -> NONE;
        };
    }

    public static RingAgeTier byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < TIERS.length ? TIERS[ordinal] : NONE;
    }

    public static int safeAgeLimit(int slotIndex, int rank, int bloodlineSeals, int battleArmorWord) {
        return safeAgeLimit(slotIndex, rank, bloodlineSeals, battleArmorWord, 0);
    }

    public static int safeAgeLimit(int slotIndex, int rank, int bloodlineSeals, int battleArmorWord, int spiritPower) {
        return safeAgeLimit(slotIndex, rank, bloodlineSeals, battleArmorWord, spiritPower, 0);
    }

    public static int safeAgeLimit(int slotIndex, int rank, int bloodlineSeals, int battleArmorWord, int spiritPower, int whaleGlueBonus) {
        int slot = Math.max(0, Math.min(SAFE_AGES.length - 1, slotIndex));
        return SAFE_AGES[slot] + Math.max(0, Math.min(18, bloodlineSeals)) * 600
            + Math.max(0, Math.min(4, battleArmorWord)) * 15_000 + SpiritRealm.ofPower(spiritPower).safeAgeBonus()
            + Math.max(0, whaleGlueBonus);
    }

    public static float powerMultiplier(int years) {
        return 1f + .16f * (float) Math.log10(Math.max(10, years));
    }

    public RingAgeTier afterEvolution(int years) {
        if (this == GREEN_GOLD || this == BLOODLINE_GOLD) return this;
        RingAgeTier natural = fromYears(years);
        return natural.minYears > minYears ? natural : this;
    }
}
