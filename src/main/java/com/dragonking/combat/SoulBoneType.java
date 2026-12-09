package com.dragonking.combat;

public enum SoulBoneType {
    NONE("none", null, 0, 0),
    WISDOM_SKULL("wisdom_skull", SoulBoneSlot.HEAD, 0x79b8ff, 0xffe28a),
    FROST_TORSO("frost_torso", SoulBoneSlot.TORSO, 0x5be8f5, 0xdffeff),
    MOUNTAIN_DRAGON_TORSO("mountain_dragon_torso", SoulBoneSlot.TORSO, 0xd49635, 0xffe48a),
    TITAN_LEFT_ARM("titan_left_arm", SoulBoneSlot.LEFT_ARM, 0xa25bff, 0xffd27a),
    DRAGON_RIGHT_ARM("dragon_right_arm", SoulBoneSlot.RIGHT_ARM, 0xff7d2b, 0xffe88c),
    NETHER_LEFT_LEG("nether_left_leg", SoulBoneSlot.LEFT_LEG, 0xb35eff, 0xff4477),
    SHADOW_RIGHT_LEG("shadow_right_leg", SoulBoneSlot.RIGHT_LEG, 0x8c3dff, 0xe3a8ff),
    EIGHT_SPIDER_LANCES("eight_spider_lances", SoulBoneSlot.EXTERNAL, 0x9c42ff, 0xff2b5e),
    DARK_GOLD_TERROR_CLAWS("dark_gold_terror_claws", SoulBoneSlot.EXTERNAL, 0xffb429, 0xff4824);

    private static final SoulBoneType[] TYPES = values();

    public final String id;
    public final SoulBoneSlot slot;
    public final int coreColor;
    public final int accentColor;
    public final String key;

    SoulBoneType(String id, SoulBoneSlot slot, int coreColor, int accentColor) {
        this.id = id;
        this.slot = slot;
        this.coreColor = coreColor;
        this.accentColor = accentColor;
        this.key = "item.dragonking.soul_bone_" + id;
    }

    public String bonusKey() { return "soul_bone.dragonking.bonus." + id; }

    public static SoulBoneType byId(String id) {
        for (SoulBoneType type : TYPES) if (type.id.equals(id)) return type;
        return NONE;
    }

    public static SoulBoneType forSlot(int index, SoulBoneSlot slot) {
        SoulBoneType type = index >= 0 && index < TYPES.length ? TYPES[index] : NONE;
        return type.slot == slot ? type : NONE;
    }
}
