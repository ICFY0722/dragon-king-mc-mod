package com.dragonking.combat;

import java.util.Locale;

public enum SoulRealm {
    SPIRIT_SCHOLAR(10), SPIRIT_MASTER(20), SPIRIT_GRANDMASTER(30), SPIRIT_ELDER(40),
    SPIRIT_ANCESTOR(50), SPIRIT_KING(60), SPIRIT_EMPEROR(70), SPIRIT_SAGE(80),
    SPIRIT_DOULUO(90), TITLED_DOULUO(94), SUPER_DOULUO(98), LIMIT_DOULUO(99), TRUE_GOD(100);

    public static final int MAX_RANK = 100;
    private static final SoulRealm[] REALMS = values();
    private final int maxRank;

    SoulRealm(int maxRank) {
        this.maxRank = maxRank;
    }

    public String key() {
        return "realm.dragonking." + name().toLowerCase(Locale.ROOT);
    }

    public static SoulRealm ofRank(int rank) {
        for (SoulRealm realm : REALMS) {
            if (rank <= realm.maxRank) return realm;
        }
        return TRUE_GOD;
    }

    public static int maxAllowedRank(int unlockedRings) {
        return unlockedRings >= RingSlot.COUNT ? MAX_RANK : requiredRankForSlot(unlockedRings);
    }

    public static int requiredRankForSlot(int slotIndex) {
        return Math.min(MAX_RANK, (Math.max(0, slotIndex) + 1) * 10);
    }

    public static int coreGateRank(int soulCores) {
        if (soulCores <= 0) return 70;
        if (soulCores == 1) return 90;
        return soulCores == 2 ? 99 : MAX_RANK;
    }

    public static boolean atCoreGate(int rank, int rings, int cores) {
        int gate = coreGateRank(cores);
        return gate < MAX_RANK && rank >= gate && gate <= maxAllowedRank(rings);
    }

    public static boolean canCondenseCore(int cores, int rank, boolean training, int spiritPower, int seals, float soul, float soulMax) {
        if (cores >= 3 || rank < coreGateRank(cores)) return false;
        if (training) return true;
        if (cores == 0) return soul >= soulMax * .5f && spiritPower >= SpiritRealm.LING_HAI.minPower();
        if (cores == 1) return seals >= 9 && spiritPower >= SpiritRealm.LING_YUAN_ABYSS.minPower();
        return seals >= 14 && spiritPower >= SpiritRealm.LING_YU.minPower() && soul >= soulMax * .5f;
    }

    public static boolean canAscendGod(PlayerSoulState state) {
        return canAscendGod(state.trainingMode, state.soulCores, state.spiritPower, state.hasPeakRing());
    }

    public static boolean canAscendGod(boolean training, int cores, int spiritPower, boolean peakRing) {
        return training || cores >= 3 && spiritPower >= SpiritRealm.SHEN_YUAN.minPower() && peakRing;
    }

    public static int xpForNextRank(int rank) {
        int level = Math.max(1, Math.min(MAX_RANK, rank));
        return 120 + level * 35 + level * level / 3;
    }
}
