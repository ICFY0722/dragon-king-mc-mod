package com.dragonking.entity;

import com.dragonking.combat.SoulSkillRegistry.Skill;
import com.dragonking.combat.SoulStateManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public final class BlueSilverSpikeEntity extends Entity {
    public static final int LIFETIME_TICKS = 48;
    public static final int OUTER_COUNT = 8;
    public static final double OUTER_RADIUS = 3.83;
    private static final EntityDataAccessor<Float> LEAN = SynchedEntityData.defineId(BlueSilverSpikeEntity.class, EntityDataSerializers.FLOAT);

    public BlueSilverSpikeEntity(EntityType<? extends BlueSilverSpikeEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public void place(Vec3 position, float yaw, float lean) {
        moveTo(position.x, position.y, position.z, yaw, 0);
        entityData.set(LEAN, lean);
    }

    public float lean() {
        return entityData.get(LEAN);
    }

    public double spireHeight() {
        return lean() == 0 ? 6.85 : 4.0 + (Math.abs(lean()) - 11) * .15;
    }

    public void erupt(ServerPlayer caster, Skill skill, Set<LivingEntity> struck, double radius) {
        for (LivingEntity target : SoulStateManager.targets(caster, position(), radius, 2.4)) {
            if (struck.add(target) && SoulStateManager.strike(caster, target, skill)) {
                Vec3 velocity = target.getDeltaMovement();
                target.setDeltaMovement(velocity.x * .45, Math.max(.88, velocity.y), velocity.z * .45);
                target.hurtMarked = true;
                target.hasImpulse = true;
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= LIFETIME_TICKS) discard();
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(LEAN, 0f);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
