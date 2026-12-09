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

public final class DreamIcewormEntity extends SpiritBeastEntity {
    public static final double SIGHT = 12.0;
    public static final double SPEED = .18;

    public DreamIcewormEntity(EntityType<? extends DreamIcewormEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 100; }
    @Override protected int maxYears() { return 350_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return 0; }
    @Override public boolean canReceiveNatureBlessing() { return true; }
    @Override protected boolean hasEliteLoot() { return years() >= 10_000; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 36) return 0;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.05f, .72f);
        triggerSpecialVisual(SCORPION_NOVA, position(), SPECIAL_DURATION);
        burst(level, ParticleTypes.SNOWFLAKE, position().add(0, .4, 0), 32, 1.8, .05);
        if (target.hurt(damageSources().mobAttack(this), (float) (attackDamage() * .65))) {
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 65), this);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55), this);
        }
        return 100;
    }
}
