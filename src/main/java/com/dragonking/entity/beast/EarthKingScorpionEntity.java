package com.dragonking.entity.beast;

import com.dragonking.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.level.Level;

public final class EarthKingScorpionEntity extends SpiritBeastEntity {
    public static final double SPEED = .26;
    public static final double SIGHT = 15;
    private int eruptionTick;

    public EarthKingScorpionEntity(EntityType<? extends EarthKingScorpionEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 1_200; }
    @Override protected int maxYears() { return 45_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override protected boolean hasEliteLoot() { return true; }
    @Override public MobType getMobType() { return MobType.ARTHROPOD; }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!super.doHurtTarget(target)) return false;
        target.setSecondsOnFire(3);
        if (target instanceof LivingEntity victim) victim.addEffect(new MobEffectInstance(ModEffects.DRAGON_REND, 35), this);
        return true;
    }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (!onGround() || distanceToSqr(target) > 5.0 * 5.0) return 0;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.GENERIC_EXPLODE, 1.35f, .65f);
        triggerSpecialVisual(SCORPION_NOVA, position(), SPECIAL_DURATION);
        eruptionTick = 5;
        return 85;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (eruptionTick == 0) return;
        if (!onGround() || ModEffects.restrained(this)) {
            eruptionTick = 0;
            return;
        }
        getNavigation().stop();
        int radius = 6 - eruptionTick--;
        ServerLevel server = (ServerLevel) level();
        shockRing(server, ParticleTypes.LAVA, radius - .2);
        shockRing(server, ParticleTypes.FLAME, radius);
        if (eruptionTick != 0) return;
        for (LivingEntity victim : nearbyEnemies(5)) {
            if (victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * 1.15))) {
                victim.setSecondsOnFire(4);
                knockAway(victim, .65);
                victim.push(0, .82, 0);
                victim.hurtMarked = true;
            }
        }
    }
}
