package com.dragonking.entity;

import com.dragonking.ModEffects;
import com.dragonking.combat.SoulScaleManager;
import com.dragonking.combat.SoulStateManager;
import com.dragonking.combat.SpiritSoulKind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class SpiritSoulEntity extends Entity {
    public static final int ATTACK_DURATION = 14;
    private static final EntityDataAccessor<Integer> KIND =
        SynchedEntityData.defineId(SpiritSoulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER_ID =
        SynchedEntityData.defineId(SpiritSoulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK_TICKS =
        SynchedEntityData.defineId(SpiritSoulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> TARGET_X =
        SynchedEntityData.defineId(SpiritSoulEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Y =
        SynchedEntityData.defineId(SpiritSoulEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Z =
        SynchedEntityData.defineId(SpiritSoulEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUuid;
    private int cooldown;
    private int clientAttackTicks;
    private Vec3 networkPosition;
    private float networkYaw;
    private int lerpSteps;

    public SpiritSoulEntity(EntityType<? extends SpiritSoulEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, 0);
        entityData.define(OWNER_ID, -1);
        entityData.define(ATTACK_TICKS, 0);
        entityData.define(TARGET_X, 0f);
        entityData.define(TARGET_Y, 0f);
        entityData.define(TARGET_Z, 0f);
    }

    public void bind(ServerPlayer owner, SpiritSoulKind kind) {
        ownerUuid = owner.getUUID();
        entityData.set(KIND, kind.ordinal());
        entityData.set(OWNER_ID, owner.getId());
        Vec3 start = shoulder(owner);
        moveTo(start.x, start.y, start.z, owner.getYRot(), 0);
        SoulScaleManager.syncSpirit(this, SoulStateManager.state(owner).unlockedRings(),
            SoulStateManager.state(owner).spiritEvolution());
    }

    public boolean ownedBy(ServerPlayer player) { return player.getUUID().equals(ownerUuid); }
    public SpiritSoulKind kind() { return SpiritSoulKind.byOrdinal(entityData.get(KIND)); }
    public int ownerId() { return entityData.get(OWNER_ID); }
    public int attackTicks() { return level().isClientSide ? clientAttackTicks : entityData.get(ATTACK_TICKS); }

    public Vec3 attackTarget() {
        return new Vec3(entityData.get(TARGET_X), entityData.get(TARGET_Y), entityData.get(TARGET_Z));
    }

    public void rejoinIfDistant(ServerPlayer owner) {
        if (distanceToSqr(owner) <= 24 * 24) return;
        Vec3 perch = shoulder(owner);
        moveTo(perch.x, perch.y, perch.z, owner.getYRot(), 0);
        entityData.set(ATTACK_TICKS, 0);
    }

    @Override
    public Component getName() { return Component.translatable(kind().translationKey()); }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide && ATTACK_TICKS.equals(key)) clientAttackTicks = entityData.get(ATTACK_TICKS);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        networkPosition = new Vec3(x, y, z);
        networkYaw = yaw;
        lerpSteps = teleport || distanceToSqr(networkPosition) > 24 * 24 ? 1 : Math.max(1, steps);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (clientAttackTicks > 0) clientAttackTicks--;
            if (lerpSteps > 0) {
                Vec3 next = position().lerp(networkPosition, 1.0 / lerpSteps);
                setPos(next.x, next.y, next.z);
                setYRot(Mth.rotLerp(1f / lerpSteps, getYRot(), networkYaw));
                lerpSteps--;
            }
            return;
        }
        ServerLevel server = (ServerLevel) level();
        if (ownerUuid == null || !(server.getEntity(ownerUuid) instanceof ServerPlayer owner)
            || !owner.isAlive() || owner.isSpectator()
            || !getUUID().equals(SoulStateManager.state(owner).activeSpirit())
            || SoulStateManager.state(owner).summonedSpirit() != kind()) {
            discard();
            return;
        }

        if (tickCount % 20 == 1) {
            var ownerState = SoulStateManager.state(owner);
            SoulScaleManager.syncSpirit(this, ownerState.unlockedRings(), ownerState.spiritEvolution());
        }
        if (attackTicks() > 0) entityData.set(ATTACK_TICKS, attackTicks() - 1);
        if (cooldown > 0) cooldown--;
        Vec3 perch = shoulder(owner);
        rejoinIfDistant(owner);

        if (kind() == SpiritSoulKind.JIN_YU && tickCount % 20 == 0) SoulStateManager.restoreSpiritPower(owner);
        if (kind() == SpiritSoulKind.QILUO_TULIP && tickCount % 60 == 0) pulse(owner);
        if (kind() == SpiritSoulKind.DEMON_WHITE_SHARK_SOUL && tickCount % 80 == 0 && owner.isInWaterOrRain()) {
            owner.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 140, 0, true, false, false));
            owner.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 140, 0, true, false, false));
        }

        LivingEntity enemy = cooldown == 0 ? switch (kind()) {
            case JIN_YU -> SoulStateManager.spiritTarget(owner, kind(), 10);
            case TYRANT_REX -> SoulStateManager.spiritTarget(owner, kind(), 12);
            case THUNDER_VINE_SOUL, DEMON_WHITE_SHARK_SOUL -> SoulStateManager.spiritTarget(owner, kind(), 12);
            default -> null;
        } : null;
        Vec3 next = position().lerp(perch, .19);
        Vec3 forward = Vec3.directionFromRotation(0, owner.getYRot());
        if (enemy != null) {
            Vec3 aim = enemy.getBoundingBox().getCenter();
            forward = aim.subtract(position());
            if (kind() == SpiritSoulKind.TYRANT_REX) {
                double reach = Math.min(2.2, enemy.getBbWidth() * .5 + .9);
                if (clearRay(position(), aim)) {
                    next = position().add(forward.normalize().scale(Math.min(.95, forward.length())));
                    if (distanceToSqr(aim) <= reach * reach && enemy.invulnerableTime <= 10) strike(owner, enemy, aim);
                }
            } else if (enemy.invulnerableTime <= 10 && clearRay(position(), aim)) {
                strike(owner, enemy, aim);
            }
        } else if (attackTicks() > 0 && kind() != SpiritSoulKind.QILUO_TULIP) {
            forward = attackTarget().subtract(position());
            if (kind() == SpiritSoulKind.TYRANT_REX && attackTicks() > ATTACK_DURATION - 4) next = position();
        }
        setPos(next.x, next.y, next.z);
        if (forward.horizontalDistanceSqr() > .001) {
            setYRot((float) Math.toDegrees(Math.atan2(-forward.x, forward.z)));
        }
    }

    private Vec3 shoulder(ServerPlayer owner) {
        Vec3 front = Vec3.directionFromRotation(0, owner.getYRot());
        Vec3 left = new Vec3(front.z, 0, -front.x);
        double time = owner.tickCount * .1;
        Vec3 offset = switch (kind()) {
            case JIN_YU -> left.scale(1.5 * Math.cos(time)).add(front.scale(1.4 * Math.sin(time)));
            case TYRANT_REX -> left.scale(-1.65).add(front.scale(-.65));
            case QILUO_TULIP -> left.scale(1.0).add(front.scale(-.85));
            case DEMON_WHITE_SHARK_SOUL -> left.scale(1.45).add(front.scale(.35 * Math.cos(time)));
            default -> left.scale(-1.15).add(front.scale(-.75));
        };
        return owner.position().add(offset).add(0, owner.getBbHeight() * .85 + .16 * Math.sin(time * 1.2), 0);
    }

    private boolean clearRay(Vec3 start, Vec3 aim) {
        return level().clip(new ClipContext(start, aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
            .getType() == HitResult.Type.MISS;
    }

    private void strike(ServerPlayer owner, LivingEntity enemy, Vec3 aim) {
        markAttack(aim);
        switch (kind()) {
            case JIN_YU -> {
                cooldown = 40;
                if (SoulStateManager.hurtWithPopup(owner, enemy, damageSources().indirectMagic(this, owner), 3.5f, 0x4cc7ff)) {
                    enemy.addEffect(new MobEffectInstance(ModEffects.ENTANGLED, 35), owner);
                }
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, .75f, 1.4f);
            }
            case TYRANT_REX -> {
                cooldown = 38;
                DamageSource bite = new DamageSource(damageSources().playerAttack(owner).typeHolder(), this, owner);
                if (SoulStateManager.hurtWithPopup(owner, enemy, bite, 7.5f, 0xffca54)) {
                    enemy.knockback(1.3, getX() - enemy.getX(), getZ() - enemy.getZ());
                    enemy.addEffect(new MobEffectInstance(ModEffects.DRAGON_REND, 40), owner);
                }
                playSound(SoundEvents.ENDER_DRAGON_GROWL, .9f, 1.25f);
            }
            case THUNDER_VINE_SOUL -> {
                cooldown = 52;
                if (SoulStateManager.hurtWithPopup(owner, enemy, damageSources().indirectMagic(this, owner), 8.5f, 0xb66eff)) {
                    enemy.addEffect(new MobEffectInstance(ModEffects.PARALYSIS, 25), owner);
                }
                playSound(SoundEvents.TRIDENT_THUNDER, .55f, 1.5f);
            }
            case DEMON_WHITE_SHARK_SOUL -> {
                cooldown = 44;
                if (SoulStateManager.hurtWithPopup(owner, enemy, damageSources().indirectMagic(this, owner), 8.8f, 0x5be3ff)) {
                    enemy.knockback(1.15, getX() - enemy.getX(), getZ() - enemy.getZ());
                    enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), owner);
                }
                playSound(SoundEvents.TRIDENT_RIPTIDE_1, .75f, 1.15f);
            }
            default -> { }
        }
    }

    private void markAttack(Vec3 target) {
        entityData.set(TARGET_X, (float) target.x);
        entityData.set(TARGET_Y, (float) target.y);
        entityData.set(TARGET_Z, (float) target.z);
        entityData.set(ATTACK_TICKS, ATTACK_DURATION);
    }

    private void pulse(ServerPlayer owner) {
        healAndCleanse(owner);
        for (LivingEntity ally : SoulStateManager.spiritAllies(owner, 6)) healAndCleanse(ally);
        markAttack(owner.position());
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, .7f, 1.1f);
    }

    private static void healAndCleanse(LivingEntity ally) {
        ally.heal(1.5f);
        ally.removeEffect(MobEffects.POISON);
        ally.removeEffect(MobEffects.WEAKNESS);
        ally.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
