package com.dragonking.entity.beast;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.level.Level;

public final class NetherWolfEntity extends SpiritBeastEntity {
    public static final double SPEED = .30;
    public static final double SIGHT = 12;

    public NetherWolfEntity(EntityType<? extends NetherWolfEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 15; }
    @Override protected int maxYears() { return 950; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new LeapAtTargetGoal(this, .43f));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.WOLF_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.WOLF_DEATH; }
}
