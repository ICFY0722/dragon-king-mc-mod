package com.dragonking.entity.beast;

import com.dragonking.ModEffects;
import com.dragonking.item.ModItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class TitanApeEntity extends SpiritBeastEntity {
    public static final double SPEED = .26;
    public static final double SIGHT = 18;
    private static final DustParticleOptions GRAVITY = new DustParticleOptions(new Vector3f(.27f, .10f, .48f), 1.6f);
    private int nextGravity;
    private int nextSlam;
    private int gravityTicks;
    private int slamTicks;

    public TitanApeEntity(EntityType<? extends TitanApeEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 8_000; }
    @Override protected int maxYears() { return 180_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override protected boolean hasEliteLoot() { return true; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        double distance = distanceToSqr(target);
        if (distance <= 4.5 * 4.5 && tickCount >= nextSlam) {
            swing(InteractionHand.MAIN_HAND);
            slamTicks = 4;
            nextSlam = tickCount + 86;
            return 14;
        }
        if (distance >= 4 * 4 && distance <= 11 * 11 && tickCount >= nextGravity) {
            gravityTicks = 42;
            nextGravity = tickCount + 115;
            playSound(SoundEvents.WARDEN_SONIC_CHARGE, 1.3f, .55f);
            return 14;
        }
        return 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel server = (ServerLevel) level();
        if (slamTicks > 0) {
            getNavigation().stop();
            if (--slamTicks == 0 && !ModEffects.restrained(this)) slam(server);
        }
        if (gravityTicks > 0) applyGravity(server);
    }

    private void applyGravity(ServerLevel level) {
        boolean pulse = gravityTicks-- % 7 == 0;
        if (pulse) {
            for (int radius = 3; radius <= 11; radius += 4) shockRing(level, GRAVITY, radius);
            shockRing(level, ParticleTypes.SMOKE, 10.5);
        }
        for (LivingEntity victim : nearbyEnemies(11)) {
            if (pulse) victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
            Vec3 velocity = victim.getDeltaMovement();
            if (!pulse && velocity.y <= 0) continue;
            Vec3 inward = position().subtract(victim.position()).multiply(1, 0, 1).normalize().scale(pulse ? .38 : 0);
            victim.setDeltaMovement(velocity.x + inward.x, Math.min(0, velocity.y), velocity.z + inward.z);
            victim.hurtMarked = true;
        }
    }

    private void slam(ServerLevel level) {
        triggerSpecialVisual(APE_SLAM, position(), SPECIAL_DURATION);
        apexImpact(level);
        playSound(SoundEvents.GENERIC_EXPLODE, 1.6f, .52f);
        for (int radius = 2; radius <= 5; radius++) {
            shockRing(level, ParticleTypes.POOF, radius);
            shockRing(level, ParticleTypes.CRIT, radius, getY() + .6);
        }
        for (LivingEntity victim : nearbyEnemies(5)) {
            if (victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * 1.65))) {
                knockAway(victim, .7);
                victim.setDeltaMovement(victim.getDeltaMovement().x, 1.6, victim.getDeltaMovement().z);
                victim.hurtMarked = true;
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (trialSummoned()) return;
        if (years() >= 10_000 && (recentlyHit || source.getEntity() instanceof Player)) {
            spawnAtLocation(ModItems.RAW_ASTRAL_TITANIUM);
        }
    }
}
