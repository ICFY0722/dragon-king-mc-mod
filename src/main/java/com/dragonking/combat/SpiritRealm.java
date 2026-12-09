package com.dragonking.combat;

public enum SpiritRealm {
    LING_YUAN(0, 0, 0, "ling_yuan"),
    LING_TONG(120, 2_000, 1, "ling_tong"),
    LING_HAI(400, 8_000, 1, "ling_hai"),
    LING_YUAN_ABYSS(1000, 20_000, 2, "ling_yuan_abyss"),
    LING_YU(2200, 50_000, 2, "ling_yu"),
    SHEN_YUAN(4500, 120_000, 3, "shen_yuan");

    private static final SpiritRealm[] REALMS = values();
    private final int minPower;
    private final int safeAgeBonus;
    private final int forgeSweetBonus;
    private final String id;

    SpiritRealm(int minPower, int safeAgeBonus, int forgeSweetBonus, String id) {
        this.minPower = minPower;
        this.safeAgeBonus = safeAgeBonus;
        this.forgeSweetBonus = forgeSweetBonus;
        this.id = id;
    }

    public int minPower() { return minPower; }
    public int safeAgeBonus() { return safeAgeBonus; }
    public int forgeSweetBonus() { return forgeSweetBonus; }
    public String key() { return "spirit_realm.dragonking." + id; }

    public static SpiritRealm ofPower(int spiritPower) {
        for (int i = REALMS.length - 1; i > 0; i--) {
            if (spiritPower >= REALMS[i].minPower) return REALMS[i];
        }
        return LING_YUAN;
    }

    public SpiritRealm next() {
        return this == SHEN_YUAN ? null : REALMS[ordinal() + 1];
    }
}
