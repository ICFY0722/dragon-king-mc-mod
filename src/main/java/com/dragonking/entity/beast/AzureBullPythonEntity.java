package com.dragonking.entity.beast;

import com.dragonking.ModSounds;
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

public final class AzureBullPythonEntity extends SpiritBeastEntity {
    public static final double SPEED = .25;
    public static final double SIGHT = 18;
    private int nextPrison;
    private int nextBreath;

    public AzureBullPythonEntity(EntityType<? extends AzureBullPythonEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 12_000; }
    @Override protected int maxYears() { return 260_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override protected boolean hasEliteLoot() { return true; }
    @Override protected boolean isAmphibious() { return true; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        double distance = distanceToSqr(target);
        if (distance <= 8 * 8 && tickCount >= nextPrison) {
            waterPrison(level);
            nextPrison = tickCount + 112;
            return 24;
        }
        if (distance <= 12 * 12 && tickCount >= nextBreath) {
            thunderBreath(level, target);
            nextBreath = tickCount + 76;
            return 24;
        }
        return 0;
    }

    private void waterPrison(ServerLevel level) {
        swing(InteractionHand.MAIN_HAND);
        colossalImpact(level);
        playSound(SoundEvents.CONDUIT_ACTIVATE, 1.5f, .58f);
        for (int radius = 2; radius <= 8; radius += 2) {
            shockRing(level, ParticleTypes.SPLASH, radius);
            shockRing(level, ParticleTypes.CLOUD, radius - .2, getY() + .45);
            shockRing(level, ParticleTypes.ELECTRIC_SPARK, radius, getY() + .7);
        }
        for (LivingEntity victim : nearbyEnemies(8)) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 2), this);
            victim.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 70, 1), this);
        }
    }

    private void thunderBreath(ServerLevel level, LivingEntity target) {
        swing(InteractionHand.MAIN_HAND);
        getLookControl().setLookAt(target, 45, 45);
        playSound(SoundEvents.GUARDIAN_ATTACK, 1.5f, .63f);
        playSound(ModSounds.BLUE_SILVER_SURGE, .65f, .72f);
        playSound(ModSounds.THUNDER_DOMAIN, .45f, 1.15f);
        Vec3 origin = position().add(0, getBbHeight() * .72, 0);
        Vec3 direction = target.position().add(0, target.getBbHeight() * .5, 0).subtract(origin).normalize();
        triggerSpecialVisual(PYTHON_BEAM, origin.add(direction.scale(12)), SPECIAL_DURATION);
        for (int step = 1; step <= 12; step++) {
            Vec3 center = origin.add(direction.scale(step));
            double spread = step * .105;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 7, spread, spread, spread, .10);
            level.sendParticles(ParticleTypes.SPLASH, center.x, center.y, center.z, 10, spread, spread, spread, .12);
        }
        for (LivingEntity victim : nearbyEnemies(12)) {
            Vec3 ray = victim.position().add(0, victim.getBbHeight() * .5, 0).subtract(origin);
            if (ray.normalize().dot(direction) >= .94
                && victim.hurt(damageSources().indirectMagic(this, this), (float) (attackDamage() * 1.2))) {
                victim.addEffect(new MobEffectInstance(ModEffects.PARALYSIS, 35), this);
            }
        }
    }
}
