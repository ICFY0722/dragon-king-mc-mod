package com.dragonking.entity.beast;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class TitanSnowDemonEntity extends SpiritBeastEntity {
    public static final double SIGHT = 24.0;
    public static final double SPEED = .25;

    public TitanSnowDemonEntity(EntityType<? extends TitanSnowDemonEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 5_000; }
    @Override protected int maxYears() { return 320_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return 20; }
    @Override protected boolean hasEliteLoot() { return true; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 64 || !onGround()) return 0;
        swing(InteractionHand.MAIN_HAND);
        colossalImpact(level);
        playSound(SoundEvents.GLASS_BREAK, 1.2f, .65f);
        triggerSpecialVisual(FROST_QUAKE, position(), SPECIAL_DURATION);
        burst(level, ParticleTypes.SNOWFLAKE, position().add(0, .35, 0), 48, 2.7, .13);
        for (LivingEntity victim : nearbyEnemies(8)) {
            if (victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * 1.1))) {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1), this);
                if (victim.canFreeze()) {
                    victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), victim.getTicksRequiredToFreeze() + 35));
                }
                knockAway(victim, 1.25);
            }
        }
        return 108;
    }
}
