package com.dragonking.entity.beast;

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

public final class FrostRhinoEntity extends SpiritBeastEntity {
    public static final double SPEED = .23;
    private int ramUntil;

    public FrostRhinoEntity(EntityType<? extends FrostRhinoEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 180; }
    @Override protected int maxYears() { return 14_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return 4; }
    @Override public boolean canFreeze() { return false; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        double distance = distanceToSqr(target);
        if (!onGround() || distance < 4 || distance > 36) return 0;
        Vec3 dash = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize().scale(1.05);
        setDeltaMovement(dash.x, .13, dash.z);
        hasImpulse = true;
        ramUntil = tickCount + 9;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.GOAT_RAM_IMPACT, .75f, .7f);
        return 90;
    }

    @Override
    protected void tickAttack(ServerLevel level, LivingEntity target) {
        if (tickCount > ramUntil) return;
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + .25, getZ(), 5, .4, .15, .4, .04);
        double reach = (getBbWidth() + target.getBbWidth()) * .5 + .8;
        if (distanceToSqr(target) < reach * reach && hasLineOfSight(target)) {
            if (doHurtTarget(target)) {
                knockAway(target, 1.35);
                shockRing(level, ParticleTypes.SNOWFLAKE, 1.6);
            }
            ramUntil = 0;
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!super.doHurtTarget(target)) return false;
        if (target instanceof LivingEntity victim) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1), this);
            if (victim.canFreeze()) {
                int frost = victim.getTicksRequiredToFreeze();
                int addedFrost = tickCount <= ramUntil ? frost : frost / 2;
                victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), addedFrost));
            }
        }
        return true;
    }
}
