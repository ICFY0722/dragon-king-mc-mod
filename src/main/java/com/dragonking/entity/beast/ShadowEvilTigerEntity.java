package com.dragonking.entity.beast;

import com.dragonking.ModSounds;
import com.dragonking.ModEffects;
import com.dragonking.entity.TargetHealth;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class ShadowEvilTigerEntity extends SpiritBeastEntity {
    public static final double SPEED = .34;
    public static final double SIGHT = 22;
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(.54f, .12f, .9f), 1.6f);
    private static final DustParticleOptions CRIMSON = new DustParticleOptions(new Vector3f(.85f, .05f, .24f), 1.2f);
    private static final float[] FLANKS = {0, Mth.PI / 3, -Mth.PI / 3, Mth.HALF_PI, -Mth.HALF_PI};
    private static final int[] HEIGHT_OFFSETS = {0, 1, -1, -2};

    public ShadowEvilTigerEntity(EntityType<? extends ShadowEvilTigerEntity> type, Level level) {
        super(type, level);
    }

    @Override protected int minYears() { return 15_000; }
    @Override protected int maxYears() { return 450_000; }
    @Override protected double baseSpeed() { return SPEED; }
    @Override protected double pursuitRange() { return SIGHT; }
    @Override protected boolean hasEliteLoot() { return true; }
    @Override public boolean thunderAffinity() { return true; }

    @Override
    protected int trySpecialAttack(ServerLevel level, LivingEntity target) {
        double distance = distanceToSqr(target);
        if (distance <= 5.5 * 5.5) {
            lightningWave(level, target);
            return 94;
        }
        if (distance >= 6 * 6 && distance <= 13 * 13) return shadowPounce(level, target) ? 60 : 12;
        return 0;
    }

    private boolean shadowPounce(ServerLevel level, LivingEntity target) {
        Vec3 behind = Vec3.directionFromRotation(0, target.getYRot()).scale(-1);
        double landingDistance = Math.max(1.8, (getBbWidth() + target.getBbWidth()) * .75);
        for (float flank : FLANKS) {
            Vec3 landing = target.position().add(behind.yRot(flank).scale(landingDistance));
            for (int heightOffset : HEIGHT_OFFSETS) {
                BlockPos feet = BlockPos.containing(landing).offset(0, heightOffset, 0);
                Vec3 arrival = new Vec3(landing.x, feet.getY(), landing.z);
                AABB bounds = getBoundingBox().move(arrival.subtract(position()));
                if (!BeastSummoning.fits(level, this, bounds)
                    || !level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                    || level.clip(new ClipContext(arrival.add(0, getEyeHeight(), 0), target.getEyePosition(),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) continue;
                shadowBurst(level, position());
                teleportTo(arrival.x, arrival.y, arrival.z);
                getNavigation().stop();
                setDeltaMovement(Vec3.ZERO);
                lookAt(Anchor.EYES, target.getEyePosition());
                shadowBurst(level, arrival);
                playSound(SoundEvents.ENDERMAN_TELEPORT, 1.6f, .58f);
                playSound(ModSounds.BLUE_SILVER_SURGE, .55f, .65f);
                swing(InteractionHand.MAIN_HAND);
                triggerSpecialVisual(TIGER_CLEAVE, target.getEyePosition(), SPECIAL_DURATION);
                for (LivingEntity victim : nearbyEnemies(Math.max(3.2, landingDistance + 1))) {
                    float previousHealth = victim.getHealth();
                    if (victim.hurt(damageSources().mobAttack(this), (float) (attackDamage() * 1.35))) {
                        knockAway(victim, .8);
                        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), this);
                        if (isAlive() && victim == target && TargetHealth.canDrainLife(victim)
                            && previousHealth > victim.getHealth()) {
                            heal(Math.min(6f, (float) attackDamage() * .25f));
                        }
                    }
                }
                return true;
            }
        }
        return false;
    }

    private void shadowBurst(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y + 1, pos.z, 26, .68, .7, .68, .13);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y + 1, pos.z, 38, .6, .75, .6, .19);
        level.sendParticles(VIOLET, pos.x, pos.y + .85, pos.z, 22, .52, .52, .52, .03);
    }

    private void lightningWave(ServerLevel level, LivingEntity target) {
        swing(InteractionHand.MAIN_HAND);
        triggerSpecialVisual(TIGER_CLEAVE, target.getEyePosition(), SPECIAL_DURATION);
        colossalImpact(level);
        playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2f, .72f);
        playSound(ModSounds.THUNDER_DOMAIN, .65f, .9f);
        for (int ring = 1; ring <= 3; ring++) {
            shockRing(level, VIOLET, ring * 1.8);
            shockRing(level, CRIMSON, ring * 1.72, getY() + .48);
            shockRing(level, ParticleTypes.ELECTRIC_SPARK, ring * 1.8, getY() + .62);
        }
        for (LivingEntity victim : nearbyEnemies(5.5)) {
            if (!hasLineOfSight(victim)
                || !victim.hurt(damageSources().indirectMagic(this, this), (float) (attackDamage() * 1.1))) continue;
            victim.addEffect(new MobEffectInstance(ModEffects.DRAGON_REND, 60), this);
            victim.addEffect(new MobEffectInstance(ModEffects.PARALYSIS, 25), this);
            victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60), this);
        }
    }
}
