package com.dragonking.entity.beast;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

public final class EvilOrcaKingEntity extends SpiritBeastEntity {
    public static final double SIGHT = 28.0;
    public static final double SPEED = .38;
    private static final DustParticleOptions CRIMSON = new DustParticleOptions(new Vector3f(.9f, .05f, .18f), 1.25f);

    public EvilOrcaKingEntity(EntityType<? extends EvilOrcaKingEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 2_500; }
    @Override protected int maxYears() { return 140_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return 24; }
    @Override public boolean isWaterBeast() { return true; }
    @Override protected boolean hasEliteLoot() { return true; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 324) return 0;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.WARDEN_SONIC_BOOM, .8f, 1.2f);
        triggerSpecialVisual(SONIC_TORRENT, target.getEyePosition(), SPECIAL_DURATION);
        fireShot(target, 3.1, 19, (server, from, to, direction) -> {
            burst(server, CRIMSON, from.lerp(to, .6), 7, .3, 0);
            burst(server, ParticleTypes.SPLASH, to, 5, .25, .08);
        }, victim -> {
            if (victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * 1.18))) {
                knockAway(victim, 1.8);
                burst(level, ParticleTypes.CRIT, victim.getEyePosition(), 16, .5, .16);
            }
        });
        return 86;
    }
}
