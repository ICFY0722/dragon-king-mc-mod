package com.dragonking.entity.beast;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class GoldenSaintTigerEntity extends SpiritBeastEntity {
    public static final double SIGHT = 22.0;
    public static final double SPEED = .32;

    public GoldenSaintTigerEntity(EntityType<? extends GoldenSaintTigerEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 500; }
    @Override protected int maxYears() { return 85_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return 18; }
    @Override protected boolean hasEliteLoot() { return years() >= 10_000; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 144) return 0;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 1.25f);
        if (onGround()) lungeAt(target, 1.05, .28);
        triggerSpecialVisual(SOLAR_CLEAVE, target.getEyePosition(), SPECIAL_DURATION);
        fireShot(target, 2.35, 13, ParticleTypes.END_ROD, victim -> {
            if (victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * 1.24))) {
                knockAway(victim, 1.15);
                burst(level, ParticleTypes.FLASH, victim.position().add(0, .75, 0), 1, 0, 0);
                burst(level, ParticleTypes.ELECTRIC_SPARK, victim.getEyePosition(), 14, .35, .08);
            }
        });
        return 72;
    }
}
