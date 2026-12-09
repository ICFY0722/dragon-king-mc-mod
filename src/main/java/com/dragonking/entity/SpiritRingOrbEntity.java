package com.dragonking.entity;

import com.dragonking.combat.RingAgeTier;
import com.dragonking.combat.RingSlot;
import com.dragonking.combat.SoulStateManager;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.UUID;

public final class SpiritRingOrbEntity extends Entity {
    private static final int LIFETIME = 3600;
    private static final EntityDataAccessor<Integer> YEARS = SynchedEntityData.defineId(SpiritRingOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(SpiritRingOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> BEAST_KEY = SynchedEntityData.defineId(SpiritRingOrbEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> THUNDER = SynchedEntityData.defineId(SpiritRingOrbEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ABSORBING_BY = SynchedEntityData.defineId(SpiritRingOrbEntity.class, EntityDataSerializers.INT);
    private static final DustParticleOptions[] SHIMMER = Arrays.stream(RingAgeTier.values())
        .map(tier -> new DustParticleOptions(Vec3.fromRGB24(tier.coreColor)
            .lerp(Vec3.fromRGB24(tier.highlightColor), .55).toVector3f(), .8f))
        .toArray(DustParticleOptions[]::new);

    private UUID owner;
    private int life;

    public SpiritRingOrbEntity(EntityType<? extends SpiritRingOrbEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static SpiritRingOrbEntity spawn(ServerLevel level, Vec3 position, RingSlot ring) {
        if (!ring.occupied()) return null;
        SpiritRingOrbEntity orb = ModEntities.SPIRIT_RING_ORB.create(level);
        if (orb == null) return null;
        orb.setRing(ring);
        orb.setPos(position.x, position.y, position.z);
        return level.addFreshEntity(orb) ? orb : null;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(YEARS, 30);
        entityData.define(TIER, RingAgeTier.WHITE_10.ordinal());
        entityData.define(BEAST_KEY, "");
        entityData.define(THUNDER, false);
        entityData.define(ABSORBING_BY, -1);
    }

    public RingSlot ring() {
        return new RingSlot(RingAgeTier.byOrdinal(entityData.get(TIER)), entityData.get(YEARS),
            entityData.get(BEAST_KEY), entityData.get(THUNDER));
    }

    private void setRing(RingSlot ring) {
        entityData.set(YEARS, ring.years());
        entityData.set(TIER, ring.tier().ordinal());
        entityData.set(BEAST_KEY, ring.beastKey());
        entityData.set(THUNDER, ring.thunderAffinity());
    }

    public double hoverHeight(float partial) { return .40 + .105 * Math.sin((tickCount + partial) * .09); }

    public int absorbingBy() { return entityData.get(ABSORBING_BY); }

    public boolean claim(ServerPlayer player) {
        if (owner != null || isRemoved()) return false;
        setDeltaMovement(Vec3.ZERO);
        owner = player.getUUID();
        entityData.set(ABSORBING_BY, player.getId());
        return true;
    }

    public boolean claimedBy(ServerPlayer player) {
        return player.getUUID().equals(owner);
    }

    public void release(ServerPlayer player) {
        if (!claimedBy(player)) return;
        owner = null;
        entityData.set(ABSORBING_BY, -1);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel serverLevel)) return;
        life++;
        if (owner != null) return;
        if (life >= LIFETIME) {
            discard();
            return;
        }
        Vec3 velocity = getDeltaMovement();
        if (velocity.lengthSqr() > .0004) {
            var hit = serverLevel.clip(new ClipContext(position(), position().add(velocity),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            Vec3 at = hit.getLocation();
            setPos(at.x, at.y, at.z);
            setDeltaMovement(hit.getType() == HitResult.Type.MISS ? velocity.scale(.90) : Vec3.ZERO);
        }
        if ((tickCount + getId()) % 8 == 0) {
            var dust = SHIMMER[RingAgeTier.byOrdinal(entityData.get(TIER)).ordinal()];
            serverLevel.sendParticles(dust, getX(), getY() + hoverHeight(0), getZ(), 2, .28, .16, .28, .01);
        }
    }

    @Override
    public boolean isPickable() { return !isRemoved(); }

    @Override
    public boolean hurt(DamageSource source, float damage) { return false; }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSpectator()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) SoulStateManager.startAbsorption(serverPlayer, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        RingSlot ring = RingSlot.read(tag.getCompound("Ring"));
        if (ring.occupied()) setRing(ring);
        life = Math.max(0, Math.min(LIFETIME, tag.getInt("Life")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("Ring", ring().write());
        tag.putInt("Life", life);
    }
}
