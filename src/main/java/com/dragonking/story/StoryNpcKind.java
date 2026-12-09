package com.dragonking.story;

import com.dragonking.DragonKingMod;
import com.dragonking.world.DouluoGeography.Landmark;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public enum StoryNpcKind {
    TANG_ZIRAN("tang_ziran", false, 1.0f, Landmark.AOLAI_CITY, -13.5, 69.0, -13.5, 180f, 0xf2c97d, false, 0f, false),
    LANG_YUE("lang_yue", true, 1.0f, Landmark.AOLAI_CITY, -17.5, 69.0, -15.5, -140f, 0xf6a9b8, false, 0f, false),
    CHILD_NAER("child_naer", true, 0.62f, Landmark.AOLAI_CITY, -11.5, 69.0, -10.5, 150f, 0xe8e0ff, false, 0f, false),
    TEEN_NAER("teen_naer", true, 0.96f, Landmark.SHREK_CITY, -267.5, 71.0, -6.5, 85f, 0xe2d4ff, false, 0f, false),
    LIN_XIMENG("lin_ximeng", true, 1.0f, Landmark.RED_MOUNTAIN_ACADEMY, 30.5, 70.0, -24.5, 0f, 0x8ad6ff, false, 0f, false),
    MANG_TIAN("mang_tian", false, 1.04f, Landmark.MANG_TIAN_SMITHY, -20.5, 69.0, 21.5, 90f, 0xffaa44, false, 0f, false),

    WU_CHANGKONG("wu_changkong", false, 1.02f, Landmark.DONGHAI_ACADEMY, -17.5, 69.0, 250.5, 0f, 0x9cecff, true, 180f, false),
    GU_YUE("gu_yue", true, 0.92f, Landmark.DONGHAI_ACADEMY, -21.5, 69.0, 258.5, 35f, 0xc39bff, false, 0f, false),
    XIE_XIE("xie_xie", false, 0.92f, Landmark.DONGHAI_ACADEMY, -13.5, 69.0, 258.5, -35f, 0xffe47a, true, 85f, false),
    XU_XIAOYAN("xu_xiaoyan", true, 0.88f, Landmark.DONGHAI_ACADEMY, -17.5, 69.0, 265.5, 180f, 0x8de2ff, false, 0f, false),
    PAGODA_MASTER("pagoda_master", true, 1.0f, Landmark.DONGHAI_SPIRIT_PAGODA, 29.5, 69.0, 248.5, -90f, 0xd4a4ff, false, 0f, false),
    MU_CHEN("mu_chen", false, 1.02f, Landmark.DONGHAI_FORGE_GUILD, -28.5, 69.0, 296.5, 180f, 0xffc668, false, 0f, false),
    MU_XI("mu_xi", true, 0.94f, Landmark.DONGHAI_FORGE_GUILD, -23.5, 69.0, 296.5, 160f, 0xffa685, false, 0f, false),
    ZHEN_HUA("zhen_hua", false, 1.04f, Landmark.DONGHAI_FORGE_GUILD, -26.5, 69.0, 301.5, 180f, 0xffd24a, false, 0f, false),
    DI_TIAN("di_tian", false, 1.14f, Landmark.STAR_DOU_FOREST, -148.5, 71.0, 128.5, 90f, 0x6468a6, true, 460f, false),
    DRAGON_SOUL("dragon_soul", false, 1.12f, Landmark.DRAGON_VALLEY, 35.5, 73.0, -258.5, 180f, 0xe8a838, true, 320f, false),

    CAI_LAO("cai_lao", true, 0.98f, Landmark.SHREK_CITY, -261.5, 71.0, 0.5, 90f, 0x77e396, false, 0f, false),
    YUANEN_YEHUI("yuanen_yehui", true, 1.0f, Landmark.SHREK_CITY, -270.5, 71.0, -9.5, 75f, 0xca80ff, true, 220f, false),
    LE_ZHENGYU("le_zhengyu", false, 1.0f, Landmark.SHREK_CITY, -270.5, 71.0, 9.5, 105f, 0xffea8a, false, 0f, false),
    YE_XINGLAN("ye_xinglan", true, 0.96f, Landmark.SHREK_CITY, -264.5, 71.0, -13.5, 45f, 0xa8e8ff, true, 140f, false),
    XU_LIZHI("xu_lizhi", false, 0.96f, Landmark.SHREK_CITY, -264.5, 71.0, 13.5, 135f, 0xffd082, false, 0f, false),
    A_RUHENG("a_ruheng", false, 1.10f, Landmark.DEVIL_ISLAND, -461.5, 70.0, 4.5, 90f, 0xf29f46, true, 280f, false),
    YUN_MING("yun_ming", false, 1.06f, Landmark.SEA_GOD_LAKE, -336.5, 72.0, -3.5, 90f, 0xffda6b, false, 0f, false),
    YALI("yali", true, 1.0f, Landmark.SEA_GOD_LAKE, -336.5, 72.0, 3.5, 90f, 0xffffff, false, 0f, false),
    LONG_YEYUE("long_yeyue", true, 1.02f, Landmark.SEA_GOD_LAKE, -332.5, 72.0, -5.5, 80f, 0xffe09c, false, 0f, false),
    TANG_SECT_ELDER("tang_sect_elder", false, 1.0f, Landmark.TANG_SECT_HALL, -320.5, 71.0, 67.5, 180f, 0x6ea8ff, false, 0f, false),

    MU_YE("mu_ye", false, 1.08f, Landmark.DEVIL_ISLAND, -465.5, 70.0, 0.5, 90f, 0xffc447, true, 240f, false),
    LONG_YUE("long_yue", false, 1.12f, Landmark.XINGLUO_ARENA, -465.5, 71.0, 140.5, 90f, 0xd49635, true, 340f, false),
    LENG_YAOZHU("leng_yaozhu", true, 1.0f, Landmark.MING_DU_PAGODA, -212.5, 70.0, 255.5, 90f, 0xff705c, false, 0f, false),
    QIANGU_DONGFENG("qiangu_dongfeng", false, 1.06f, Landmark.MING_DU_PAGODA, -216.5, 70.0, 260.5, 90f, 0xffdb5c, true, 320f, false),

    CAO_DEZHI("cao_dezhi", false, 1.04f, Landmark.BLOOD_GOD_FORTRESS, -316.5, 85.0, -288.5, 0f, 0xff6e6e, false, 0f, false),
    ZHANG_HUANYUN("zhang_huanyun", false, 1.05f, Landmark.BLOOD_GOD_FORTRESS, -320.5, 85.0, -285.5, 0f, 0xe84848, false, 0f, false),
    ZANG_XIN("zang_xin", false, 1.0f, Landmark.BLOOD_GOD_FORTRESS, -313.5, 85.0, -288.5, 0f, 0xff8ed4, false, 0f, false),
    XUE_YI("xue_yi", false, 1.04f, Landmark.BLOOD_GOD_FORTRESS, -324.5, 85.0, -288.5, 0f, 0xd84f4f, false, 0f, false),
    LONG_YUXUE("long_yuxue", true, 0.96f, Landmark.BLOOD_GOD_FORTRESS, -324.5, 85.0, -296.5, 0f, 0xff8a7a, false, 0f, false),
    JIANG_WUYUE("jiang_wuyue", false, 1.06f, Landmark.BLOOD_GOD_FORTRESS, -310.5, 85.0, -298.5, -20f, 0xffb347, true, 240f, false),
    TANG_SAN_PROJECTION("tang_san_projection", false, 1.04f, Landmark.SEA_GOD_LAKE, -339.5, 72.0, -5.5, 90f, 0x45d6ff, true, 420f, false),
    TANG_HAO_AYIN("tang_hao_ayin", false, 1.04f, Landmark.SEA_GOD_LAKE, -349.5, 72.0, -6.5, 90f, 0x48eb96, false, 0f, false),
    GU_YUENA("gu_yuena", true, 1.02f, Landmark.ABYSSAL_RIFT, -320.5, 76.0, -368.5, 0f, 0xe8ddff, true, 520f, false),

    HOLY_GHOST_ENVOY("holy_ghost_envoy", false, 1.12f, Landmark.SHREK_CITY, -264.5, 71.0, 0.5, 90f, 0xe0284f, true, 280f, true),
    HALUOSHA("haluosha", false, 1.15f, Landmark.SHREK_CITY, -264.5, 71.0, -3.5, 90f, 0x9c2848, true, 380f, true),
    DEMON_EMPRESS("demon_empress", true, 1.16f, Landmark.SEA_GOD_LAKE, -330.5, 72.0, 4.5, 90f, 0x7630d9, true, 440f, true),
    ABYSSAL_SOVEREIGN("abyssal_sovereign", false, 1.18f, Landmark.ABYSSAL_RIFT, -320.5, 76.0, -365.5, 0f, 0xb55cff, true, 500f, true);

    public final String id;
    public final boolean slim;
    public final float baseScale;
    public final Landmark landmark;
    public final double spawnX;
    public final double spawnY;
    public final double spawnZ;
    public final float yaw;
    public final int accentColor;
    public final boolean supportsTrialCombat;
    public final float combatHp;
    public final boolean transientBossOnly;

    StoryNpcKind(String id, boolean slim, float baseScale, Landmark landmark,
                 double spawnX, double spawnY, double spawnZ, float yaw, int accentColor,
                 boolean supportsTrialCombat, float combatHp, boolean transientBossOnly) {
        this.id = id;
        this.slim = slim;
        this.baseScale = baseScale;
        this.landmark = landmark;
        this.spawnX = spawnX;
        this.spawnY = spawnY;
        this.spawnZ = spawnZ;
        this.yaw = yaw;
        this.accentColor = accentColor;
        this.supportsTrialCombat = supportsTrialCombat;
        this.combatHp = combatHp;
        this.transientBossOnly = transientBossOnly;
    }

    public boolean isPresentForChapter(int chapterNumber) {
        if (transientBossOnly) return false;
        if (this == CHILD_NAER) return chapterNumber <= 3;
        if (this == TEEN_NAER) return chapterNumber >= 6 && chapterNumber <= 8;
        if (this == GU_YUE) return chapterNumber >= 4 && chapterNumber <= 11;
        if (this == GU_YUENA) return chapterNumber >= 12;
        if (this == ZHEN_HUA || this == DI_TIAN) return chapterNumber >= 5;
        if (this == DRAGON_SOUL) return chapterNumber >= 9;
        if (this == ZANG_XIN) return chapterNumber == 9 || chapterNumber >= 12;
        if (this == A_RUHENG) return chapterNumber >= 7;
        if (this == YUN_MING || this == CAI_LAO) return chapterNumber <= 11;
        if (this == TANG_HAO_AYIN) return chapterNumber >= 13;
        if (this == TANG_SAN_PROJECTION) return chapterNumber >= 13;
        return true;
    }

    public Landmark landmarkForChapter(int chapterNumber) {
        if (this == ZANG_XIN && chapterNumber == 9) return Landmark.ICE_FIRE_WELL;
        if (this == GU_YUE && chapterNumber >= 7) return Landmark.SEA_GOD_LAKE;
        if (chapterNumber == 12 && (this == YALI || this == LONG_YEYUE || this == WU_CHANGKONG
            || this == XIE_XIE || this == XU_XIAOYAN || this == YE_XINGLAN || this == YUANEN_YEHUI
            || this == LE_ZHENGYU || this == XU_LIZHI || this == A_RUHENG)) {
            return Landmark.TANG_SECT_HALL;
        }
        if ((this == WU_CHANGKONG || this == XIE_XIE || this == XU_XIAOYAN) && chapterNumber >= 7) return Landmark.SHREK_CITY;
        if (this == A_RUHENG && chapterNumber >= 8) return Landmark.SEA_GOD_LAKE;
        if (this == ZHEN_HUA) {
            if (chapterNumber >= 13) return Landmark.TANG_SECT_HALL;
            if (chapterNumber >= 8) return Landmark.MING_DU_PAGODA;
            return Landmark.DONGHAI_FORGE_GUILD;
        }
        if (this == GU_YUENA) {
            if (chapterNumber == 16) return Landmark.SEA_GOD_LAKE;
            if (chapterNumber <= 14) return Landmark.MING_DU_PAGODA;
            return Landmark.ABYSSAL_RIFT;
        }
        return landmark;
    }

    public Vec3 spawnPosForChapter(int chapterNumber) {
        if (this == ZANG_XIN && chapterNumber == 9) return new Vec3(-137.5, 71.0, -141.5);
        if (chapterNumber == 12) {
            switch (this) {
                case YALI -> { return new Vec3(-324.5, 71.0, 67.5); }
                case LONG_YEYUE -> { return new Vec3(-316.5, 71.0, 67.5); }
                case WU_CHANGKONG -> { return new Vec3(-326.5, 71.0, 63.5); }
                case A_RUHENG -> { return new Vec3(-314.5, 71.0, 63.5); }
                case XIE_XIE -> { return new Vec3(-328.5, 71.0, 66.5); }
                case XU_XIAOYAN -> { return new Vec3(-328.5, 71.0, 70.5); }
                case YE_XINGLAN -> { return new Vec3(-312.5, 71.0, 66.5); }
                case XU_LIZHI -> { return new Vec3(-312.5, 71.0, 70.5); }
                case YUANEN_YEHUI -> { return new Vec3(-324.5, 71.0, 72.5); }
                case LE_ZHENGYU -> { return new Vec3(-316.5, 71.0, 72.5); }
                default -> { }
            }
        }
        if (this == GU_YUE && chapterNumber >= 7) return new Vec3(-334.5, 72.0, -7.5);
        if (this == WU_CHANGKONG && chapterNumber >= 7) return new Vec3(-259.5, 71.0, -4.5);
        if (this == XIE_XIE && chapterNumber >= 7) return new Vec3(-273.5, 71.0, -5.5);
        if (this == XU_XIAOYAN && chapterNumber >= 7) return new Vec3(-273.5, 71.0, 5.5);
        if (this == A_RUHENG && chapterNumber >= 8) return new Vec3(-335.5, 72.0, 7.5);
        if (this == ZHEN_HUA) {
            if (chapterNumber >= 13) return new Vec3(-317.5, 71.0, 65.5);
            if (chapterNumber >= 8) return new Vec3(-224.5, 70.0, 252.5);
            return spawnPos();
        }
        if (this == GU_YUENA) {
            if (chapterNumber == 16) return new Vec3(-329.5, 72.0, 0.5);
            if (chapterNumber <= 14) return new Vec3(-215.5, 70.0, 250.5);
            return spawnPos();
        }
        return spawnPos();
    }

    public ResourceLocation skinTexture() {
        return DragonKingMod.id("textures/entity/npc/" + id + ".png");
    }

    public String nameKey() {
        return "npc.dragonking." + id;
    }

    public String titleKey() {
        return "npc.dragonking." + id + ".title";
    }

    public Vec3 spawnPos() {
        return new Vec3(spawnX, spawnY, spawnZ);
    }

    public static StoryNpcKind byOrdinal(int ordinal) {
        StoryNpcKind[] values = values();
        return values[Math.floorMod(ordinal, values.length)];
    }

    public static StoryNpcKind byId(String id) {
        for (StoryNpcKind kind : values()) {
            if (kind.id.equals(id)) return kind;
        }
        return TANG_ZIRAN;
    }
}
