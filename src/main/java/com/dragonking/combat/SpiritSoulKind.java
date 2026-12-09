package com.dragonking.combat;

public enum SpiritSoulKind {
    NONE(0, "none", 0),
    JIN_YU(1, "jin_yu", 1, 0, 1, 2),
    TYRANT_REX(4, "tyrant_rex", 1, 3),
    QILUO_TULIP(6, "qiluo_tulip", 2, 5, 6, 7),
    THUNDER_VINE_SOUL(8, "thunder_vine", 2, 8),
    DEMON_WHITE_SHARK_SOUL(8, "demon_white_shark", 2);

    private static final SpiritSoulKind[] KINDS = values();
    private final int requiredRings;
    private final String id;
    private final int crystalCost;
    private final int[] carriedSlots;

    SpiritSoulKind(int requiredRings, String id, int crystalCost, int... carriedSlots) {
        this.requiredRings = requiredRings;
        this.id = id;
        this.crystalCost = crystalCost;
        this.carriedSlots = carriedSlots;
    }

    public String id() { return id; }

    public String translationKey() { return "spirit_soul.dragonking." + id; }

    public String translationKey(int evolutionStage) {
        if (this == JIN_YU) {
            if (evolutionStage <= 0) return "spirit_soul.dragonking.jin_yu.evo0";
            if (evolutionStage >= 2) return "spirit_soul.dragonking.jin_yu.evo2";
        }
        return translationKey();
    }

    public int[] carriedSlots() { return carriedSlots.clone(); }

    public boolean carriesSlot(int slotIndex) {
        for (int slot : carriedSlots) if (slot == slotIndex) return true;
        return false;
    }

    public int crystalCost() { return crystalCost; }

    public int bit() { return this == NONE ? 0 : 1 << (ordinal() - 1); }

    public boolean contracted(int contractMask) { return (contractMask & bit()) != 0; }

    public static int bondAscensionCost(boolean trainingMode) { return trainingMode ? 75 : 150; }

    boolean meetsRingMilestone(int occupiedRings) { return occupiedRings >= requiredRings; }

    public boolean unlocked(PlayerSoulState state) {
        return unlocked(state.trainingMode(), state.rings, state.spiritContractMask());
    }

    public boolean unlocked(boolean trainingMode, RingSlot[] rings) {
        return unlocked(trainingMode, rings, 0);
    }

    public boolean unlocked(boolean trainingMode, RingSlot[] rings, int contractMask) {
        return contracted(contractMask) || meetsRingMilestone(RingSlot.countOccupied(rings))
            || (this == JIN_YU && trainingMode) || (this == THUNDER_VINE_SOUL && hasThunderRing(rings));
    }

    public boolean eligibleForManualContract(boolean trainingMode, int rank, int spiritPower, RingSlot[] rings) {
        int occupied = RingSlot.countOccupied(rings);
        return switch (this) {
            case NONE -> false;
            case JIN_YU -> trainingMode || occupied >= 1 || rank >= 10;
            case TYRANT_REX -> trainingMode || occupied >= 3 || rank >= 30;
            case QILUO_TULIP -> trainingMode || occupied >= 5 || spiritPower >= SpiritRealm.LING_HAI.minPower();
            case THUNDER_VINE_SOUL -> trainingMode || occupied >= 8 || hasThunderRing(rings)
                || spiritPower >= SpiritRealm.LING_YUAN_ABYSS.minPower();
            case DEMON_WHITE_SHARK_SOUL -> trainingMode || occupied >= 8 || rank >= 75
                || spiritPower >= SpiritRealm.LING_YU.minPower();
        };
    }

    private static boolean hasThunderRing(RingSlot[] rings) {
        for (RingSlot ring : rings) if (ring != null && ring.occupied() && ring.thunderAffinity()) return true;
        return false;
    }

    public SpiritSoulKind nextUnlocked(PlayerSoulState state) {
        int index = ordinal();
        do {
            index = (index + 1) % KINDS.length;
        } while (!KINDS[index].unlocked(state));
        return KINDS[index];
    }

    public static boolean validOrdinal(int ordinal) { return ordinal >= 0 && ordinal < KINDS.length; }

    public static SpiritSoulKind byOrdinal(int ordinal) { return validOrdinal(ordinal) ? KINDS[ordinal] : NONE; }

    public static SpiritSoulKind byId(String id) {
        for (SpiritSoulKind kind : KINDS) if (kind.id.equals(id)) return kind;
        return NONE;
    }
}
