package com.dragonking.entity.beast;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class CrestedPhoenixSerpentEntity extends SpiritBeastEntity {
    public static final double SIGHT = 18.0;
    public static final double SPEED = .34;

    public CrestedPhoenixSerpentEntity(EntityType<? extends CrestedPhoenixSerpentEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 600; }
    @Override protected int maxYears() { return 12_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return 14; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        double distance = distanceToSqr(target);
        if (distance > 144) return 0;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.ENDER_DRAGON_FLAP, .85f, 1.5f);
        triggerSpecialVisual(PHOENIX_GALE, target.getEyePosition(), SPECIAL_DURATION);
        if (distance > 9 && distance < 36 && onGround()) lungeAt(target, .86, .14);
        fireShot(target, 2.9, 13, ParticleTypes.CLOUD, victim -> {
            if (victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * .9))) knockAway(victim, .8);
        });
        return 46;
    }
}
