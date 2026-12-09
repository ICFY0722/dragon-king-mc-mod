package com.dragonking.entity;

import com.dragonking.ModEffects;
import com.dragonking.ModSounds;
import com.dragonking.combat.SoulStateManager;
import com.dragonking.combat.SoulScaleManager;
import com.dragonking.item.ModItems;
import com.dragonking.story.StoryNpcKind;
import com.dragonking.story.TangWulinStoryManager;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.UUID;

public final class StoryNpcEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> KIND_DATA = SynchedEntityData.defineId(StoryNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TRIAL_HOSTILE = SynchedEntityData.defineId(StoryNpcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> COMPANION_ACTIVE = SynchedEntityData.defineId(StoryNpcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions ICE_SLASH = new DustParticleOptions(new Vector3f(.48f, .92f, 1.0f), 1.35f);
    private static final DustParticleOptions[] SILVER_ELEMENTS = {
        new DustParticleOptions(new Vector3f(.92f, .95f, 1.0f), 1.45f),
        new DustParticleOptions(new Vector3f(.30f, .86f, 1.0f), 1.40f),
        new DustParticleOptions(new Vector3f(1.0f, .46f, .18f), 1.40f),
        new DustParticleOptions(new Vector3f(.78f, .35f, 1.0f), 1.45f)
    };

    private final ServerBossEvent bossBar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE,
        BossEvent.BossBarOverlay.NOTCHED_10);
    private StoryNpcKind kind = StoryNpcKind.TANG_ZIRAN;
    private Vec3 homePos = Vec3.ZERO;
    private UUID trialChallenger;
    private UUID companionOwner;
    private int spellCooldown = 45;
    private int companionHealCooldown = 80;
    private int combatPhase;
    private boolean scaleApplied;

    public StoryNpcEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        bossBar.setVisible(false);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 200.0)
            .add(Attributes.ATTACK_DAMAGE, 9.0)
            .add(Attributes.MOVEMENT_SPEED, 0.30)
            .add(Attributes.ARMOR, 8.0)
            .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(KIND_DATA, 0);
        entityData.define(TRIAL_HOSTILE, false);
        entityData.define(COMPANION_ACTIVE, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true) {
            @Override
            public boolean canUse() {
                return canUseMelee() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return canUseMelee() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0f));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.55) {
            @Override
            public boolean canUse() {
                return !isTrialHostile() && !isCompanionActive() && random.nextInt(90) == 0 && super.canUse();
            }
        });
    }

    public StoryNpcKind npcKind() {
        return level().isClientSide ? StoryNpcKind.byOrdinal(entityData.get(KIND_DATA)) : kind;
    }

    private boolean canUseMelee() {
        return !hasEffect(ModEffects.PARALYSIS) && (isTrialHostile()
            || isCompanionActive() && kind != StoryNpcKind.XU_LIZHI && kind != StoryNpcKind.XU_XIAOYAN);
    }

    public boolean isTrialFor(ServerPlayer player) {
        return isTrialHostile() && player.getUUID().equals(trialChallenger);
    }

    public boolean isTrialHostile() {
        return entityData.get(TRIAL_HOSTILE);
    }

    public boolean isCompanionActive() {
        return entityData.get(COMPANION_ACTIVE);
    }

    public boolean isCompanionOf(Player player) {
        return isCompanionActive() && companionOwner != null && player != null && companionOwner.equals(player.getUUID());
    }

    public boolean supportsCompanion() {
        return switch (kind) {
            case GU_YUE, TEEN_NAER, XIE_XIE, XU_XIAOYAN, YE_XINGLAN, XU_LIZHI, YUANEN_YEHUI, LE_ZHENGYU, A_RUHENG -> true;
            default -> false;
        };
    }

    public void setCompanion(ServerPlayer owner, boolean follow) {
        if (!supportsCompanion() || level().isClientSide) return;
        this.companionOwner = follow && owner != null ? owner.getUUID() : null;
        this.entityData.set(COMPANION_ACTIVE, follow && owner != null);
        setTarget(null);
        if (follow && owner != null) {
            var hpAttr = getAttribute(Attributes.MAX_HEALTH);
            if (hpAttr != null && hpAttr.getBaseValue() < 240.0) hpAttr.setBaseValue(240.0);
            setHealth(getMaxHealth());
            spellCooldown = 25;
            companionHealCooldown = 60;
        }
    }

    public void configureKind(StoryNpcKind npcKind, Vec3 anchorPos) {
        this.kind = npcKind;
        this.homePos = anchorPos;
        this.entityData.set(KIND_DATA, npcKind.ordinal());
        setCustomName(Component.translatable(npcKind.nameKey()).withStyle(style -> style.withColor(npcKind.accentColor)));
        setCustomNameVisible(true);
        applyVisualEquipment();
        if (!level().isClientSide && npcKind.baseScale != 1.0f) {
            SoulScaleManager.applyFixedScale(this, npcKind.baseScale);
            scaleApplied = true;
        }
    }

    private void applyVisualEquipment() {
        ItemStack hand = switch (kind) {
            case WU_CHANGKONG, YE_XINGLAN, ZANG_XIN -> new ItemStack(Items.DIAMOND_SWORD);
            case XIE_XIE -> new ItemStack(Items.GOLDEN_SWORD);
            case QIANGU_DONGFENG -> new ItemStack(Items.BLAZE_ROD);
            case MANG_TIAN, MU_CHEN, MU_XI -> new ItemStack(ModItems.IRON_FORGING_HAMMER);
            case JIANG_WUYUE -> new ItemStack(Items.NETHERITE_AXE);
            case MU_YE, A_RUHENG, DI_TIAN -> ItemStack.EMPTY;
            case LONG_YUXUE -> new ItemStack(ModItems.ZHUGE_CROSSBOW);
            case YUN_MING -> new ItemStack(ModItems.QINGTIAN_SPEAR);
            case TANG_SAN_PROJECTION -> new ItemStack(ModItems.SEA_GOD_TRIDENT);
            case TANG_HAO_AYIN, ZHEN_HUA -> new ItemStack(ModItems.HEAVEN_FORGING_HAMMER);
            case TEEN_NAER, GU_YUENA -> new ItemStack(ModItems.SILVER_DRAGON_SPEAR);
            case DRAGON_SOUL -> new ItemStack(ModItems.DRAGON_SEAL_CRYSTAL);
            case HOLY_GHOST_ENVOY, HALUOSHA, ZHANG_HUANYUN, ABYSSAL_SOVEREIGN, DEMON_EMPRESS -> new ItemStack(Items.NETHERITE_SWORD);
            default -> ItemStack.EMPTY;
        };
        setItemSlot(EquipmentSlot.MAINHAND, hand);
        setDropChance(EquipmentSlot.MAINHAND, 0f);
    }

    public Vec3 homePosition() {
        return homePos;
    }

    @Override
    public boolean shouldBeSaved() {
        return !kind.transientBossOnly && super.shouldBeSaved();
    }

    public void beginTrialCombat(ServerPlayer challenger) {
        if (!kind.supportsTrialCombat || level().isClientSide) return;
        this.companionOwner = null;
        this.entityData.set(COMPANION_ACTIVE, false);
        this.trialChallenger = challenger.getUUID();
        this.entityData.set(TRIAL_HOSTILE, true);
        float maxHp = kind.combatHp > 0 ? kind.combatHp : 180f;
        var healthAttr = getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null) healthAttr.setBaseValue(maxHp);
        setHealth(maxHp);
        setTarget(challenger);
        spellCooldown = 40;
        combatPhase = 0;
        bossBar.setColor(switch (kind) {
            case GU_YUENA, ABYSSAL_SOVEREIGN, DEMON_EMPRESS -> BossEvent.BossBarColor.PURPLE;
            case HOLY_GHOST_ENVOY, HALUOSHA -> BossEvent.BossBarColor.RED;
            case XIE_XIE, YUANEN_YEHUI, MU_YE, QIANGU_DONGFENG, LONG_YUE, JIANG_WUYUE, A_RUHENG, DRAGON_SOUL -> BossEvent.BossBarColor.YELLOW;
            default -> BossEvent.BossBarColor.BLUE;
        });
        bossBar.setName(TargetHealth.bossBarName(getDisplayName(), getHealth(), getMaxHealth()));
        bossBar.setProgress(1f);
        bossBar.setVisible(true);
        bossBar.addPlayer(challenger);
    }

    public void endTrialCombat(boolean healToFull) {
        this.entityData.set(TRIAL_HOSTILE, false);
        this.trialChallenger = null;
        setTarget(null);
        bossBar.setVisible(false);
        bossBar.removeAllPlayers();
        if (healToFull) {
            var healthAttr = getAttribute(Attributes.MAX_HEALTH);
            if (healthAttr != null) healthAttr.setBaseValue(200.0);
            setHealth(getMaxHealth());
        }
        if (homePos.lengthSqr() > 1.0 && distanceToSqr(homePos) > 120.0) {
            teleportTo(homePos.x, homePos.y, homePos.z);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (isTrialHostile()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            TangWulinStoryManager.interactWithNpc(serverPlayer, this);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) {
            return super.hurt(source, amount);
        }
        if (!isTrialHostile()) return false;
        if (source.getEntity() instanceof Player player && trialChallenger != null && !trialChallenger.equals(player.getUUID())) {
            return false;
        }
        boolean damaged = super.hurt(source, amount);
        if (damaged && level() instanceof ServerLevel && getHealth() <= 1.0f) {
            completeTrialVictory();
        }
        return damaged;
    }

    private void completeTrialVictory() {
        ServerPlayer victor = level().getServer() != null && trialChallenger != null
            ? level().getServer().getPlayerList().getPlayer(trialChallenger) : null;
        StoryNpcKind currentKind = this.kind;
        endTrialCombat(true);
        if (currentKind.transientBossOnly && level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.0, getZ(), 6, 0.5, 0.5, 0.5, 0.02);
            if (victor != null) TangWulinStoryManager.onTrialBossVictory(victor, currentKind, this);
            discard();
            return;
        }
        if (victor != null) {
            TangWulinStoryManager.onTrialBossVictory(victor, currentKind, this);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (isTrialHostile() && !level().isClientSide) {
            completeTrialVictory();
            return;
        }
        super.die(source);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!scaleApplied && kind.baseScale != 1.0f) {
            SoulScaleManager.applyFixedScale(this, kind.baseScale);
            scaleApplied = true;
        }
        if (!(level() instanceof ServerLevel serverLevel)) return;
        if (!isTrialHostile()) {
            if (isCompanionActive()) {
                if (!hasEffect(ModEffects.PARALYSIS)) tickCompanionAi(serverLevel);
            } else if (homePos.lengthSqr() > 1.0 && distanceToSqr(homePos) > 42.0 && tickCount % 25 == 0) {
                getNavigation().moveTo(homePos.x, homePos.y, homePos.z, 0.85);
            }
            return;
        }
        ServerPlayer challenger = level().getServer() != null && trialChallenger != null
            ? level().getServer().getPlayerList().getPlayer(trialChallenger) : null;
        if (challenger == null || challenger.isRemoved() || challenger.serverLevel() != serverLevel
            || distanceToSqr(challenger) > 48.0 * 48.0) {
            endTrialCombat(true);
            return;
        }
        if (!challenger.isAlive()) {
            endTrialCombat(true);
            challenger.sendSystemMessage(Component.translatable("story.dragonking.trial_failed",
                Component.translatable(kind.nameKey())));
            return;
        }
        setTarget(challenger);
        bossBar.setProgress(Math.max(0f, getHealth() / Math.max(1f, getMaxHealth())));
        bossBar.setName(TargetHealth.bossBarName(getDisplayName(), getHealth(), getMaxHealth()));
        if (spellCooldown > 0) {
            spellCooldown--;
            return;
        }
        if (!hasEffect(ModEffects.PARALYSIS) && hasLineOfSight(challenger)) castTrialAbility(serverLevel, challenger);
    }

    private void castTrialAbility(ServerLevel serverLevel, ServerPlayer challenger) {
        if (kind == StoryNpcKind.XIE_XIE) {
            spellCooldown = 42;
            Vec3 dash = challenger.position().subtract(position());
            if (dash.horizontalDistanceSqr() > 4.0) {
                Vec3 dir = dash.normalize().scale(0.9);
                setDeltaMovement(dir.x, 0.15, dir.z);
                hurtMarked = true;
            }
            if (distanceToSqr(challenger) <= 16.0) shadowDaggers(serverLevel, challenger, this);
        } else if (kind == StoryNpcKind.WU_CHANGKONG) {
            spellCooldown = 55;
            Vec3 from = getEyePosition();
            Vec3 to = challenger.getBoundingBox().getCenter();
            for (int i = 1; i <= 14; i++) {
                Vec3 p = from.lerp(to, i / 14.0);
                serverLevel.sendParticles(ICE_SLASH, p.x, p.y, p.z, 3, 0.12, 0.12, 0.12, 0.0);
            }
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 1.35f);
            if (distanceToSqr(challenger) <= 15.0 * 15.0) {
                if (challenger.hurt(damageSources().mobAttack(this), 6.0f)) {
                    if (challenger.canFreeze()) {
                        challenger.setTicksFrozen(Math.max(challenger.getTicksFrozen(), challenger.getTicksRequiredToFreeze()));
                    }
                    challenger.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 1), this);
                }
            }
        } else if (kind == StoryNpcKind.YUANEN_YEHUI) {
            spellCooldown = 50;
            yuanenStrike(serverLevel, challenger, this);
        } else if (kind == StoryNpcKind.HOLY_GHOST_ENVOY || kind == StoryNpcKind.HALUOSHA) {
            spellCooldown = kind == StoryNpcKind.HALUOSHA ? 38 : 44;
            Vec3 from = getEyePosition();
            Vec3 to = challenger.getBoundingBox().getCenter();
            DustParticleOptions blood = new DustParticleOptions(new Vector3f(.92f, .10f, .24f), 1.45f);
            for (int i = 1; i <= 14; i++) {
                Vec3 p = from.lerp(to, i / 14.0);
                serverLevel.sendParticles(blood, p.x, p.y, p.z, 3, 0.15, 0.15, 0.15, 0.0);
            }
            playSound(SoundEvents.WITHER_SHOOT, 0.85f, kind == StoryNpcKind.HALUOSHA ? 0.65f : 0.85f);
            if (distanceToSqr(challenger) <= 16.0 * 16.0) {
                challenger.hurt(damageSources().indirectMagic(this, this), kind == StoryNpcKind.HALUOSHA ? 9.2f : 7.5f);
                challenger.addEffect(new MobEffectInstance(MobEffects.WITHER, kind == StoryNpcKind.HALUOSHA ? 90 : 60, 0));
            }
        } else if (kind == StoryNpcKind.YE_XINGLAN) {
            spellCooldown = 44;
            Vec3 from = getEyePosition();
            Vec3 to = challenger.getBoundingBox().getCenter();
            for (int i = 1; i <= 12; i++) {
                Vec3 p = from.lerp(to, i / 12.0);
                serverLevel.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0.0);
            }
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 1.55f);
            if (distanceToSqr(challenger) <= 16.0 * 16.0) challenger.hurt(damageSources().mobAttack(this), 5.2f);
        } else if (kind == StoryNpcKind.MU_YE || kind == StoryNpcKind.LONG_YUE || kind == StoryNpcKind.JIANG_WUYUE
            || kind == StoryNpcKind.A_RUHENG || kind == StoryNpcKind.DRAGON_SOUL) {
            spellCooldown = kind == StoryNpcKind.LONG_YUE ? 42 : 50;
            Vec3 center = position();
            serverLevel.sendParticles(new DustParticleOptions(new Vector3f(1f, .76f, .24f), 1.45f),
                center.x, center.y + 0.8, center.z, 28, 1.8, 0.5, 1.8, 0.0);
            playSound(SoundEvents.ANVIL_LAND, 0.9f, 0.85f);
            if (distanceToSqr(challenger) <= 36.0) {
                float dmg = kind == StoryNpcKind.LONG_YUE ? 8.6f : (kind == StoryNpcKind.DRAGON_SOUL ? 8.2f
                    : (kind == StoryNpcKind.A_RUHENG ? 7.8f : 7.2f));
                challenger.hurt(damageSources().mobAttack(this), dmg);
                Vec3 push = challenger.position().subtract(center).normalize().scale(1.0);
                challenger.push(push.x, 0.36, push.z);
                challenger.hurtMarked = true;
            }
        } else if (kind == StoryNpcKind.TANG_SAN_PROJECTION) {
            spellCooldown = 44;
            Vec3 from = getEyePosition();
            Vec3 to = challenger.getBoundingBox().getCenter();
            DustParticleOptions seaRay = new DustParticleOptions(new Vector3f(.28f, .86f, 1.0f), 1.45f);
            DustParticleOptions goldHalo = new DustParticleOptions(new Vector3f(1.0f, .84f, .30f), 1.35f);
            for (int i = 1; i <= 16; i++) {
                Vec3 p = from.lerp(to, i / 16.0);
                serverLevel.sendParticles(i % 2 == 0 ? goldHalo : seaRay, p.x, p.y, p.z, 3, 0.14, 0.14, 0.14, 0.0);
            }
            playSound(SoundEvents.TRIDENT_THUNDER, 0.75f, 1.15f);
            if (distanceToSqr(challenger) <= 18.0 * 18.0) {
                boolean goldenHaloCast = (++combatPhase & 1) == 1;
                if (challenger.hurt(damageSources().indirectMagic(this, this), goldenHaloCast ? 5.5f : 8.5f)
                    && goldenHaloCast) {
                    challenger.addEffect(new MobEffectInstance(ModEffects.ENTANGLED, 30), this);
                }
            }
        } else if (kind == StoryNpcKind.QIANGU_DONGFENG) {
            spellCooldown = 46;
            if (distanceToSqr(challenger) > 81) return;
            swing(InteractionHand.MAIN_HAND);
            Vec3 from = getEyePosition();
            Vec3 to = challenger.getBoundingBox().getCenter();
            for (int i = 1; i <= 12; i++) {
                Vec3 point = from.lerp(to, i / 12.0);
                serverLevel.sendParticles(ParticleTypes.CRIT, point.x, point.y, point.z, 3, .16, .16, .16, .03);
            }
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, .9f, .75f);
            if (challenger.hurt(damageSources().mobAttack(this), 8.2f)) {
                challenger.knockback(.75, getX() - challenger.getX(), getZ() - challenger.getZ());
            }
        } else if (kind == StoryNpcKind.DI_TIAN) {
            spellCooldown = 38;
            Vec3 from = getEyePosition();
            Vec3 to = challenger.getBoundingBox().getCenter();
            DustParticleOptions ray = new DustParticleOptions(new Vector3f(.22f, .24f, .36f), 1.45f);
            for (int i = 1; i <= 16; i++) {
                Vec3 p = from.lerp(to, i / 16.0);
                serverLevel.sendParticles(ray, p.x, p.y, p.z, 3, 0.14, 0.14, 0.14, 0.0);
            }
            playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.65f, 0.85f);
            if (distanceToSqr(challenger) <= 18.0 * 18.0) {
                challenger.hurt(damageSources().indirectMagic(this, this), 10.5f);
            }
        } else if (kind == StoryNpcKind.ABYSSAL_SOVEREIGN || kind == StoryNpcKind.GU_YUENA || kind == StoryNpcKind.DEMON_EMPRESS) {
            spellCooldown = kind == StoryNpcKind.ABYSSAL_SOVEREIGN ? 38 : 46;
            combatPhase = (combatPhase + 1) % SILVER_ELEMENTS.length;
            DustParticleOptions dust = kind == StoryNpcKind.ABYSSAL_SOVEREIGN || kind == StoryNpcKind.DEMON_EMPRESS
                ? SILVER_ELEMENTS[3] : SILVER_ELEMENTS[combatPhase];
            Vec3 center = getBoundingBox().getCenter();
            for (int a = 0; a < 24; a++) {
                double angle = a * (Math.PI * 2.0 / 24.0);
                serverLevel.sendParticles(dust, center.x + Math.cos(angle) * 4.2, center.y + 0.5,
                    center.z + Math.sin(angle) * 4.2, 2, 0.15, 0.25, 0.15, 0.0);
            }
            serverLevel.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 1.0, center.z, 24, 1.4, 0.9, 1.4, 0.04);
            playSound(ModSounds.GOLDEN_DRAGON_ROAR, 0.9f, kind == StoryNpcKind.ABYSSAL_SOVEREIGN ? 0.72f : 1.15f);
            if (distanceToSqr(challenger) <= 12.0 * 12.0) {
                float damage = kind == StoryNpcKind.ABYSSAL_SOVEREIGN ? 11f : kind == StoryNpcKind.GU_YUENA ? 9.5f : 8.2f;
                if (challenger.hurt(damageSources().indirectMagic(this, this), damage)
                    && kind == StoryNpcKind.ABYSSAL_SOVEREIGN) {
                    challenger.addEffect(new MobEffectInstance(MobEffects.WITHER, 55), this);
                }
                Vec3 push = challenger.position().subtract(position()).normalize().scale(0.85);
                challenger.push(push.x, 0.28, push.z);
                challenger.hurtMarked = true;
            }
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return isTrialHostile();
    }

    @Override
    protected void doPush(Entity entity) {
        if (isTrialHostile()) super.doPush(entity);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("NpcKind", kind.id);
        tag.putDouble("HomeX", homePos.x);
        tag.putDouble("HomeY", homePos.y);
        tag.putDouble("HomeZ", homePos.z);
        if (companionOwner != null) tag.putUUID("CompanionOwner", companionOwner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        StoryNpcKind loaded = StoryNpcKind.byId(tag.getString("NpcKind"));
        Vec3 home = tag.contains("HomeX") ? new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ")) : position();
        configureKind(loaded, home);
        if (tag.hasUUID("CompanionOwner")) {
            companionOwner = tag.getUUID("CompanionOwner");
            entityData.set(COMPANION_ACTIVE, supportsCompanion());
        }
    }

    private void tickCompanionAi(ServerLevel level) {
        ServerPlayer owner = level.getServer() != null && companionOwner != null
            ? level.getServer().getPlayerList().getPlayer(companionOwner) : null;
        if (owner == null || !owner.isAlive() || owner.serverLevel() != level) {
            setTarget(null);
            return;
        }
        double distSq = distanceToSqr(owner);
        if (distSq > 26.0 * 26.0) {
            Vec3 behind = owner.position().subtract(owner.getLookAngle().multiply(1, 0, 1).normalize().scale(2.2));
            teleportTo(behind.x, owner.getY(), behind.z);
            getNavigation().stop();
        }
        if (kind == StoryNpcKind.XU_LIZHI) {
            if (companionHealCooldown > 0) companionHealCooldown--;
            else if (distSq <= 16.0 * 16.0 && (owner.getHealth() < owner.getMaxHealth() - 1f || owner.getFoodData().needsFood())) {
                companionHealCooldown = 100;
                owner.heal(3.0f);
                owner.getFoodData().eat(2, 0.25f);
                level.sendParticles(ParticleTypes.HEART, owner.getX(), owner.getY() + 1.2, owner.getZ(), 5, 0.3, 0.3, 0.3, 0.02);
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.35f);
            }
            setTarget(null);
            if (distSq > 14.0 && tickCount % 10 == 0) getNavigation().moveTo(owner, 1.15);
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !isCompanionTarget(owner, target) || target.distanceToSqr(owner) > 22.0 * 22.0) {
            AABB scan = owner.getBoundingBox().inflate(14.0);
            target = level.getEntitiesOfClass(LivingEntity.class, scan,
                e -> isCompanionTarget(owner, e))
                .stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(owner))).orElse(null);
            setTarget(target);
        }
        if (target != null) {
            if (spellCooldown > 0) spellCooldown--;
            else if (!hasEffect(ModEffects.PARALYSIS)) {
                if (hasLineOfSight(target)) castCompanionAbility(level, target, owner);
                else if (kind == StoryNpcKind.XU_XIAOYAN && tickCount % 10 == 0) getNavigation().moveTo(target, 1.05);
            }
        } else if (distSq > 14.0 && tickCount % 10 == 0) {
            getNavigation().moveTo(owner, 1.15);
        }
    }

    private boolean isCompanionTarget(ServerPlayer owner, LivingEntity target) {
        return target.isAlive() && !owner.isAlliedTo(target)
            && (target instanceof Enemy || target instanceof DarkGoldConstructEntity && kind != StoryNpcKind.XU_XIAOYAN
                || target instanceof StoryNpcEntity npc && npc.isTrialFor(owner));
    }

    private void castCompanionAbility(ServerLevel level, LivingEntity target, ServerPlayer owner) {
        double range = switch (kind) {
            case XU_XIAOYAN, GU_YUE, TEEN_NAER, LE_ZHENGYU -> 12;
            case YUANEN_YEHUI -> 6;
            default -> 4;
        };
        if (distanceToSqr(target) > range * range) {
            if (kind == StoryNpcKind.XU_XIAOYAN && tickCount % 10 == 0) getNavigation().moveTo(target, 1.05);
            return;
        }
        spellCooldown = 48;
        Vec3 to = target.getBoundingBox().getCenter();
        switch (kind) {
            case GU_YUE, TEEN_NAER -> {
                combatPhase = (combatPhase + 1) % SILVER_ELEMENTS.length;
                Vec3 from = getEyePosition();
                for (int i = 1; i <= 10; i++) {
                    Vec3 p = from.lerp(to, i / 10.0);
                    level.sendParticles(SILVER_ELEMENTS[combatPhase], p.x, p.y, p.z, 2, .1, .1, .1, 0);
                }
                target.hurt(damageSources().indirectMagic(this, owner), 6.0f);
                playSound(SoundEvents.TRIDENT_THUNDER, .55f, 1.45f);
            }
            case XU_XIAOYAN -> {
                boolean stars = level.dimensionType().hasSkyLight() && !level.dimensionType().hasFixedTime()
                    && level.isNight() && !level.isRaining() && level.canSeeSky(blockPosition());
                spellCooldown = 75;
                int duration = stars ? 35 : 55;
                if (target instanceof StoryNpcEntity) duration /= 2;
                var control = new MobEffectInstance(stars ? ModEffects.PARALYSIS : MobEffects.MOVEMENT_SLOWDOWN, duration, stars ? 0 : 1);
                if (target.addEffect(control, owner)) {
                    if (stars) SoulStateManager.suppressActions(target);
                    if (target.canFreeze()) {
                        int frost = target.getTicksRequiredToFreeze();
                        target.setTicksFrozen(Math.max(target.getTicksFrozen(), stars ? frost : frost / 2));
                    }
                }
                level.sendParticles(stars ? ParticleTypes.END_ROD : ICE_SLASH, to.x, to.y, to.z, 16, .4, .5, .4, .02);
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, .8f, 1.3f);
            }
            case XIE_XIE -> shadowDaggers(level, target, owner);
            case YUANEN_YEHUI -> yuanenStrike(level, target, owner);
            case LE_ZHENGYU -> {
                boolean unholy = target.getMobType() == MobType.UNDEAD || target instanceof EvilSoulMasterEntity
                    || target instanceof AbyssalFiendEntity;
                level.sendParticles(ParticleTypes.END_ROD, to.x, to.y, to.z, 14, .35, .55, .35, .08);
                if (target.hurt(damageSources().indirectMagic(this, owner), unholy ? 8f : 5f) && unholy) {
                    target.setSecondsOnFire(3);
                }
                playSound(SoundEvents.BLAZE_SHOOT, .65f, 1.45f);
            }
            default -> {
                level.sendParticles(ParticleTypes.CRIT, to.x, to.y, to.z, 10, .25, .25, .25, .04);
                target.hurt(damageSources().indirectMagic(this, owner), 5.5f);
                playSound(SoundEvents.PLAYER_ATTACK_SWEEP, .8f, 1.35f);
            }
        }
    }

    private void shadowDaggers(ServerLevel level, LivingEntity target, LivingEntity credit) {
        Vec3 to = target.getBoundingBox().getCenter();
        Vec3 approach = to.subtract(position()).multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(-approach.z, 0, approach.x);
        for (int i = 0; i < 8; i++) {
            Vec3 p = to.subtract(approach.scale((8 - i) * .25));
            level.sendParticles(ParticleTypes.CRIT, p.x + side.x, p.y, p.z + side.z, 2, .12, .16, .12, .02);
            level.sendParticles(ParticleTypes.SMOKE, p.x - side.x, p.y, p.z - side.z, 2, .12, .16, .12, .02);
        }
        target.hurt(damageSources().indirectMagic(this, credit), 5f);
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, .9f, 1.55f);
    }

    private void yuanenStrike(ServerLevel level, LivingEntity target, LivingEntity credit) {
        boolean fallenAngel = (++combatPhase & 1) == 0;
        if (distanceToSqr(target) > (fallenAngel ? 64 : 36)) return;
        Vec3 at = fallenAngel ? target.getBoundingBox().getCenter() : position().add(0, .6, 0);
        level.sendParticles(fallenAngel ? SILVER_ELEMENTS[5] : SILVER_ELEMENTS[3],
            at.x, at.y, at.z, 26, 1.2, .45, 1.2, 0);
        playSound(fallenAngel ? SoundEvents.WITHER_SHOOT : SoundEvents.IRON_GOLEM_ATTACK, .9f, .8f);
        if (!target.hurt(damageSources().indirectMagic(this, credit), 6.8f)) return;
        if (fallenAngel) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 55), credit);
        } else {
            Vec3 push = target.position().subtract(position()).normalize().scale(.95);
            target.push(push.x, .35, push.z);
            target.hurtMarked = true;
        }
    }
}
