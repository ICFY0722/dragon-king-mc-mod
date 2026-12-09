package com.dragonking.entity.beast;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public final class EmeraldSwanEntity extends SpiritBeastEntity {
    public static final double SIGHT = 16.0;
    public static final double SPEED = .28;

    public EmeraldSwanEntity(EntityType<? extends EmeraldSwanEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 800; }
    @Override protected int maxYears() { return 160_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return 0; }
    @Override public boolean isFlyingBeast() { return true; }
    @Override public boolean canReceiveNatureBlessing() { return true; }
    @Override protected boolean hasEliteLoot() { return true; }
    @Override protected boolean circlesDuringPursuit() { return true; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 40 == 0 && getHealth() < getMaxHealth()) heal(.5f);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!super.doHurtTarget(target)) return false;
        if (target == getTarget() && level() instanceof ServerLevel server) {
            grantRenewal(this);
            for (SpiritBeastEntity ally : server.getEntitiesOfClass(SpiritBeastEntity.class, getBoundingBox().inflate(6),
                    beast -> beast != this && beast.isAlive() && beast.getTarget() == null && !beast.isNaturallyAggressive())) {
                grantRenewal(ally);
            }
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, .8f, 1.3f);
            burst(server, ParticleTypes.HAPPY_VILLAGER, position().add(0, .6, 0), 18, 1.4, .08);
        }
        return true;
    }

    private void grantRenewal(SpiritBeastEntity ally) {
        ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80), this);
        ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60), this);
    }
}
