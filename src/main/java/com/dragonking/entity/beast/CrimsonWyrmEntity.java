package com.dragonking.entity.beast;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CrimsonWyrmEntity extends SpiritBeastEntity {
    public static final double SPEED = .25;
    public static final double SIGHT = 20;
    private boolean breathNext = true;

    public CrimsonWyrmEntity(EntityType<? extends CrimsonWyrmEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 15_000; }
    @Override protected int maxYears() { return MAX_AGE; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override protected boolean hasEliteLoot() { return true; }
    @Override public boolean fireImmune() { return true; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        double distance = distanceToSqr(target);
        if (!breathNext && distance <= 25) {
            playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.25f, .72f);
            shockRing(level, ParticleTypes.CLOUD, 3.6);
            for (LivingEntity victim : nearbyEnemies(5)) {
                if (hasLineOfSight(victim) && victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * .6))) {
                    knockAway(victim, 1.75);
                }
            }
            breathNext = true;
            return 65;
        }
        if (distance > 121) return 0;
        swing(InteractionHand.MAIN_HAND);
        apexImpact(level);
        Vec3 mouth = getEyePosition();
        Vec3 direction = target.getEyePosition().subtract(mouth).normalize();
        triggerSpecialVisual(WYRM_BREATH, mouth.add(direction.scale(11)), SPECIAL_DURATION);
        Vec3 side = direction.cross(new Vec3(0, 1, 0)).normalize();
        for (int i = 1; i <= 22; i++) {
            double depth = i * .5;
            double arc = Math.sin(i * .92) * depth * .12;
            Vec3 flame = mouth.add(direction.scale(depth)).add(side.scale(arc));
            level.sendParticles(ParticleTypes.FLAME, flame.x, flame.y, flame.z, 5, depth * .09, .20, depth * .09, .045);
            if (i % 3 == 0) level.sendParticles(ParticleTypes.LAVA, flame.x, flame.y, flame.z, 1, .2, .18, .2, 0);
        }
        for (LivingEntity victim : nearbyEnemies(11)) {
            Vec3 offset = victim.getEyePosition().subtract(mouth);
            if (offset.normalize().dot(direction) <= .78) continue;
            boolean resistsFire = victim.fireImmune() || victim.hasEffect(MobEffects.FIRE_RESISTANCE);
            float damage = (float) (attackDamage() * (resistsFire ? .55 : .85));
            if (victim.hurt(damageSources().mobAttack(this), damage) && !resistsFire) victim.setSecondsOnFire(4);
        }
        breathNext = false;
        return 90;
    }
}
