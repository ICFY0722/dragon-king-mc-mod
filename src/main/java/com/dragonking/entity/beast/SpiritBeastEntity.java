package com.dragonking.entity.beast;

import com.dragonking.ModSounds;
import com.dragonking.combat.SoulBoneType;

import com.dragonking.ModEffects;
import com.dragonking.combat.RingAgeTier;
import com.dragonking.combat.RingSlot;
import com.dragonking.entity.ModEntities;
import com.dragonking.entity.SpiritRingOrbEntity;
import com.dragonking.entity.TargetHealth;
import com.dragonking.item.ModItems;
import com.dragonking.network.ModNetworking;
import com.dragonking.world.DouluoGeography;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public abstract class SpiritBeastEntity extends Monster {
    public static final int MAX_AGE = 500_000;
    public static final int WYRM_BREATH = 1;
    public static final int APE_SLAM = 2;
    public static final int PYTHON_BEAM = 3;
    public static final int TIGER_CLEAVE = 4;
    public static final int SCORPION_NOVA = 5;
    public static final int THUNDER_ARC = 6;
    public static final int PHOENIX_GALE = 7;
    public static final int MASTIFF_INFERNO = 8;
    public static final int DEMON_EYE_BEAM = 9;
    public static final int SOLAR_CLEAVE = 10;
    public static final int FROST_QUAKE = 11;
    public static final int SONIC_TORRENT = 12;
    public static final int SPECIAL_DURATION = 24;
    private static final int ANCIENT_AGE = 240_000;
    private static final int ROAR_COOLDOWN_TICKS = 15 * 20;
    private static final EntityDataAccessor<Integer> AGE_YEARS =
        SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RING_TIER =
        SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VARIANT =
        SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> AGGRESSIVE =
        SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SPECIAL_KIND =
        SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SPECIAL_TICKS =
        SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SPECIAL_TARGET_X =
        SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SPECIAL_TARGET_Y =
        SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SPECIAL_TARGET_Z =
        SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.FLOAT);

    private final ServerBossEvent bossBar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE,
        BossEvent.BossBarOverlay.PROGRESS);
    private final Set<ServerPlayer> trackingPlayers = new HashSet<>();
    private int specialCooldown = 25;
    private int roarCooldown;
    private int lastShockwaveTick = -1;
    private boolean pressureTriggered;
    private boolean trialSummoned;
    private UUID trialOwner;
    private int clientPressureSpin;
    private int clientSpecialTicks;
    private BeastShot shot;

    protected SpiritBeastEntity(EntityType<? extends SpiritBeastEntity> type, Level level) {
        super(type, level);
        if (isFlyingBeast()) {
            moveControl = new FlyingMoveControl(this, 20, true);
            setNoGravity(false);
        } else if (acceptsWaterPlacement()) {
            moveControl = new SmoothSwimmingMoveControl(this, 85, 25, .65f, isAmphibious() ? 1f : .15f, false);
        }
        refreshDimensions();
    }

    public static AttributeSupplier.Builder beastAttributes(double sight, double speed, double knockbackResistance) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 3.5)
            .add(Attributes.FOLLOW_RANGE, sight).add(Attributes.MOVEMENT_SPEED, speed)
            .add(Attributes.KNOCKBACK_RESISTANCE, knockbackResistance);
    }

    protected abstract int minYears();
    protected abstract int maxYears();
    protected abstract double baseSpeed();
    protected abstract double pursuitRange();

    public boolean thunderAffinity() { return false; }
    public final boolean trialSummoned() { return trialSummoned; }
    public final void markTrialSummoned() { trialSummoned = true; }
    public final void markTrialSummoned(UUID owner) {
        markTrialSummoned();
        trialOwner = owner;
    }
    public final UUID trialOwner() { return trialOwner; }

    @Override
    public boolean shouldBeSaved() {
        return trialOwner == null && super.shouldBeSaved();
    }
    public boolean isWaterBeast() { return false; }
    protected boolean isAmphibious() { return false; }
    final boolean acceptsWaterPlacement() { return isWaterBeast() || isAmphibious(); }
    public final boolean isNaturallyAggressive() { return pursuitRange() > 0; }
    public boolean isFlyingBeast() { return false; }
    protected boolean circlesDuringPursuit() { return false; }
    public boolean canReceiveNatureBlessing() { return false; }
    protected boolean alwaysNatureBlessing() { return false; }
    protected boolean hasEliteLoot() { return false; }
    public final int years() { return entityData.get(AGE_YEARS); }
    public final int variant() { return entityData.get(VARIANT); }
    public final RingAgeTier ringTier() { return RingAgeTier.byOrdinal(entityData.get(RING_TIER)); }
    public final String speciesKey() { return getType().getDescriptionId(); }
    public final int specialKind() { return entityData.get(SPECIAL_KIND); }
    public final int specialTicks() { return level().isClientSide ? clientSpecialTicks : entityData.get(SPECIAL_TICKS); }

    public final Vec3 specialTarget() {
        return new Vec3(entityData.get(SPECIAL_TARGET_X), entityData.get(SPECIAL_TARGET_Y), entityData.get(SPECIAL_TARGET_Z));
    }

    protected final void triggerSpecialVisual(int kind, Vec3 aimPoint, int duration) {
        entityData.set(SPECIAL_KIND, kind);
        entityData.set(SPECIAL_TARGET_X, (float) aimPoint.x);
        entityData.set(SPECIAL_TARGET_Y, (float) aimPoint.y);
        entityData.set(SPECIAL_TARGET_Z, (float) aimPoint.z);
        entityData.set(SPECIAL_TICKS, Mth.clamp(duration, 1, SPECIAL_DURATION));
        if (level() instanceof ServerLevel server) {
            var particle = switch (kind) {
                case WYRM_BREATH, MASTIFF_INFERNO -> ParticleTypes.FLAME;
                case FROST_QUAKE, SCORPION_NOVA -> ParticleTypes.SNOWFLAKE;
                case THUNDER_ARC -> ParticleTypes.ELECTRIC_SPARK;
                case PYTHON_BEAM, SONIC_TORRENT -> ParticleTypes.SPLASH;
                case DEMON_EYE_BEAM, TIGER_CLEAVE -> ParticleTypes.DRAGON_BREATH;
                case SOLAR_CLEAVE -> ParticleTypes.END_ROD;
                default -> ParticleTypes.POOF;
            };
            burst(server, particle, getEyePosition(), 10, .4, .08);
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(AGE_YEARS, 10);
        entityData.define(RING_TIER, RingAgeTier.WHITE_10.ordinal());
        entityData.define(VARIANT, 0);
        entityData.define(AGGRESSIVE, false);
        entityData.define(SPECIAL_KIND, 0);
        entityData.define(SPECIAL_TICKS, 0);
        entityData.define(SPECIAL_TARGET_X, 0f);
        entityData.define(SPECIAL_TARGET_Y, 0f);
        entityData.define(SPECIAL_TARGET_Z, 0f);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData group, CompoundTag tag) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, group, tag);
        boolean natural = isNatural(reason);
        int age = rollAge(level, natural);
        configureAge(natural ? fittingNaturalAge(level, age) : age, false);
        entityData.set(VARIANT, random.nextInt(3));
        return data;
    }

    private int rollAge(ServerLevelAccessor level, boolean natural) {
        double distance = Math.min(1, Math.hypot(getX(), getZ()) / 5500);
        double exponent = 1.85 - distance * .65;
        if (getY() < 24 || getY() > 110) exponent -= .4;
        var biome = level.getBiome(blockPosition());
        if (biome.is(Biomes.DARK_FOREST) || biome.is(Biomes.DRIPSTONE_CAVES)
            || biome.is(Biomes.LUSH_CAVES) || biome.is(Biomes.JAGGED_PEAKS)
            || biome.is(Biomes.FROZEN_PEAKS) || biome.is(Biomes.NETHER_WASTES)) exponent -= .35;
        if (thunderAffinity() && getY() < 40) exponent -= .4;
        double roll = Math.pow(random.nextDouble(), Math.max(.45, exponent));
        int ceiling = maxYears();
        if (natural && minYears() < RingAgeTier.RED_100K.minYears && ceiling >= RingAgeTier.RED_100K.minYears
            && DouluoGeography.isDouluoWorld(level.getLevel())) {
            ceiling = naturalAgeCeiling(ceiling, distance, random);
        }
        return (int) Math.round(minYears() * Math.pow((double) ceiling / minYears(), roll));
    }

    private static int naturalAgeCeiling(int speciesMax, double distance, RandomSource random) {
        // Near AoLai, one in eight rolls can reach the highest ages. Restore the full range farther out.
        return random.nextDouble() < Mth.lerp(distance, .125, 1.0)
            ? speciesMax : RingAgeTier.RED_100K.minYears - 1;
    }

    public final void configureAge(int years, boolean fixedTier) {
        int age = fixedTier ? Mth.clamp(years, 10, MAX_AGE) : Mth.clamp(years, minYears(), maxYears());
        RingAgeTier tier = RingAgeTier.fromYears(age);
        if (alwaysNatureBlessing() || (age >= 100_000 && !fixedTier && canReceiveNatureBlessing() && random.nextInt(2048) == 0)) {
            tier = RingAgeTier.GREEN_GOLD;
        }
        applyAge(age, tier);
        setHealth(getMaxHealth());
    }

    private void applyAge(int age, RingAgeTier tier) {
        entityData.set(AGE_YEARS, age);
        entityData.set(RING_TIER, tier.ordinal());
        double fraction = Math.log10(age) % 1;
        double health;
        double damage;
        if (age < 100) {
            health = 20 + 8 * fraction;
            damage = 3 + fraction;
        } else if (age < 1000) {
            health = 36 + 22 * fraction;
            damage = 5 + 2 * fraction;
        } else if (age < 10_000) {
            health = 78 + 47 * fraction;
            damage = 8 + 2 * fraction;
        } else if (age < 100_000) {
            health = 155 + 75 * fraction;
            damage = 11 + 3 * fraction;
        } else if (age <= ANCIENT_AGE) {
            double ancient = (age - 100_000.0) / (ANCIENT_AGE - 100_000.0);
            health = 320 + 140 * ancient;
            damage = 15 + 4 * ancient;
        } else {
            double fierce = (age - ANCIENT_AGE) / (double) (MAX_AGE - ANCIENT_AGE);
            // Match the slopes at 240,000 years and taper toward the new caps.
            health = 460 + 260 * fierce / (1 + (260.0 / 60 - 1) * fierce);
            damage = 19 + (52.0 / 7) * fierce / (1 + (26.0 / 7 - 1) * fierce);
        }
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage);
        double speed = baseSpeed() * (1 + .055 * Math.log10(age / 10.0));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);
        if (isFlyingBeast()) getAttribute(Attributes.FLYING_SPEED).setBaseValue(speed);
        if (!trackingPlayers.isEmpty()) updateBossBar();
    }

    public final float ageScale() {
        return scaleAtAge(years());
    }

    static float scaleAtAge(int years) {
        if (years < 100) return ageScaleInBand(years, 10, 99, 1.25f, 1.55f);
        if (years < 1000) return ageScaleInBand(years, 100, 999, 1.65f, 2.15f);
        if (years < 10_000) return ageScaleInBand(years, 1_000, 9_999, 2.25f, 2.95f);
        if (years < 100_000) return ageScaleInBand(years, 10_000, 99_999, 3.10f, 4.00f);
        return ageScaleInBand(years, 100_000, MAX_AGE, 4.20f, 5.20f);
    }

    private static float ageScaleInBand(int years, int first, int last, float small, float large) {
        float progress = (Mth.clamp(years, first, last) - first) / (float) (last - first);
        return Mth.lerp(progress, small, large);
    }

    @Override
    public float getScale() { return ageScale(); }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        // PathfinderMob also uses this score to accept or reject natural spawns.
        return 0;
    }

    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        // NaturalSpawner calls this before the age roll. Screen tight sites cheaply, then
        // require room for the youngest legal age if even that age exceeds the probe.
        float minimum = scaleAtAge(minYears());
        float clearance = Math.min(1.85f, minimum);
        return fitsSpawn(level, clearance) && (minimum == clearance || fitsSpawn(level, minimum));
    }

    private int fittingNaturalAge(LevelReader level, int rolledAge) {
        if (fitsSpawn(level, scaleAtAge(rolledAge))) return rolledAge;
        // Clearance shrinks monotonically with age. Keep the oldest age that fits this site.
        int fitting = minYears();
        int blocked = rolledAge;
        while (blocked - fitting > 1) {
            int middle = fitting + (blocked - fitting) / 2;
            if (fitsSpawn(level, scaleAtAge(middle))) fitting = middle;
            else blocked = middle;
        }
        return fitting;
    }

    private boolean fitsSpawn(LevelReader level, float scale) {
        AABB bounds = getType().getDimensions().scale(scale).makeBoundingBox(position());
        return bounds.minY >= level.getMinBuildHeight() && bounds.maxY <= level.getMaxBuildHeight()
            && level.getWorldBorder().isWithinBounds(bounds) && level.noCollision(this, bounds)
            && (acceptsWaterPlacement() ? hasOnlyWaterOrAir(level, bounds) : !level.containsAnyLiquid(bounds));
    }

    static boolean hasOnlyWaterOrAir(LevelReader level, AABB bounds) {
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                BlockPos.containing(Math.nextDown(bounds.maxX), Math.nextDown(bounds.maxY), Math.nextDown(bounds.maxZ)))) {
            var fluid = level.getFluidState(pos);
            if (!fluid.isEmpty() && !fluid.is(FluidTags.WATER)) return false;
        }
        return true;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        if (isFlyingBeast()) {
            FlyingPathNavigation flying = new FlyingPathNavigation(this, level);
            flying.setCanOpenDoors(false);
            flying.setCanPassDoors(true);
            return flying;
        }
        if (isAmphibious()) return new AmphibiousPathNavigation(this, level);
        if (isWaterBeast()) return new WaterBoundPathNavigation(this, level);
        return super.createNavigation(level);
    }

    @Override
    protected void checkFallDamage(double motionY, boolean grounded, BlockState state, BlockPos pos) {
        if (isFlyingBeast()) {
            fallDistance = 0;
        } else {
            super.checkFallDamage(motionY, grounded, state, pos);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return !isFlyingBeast() && super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return acceptsWaterPlacement() || super.canBreatheUnderwater();
    }

    @Override
    public MobType getMobType() {
        return isWaterBeast() ? MobType.WATER : super.getMobType();
    }

    @Override
    public void travel(Vec3 input) {
        if (acceptsWaterPlacement() && isEffectiveAi() && isInWater()) {
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(.86));
        } else {
            super.travel(input);
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (AGE_YEARS.equals(key)) refreshDimensions();
        if (level().isClientSide && SPECIAL_TICKS.equals(key)) clientSpecialTicks = entityData.get(SPECIAL_TICKS);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("AgeYears", years());
        tag.putString("RingTier", ringTier().id);
        tag.putInt("Variant", variant());
        tag.putBoolean("TrialSummoned", trialSummoned);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        float savedHealth = tag.contains("Health", Tag.TAG_ANY_NUMERIC) ? tag.getFloat("Health") : -1;
        super.readAdditionalSaveData(tag);
        trialSummoned = tag.getBoolean("TrialSummoned");
        if (tag.contains("AgeYears", Tag.TAG_ANY_NUMERIC)) {
            int age = Mth.clamp(tag.getInt("AgeYears"), 10, MAX_AGE);
            RingAgeTier tier = RingAgeTier.byNameOrDefault(tag.getString("RingTier"));
            if (alwaysNatureBlessing()) tier = RingAgeTier.GREEN_GOLD;
            else if (tier != RingAgeTier.GREEN_GOLD || !canReceiveNatureBlessing()) tier = RingAgeTier.fromYears(age);
            applyAge(age, tier);
            setHealth(savedHealth >= 0 ? savedHealth : getMaxHealth());
        }
        entityData.set(VARIANT, Mth.clamp(tag.getInt("Variant"), 0, 2));
    }

    @Override
    protected Component getTypeName() {
        RingAgeTier tier = ringTier();
        return Component.translatable("beast.dragonking.titled", Component.translatable(tier.key()),
            getType().getDescription(), years()).withStyle(style -> style.withColor(tier.highlightColor));
    }

    @Override
    protected void registerGoals() {
        if (!acceptsWaterPlacement()) goalSelector.addGoal(0, new FloatGoal(this));
        if (isFlyingBeast()) {
            goalSelector.addGoal(3, new AerialPursuitGoal(this, circlesDuringPursuit()));
            goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, .85));
        } else {
            goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, true));
            if (acceptsWaterPlacement()) goalSelector.addGoal(6, new RandomSwimmingGoal(this, .85, 35));
            if (!isWaterBeast()) goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .85));
        }
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
            this::withinPursuitRange) {
            @Override
            public boolean canContinueToUse() {
                LivingEntity current = SpiritBeastEntity.this.getTarget();
                return current != null && withinPursuitRange(current) && super.canContinueToUse();
            }
        });
    }

    private boolean withinPursuitRange(LivingEntity target) {
        double range = pursuitRange();
        return range > 0 && distanceToSqr(target) < range * range;
    }

    @Override
    public boolean isAggressive() {
        return entityData.get(AGGRESSIVE);
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (target != getTarget()) pressureTriggered = false;
        super.setTarget(target);
    }

    public final float pressureSpin(float partial) {
        return clientPressureSpin + (isAggressive() ? partial : 0);
    }

    @Override
    public void tick() {
        if (level().isClientSide) {
            if (clientSpecialTicks > 0) clientSpecialTicks--;
        } else if (specialTicks() > 0) {
            int remaining = specialTicks() - 1;
            entityData.set(SPECIAL_TICKS, remaining);
            if (remaining == 0) entityData.set(SPECIAL_KIND, 0);
        }
        super.tick();
        if (level().isClientSide) {
            if (isAggressive()) clientPressureSpin++;
            return;
        }
        if (roarCooldown > 0) roarCooldown--;
        LivingEntity target = getTarget();
        boolean engaged = isAlive() && target != null && target.isAlive();
        entityData.set(AGGRESSIVE, engaged);
        if (!engaged) {
            pressureTriggered = false;
        } else if (!pressureTriggered && years() >= 1000 && !hasEffect(ModEffects.PARALYSIS)) {
            pressureTriggered = true;
            if (roarCooldown == 0) releaseSoulPressure((ServerLevel) level(), target);
        }
    }

    private void releaseSoulPressure(ServerLevel level, LivingEntity target) {
        roarCooldown = ROAR_COOLDOWN_TICKS;
        boolean heavy = years() >= 10_000;
        roarShockwave(level, heavy, target, heavy ? 2.2f : 1.25f);
    }

    protected final void colossalImpact(ServerLevel level) {
        if (years() >= 10_000) roarShockwave(level, true, null, 2.2f);
    }

    protected final void apexImpact(ServerLevel level) {
        if (years() >= 10_000) roarShockwave(level, true, null, .55f);
        else playSound(ModSounds.GOLDEN_DRAGON_ROAR, .55f, .62f);
    }

    private void roarShockwave(ServerLevel level, boolean heavy, LivingEntity target, float roarVolume) {
        if (lastShockwaveTick == tickCount) return;
        lastShockwaveTick = tickCount;
        playSound(ModSounds.GOLDEN_DRAGON_ROAR, roarVolume, .62f);
        playSound(SoundEvents.RAVAGER_ROAR, heavy ? 1.12f : .8f, .57f);
        if (heavy) playSound(SoundEvents.ANVIL_LAND, .8f, .53f);
        double radius = Math.max(1.2, getBbWidth() * .85);
        double burstY = getY() + .25;
        if (isFlyingBeast() && !onGround()) {
            var ground = level.clip(new ClipContext(position(), position().add(0, -12, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (ground.getType() == HitResult.Type.BLOCK) burstY = ground.getLocation().y + .25;
        }
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12;
            double x = Math.cos(angle);
            double z = Math.sin(angle);
            level.sendParticles(i % 3 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.LARGE_SMOKE,
                getX() + x * radius, burstY, getZ() + z * radius, 0, x, .12, z, heavy ? .33 : .21);
        }
        burst(level, ParticleTypes.POOF, new Vec3(getX(), burstY, getZ()), heavy ? 18 : 10, radius * .55, .12);
        if (heavy) {
            burst(level, ParticleTypes.DRAGON_BREATH, position().add(0, getBbHeight() * .6, 0), 12, radius * .45, .07);
            playSound(ModSounds.RING_IGNITE, .6f, .72f);
        }
        Component warning = Component.translatable("beast.dragonking.soul_pressure", getType().getDescription())
            .withStyle(ChatFormatting.DARK_RED);
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            double distance = distanceToSqr(player);
            if (distance <= 16 * 16) {
                float proximity = 1 - (float) Math.sqrt(distance) / 16;
                ModNetworking.sendBeastTremor(player, (heavy ? .56f : .34f) * (.22f + .78f * proximity));
                player.displayClientMessage(warning, true);
            } else if (player == target) {
                player.displayClientMessage(warning, true);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel server = (ServerLevel) level();
        if (shot != null && shot.tick(server)) shot = null;
        if (specialCooldown > 0) specialCooldown--;
        if (!ModEffects.restrained(this)) {
            LivingEntity target = getTarget();
            if (target != null && target.isAlive()) {
                if (isAggressive() && ageScale() >= 2.2f && (horizontalCollision || tickCount % 8 == 0)
                    && server.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) crushLeaves(server);
                tickAttack(server, target);
                if (specialCooldown == 0 && hasLineOfSight(target)) {
                    specialCooldown = trySpecialAttack(server, target);
                }
            }
        }
        if (!trackingPlayers.isEmpty() && tickCount % (getHealth() < getMaxHealth() ? 4 : 10) == 0) updateBossBar();
    }

    private void crushLeaves(ServerLevel level) {
        AABB area = getBoundingBox().inflate(.55, .35, .55);
        BlockPos min = BlockPos.containing(area.minX, area.minY, area.minZ);
        BlockPos max = BlockPos.containing(Math.nextDown(area.maxX), Math.nextDown(area.maxY), Math.nextDown(area.maxZ));
        boolean cleared = false;
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (!level.hasChunkAt(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.LEAVES) && !state.getOptionalValue(LeavesBlock.PERSISTENT).orElse(false)) {
                cleared |= level.destroyBlock(pos, false, this);
            }
        }
        if (cleared) getNavigation().recomputePath();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return !hasEffect(ModEffects.PARALYSIS) && super.doHurtTarget(target);
    }

    protected int trySpecialAttack(ServerLevel level, LivingEntity target) { return 0; }
    protected void tickAttack(ServerLevel level, LivingEntity target) {}

    protected final void fireShot(LivingEntity target, double speed, double range, BeastShot.Trail trail,
                                  Consumer<LivingEntity> onHit) {
        shot = new BeastShot(this, target, speed, range, trail, onHit);
    }

    protected final void fireShot(LivingEntity target, double speed, double range, ParticleOptions particle,
                                  Consumer<LivingEntity> onHit) {
        fireShot(target, speed, range, (server, from, to, direction) ->
            burst(server, particle, from.lerp(to, .6), 5, .18, .045), onHit);
    }

    protected final void lungeAt(LivingEntity target, double speed, double lift) {
        Vec3 direction = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()).normalize();
        setDeltaMovement(direction.scale(speed).add(0, lift, 0));
        hasImpulse = true;
    }

    protected final void burst(ServerLevel level, ParticleOptions particle, Vec3 center, int count, double spread, double speed) {
        level.sendParticles(particle, center.x, center.y, center.z, count, spread, spread * .55, spread, speed);
    }

    protected final List<LivingEntity> nearbyEnemies(double radius) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), target ->
            target.isAlive() && !(target instanceof SpiritBeastEntity) && canAttack(target)
                && !isAlliedTo(target) && distanceToSqr(target) <= radius * radius && hasLineOfSight(target));
    }

    protected final double attackDamage() { return getAttributeValue(Attributes.ATTACK_DAMAGE); }

    protected final void knockAway(LivingEntity target, double strength) {
        target.knockback(strength, getX() - target.getX(), getZ() - target.getZ());
    }

    protected final void shockRing(ServerLevel level, ParticleOptions particle, double radius) {
        shockRing(level, particle, radius, getY() + .25);
    }

    protected final void shockRing(ServerLevel level, ParticleOptions particle, double radius, double y) {
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12;
            level.sendParticles(particle, getX() + Math.cos(angle) * radius, y,
                getZ() + Math.sin(angle) * radius, 1, 0, .08, 0, .02);
        }
    }

    private void updateBossBar() {
        RingAgeTier tier = ringTier();
        float health = getHealth();
        float maxHealth = getMaxHealth();
        if (!isAlive() || tier.minYears < 1_000 && health >= maxHealth) {
            bossBar.removeAllPlayers();
            return;
        }
        bossBar.setName(TargetHealth.bossBarName(getDisplayName(), health, maxHealth));
        bossBar.setProgress(health / maxHealth);
        bossBar.setColor(switch (tier) {
            case RED_100K -> BossEvent.BossBarColor.RED;
            case ORANGE_GOLD -> BossEvent.BossBarColor.YELLOW;
            case GREEN_GOLD -> BossEvent.BossBarColor.GREEN;
            default -> BossEvent.BossBarColor.PURPLE;
        });
        int range = years() >= 10_000 ? 48 : 32;
        for (ServerPlayer player : trackingPlayers) {
            if (!player.isSpectator() && distanceToSqr(player) <= range * range) {
                bossBar.addPlayer(player);
            } else bossBar.removePlayer(player);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        trackingPlayers.add(player);
        updateBossBar();
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        trackingPlayers.remove(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            bossBar.removeAllPlayers();
            trackingPlayers.clear();
        }
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        boolean playerKill = !dead && !isRemoved() && (lastHurtByPlayerTime > 0 || source.getEntity() instanceof Player);
        super.die(source);
        if (level() instanceof ServerLevel server) {
            bossBar.removeAllPlayers();
            if (playerKill && dead && !trialSummoned()) {
                SpiritRingOrbEntity.spawn(server, position().add(0, .75, 0),
                    new RingSlot(ringTier(), years(), speciesKey(), thunderAffinity()));
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (trialSummoned()) return;
        if (!recentlyHit && !(source.getEntity() instanceof Player)) return;
        RingAgeTier tier = ringTier();
        int crystals = switch (tier) {
            case WHITE_10 -> 1;
            case YELLOW_100 -> 2;
            case PURPLE_1K, BLACK_10K, GREEN_GOLD -> 3;
            default -> 4;
        };
        spawnAtLocation(ModItems.BEAST_SOUL_CRYSTAL, crystals);
        if (years() >= 10_000) {
            if ((this instanceof DarkGoldBearEntity || this instanceof GoldenSaintTigerEntity)
                && random.nextFloat() < Math.min(.45f, .18f + .05f * looting)) {
                spawnAtLocation(ModItems.RAW_STAR_MITHRIL);
            } else if ((this instanceof CrimsonWyrmEntity || this instanceof ThreeHeadedMastiffEntity)
                && random.nextFloat() < Math.min(.4f, .12f + .05f * looting)) {
                spawnAtLocation(ModItems.RAW_ASTRAL_TITANIUM);
            } else if ((this instanceof DemonWhiteSharkEntity || this instanceof EvilOrcaKingEntity)
                && random.nextFloat() < Math.min(.45f, .22f + .05f * looting)) {
                spawnAtLocation(ModItems.WHALE_GLUE_MILLENNIUM);
            }
        }
        if (tier.minYears >= 10_000 || (hasEliteLoot() && years() >= 3_000)) {
            if (this instanceof CrimsonWyrmEntity && (years() >= 10_000 || random.nextFloat() < Math.min(.9f, .55f + .1f * looting))) {
                spawnAtLocation(ModItems.DRAGON_SEAL_CRYSTAL);
            }
            spawnAtLocation(ModItems.SOUL_ELIXIR);
        }
        int age = years();
        if (age >= 400) {
            SoulBoneType bone = soulBoneDrop(age);
            float chance = age >= 100_000 ? .45f : age >= 10_000 ? .18f : .06f;
            if (bone != SoulBoneType.NONE && random.nextFloat() < chance) spawnAtLocation(ModItems.soulBone(bone));
        }
    }

    private SoulBoneType soulBoneDrop(int age) {
        if (this instanceof DarkGoldBearEntity && age >= 400) return SoulBoneType.DARK_GOLD_TERROR_CLAWS;
        if (age < 3_000) return SoulBoneType.NONE;
        if (this instanceof ManFacedSpiderEntity && age >= 4_000) return SoulBoneType.EIGHT_SPIDER_LANCES;
        if (this instanceof VerdantKirinEntity || this instanceof DreamIcewormEntity || this instanceof DemonEyeTreeEntity)
            return SoulBoneType.WISDOM_SKULL;
        if (this instanceof FrostRhinoEntity || this instanceof IceJadeScorpionEntity || this instanceof TitanSnowDemonEntity)
            return SoulBoneType.FROST_TORSO;
        if (this instanceof GoldenCrocodileEntity || this instanceof ThousandTonAntEntity) return SoulBoneType.MOUNTAIN_DRAGON_TORSO;
        if (this instanceof TitanApeEntity || this instanceof EarthKingScorpionEntity || this instanceof EvilOrcaKingEntity)
            return SoulBoneType.TITAN_LEFT_ARM;
        if (this instanceof CrimsonWyrmEntity || this instanceof AzureBullPythonEntity || this instanceof ThreeHeadedMastiffEntity)
            return SoulBoneType.DRAGON_RIGHT_ARM;
        if (this instanceof NetherWolfEntity || this instanceof EmeraldFalconEntity || this instanceof BloodBatEntity
            || this instanceof CrestedPhoenixSerpentEntity)
            return SoulBoneType.NETHER_LEFT_LEG;
        if (this instanceof ShadowEvilTigerEntity || this instanceof GoldenSaintTigerEntity)
            return SoulBoneType.SHADOW_RIGHT_LEG;
        return SoulBoneType.NONE;
    }

    public static boolean checkBeastSpawnRules(EntityType<? extends SpiritBeastEntity> type, ServerLevelAccessor level,
                                               MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !Mob.checkMobSpawnRules(type, level, reason, pos, random)) return false;
        if (!isNatural(reason)) return true;
        var biome = level.getBiome(pos);
        if (type == ModEntities.THUNDER_VINE && pos.getY() >= 40 && random.nextBoolean()) return false;
        if (type == ModEntities.CRIMSON_WYRM && !biome.is(Biomes.JAGGED_PEAKS) && !biome.is(Biomes.STONY_PEAKS)
            && !biome.is(Biomes.ERODED_BADLANDS) && !biome.is(Biomes.BADLANDS)
            && !biome.is(Biomes.WOODED_BADLANDS) && !biome.is(Biomes.DESERT) && !biome.is(Biomes.WINDSWEPT_HILLS)
            && !biome.is(Biomes.WINDSWEPT_GRAVELLY_HILLS) && !biome.is(Biomes.WINDSWEPT_SAVANNA)
            && (pos.getY() >= 24 || biome.is(Biomes.DEEP_DARK) || random.nextInt(3) != 0)) return false;
        if (type == ModEntities.MAN_FACED_SPIDER && level.getMaxLocalRawBrightness(pos) > 7) return false;
        if (type == ModEntities.BLOOD_BAT && (level.getMaxLocalRawBrightness(pos) > 7
            || biome.is(Biomes.DEEP_DARK) && !isDeepDarkFringe(level, pos))) return false;
        if (type == ModEntities.SHADOW_EVIL_TIGER && (biome.is(Biomes.DEEP_DARK) && !isDeepDarkFringe(level, pos)
            || level.getMaxLocalRawBrightness(pos) > 7 && random.nextInt(5) != 0)) return false;
        return level instanceof WorldGenRegion || belowLocalBeastCap(level.getLevel(), pos);
    }

    public static boolean checkWaterBeastSpawnRules(EntityType<? extends SpiritBeastEntity> type,
            ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.getFluidState(pos).is(FluidTags.WATER)
            && (!isNatural(reason) || level instanceof WorldGenRegion || belowLocalBeastCap(level.getLevel(), pos));
    }

    public static boolean checkAmphibiousBeastSpawnRules(EntityType<? extends SpiritBeastEntity> type,
            ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        var fluid = level.getFluidState(pos);
        boolean inWater = fluid.is(FluidTags.WATER);
        if (!inWater && !fluid.isEmpty()) return false;
        // NO_RESTRICTIONS lets the predicate select the vanilla placement for the candidate's medium.
        var placement = inWater ? SpawnPlacements.Type.IN_WATER : SpawnPlacements.Type.ON_GROUND;
        if (isNatural(reason) && !NaturalSpawner.isSpawnPositionOk(placement, level, pos, type)) return false;
        return inWater ? checkWaterBeastSpawnRules(type, level, reason, pos, random)
            : checkBeastSpawnRules(type, level, reason, pos, random);
    }

    private static boolean isNatural(MobSpawnType reason) {
        return reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION;
    }

    private static boolean isDeepDarkFringe(ServerLevelAccessor level, BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = pos.relative(direction, 12);
            if ((!(level instanceof WorldGenRegion) || level.hasChunkAt(neighbor)) && !level.getBiome(neighbor).is(Biomes.DEEP_DARK)) return true;
        }
        return !level.getBiome(pos.above(12)).is(Biomes.DEEP_DARK);
    }

    public static boolean belowLocalBeastCap(ServerLevel level, BlockPos pos) {
        if (level == null) return true;
        if (!level.getWorldBorder().isWithinBounds(pos)) return false;
        Vec3 center = Vec3.atCenterOf(pos);
        var localBeasts = level.getEntitiesOfClass(SpiritBeastEntity.class, new AABB(pos).inflate(48),
            beast -> beast.isAlive() && beast.distanceToSqr(center) <= 48 * 48);
        return localBeasts.size() < 10;
    }
}
