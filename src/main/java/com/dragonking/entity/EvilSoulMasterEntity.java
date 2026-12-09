package com.dragonking.entity;

import com.dragonking.item.ModItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class EvilSoulMasterEntity extends BreachHostileEntity {
    private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(.78f, .024f, .12f), 1.25f);
    private static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(.12f, .027f, .10f), 1.45f);
    private int boltCooldown;
    private int explosionCooldown;

    public EvilSoulMasterEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        boltCooldown = 70 + random.nextInt(31);
    }

    @Override
    protected double spellMinRange() { return 3.5; }

    @Override
    protected double spellMaxRange() { return 15; }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 78).add(Attributes.ATTACK_DAMAGE, 7.5)
            .add(Attributes.ARMOR, 6).add(Attributes.MOVEMENT_SPEED, .30).add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    protected void tickSpell(ServerLevel level, LivingEntity target) {
        if (boltCooldown > 0) boltCooldown--;
        if (explosionCooldown > 0) explosionCooldown--;
        if (explosionCooldown == 0 && getHealth() < getMaxHealth() * .35f) {
            var victims = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5),
                victim -> canAttack(victim) && distanceToSqr(victim) <= 25 && hasLineOfSight(victim));
            if (!victims.isEmpty()) {
                explosionCooldown = 140;
                for (LivingEntity victim : victims) {
                    Vec3 towardCaster = position().subtract(victim.position());
                    victim.knockback(1.75, towardCaster.x, towardCaster.z);
                    victim.hurtMarked = true;
                    victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100), this);
                }
                burst(level, getBoundingBox().getCenter(), 45, 1.4);
                playSound(SoundEvents.GENERIC_EXPLODE, .85f, .68f);
            }
        }
        if (boltCooldown > 0 || !inSpellRange(target)) return;
        boltCooldown = 70 + random.nextInt(31);
        Vec3 origin = getEyePosition();
        Vec3 impact = target.getBoundingBox().getCenter();
        for (int step = 1; step <= 14; step++) burst(level, origin.lerp(impact, step / 14.0), 2, .12);
        burst(level, impact, 15, .38);
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1f, .56f);
        float previousHealth = target.getHealth();
        if (target.hurt(damageSources().indirectMagic(this, this), 5.5f)) {
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60), this);
            if (isAlive() && TargetHealth.canDrainLife(target) && previousHealth > target.getHealth()) heal(3f);
        }
    }

    private static void burst(ServerLevel level, Vec3 at, int count, double spread) {
        level.sendParticles(BLOOD, at.x, at.y, at.z, count, spread, spread, spread, 0);
        level.sendParticles(SHADOW, at.x, at.y, at.z, count, spread, spread, spread, 0);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (!recentlyHit) return;
        spawnAtLocation(ModItems.EVIL_SOUL_CORE);
        if (random.nextFloat() < .25f) spawnAtLocation(ModItems.ABYSSAL_CRYSTAL);
        if (random.nextFloat() < .20f) spawnAtLocation(ModItems.SOUL_ELIXIR);
    }
}
