package com.dragonking.entity.beast;

import com.dragonking.ModEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class ManFacedSpiderEntity extends SpiritBeastEntity {
    public static final double SPEED = .31;
    public static final double SIGHT = 14;
    private static final EntityDataAccessor<Boolean> CLIMBING =
        SynchedEntityData.defineId(ManFacedSpiderEntity.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions SILK = new DustParticleOptions(new Vector3f(.65f, .24f, .89f), .9f);

    public ManFacedSpiderEntity(EntityType<? extends ManFacedSpiderEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 400; }
    @Override protected int maxYears() { return 28_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override public MobType getMobType() { return MobType.ARTHROPOD; }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CLIMBING, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new LeapAtTargetGoal(this, .42f));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) entityData.set(CLIMBING, horizontalCollision);
    }

    @Override public boolean onClimbable() { return entityData.get(CLIMBING); }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 multiplier) {
        if (!state.is(Blocks.COBWEB)) super.makeStuckInBlock(state, multiplier);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!super.doHurtTarget(target)) return false;
        if (target instanceof LivingEntity victim) {
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, 80), this);
            victim.addEffect(new MobEffectInstance(ModEffects.DRAGON_REND, 30), this);
        }
        return true;
    }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        double distance = distanceToSqr(target);
        if (distance < 9 || distance > 81) return 0;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.SPIDER_AMBIENT, .75f, 1.5f);
        fireShot(target, .95, 10, ManFacedSpiderEntity::silkTrail, victim -> {
            victim.addEffect(new MobEffectInstance(ModEffects.ENTANGLED, 45), this);
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, 65), this);
        });
        return 76;
    }

    private static void silkTrail(ServerLevel level, Vec3 from, Vec3 to, Vec3 direction) {
        for (int i = 0; i <= 5; i++) {
            Vec3 point = from.lerp(to, i / 5.0);
            level.sendParticles(i % 3 == 0 ? ParticleTypes.END_ROD : SILK, point.x, point.y, point.z,
                1, .065, .065, .065, .01);
        }
    }
}
