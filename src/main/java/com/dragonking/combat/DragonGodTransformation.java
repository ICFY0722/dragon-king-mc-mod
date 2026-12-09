package com.dragonking.combat;

import com.dragonking.ModSounds;
import com.dragonking.entity.StoryNpcEntity;
import com.dragonking.network.ModNetworking;
import com.dragonking.story.StoryNpcKind;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class DragonGodTransformation {
    private static final int[] ELEMENT_COLORS = {0xf8473d, 0x80eaff, 0x51e6a6, 0xffb144, 0xffdc7d, 0x6e388e, 0xfff3d8};

    private DragonGodTransformation() {}

    public static boolean useScale(ServerPlayer player) {
        PlayerSoulState state = SoulStateManager.state(player);
        if (!canUse(player)) return false;
        if (state.silverResonance()) return trigger(player);
        state.silverResonance = true;
        SoulProgression.addSpiritPower(state, 100);
        aurora(player);
        var level = player.serverLevel();
        level.playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, .95f, 1.12f);
        level.playSound(null, player.blockPosition(), ModSounds.GOLDEN_DRAGON_ROAR, SoundSource.PLAYERS, .9f, 1.18f);
        message(player, "unlocked");
        SoulProgression.sync(player);
        return true;
    }

    public static void setResonance(ServerPlayer player, boolean enabled) {
        PlayerSoulState state = SoulStateManager.state(player);
        state.silverResonance = enabled;
        if (!enabled) {
            state.clearDragonGod();
            SoulScaleManager.syncPlayer(player, state);
        }
        SoulProgression.sync(player);
    }

    public static boolean trigger(ServerPlayer player) {
        if (!canUse(player)) return false;
        PlayerSoulState state = SoulStateManager.state(player);
        StoryNpcEntity nearbyGu = findFusionPartner(player);
        if (!state.silverResonance() && (nearbyGu == null || nearbyGu.npcKind() != StoryNpcKind.GU_YUENA)) {
            return message(player, "locked");
        }
        if (state.dragonGodCooldown > 0) return message(player, "cooldown", (state.dragonGodCooldown + 19) / 20);
        if (!state.trainingMode()) {
            int cost = PlayerSoulState.DRAGON_GOD_COST;
            if (state.soulPower < cost || state.bloodlinePower < cost) return message(player, "cost");
            state.soulPower -= cost;
            state.bloodlinePower -= cost;
        }
        ignite(player, state, nearbyGu);
        SoulProgression.sync(player);
        return true;
    }

    private static StoryNpcEntity findFusionPartner(ServerPlayer player) {
        var hits = player.serverLevel().getEntitiesOfClass(StoryNpcEntity.class, player.getBoundingBox().inflate(20.0),
            npc -> npc.isAlive() && !npc.isTrialHostile()
                && (npc.npcKind() == StoryNpcKind.GU_YUE || npc.npcKind() == StoryNpcKind.GU_YUENA || npc.npcKind() == StoryNpcKind.TEEN_NAER));
        return hits.isEmpty() ? null : hits.get(0);
    }

    static void trySkillIgnition(ServerPlayer player, PlayerSoulState state, String skill) {
        if (state.silverResonance() && state.dragonGodCooldown == 0
            && (skill.equals("dg-9") || (skill.equals("dg-7") && state.trueFormTicks > 0))) {
            ignite(player, state, findFusionPartner(player));
        }
    }

    private static void ignite(ServerPlayer player, PlayerSoulState state, StoryNpcEntity partner) {
        SoulProgression.stopMeditation(state);
        state.clearDragonGod();
        boolean dualFusion = partner != null;
        state.dragonGodTicks = dualFusion ? 420 : PlayerSoulState.DRAGON_GOD_DURATION;
        state.dragonGodCooldown = PlayerSoulState.DRAGON_GOD_COOLDOWN;
        if (dualFusion) {
            state.soulPower = Math.min(state.soulCapacity(), state.soulPower + 25f);
            state.bloodlinePower = Math.min(state.bloodlineCapacity(), state.bloodlinePower + 25f);
            Vec3 from = player.getEyePosition();
            Vec3 to = partner.getEyePosition();
            for (int i = 0; i <= 14; i++) {
                SoulStateManager.dust(player.serverLevel(), from.lerp(to, i / 14.0), ELEMENT_COLORS[i % ELEMENT_COLORS.length], 1.25f, 3, .1);
            }
        }
        SoulScaleManager.syncPlayer(player, state);
        aurora(player);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.GOLDEN_DRAGON_ROAR, SoundSource.PLAYERS, .95f, .82f);
        if (dualFusion) {
            player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, .95f, 1.25f);
        }
        message(player, dualFusion ? "dual_fusion" : "active");
    }

    static void tick(ServerPlayer player, PlayerSoulState state) {
        if (state.dragonGodCooldown > 0) state.dragonGodCooldown--;
        if (state.dragonGodTicks <= 0) return;
        if (!canUse(player) || --state.dragonGodTicks == 0) {
            state.clearDragonGod();
            ModNetworking.broadcastVisual(player);
        } else if (state.dragonGodTicks % 20 == 0) {
            ModNetworking.broadcastVisual(player);
        }
    }

    static void onDragonGodHit(ServerPlayer player, LivingEntity target, PlayerSoulState state) {
        if (state.dragonGodTicks == 0) return;
        long now = player.serverLevel().getGameTime();
        if (state.dragonGodProcTick != Long.MIN_VALUE && now - state.dragonGodProcTick < 10) return;
        state.dragonGodProcTick = now;
        int element = state.advanceDragonGodElement();
        switch (element) {
            case 0 -> target.setSecondsOnFire(3);
            case 1 -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), player);
            case 2 -> {
                Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
                target.push(away.x * .65, .55, away.z * .65);
                target.hurtMarked = true;
            }
            case 3 -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2), player);
                target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 1), player);
            }
            case 4 -> {
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0), player);
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0), player);
            }
            case 5 -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, 50), player);
            case 6 -> {
                // Apply the bonus even during the immunity window opened by the triggering hit.
                if (target.isAlive()) {
                    int immunity = target.invulnerableTime;
                    target.invulnerableTime = 0;
                    try {
                        SoulStateManager.hurtWithPopup(player, target, player.damageSources().magic(), 4, 0xfff3c8);
                    } finally {
                        target.invulnerableTime = immunity;
                    }
                }
            }
            default -> throw new IllegalStateException("Invalid Dragon God element " + element);
        }
        SoulStateManager.dust(player.serverLevel(), target.getBoundingBox().getCenter(), ELEMENT_COLORS[element], 1.15f, 15, .38);
        if (element == 6) {
            SoulStateManager.dust(player.serverLevel(), target.getBoundingBox().getCenter(), 0xffffff, .85f, 12, .24);
        }
    }

    private static void aurora(ServerPlayer player) {
        for (int element = 0; element < ELEMENT_COLORS.length; element++) {
            double angle = element * Math.PI * 2 / ELEMENT_COLORS.length;
            Vec3 at = player.position().add(Math.cos(angle) * 1.35, .22 + element * .105, Math.sin(angle) * 1.35);
            SoulStateManager.dust(player.serverLevel(), at, ELEMENT_COLORS[element], 1.2f, 14, .18);
        }
    }

    private static boolean canUse(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.hasDisconnected();
    }

    private static boolean message(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("dragon_god.dragonking." + key, args), true);
        return false;
    }
}
