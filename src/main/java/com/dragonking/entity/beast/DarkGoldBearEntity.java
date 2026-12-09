package com.dragonking.entity.beast;

import com.dragonking.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class DarkGoldBearEntity extends SpiritBeastEntity {
    public static final double SPEED = .25;
    public static final double SIGHT = 14;

    public DarkGoldBearEntity(EntityType<? extends DarkGoldBearEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 400; }
    @Override protected int maxYears() { return 98_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override protected boolean hasEliteLoot() { return true; }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!super.doHurtTarget(target)) return false;
        if (target instanceof LivingEntity victim) {
            rend(victim);
            Vec3 forward = victim.position().subtract(position()).normalize();
            for (LivingEntity other : nearbyEnemies(Math.max(2.5, getBbWidth() * 1.6))) {
                if (other != victim && other.position().subtract(position()).normalize().dot(forward) > .52
                    && other.hurt(damageSources().mobAttack(this), (float) (attackDamage() * .6))) rend(other);
            }
        }
        return true;
    }

    private void rend(LivingEntity victim) {
        victim.addEffect(new MobEffectInstance(ModEffects.DRAGON_REND, 50), this);
        victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0, false, false), this);
    }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (!onGround() || distanceToSqr(target) > 16) return 0;
        swing(InteractionHand.MAIN_HAND);
        apexImpact(level);
        playSound(SoundEvents.RAVAGER_STEP, 1.3f, .6f);
        shockRing(level, ParticleTypes.POOF, 2);
        shockRing(level, ParticleTypes.CRIT, 3.5);
        for (LivingEntity victim : nearbyEnemies(4)) {
            if (victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * .55))) knockAway(victim, 1.15);
        }
        return 100;
    }
}
