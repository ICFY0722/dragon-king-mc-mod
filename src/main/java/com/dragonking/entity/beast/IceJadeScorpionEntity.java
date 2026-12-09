package com.dragonking.entity.beast;

import com.dragonking.ModEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

public final class IceJadeScorpionEntity extends SpiritBeastEntity {
    public static final double SPEED = .26;
    public static final double SIGHT = 14;
    private static final DustParticleOptions FROST = new DustParticleOptions(new Vector3f(.30f, .76f, 1), 1.25f);
    private int burstTick;

    public IceJadeScorpionEntity(EntityType<? extends IceJadeScorpionEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 800; }
    @Override protected int maxYears() { return 100_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override protected boolean hasEliteLoot() { return true; }
    @Override public MobType getMobType() { return MobType.ARTHROPOD; }
    @Override public boolean canFreeze() { return false; }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!super.doHurtTarget(target)) return false;
        if (target instanceof LivingEntity victim) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), this);
            if (victim.canFreeze()) victim.setTicksFrozen(victim.getTicksFrozen() + 100);
        }
        return true;
    }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 36) return 0;
        swing(InteractionHand.MAIN_HAND);
        burstTick = 1;
        return 105;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (burstTick == 0) return;
        if (burstTick >= 4) {
            ServerLevel server = (ServerLevel) level();
            double radius = burstTick - 3;
            shockRing(server, ParticleTypes.SNOWFLAKE, radius);
            shockRing(server, FROST, radius * .88);
            if (burstTick == 4) {
                triggerSpecialVisual(SCORPION_NOVA, position(), SPECIAL_DURATION);
                playSound(SoundEvents.GLASS_BREAK, 1.35f, .65f);
            }
            if (burstTick == 8) {
                for (LivingEntity victim : nearbyEnemies(5)) {
                    if (victim.hurt(damageSources().indirectMagic(this, this), (float) (attackDamage() * .82))) {
                        if (victim.canFreeze()) victim.setTicksFrozen(Math.max(220, victim.getTicksFrozen()));
                        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 95, 2), this);
                        victim.addEffect(new MobEffectInstance(ModEffects.DRAGON_REND, 60), this);
                    }
                }
                burstTick = 0;
                return;
            }
        }
        burstTick++;
    }
}
