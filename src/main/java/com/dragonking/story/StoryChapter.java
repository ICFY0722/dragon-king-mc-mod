package com.dragonking.story;

import com.dragonking.world.DouluoGeography.Landmark;

public enum StoryChapter {
    CH1_AOLAI_AWAKENING(1, 6, 0.64f, Landmark.AOLAI_CITY, 30.5, 70.0, -24.5),
    CH2_MANG_TIAN_APPRENTICE(2, 6, 0.64f, Landmark.MANG_TIAN_SMITHY, -20.5, 69.0, 21.5),
    CH3_NAER_PROMISE(3, 8, 0.68f, Landmark.AOLAI_CITY, -11.5, 69.0, -10.5),
    CH4_DONGHAI_ZERO_CLASS(4, 10, 0.76f, Landmark.DONGHAI_ACADEMY, -17.5, 69.0, 250.5),
    CH5_ASCENSION_FIRST_SEAL(5, 11, 0.78f, Landmark.DONGHAI_SPIRIT_PAGODA, 29.5, 69.0, 248.5),
    CH6_TIANHAI_LEAGUE(6, 13, 0.84f, Landmark.SHREK_CITY, -264.5, 71.0, -13.5),
    CH7_DEVIL_ISLAND_BODY_SECT(7, 14, 0.88f, Landmark.DEVIL_ISLAND, -465.5, 70.0, 0.5),
    CH8_SHREK_SEVEN_MONSTERS(8, 15, 0.92f, Landmark.SEA_GOD_LAKE, -336.5, 72.0, -3.5),
    CH9_ICE_FIRE_IMMORTAL_HERBS(9, 16, 0.94f, Landmark.ICE_FIRE_WELL, -155.0, 70.0, -145.0),
    CH10_MING_DU_PAGODA_HQ(10, 17, 0.95f, Landmark.MING_DU_PAGODA, -212.5, 70.0, 255.5),
    CH11_HAI_SHEN_CRISIS_EMPRESS(11, 19, 0.97f, Landmark.SHREK_CITY, -261.5, 71.0, 0.5),
    CH12_BLOOD_GOD_ABYSS(12, 21, 1.00f, Landmark.BLOOD_GOD_FORTRESS, -316.5, 85.0, -288.5),
    CH13_SEA_GOD_TRIDENT(13, 22, 1.00f, Landmark.SEA_GOD_LAKE, -332.5, 72.0, -5.5),
    CH14_FOUR_WORD_SILVER_SCALE(14, 23, 1.00f, Landmark.SEA_GOD_LAKE, -336.5, 72.0, 3.5),
    CH15_FINAL_DRAGON_DUEL(15, 24, 1.00f, Landmark.ABYSSAL_RIFT, -320.5, 76.0, -372.5),
    EPILOGUE(16, 25, 1.00f, Landmark.SEA_GOD_LAKE, -327.5, 72.0, 0.5);

    public final int number;
    public final int ageYears;
    public final float bodyScale;
    public final Landmark landmark;
    public final double guideX;
    public final double guideY;
    public final double guideZ;

    StoryChapter(int number, int ageYears, float bodyScale, Landmark landmark,
                 double guideX, double guideY, double guideZ) {
        this.number = number;
        this.ageYears = ageYears;
        this.bodyScale = bodyScale;
        this.landmark = landmark;
        this.guideX = guideX;
        this.guideY = guideY;
        this.guideZ = guideZ;
    }

    public String titleKey() {
        return "story.dragonking.chapter." + number + ".title";
    }

    public String eraKey() {
        if (number <= 3) return "story.dragonking.era.childhood";
        if (number <= 6) return "story.dragonking.era.youth";
        if (number <= 11) return "story.dragonking.era.shrek";
        if (number <= 15) return "story.dragonking.era.adult";
        return "story.dragonking.era.legend";
    }

    public String summaryKey() {
        return "story.dragonking.chapter." + number + ".summary";
    }

    public static StoryChapter byNumber(int num) {
        for (StoryChapter ch : values()) {
            if (ch.number == num) return ch;
        }
        return CH1_AOLAI_AWAKENING;
    }
}
