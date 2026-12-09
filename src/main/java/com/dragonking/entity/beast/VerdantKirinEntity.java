package com.dragonking.entity.beast;

import com.dragonking.ModEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

public final class VerdantKirinEntity extends SpiritBeastEntity {
    public static final double SPEED = .30;
    public static final double SIGHT = 16;
    private static final DustParticleOptions JADE = new DustParticleOptions(new Vector3f(.12f, .92f, .49f), 1.4f);

    public VerdantKirinEntity(EntityType<? extends VerdantKirinEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 3_000; }
    @Override protected int maxYears() { return 100_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return 0; }
    @Override protected boolean alwaysNatureBlessing() { return true; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (getTarget() != null || tickCount % 20 != 0) return;
        ServerLevel server = (ServerLevel) level();
        server.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(.7), getZ(), 3, .65, .25, .65, .01);
        if (tickCount % 40 == 0) {
            heal(1);
            server.sendParticles(ParticleTypes.END_ROD, getX(), getY(.9), getZ(), 2, .4, .25, .4, .015);
        }
    }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 8 * 8) return 0;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.3f, .75f);
        target.addEffect(new MobEffectInstance(ModEffects.ENTANGLED, 50), this);
        level.sendParticles(JADE, target.getX(), target.getY(.4), target.getZ(), 30, .46, .65, .46, 0);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY(.5), target.getZ(), 15, .5, .55, .5, .12);
        heal(Math.max(6, getMaxHealth() * .07f));
        shockRing(level, JADE, 2.2, getY(.45));
        shockRing(level, ParticleTypes.END_ROD, 3.4, getY(.7));
        return 105;
    }
}
