package com.dragonking.entity.beast;

import com.dragonking.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class DemonEyeTreeEntity extends SpiritBeastEntity {
    public static final double SIGHT = 20.0;
    public static final double SPEED = .19;

    public DemonEyeTreeEntity(EntityType<? extends DemonEyeTreeEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 3_000; }
    @Override protected int maxYears() { return 250_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return 18; }
    @Override protected boolean hasEliteLoot() { return true; }
    @Override public boolean canReceiveNatureBlessing() { return true; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 256) return 0;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.WARDEN_SONIC_CHARGE, .65f, 1.35f);
        triggerSpecialVisual(DEMON_EYE_BEAM, target.getEyePosition(), SPECIAL_DURATION);
        fireShot(target, 2.2, 17, ParticleTypes.DRAGON_BREATH, victim -> {
            if (victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * .78))) {
                victim.addEffect(new MobEffectInstance(ModEffects.ENTANGLED, 50), this);
                victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60), this);
                burst(level, ParticleTypes.WITCH, victim.getEyePosition(), 14, .4, .08);
            }
        });
        return 92;
    }
}
