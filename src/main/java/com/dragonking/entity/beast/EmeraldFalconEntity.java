package com.dragonking.entity.beast;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class EmeraldFalconEntity extends SpiritBeastEntity {
    public static final double SPEED = .36;
    public static final double SIGHT = 18;
    private static final DustParticleOptions WIND = new DustParticleOptions(new Vector3f(.19f, .96f, .78f), 1);

    public EmeraldFalconEntity(EntityType<? extends EmeraldFalconEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 120; }
    @Override protected int maxYears() { return 16_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override public boolean isFlyingBeast() { return true; }
    @Override protected boolean circlesDuringPursuit() { return true; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        double distance = distanceToSqr(target);
        if (distance < 16 || distance > 144) return 0;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.TRIDENT_THROW, .75f, 1.45f);
        fireShot(target, 2.1, 13, EmeraldFalconEntity::windArc, victim -> {
            if (victim.hurt(damageSources().indirectMagic(this, this), (float) (attackDamage() * .95))) {
                knockAway(victim, .9);
            }
        });
        return 67;
    }

    private static void windArc(ServerLevel level, Vec3 from, Vec3 to, Vec3 direction) {
        Vec3 crosswind = direction.cross(new Vec3(0, 1, 0)).normalize();
        for (int i = -5; i <= 5; i++) {
            double span = i / 5.0;
            Vec3 point = to.add(crosswind.scale(span * .72)).subtract(direction.scale(span * span * .42));
            level.sendParticles(i % 3 == 0 ? ParticleTypes.END_ROD : WIND, point.x, point.y, point.z,
                1, .025, .025, .025, .01);
        }
        Vec3 wake = from.lerp(to, .5);
        level.sendParticles(WIND, wake.x, wake.y, wake.z, 4, .16, .08, .16, .02);
    }
}
