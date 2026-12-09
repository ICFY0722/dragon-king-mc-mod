package com.dragonking.entity.beast;

import com.dragonking.ModEffects;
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

public final class MandalaSerpentEntity extends SpiritBeastEntity {
    public static final double SPEED = .31;
    public static final double SIGHT = 12;
    private int lungeUntil;

    public MandalaSerpentEntity(EntityType<? extends MandalaSerpentEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 90; }
    @Override protected int maxYears() { return 4200; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override public boolean canReceiveNatureBlessing() { return true; }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        double distance = distanceToSqr(target);
        if (!onGround() || distance < 4 || distance > 30) return 0;
        Vec3 dash = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize().scale(.96);
        setDeltaMovement(dash.x, .22, dash.z);
        hasImpulse = true;
        lungeUntil = tickCount + 7;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.SPIDER_AMBIENT, .65f, 1.5f);
        return 65;
    }

    @Override
    protected void tickAttack(ServerLevel level, LivingEntity target) {
        if (tickCount <= lungeUntil && distanceToSqr(target) < 3 && hasLineOfSight(target)) {
            lungeUntil = 0;
            if (doHurtTarget(target)) target.addEffect(new MobEffectInstance(ModEffects.ENTANGLED, 20), this);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!super.doHurtTarget(target)) return false;
        if (target instanceof LivingEntity victim) {
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, 60), this);
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 45), this);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35), this);
        }
        return true;
    }
}
