package com.dragonking.combat;

import com.dragonking.ModSounds;
import com.dragonking.combat.SoulSkillRegistry.Combat;
import com.dragonking.combat.SoulSkillRegistry.Skill;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class DragonKingAudio {
    public static void play(ServerLevel level, Vec3 at, Skill skill, CastPhase phase) {
        if (skill.legacyCast()) {
            play(level, at, skill.style(), phase);
            return;
        }
        if (phase == CastPhase.IGNITION || phase == CastPhase.RECOVERY) {
            play(level, at, skill.style(), phase);
            return;
        }
        if (phase == CastPhase.MANIFESTATION) {
            sound(level, at, SoundEvents.BEACON_POWER_SELECT, .55f, .75f + skill.slot() * .055f);
            return;
        }
        if (phase == CastPhase.RELEASE) {
            release(level, at, skill.style());
            return;
        }
        switch (skill.id()) {
            case "bs-3" -> sound(level, at, SoundEvents.BEACON_ACTIVATE, .9f, 1.28f);
            case "bs-4" -> sound(level, at, SoundEvents.IRON_GOLEM_ATTACK, .9f, .82f);
            case "bs-5" -> sound(level, at, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, .85f, .92f);
            case "bs-6" -> sound(level, at, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), .9f, 1.25f);
            case "bs-7" -> sound(level, at, SoundEvents.BEACON_ACTIVATE, 1, .66f);
            case "bs-8" -> sound(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, .9f, 1.5f);
            case "dg-2" -> counter(level, at);
            case "dg-3" -> sound(level, at, SoundEvents.WARDEN_SONIC_BOOM, 1.2f, .72f);
            case "dg-4" -> sound(level, at, SoundEvents.BLAZE_AMBIENT, .9f, .66f);
            case "dg-5" -> sound(level, at, SoundEvents.SHIELD_BREAK, 1.15f, .7f);
            case "dg-6" -> sound(level, at, SoundEvents.TRIDENT_THUNDER, 1, .68f);
            case "dg-7" -> sound(level, at, SoundEvents.ENDER_DRAGON_FLAP, 1, .64f);
            case "dg-8" -> sound(level, at, SoundEvents.TRIDENT_RIPTIDE_3, .95f, 1.16f);
            case "dg-9" -> sound(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2f, .69f);
            default -> { }
        }
    }

    static void counter(ServerLevel level, Vec3 at) {
        sound(level, at, SoundEvents.ANVIL_LAND, .65f, .88f);
        sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, .9f, 1.18f);
    }

    public static void play(ServerLevel level, Vec3 at, Combat skill, CastPhase phase) {
        switch (phase) {
            case IGNITION -> {
                sound(level, at, ModSounds.RING_IGNITE, .85f, 1f);
                sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, .72f, .66f);
            }
            case MANIFESTATION -> {
                switch (skill) {
                    case ENTANGLE -> sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, .62f, 1.08f);
                    case SPIKES -> sound(level, at, SoundEvents.BASALT_BREAK, .56f, .68f);
                    case THUNDER -> sound(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, .28f, .58f);
                    case CLAW -> {
                        sound(level, at, SoundEvents.ENDER_DRAGON_FLAP, .85f, .72f);
                        sound(level, at, SoundEvents.ENDER_DRAGON_GROWL, .68f, .68f);
                    }
                }
            }
            case RELEASE -> {
                release(level, at, skill);
                switch (skill) {
                    case ENTANGLE -> sound(level, at, SoundEvents.ENCHANTMENT_TABLE_USE, .53f, 1.24f);
                    case SPIKES -> sound(level, at, SoundEvents.DEEPSLATE_BREAK, .82f, .67f);
                    case THUNDER -> sound(level, at, SoundEvents.TRIDENT_RIPTIDE_2, .67f, 1.18f);
                    case CLAW -> sound(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, .83f, .76f);
                }
            }
            case IMPACT -> {
                switch (skill) {
                    case ENTANGLE -> {
                        sound(level, at, SoundEvents.AZALEA_LEAVES_PLACE, .77f, .88f);
                        sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, .56f, 1.62f);
                    }
                    case SPIKES -> {
                        sound(level, at, SoundEvents.BASALT_BREAK, 1, .63f);
                        sound(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, .82f, 1.08f);
                        sound(level, at, SoundEvents.GLASS_BREAK, .36f, .94f);
                    }
                    case THUNDER -> {
                        sound(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 1, .87f);
                        sound(level, at, SoundEvents.BEACON_DEACTIVATE, .62f, .60f);
                    }
                    case CLAW -> {
                        sound(level, at, SoundEvents.ANVIL_LAND, .34f, .65f);
                        sound(level, at, SoundEvents.ENDER_DRAGON_GROWL, .70f, .79f);
                        sound(level, at, SoundEvents.PLAYER_ATTACK_CRIT, .88f, .77f);
                    }
                }
            }
            case RECOVERY -> sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, .38f, .76f);
        }
    }

    private static void release(ServerLevel level, Vec3 at, Combat style) {
        switch (style) {
            case ENTANGLE -> sound(level, at, ModSounds.BLUE_SILVER_SURGE, .82f, 1.08f);
            case SPIKES -> sound(level, at, ModSounds.BLUE_SILVER_SURGE, .86f, .9f);
            case THUNDER -> sound(level, at, ModSounds.THUNDER_DOMAIN, 1f, 1f);
            case CLAW -> sound(level, at, ModSounds.GOLDEN_DRAGON_ROAR, .92f, .92f);
        }
    }

    private static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
