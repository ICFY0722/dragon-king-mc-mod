package com.dragonking.forge;

public enum BlacksmithRank {
    RANK_1(0, 0, 0, 0),
    RANK_2(2, 4, 1, 0),
    RANK_3(5, 8, 1, 0),
    RANK_4(10, 12, 2, 0),
    RANK_5(18, 16, 2, 0),
    RANK_6(28, 20, 3, 0),
    RANK_7(42, 28, 4, 1),
    RANK_8(60, 36, 5, 2),
    RANK_9(85, 45, 6, 3);

    private static final BlacksmithRank[] RANKS = values();
    public static final int MAX_RANK = RANKS.length;
    private final int requiredCount;
    private final int bonusIngotPercent;
    private final int sweetBonus;
    private final int soulCostReduction;

    BlacksmithRank(int requiredCount, int bonusIngotPercent, int sweetBonus, int soulCostReduction) {
        this.requiredCount = requiredCount;
        this.bonusIngotPercent = bonusIngotPercent;
        this.sweetBonus = sweetBonus;
        this.soulCostReduction = soulCostReduction;
    }

    public int requiredCount() { return requiredCount; }
    public int bonusIngotPercent() { return bonusIngotPercent; }
    public int sweetBonus() { return sweetBonus; }
    public int soulCostReduction() { return soulCostReduction; }
    public String key() { return "forge.dragonking.blacksmith." + (ordinal() + 1); }

    public static BlacksmithRank byLevel(int level) { return RANKS[level - 1]; }

    public static BlacksmithRank fromCount(int count) {
        for (int i = RANKS.length - 1; i > 0; i--) {
            if (count >= RANKS[i].requiredCount) return RANKS[i];
        }
        return RANK_1;
    }

    public static BlacksmithRank effectiveRank(int count, int highestWord) {
        BlacksmithRank byCount = fromCount(count);
        int maxOrdinal = switch (Math.max(0, highestWord)) {
            case 0, 1 -> RANK_4.ordinal();
            case 2 -> RANK_6.ordinal();
            case 3 -> RANK_8.ordinal();
            default -> RANK_9.ordinal();
        };
        return RANKS[Math.min(byCount.ordinal(), maxOrdinal)];
    }
}
