package com.dragonking.combat;

import com.dragonking.DragonKingMod;
import com.dragonking.ModEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

import java.util.List;
import java.util.Locale;

public final class SoulSkillRegistry {
    public enum System {
        BLUE_SILVER, GOLDEN_DRAGON;
        public String key() { return "system.dragonking." + name().toLowerCase(Locale.ROOT); }
    }

    public enum RingTier {
        WHITE_10(0xeef5ff), YELLOW_100(0xffdc5e), PURPLE_1K(0xb876ff), BLACK_10K(0x4b4666),
        RED_100K(0xff3655), GREEN_GOLD(0x4fea8b), ORANGE_GOLD(0xffa23c), BLOODLINE_GOLD(0xffcd46);
        public final int color;
        RingTier(int color) { this.color = color; }
        public String key() { return "ring.dragonking." + name().toLowerCase(Locale.ROOT); }
    }

    public enum Resource {
        SOUL_POWER, BLOODLINE;
        public String key() { return "resource.dragonking." + name().toLowerCase(Locale.ROOT); }
    }

    public enum Effect {
        NONE, ENTANGLED, PARALYSIS, DRAGON_REND, WEAKNESS, STRENGTH, RESISTANCE, REGENERATION;
        public MobEffect effect() {
            return switch (this) {
                case NONE -> null;
                case ENTANGLED -> ModEffects.ENTANGLED;
                case PARALYSIS -> ModEffects.PARALYSIS;
                case DRAGON_REND -> ModEffects.DRAGON_REND;
                case WEAKNESS -> MobEffects.WEAKNESS;
                case STRENGTH -> MobEffects.DAMAGE_BOOST;
                case RESISTANCE -> MobEffects.DAMAGE_RESISTANCE;
                case REGENERATION -> MobEffects.REGENERATION;
            };
        }
    }

    public enum Combat {
        ENTANGLE, SPIKES, THUNDER, CLAW;
        private static final Combat[] ALL = values();
        public static final int COUNT = ALL.length;
        public static Combat byId(int id) { return id >= 0 && id < COUNT ? ALL[id] : null; }
    }

    public record Skill(String id, System system, int slot, RingTier tier, Resource resource, int cost, int cooldownTicks,
                        int damage, int effectTicks, Effect effect, Combat style, int durationTicks, int range) {
        public String key(String field) { return "skill.dragonking." + id + "." + field; }
        public ResourceLocation icon() { return DragonKingMod.id("textures/gui/skills/" + id + ".png"); }
        public float minecraftDamage() { return damage / 10f; }
        private static final int[] GOLDEN_SEAL_UNLOCKS = {1, 2, 4, 6, 8, 10, 13, 15, 17};
        public int unlockLevel() {
            return system == System.BLUE_SILVER ? slot + 1
                : GOLDEN_SEAL_UNLOCKS[Math.max(0, Math.min(slot, GOLDEN_SEAL_UNLOCKS.length - 1))];
        }
        public boolean legacyCast() { return combat(style).id().equals(id); }
    }

    public static final List<Skill> SKILLS = List.of(
        new Skill("bs-1", System.BLUE_SILVER, 0, RingTier.RED_100K, Resource.SOUL_POWER, 15, 120, 145, 56, Effect.ENTANGLED, Combat.ENTANGLE, 0, 14),
        new Skill("bs-2", System.BLUE_SILVER, 1, RingTier.RED_100K, Resource.SOUL_POWER, 22, 180, 230, 50, Effect.PARALYSIS, Combat.SPIKES, 0, 10),
        new Skill("bs-3", System.BLUE_SILVER, 2, RingTier.RED_100K, Resource.SOUL_POWER, 28, 240, 42, 30, Effect.DRAGON_REND, Combat.ENTANGLE, 100, 7),
        new Skill("bs-4", System.BLUE_SILVER, 3, RingTier.RED_100K, Resource.SOUL_POWER, 30, 280, 95, 200, Effect.STRENGTH, Combat.ENTANGLE, 200, 4),
        new Skill("bs-5", System.BLUE_SILVER, 4, RingTier.GREEN_GOLD, Resource.SOUL_POWER, 35, 360, 0, 30, Effect.ENTANGLED, Combat.ENTANGLE, 120, 8),
        new Skill("bs-6", System.BLUE_SILVER, 5, RingTier.ORANGE_GOLD, Resource.SOUL_POWER, 32, 320, 180, 80, Effect.WEAKNESS, Combat.ENTANGLE, 0, 8),
        new Skill("bs-7", System.BLUE_SILVER, 6, RingTier.ORANGE_GOLD, Resource.SOUL_POWER, 45, 600, 130, 300, Effect.NONE, Combat.ENTANGLE, 300, 6),
        new Skill("bs-8", System.BLUE_SILVER, 7, RingTier.ORANGE_GOLD, Resource.SOUL_POWER, 40, 400, 230, 70, Effect.ENTANGLED, Combat.ENTANGLE, 100, 8),
        new Skill("bs-9", System.BLUE_SILVER, 8, RingTier.ORANGE_GOLD, Resource.SOUL_POWER, 45, 280, 340, 68, Effect.PARALYSIS, Combat.THUNDER, 0, 16),
        new Skill("dg-1", System.GOLDEN_DRAGON, 0, RingTier.BLOODLINE_GOLD, Resource.BLOODLINE, 25, 220, 295, 60, Effect.DRAGON_REND, Combat.CLAW, 0, 10),
        new Skill("dg-2", System.GOLDEN_DRAGON, 1, RingTier.BLOODLINE_GOLD, Resource.BLOODLINE, 25, 260, 0, 120, Effect.RESISTANCE, Combat.CLAW, 120, 6),
        new Skill("dg-3", System.GOLDEN_DRAGON, 2, RingTier.BLOODLINE_GOLD, Resource.BLOODLINE, 30, 280, 275, 50, Effect.PARALYSIS, Combat.CLAW, 0, 9),
        new Skill("dg-4", System.GOLDEN_DRAGON, 3, RingTier.BLOODLINE_GOLD, Resource.BLOODLINE, 35, 440, 0, 240, Effect.STRENGTH, Combat.CLAW, 240, 10),
        new Skill("dg-5", System.GOLDEN_DRAGON, 4, RingTier.BLOODLINE_GOLD, Resource.BLOODLINE, 38, 320, 320, 100, Effect.DRAGON_REND, Combat.CLAW, 0, 6),
        new Skill("dg-6", System.GOLDEN_DRAGON, 5, RingTier.BLOODLINE_GOLD, Resource.BLOODLINE, 45, 480, 410, 80, Effect.DRAGON_REND, Combat.CLAW, 0, 9),
        new Skill("dg-7", System.GOLDEN_DRAGON, 6, RingTier.BLOODLINE_GOLD, Resource.BLOODLINE, 40, 400, 0, 280, Effect.REGENERATION, Combat.CLAW, 280, 0),
        new Skill("dg-8", System.GOLDEN_DRAGON, 7, RingTier.BLOODLINE_GOLD, Resource.BLOODLINE, 45, 560, 200, 160, Effect.RESISTANCE, Combat.CLAW, 160, 7),
        new Skill("dg-9", System.GOLDEN_DRAGON, 8, RingTier.BLOODLINE_GOLD, Resource.BLOODLINE, 80, 900, 550, 100, Effect.DRAGON_REND, Combat.CLAW, 0, 14)
    );
    public static final int COUNT = SKILLS.size();
    public static final int HOTBAR_SIZE = 4;
    public static final int ID_LENGTH = 4;

    public enum Buff {
        GOLDEN_DOMAIN("bs-3"), OVERLORD("bs-4"), NATURE("bs-5"), TRUE_FORM("bs-7"),
        INVINCIBLE("dg-2"), BERSERK("dg-4"), TRUE_DRAGON("dg-7"), WATERFALL("dg-8");

        public final String skillId;

        Buff(String skillId) { this.skillId = skillId; }

        public int bit() { return 1 << ordinal(); }
        public boolean active(int mask) { return (mask & bit()) != 0; }
    }

    public static String[] defaultHotbar() {
        return new String[] { "bs-1", "bs-2", "bs-9", "dg-1" };
    }

    public static int indexOf(String id) {
        for (int i = 0; i < COUNT; i++) if (SKILLS.get(i).id().equals(id)) return i;
        return -1;
    }

    public static Skill byIndex(int index) {
        return index >= 0 && index < COUNT ? SKILLS.get(index) : null;
    }

    public static Skill byId(String id) { return byIndex(indexOf(id)); }

    public static boolean meetsRequirement(Skill skill, RingSlot[] rings, int seals) {
        return skill.system() == System.BLUE_SILVER
            ? rings[skill.slot()].occupied() || RingSlot.countOccupied(rings) >= skill.unlockLevel()
            : seals >= skill.unlockLevel();
    }

    public static Skill get(System system, int slot) {
        return SKILLS.get(system.ordinal() * 9 + slot);
    }

    public static Skill combat(Combat combat) {
        return switch (combat) {
            case ENTANGLE -> get(System.BLUE_SILVER, 0);
            case SPIKES -> get(System.BLUE_SILVER, 1);
            case THUNDER -> get(System.BLUE_SILVER, 8);
            case CLAW -> get(System.GOLDEN_DRAGON, 0);
        };
    }
}
