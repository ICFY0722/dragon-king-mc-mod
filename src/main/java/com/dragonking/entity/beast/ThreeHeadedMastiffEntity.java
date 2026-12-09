package com.dragonking.entity.beast;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class ThreeHeadedMastiffEntity extends SpiritBeastEntity {
    public static final double SIGHT = 24.0;
    public static final double SPEED = .31;

    public ThreeHeadedMastiffEntity(EntityType<? extends ThreeHeadedMastiffEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 2_000; }
    @Override protected int maxYears() { return 180_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return 20; }
    @Override protected boolean hasEliteLoot() { return true; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 196) return 0;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.BLAZE_SHOOT, 1.25f, .65f);
        triggerSpecialVisual(MASTIFF_INFERNO, target.getEyePosition(), SPECIAL_DURATION);
        fireShot(target, 1.65, 15, ParticleTypes.FLAME, victim -> {
            burn(victim, 1.15);
            for (LivingEntity nearby : nearbyEnemies(18)) {
                if (nearby != victim && nearby.distanceToSqr(victim) <= 9 && victim.hasLineOfSight(nearby)) burn(nearby, .45);
            }
            burst(level, ParticleTypes.FLAME, victim.position().add(0, .6, 0), 26, .8, .09);
            burst(level, ParticleTypes.LAVA, victim.position(), 5, .5, .05);
        });
        return 83;
    }

    private void burn(LivingEntity victim, double multiplier) {
        if (victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * multiplier))) victim.setSecondsOnFire(4);
    }
}
