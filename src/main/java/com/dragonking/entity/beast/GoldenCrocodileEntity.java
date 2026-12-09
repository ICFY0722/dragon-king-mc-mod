package com.dragonking.entity.beast;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class GoldenCrocodileEntity extends SpiritBeastEntity {
    public static final double SIGHT = 20.0;
    public static final double SPEED = .28;

    public GoldenCrocodileEntity(EntityType<? extends GoldenCrocodileEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 400; }
    @Override protected int maxYears() { return 65_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return 16; }
    @Override protected boolean isAmphibious() { return true; }
    @Override protected boolean hasEliteLoot() { return years() >= 10_000; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 25) return 0;
        swing(InteractionHand.MAIN_HAND);
        lungeAt(target, 1.18, isInWater() ? .06 : .18);
        playSound(isInWater() ? SoundEvents.GENERIC_SPLASH : SoundEvents.RAVAGER_ATTACK, 1f, .8f);
        triggerSpecialVisual(APE_SLAM, position(), SPECIAL_DURATION);
        burst(level, isInWater() ? ParticleTypes.SPLASH : ParticleTypes.POOF, position(), 34, 1.6, .11);
        for (LivingEntity victim : nearbyEnemies(5)) {
            if (victim == target) {
                if (victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * 1.3))) {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 1), this);
                    knockAway(victim, 1.55);
                }
            } else if (victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * .55))) {
                knockAway(victim, .85);
            }
        }
        return 76;
    }
}
