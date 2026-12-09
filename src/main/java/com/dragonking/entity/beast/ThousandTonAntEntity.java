package com.dragonking.entity.beast;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class ThousandTonAntEntity extends SpiritBeastEntity {
    public static final double SIGHT = 18.0;
    public static final double SPEED = .29;

    public ThousandTonAntEntity(EntityType<? extends ThousandTonAntEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 1_500; }
    @Override protected int maxYears() { return 98_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return 15; }
    @Override protected boolean hasEliteLoot() { return true; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 25 || !onGround()) return 0;
        swing(InteractionHand.MAIN_HAND);
        lungeAt(target, 1.05, .32);
        playSound(SoundEvents.ANVIL_LAND, .95f, .8f);
        triggerSpecialVisual(APE_SLAM, position(), SPECIAL_DURATION);
        burst(level, ParticleTypes.POOF, position(), 32, 1.75, .12);
        for (LivingEntity victim : nearbyEnemies(5)) {
            float damage = (float) (attackDamage() * 1.08 + Math.min(6, victim.getArmorValue() * .25));
            if (victim.hurt(damageSources().mobAttack(this), damage)) knockAway(victim, 1.9);
        }
        return 86;
    }
}
