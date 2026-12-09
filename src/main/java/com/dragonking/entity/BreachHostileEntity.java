package com.dragonking.entity;

import com.dragonking.ModEffects;
import com.dragonking.combat.AbyssalBreachManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

public abstract class BreachHostileEntity extends Monster {
    private boolean breachInvader;

    protected BreachHostileEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SpellRangeGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .8));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, BreachHostileEntity.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof BreachHostileEntity) && super.canAttack(target);
    }

    public void markBreachInvader() {
        breachInvader = true;
        setPersistenceRequired();
    }

    @Override
    public boolean canChangeDimensions() {
        return !breachInvader && super.canChangeDimensions();
    }

    @Override
    protected final void customServerAiStep() {
        super.customServerAiStep();
        if (breachInvader && !AbyssalBreachManager.isActiveInvader(this)) {
            discard();
            return;
        }
        if (!hasEffect(ModEffects.PARALYSIS)) tickSpell((ServerLevel) level(), getTarget());
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return !hasEffect(ModEffects.PARALYSIS) && super.doHurtTarget(target);
    }

    protected abstract void tickSpell(ServerLevel level, LivingEntity target);

    protected abstract double spellMinRange();

    protected abstract double spellMaxRange();

    protected final boolean inSpellRange(LivingEntity target) {
        if (target == null || !target.isAlive() || !canAttack(target) || hasEffect(ModEffects.PARALYSIS)) return false;
        double distance = distanceToSqr(target);
        return distance >= spellMinRange() * spellMinRange() && distance <= spellMaxRange() * spellMaxRange()
            && getSensing().hasLineOfSight(target);
    }

    private final class SpellRangeGoal extends Goal {
        private SpellRangeGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() { return inSpellRange(getTarget()); }

        @Override
        public void start() { getNavigation().stop(); }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target != null) getLookControl().setLookAt(target, 30, 30);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("BreachInvader", breachInvader);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        breachInvader = tag.getBoolean("BreachInvader");
    }
}
