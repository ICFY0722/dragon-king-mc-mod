package com.dragonking.combat;

public enum TangSectArt {
    MYSTERIOUS_JADE_HAND(5, 0, 8f, "jade_hand"),
    PURPLE_DEMON_EYES(12, 160, 14f, "purple_eyes"),
    GHOST_SHADOW_STEP(20, 120, 16f, "ghost_step"),
    CRANE_CAPTURE(28, 140, 18f, "crane_capture"),
    XUAN_TIAN_GONG(1, 200, 0f, "xuan_tian");

    private static final TangSectArt[] ARTS = values();
    public static final int COUNT = ARTS.length;
    private final int requiredRank;
    private final int cooldownTicks;
    private final float soulCost;
    private final String id;

    TangSectArt(int requiredRank, int cooldownTicks, float soulCost, String id) {
        this.requiredRank = requiredRank;
        this.cooldownTicks = cooldownTicks;
        this.soulCost = soulCost;
        this.id = id;
    }

    public int requiredRank() { return requiredRank; }
    public int cooldownTicks() { return cooldownTicks; }
    public float soulCost() { return soulCost; }
    public String id() { return id; }
    public String key() { return "tang_art.dragonking." + id; }
    public boolean unlocked(PlayerSoulState state) { return unlocked(state.rank(), state.trainingMode()); }
    public boolean unlocked(int rank, boolean training) { return training || rank >= requiredRank; }

    public static boolean validOrdinal(int ordinal) { return ordinal >= 0 && ordinal < COUNT; }

    public static TangSectArt byOrdinal(int ordinal) {
        return validOrdinal(ordinal) ? ARTS[ordinal] : MYSTERIOUS_JADE_HAND;
    }
}
