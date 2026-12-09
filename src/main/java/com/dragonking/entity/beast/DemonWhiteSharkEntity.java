package com.dragonking.entity.beast;

import com.dragonking.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class DemonWhiteSharkEntity extends SpiritBeastEntity {
    public static final double SPEED = .34;
    public static final double SIGHT = 22;
    private int lungeUntil;
    private int nextLunge;

    public DemonWhiteSharkEntity(EntityType<? extends DemonWhiteSharkEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 1_000; }
    @Override protected int maxYears() { return 95_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override protected boolean hasEliteLoot() { return true; }
    @Override public boolean isWaterBeast() { return true; }

    @Override
    protected void tickAttack(ServerLevel level, LivingEntity target) {
        double distance = distanceToSqr(target);
        if (!isInWater()) {
            lungeUntil = 0;
            // Dry summons keep their air supply and can still fight by lunging along the ground.
            if (onGround() && tickCount >= nextLunge) {
                nextLunge = tickCount + 18;
                if (hasLineOfSight(target) && getBoundingBox().inflate(.55).intersects(target.getBoundingBox())) {
                    swing(InteractionHand.MAIN_HAND);
                    doHurtTarget(target);
                }
                Vec3 heading = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                setDeltaMovement(heading.x * .36, .29, heading.z * .36);
                hasImpulse = true;
            }
            return;
        }
        if (tickCount >= nextLunge && distance >= 6 && distance <= 121 && hasLineOfSight(target)) {
            Vec3 heading = target.position().add(0, target.getBbHeight() * .45, 0)
                .subtract(position().add(0, getBbHeight() * .5, 0)).normalize();
            setDeltaMovement(heading.scale(1.22));
            hasImpulse = true;
            lungeUntil = tickCount + 9;
            nextLunge = tickCount + 54;
            swing(InteractionHand.MAIN_HAND);
            playSound(SoundEvents.DOLPHIN_JUMP, .8f, .63f);
        }
        if (tickCount >= lungeUntil) return;
        getNavigation().stop();
        Vec3 wake = position().add(0, getBbHeight() * .42, 0).subtract(getDeltaMovement().normalize().scale(.7));
        level.sendParticles(ParticleTypes.BUBBLE, wake.x, wake.y, wake.z, 8, .27, .19, .27, .05);
        level.sendParticles(ParticleTypes.CRIT, wake.x, wake.y, wake.z, 4, .22, .14, .22, .05);
        if (getBoundingBox().inflate(.65).intersects(target.getBoundingBox()) && hasLineOfSight(target)) {
            lungeUntil = 0;
            if (doHurtTarget(target)) knockAway(target, 1.05);
        }
    }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 5.5 * 5.5 || tickCount < lungeUntil) return 0;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.1f, .68f);
        for (int ring = 1; ring <= 3; ring++) {
            shockRing(level, isInWater() ? ParticleTypes.BUBBLE : ParticleTypes.SPLASH, ring * 1.8, getY(.42));
            shockRing(level, ParticleTypes.CRIT, ring * 1.6, getY(.53));
        }
        boolean waterDomain = isInWater();
        for (LivingEntity victim : nearbyEnemies(5.5)) {
            if (!hasLineOfSight(victim) || !victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * .9))) continue;
            knockAway(victim, 1.3);
            victim.addEffect(new MobEffectInstance(ModEffects.DRAGON_REND, 45), this);
            if (waterDomain && victim.isInWater()) {
                Vec3 motion = victim.getDeltaMovement();
                victim.setDeltaMovement(motion.x, Math.min(motion.y, -.28), motion.z);
                victim.hurtMarked = true;
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 1), this);
            }
        }
        return 79;
    }
}
