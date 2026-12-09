package com.dragonking.combat;

import java.util.Locale;

public enum SoulBoneSlot {
    HEAD, TORSO, LEFT_ARM, RIGHT_ARM, LEFT_LEG, RIGHT_LEG, EXTERNAL;

    public static final int COUNT = values().length;

    public String key() {
        return "soul_bone.dragonking.slot." + name().toLowerCase(Locale.ROOT);
    }
}
