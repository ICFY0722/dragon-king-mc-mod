package com.dragonking.entity.beast;

import com.dragonking.ModSounds;
import com.dragonking.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ThunderVineEntity extends SpiritBeastEntity {
    public static final double SPEED = .24;
    public static final double SIGHT = 12;

    public ThunderVineEntity(EntityType<? extends ThunderVineEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 900; }
    @Override protected int maxYears() { return 68_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override public boolean canReceiveNatureBlessing() { return true; }
    @Override public boolean thunderAffinity() { return true; }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.LIGHTNING_BOLT) || super.isInvulnerableTo(source);
    }

    @Override
    public void thunderHit(ServerLevel level, LightningBolt bolt) {
        // The vine draws on the strike without igniting.
    }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 100) return 0;
        Vec3 start = getEyePosition();
        Vec3 end = target.position().add(0, target.getBbHeight() * .62, 0);
        triggerSpecialVisual(THUNDER_ARC, end, SPECIAL_DURATION);
        Vec3 side = end.subtract(start).cross(new Vec3(0, 1, 0)).normalize();
        for (int i = 0; i <= 36; i++) {
            double progress = i / 36.0;
            double branch = Math.sin(progress * Math.PI) * .28;
            Vec3 spark = start.lerp(end, progress).add(side.scale(branch * Math.sin(i * 1.8)))
                .add(0, branch * Math.cos(i * 1.25), 0);
            level.sendParticles(i % 3 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.END_ROD,
                spark.x, spark.y, spark.z, 1, .035, .035, .035, .01);
        }
        playSound(SoundEvents.TRIDENT_THUNDER, .65f, 1.35f);
        playSound(ModSounds.THUNDER_DOMAIN, .5f, 1.35f);
        if (target.hurt(damageSources().indirectMagic(this, this), (float) (attackDamage() * .8))) {
            target.addEffect(new MobEffectInstance(ModEffects.PARALYSIS, 20), this);
        }
        return 85 + random.nextInt(25);
    }
}
