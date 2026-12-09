package com.dragonking.entity.beast;

import com.dragonking.entity.TargetHealth;
import net.minecraft.core.particles.DustParticleOptions;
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
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

public final class BloodBatEntity extends SpiritBeastEntity {
    public static final double SPEED = .33;
    public static final double SIGHT = 14;
    private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(.78f, .06f, .20f), 1);
    private static final DustParticleOptions ECHO = new DustParticleOptions(new Vector3f(.51f, .18f, .71f), .85f);
    private final Set<LivingEntity> echoed = new HashSet<>();
    private int echoStep;

    public BloodBatEntity(EntityType<? extends BloodBatEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 60; }
    @Override protected int maxYears() { return 9_500; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override public boolean isFlyingBeast() { return true; }

    @Override
    public boolean doHurtTarget(Entity target) {
        LivingEntity victim = target instanceof LivingEntity living ? living : null;
        float previousHealth = victim == null ? 0 : victim.getHealth();
        if (!super.doHurtTarget(target)) return false;
        if (isAlive() && victim != null && TargetHealth.canDrainLife(victim)
            && level() instanceof ServerLevel server) {
            float damage = previousHealth - victim.getHealth();
            if (damage > 0) {
                heal(damage * .4f);
                server.sendParticles(ParticleTypes.HEART, getX(), getEyeY() + .2, getZ(), 2, .18, .15, .18, .01);
                server.sendParticles(BLOOD, victim.getX(), victim.getY(.65), victim.getZ(), 9, .27, .23, .27, .04);
            }
        }
        return true;
    }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 49) return 0;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.BAT_HURT, 1.15f, .65f);
        echoStep = 1;
        return 90;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (echoStep == 0) return;
        ServerLevel server = (ServerLevel) level();
        shockRing(server, BLOOD, echoStep, getEyeY());
        shockRing(server, ECHO, echoStep * .9, getEyeY() - .2);
        for (LivingEntity victim : nearbyEnemies(echoStep)) {
            if (echoed.add(victim) && victim.hurt(damageSources().indirectMagic(this, this), (float) (attackDamage() * .63))) {
                victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60), this);
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50), this);
            }
        }
        if (++echoStep > 7) {
            echoStep = 0;
            echoed.clear();
        }
    }
}
