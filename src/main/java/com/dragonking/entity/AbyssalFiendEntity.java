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
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class AbyssalFiendEntity extends BreachHostileEntity {
    private static final DustParticleOptions VOID = new DustParticleOptions(new Vector3f(.49f, .09f, .98f), 1.65f);
    private static final DustParticleOptions CORE = new DustParticleOptions(new Vector3f(.86f, .60f, 1f), .82f);
    private int lanceCooldown;

    public AbyssalFiendEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        lanceCooldown = 65 + random.nextInt(31);
    }

    @Override
    protected double spellMinRange() { return 4; }

    @Override
    protected double spellMaxRange() { return 16; }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 115).add(Attributes.ATTACK_DAMAGE, 10)
            .add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, .55)
            .add(Attributes.MOVEMENT_SPEED, .28).add(Attributes.FOLLOW_RANGE, 30);
    }

    @Override
    protected void tickSpell(ServerLevel level, LivingEntity target) {
        if (lanceCooldown > 0) lanceCooldown--;
        if (lanceCooldown > 0 || !inSpellRange(target)) return;
        lanceCooldown = 65 + random.nextInt(31);
        Vec3 origin = getEyePosition();
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin).normalize();
        Vec3 end = level.clip(new ClipContext(origin, origin.add(aim.scale(spellMaxRange() + .5)), ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE, this)).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(this, origin, end,
            getBoundingBox().expandTowards(end.subtract(origin)).inflate(1),
            entity -> entity instanceof LivingEntity living && canAttack(living), origin.distanceToSqr(end));
        Vec3 impact = hit == null ? end : hit.getLocation();
        int length = Math.max(1, (int) Math.ceil(origin.distanceTo(impact) * 4));
        for (int step = 1; step <= length; step++) {
            Vec3 at = origin.lerp(impact, (double) step / length);
            level.sendParticles(VOID, at.x, at.y, at.z, 2, .15, .15, .15, 0);
            level.sendParticles(CORE, at.x, at.y, at.z, 1, .035, .035, .035, 0);
        }
        level.sendParticles(VOID, impact.x, impact.y, impact.z, 18, .45, .45, .45, 0);
        playSound(SoundEvents.WARDEN_SONIC_BOOM, .78f, 1.28f);
        if (hit != null && hit.getEntity() instanceof LivingEntity victim
            && victim.hurt(damageSources().indirectMagic(this, this), 7.5f)) {
            victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 60), this);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40), this);
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (!recentlyHit) return;
        spawnAtLocation(ModItems.ABYSSAL_CRYSTAL, 1 + random.nextInt(2));
        if (random.nextFloat() < .50f) spawnAtLocation(ModItems.RAW_ASTRAL_TITANIUM);
    }
}
