package com.dragonking.combat;

public enum CastPhase {
    IGNITION(0), MANIFESTATION(12), RELEASE(30), IMPACT(46), RECOVERY(66);

    public static final int END = 82;
    public final int tick;

    CastPhase(int tick) {
        this.tick = tick;
    }

    public static CastPhase at(int tick) {
        if (tick >= RECOVERY.tick) return RECOVERY;
        if (tick >= IMPACT.tick) return IMPACT;
        if (tick >= RELEASE.tick) return RELEASE;
        if (tick >= MANIFESTATION.tick) return MANIFESTATION;
        return IGNITION;
    }

    public String key() {
        return "phase.dragonking." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
