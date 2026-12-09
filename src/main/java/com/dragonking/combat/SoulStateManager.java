package com.dragonking.combat;

import com.dragonking.ModEffects;
import com.dragonking.DragonKingMod;
import com.dragonking.ModSounds;
import com.dragonking.combat.PlayerSoulState.Cast;
import com.dragonking.combat.SoulSkillRegistry.Combat;
import com.dragonking.combat.SoulSkillRegistry.Resource;
import com.dragonking.combat.SoulSkillRegistry.Skill;
import com.dragonking.combat.SoulSkillRegistry.System;
import com.dragonking.entity.AbyssalFiendEntity;
import com.dragonking.entity.BlueSilverSpikeEntity;
import com.dragonking.entity.BreachHostileEntity;
import com.dragonking.entity.DarkGoldConstructEntity;
import com.dragonking.entity.ModEntities;
import com.dragonking.entity.SpiritRingOrbEntity;
import com.dragonking.entity.SpiritSoulEntity;
import com.dragonking.entity.TargetHealth;
import com.dragonking.entity.beast.SpiritBeastEcologySpawner;
import com.dragonking.entity.beast.SpiritBeastEntity;
import com.dragonking.forge.BlacksmithRank;
import com.dragonking.item.ModItems;
import com.dragonking.story.StoryNpcKind;
import com.dragonking.story.TangWulinStoryManager;
import com.dragonking.item.BattleArmorHelper;
import com.dragonking.item.BattleArmorItem;
import com.dragonking.item.CanonSpearItem;
import com.dragonking.item.ForgingHammerItem;
import com.dragonking.item.GoldenDragonSpearItem;
import com.dragonking.item.SeaGodTridentItem;
import com.dragonking.item.TangHiddenWeaponItem;
import com.dragonking.entity.StoryNpcEntity;
import net.minecraft.world.entity.EquipmentSlot;
import com.dragonking.network.ModNetworking;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class SoulStateManager {
    private static final ResourceKey<DamageType> HAMMER_SHOCK = ResourceKey.create(Registries.DAMAGE_TYPE,
        DragonKingMod.id("hammer_shock"));
    private static final int TANG_DAMAGE_COLOR = 0xb66eff;
    private static final int HAMMER_DAMAGE_COLOR = 0xffae42;

    public interface Holder {
        PlayerSoulState dragonking$soulState();
    }

    public static PlayerSoulState state(ServerPlayer player) {
        return ((Holder) player).dragonking$soulState();
    }

    public static boolean absorbEvilCore(ServerPlayer player, InteractionHand hand) {
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected()
            || !player.getItemInHand(hand).is(ModItems.EVIL_SOUL_CORE)) return false;
        ItemStack otherHand = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        boolean purified = otherHand.is(ModItems.GOLDEN_DRAGON_SPEAR);
        if (purified) {
            PlayerSoulState state = state(player);
            GoldenDragonSpearItem.addDevour(otherHand, 10);
            state.bloodlinePower = Math.min(state.bloodlineCapacity(), state.bloodlinePower + 6f);
            SoulProgression.awardCultivation(player, 0, 0, 8);
        } else {
            player.addEffect(new MobEffectInstance(MobEffects.WITHER, 80));
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120));
            SoulProgression.awardCultivation(player, 0, 0, 2);
        }
        player.displayClientMessage(Component.translatable(purified
            ? "item.dragonking.evil_soul_core.purified" : "item.dragonking.evil_soul_core.absorbed"), true);
        return true;
    }

    public static void restoreFromFood(ServerPlayer player, float soul, float bloodline, int spirit) {
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected()) return;
        PlayerSoulState state = state(player);
        state.soulPower = Math.min(state.soulCapacity(), state.soulPower + Math.max(0f, soul));
        state.bloodlinePower = Math.min(state.bloodlineCapacity(), state.bloodlinePower + Math.max(0f, bloodline));
        if (spirit > 0) SoulProgression.addSpiritPower(state, spirit);
        TangWulinStoryManager.onFoodConsumed(player);
        ModNetworking.sendState(player);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            AscensionPlatformManager.tick(server);
            AbyssalBreachManager.tick(server);
            SpiritBeastEcologySpawner.tick(server);
            server.getPlayerList().getPlayers().forEach(SoulStateManager::tick);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            AscensionPlatformManager.clearAll();
            AbyssalBreachManager.clearAll();
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.player;
            PlayerSoulState state = state(player);
            SoulProgression.syncBattleArmor(player, state);
            validateMecha(player, state);
            syncAttributes(player);
            ModItems.unlockRecipes(player);
            if (!state.welcomeSent) {
                state.welcomeSent = true;
                player.sendSystemMessage(Component.translatable("progression.dragonking.welcome",
                    Component.keybind("key.dragonking.meditate"), Component.keybind("key.dragonking.panel")));
            }
            refreshSpirit(player, state);
            TangWulinStoryManager.onPlayerJoin(player);
            SoulProgression.sync(player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer player = handler.player;
            AscensionPlatformManager.abandon(player);
            AbyssalBreachManager.abandon(player);
            state(player).clearDragonGod();
            SoulScaleManager.resetImmediate(player);
            RingAbsorption.cancel(player, state(player), false);
            removeSpirit(player, player.serverLevel());
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player && AscensionPlatformManager.interceptFatalDamage(player, amount)) return false;
            if (amount > 0 && source.getEntity() instanceof LivingEntity attacker) {
                if (attacker instanceof ServerPlayer player && !(source.getDirectEntity() instanceof SpiritSoulEntity)) {
                    rememberSpiritTarget(player, entity);
                }
                if (entity instanceof ServerPlayer player) rememberSpiritTarget(player, attacker);
            }
            return true;
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer player) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
            PlayerSoulState state = state(player);
            if (state.resonantSetWord(player) < 4 || state.armorSaveCooldown() > 0) return true;
            state.setArmorSaveCooldown(PlayerSoulState.ARMOR_SAVE_COOLDOWN_TICKS);
            player.setHealth(Math.min(player.getMaxHealth(), 8f));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 2));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1));
            dust(player.serverLevel(), player.position().add(0, 1, 0), 0xffd25a, 1.35f, 36, .85);
            player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SPIRIT_FORGE_SWEET,
                SoundSource.PLAYERS, 1f, 1.35f);
            String custom = state.effectiveCustomName(player);
            Component armorTitle = BattleArmorHelper.setName(4, custom);
            player.displayClientMessage(Component.translatable("armor.dragonking.word4_guard", armorTitle), true);
            return false;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damage) -> {
            if (entity instanceof ServerPlayer player) {
                AscensionPlatformManager.abandon(player);
                AbyssalBreachManager.abandon(player);
                PlayerSoulState state = state(player);
                boolean dragonGodActive = state.dragonGodTicks() > 0;
                state.clearDragonGod();
                state.sealTribulationTicks = 0;
                state.clearTangEffects();
                SoulScaleManager.resetImmediate(player);
                RingAbsorption.cancel(player, state, false);
                removeSpirit(player, player.serverLevel());
                if (dragonGodActive) SoulProgression.sync(player);
            }
            AbyssalBreachManager.onInvaderDeath(entity);
            if (damage.getEntity() instanceof ServerPlayer killer) TangWulinStoryManager.onEnemyKilled(killer, entity);
            if (AscensionPlatformManager.onBeastKilled(entity)) return;
            if (damage.getEntity() instanceof ServerPlayer player) SoulProgression.awardKillXp(player, entity);
            else if ((entity instanceof SpiritBeastEntity || entity instanceof BreachHostileEntity)
                && entity.getKillCredit() instanceof ServerPlayer player) SoulProgression.awardKillXp(player, entity);
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (player instanceof ServerPlayer serverPlayer) interruptMeditation(serverPlayer);
            return InteractionResult.PASS;
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            AscensionPlatformManager.stop(player, false);
            AbyssalBreachManager.abandon(player);
            state(player).clearDragonGod();
            SoulScaleManager.resetImmediate(player);
            removeSpirit(player, origin);
            RingAbsorption.cancel(player, state(player), false);
            SoulProgression.stopMeditation(state(player));
            state(player).sealTribulationTicks = 0;
            state(player).armorJumpUntil = Long.MIN_VALUE;
            state(player).setHammerStacks(0);
            state(player).setHammerWindowUntil(Long.MIN_VALUE);
            state(player).goldenDomainTicks = state(player).natureTicks = 0;
            SoulProgression.syncBattleArmor(player, state(player));
            refreshSpirit(player, state(player));
            TangWulinStoryManager.ensureZoneNpcs(destination, player.blockPosition());
            SoulScaleManager.syncPlayer(player, state(player));
            ModNetworking.sendStoryState(player);
            SoulProgression.sync(player);
        });
        EntityTrackingEvents.START_TRACKING.register((entity, observer) -> {
            if (entity instanceof ServerPlayer caster) ModNetworking.sendVisual(observer, caster);
        });
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            removeSpirit(oldPlayer, oldPlayer.serverLevel());
            CompoundTag stored = new CompoundTag();
            state(oldPlayer).write(stored);
            state(newPlayer).read(stored);
            RingAbsorption.cancel(oldPlayer, state(oldPlayer), false);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (!alive) SoulScaleManager.resetImmediate(newPlayer);
            SoulScaleManager.syncPlayer(newPlayer, state(newPlayer));
            SoulProgression.syncBattleArmor(newPlayer, state(newPlayer));
            syncAttributes(newPlayer);
            if (alive) newPlayer.setHealth(Math.min(newPlayer.getMaxHealth(), oldPlayer.getHealth()));
            refreshSpirit(newPlayer, state(newPlayer));
            ModNetworking.sendStoryState(newPlayer);
            SoulProgression.sync(newPlayer);
        });
    }

    public static boolean summonSpirit(ServerPlayer player, SpiritSoulKind requested) {
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected()) return false;
        PlayerSoulState state = state(player);
        if (!requested.unlocked(state)) {
            player.displayClientMessage(Component.translatable("command.dragonking.spirit_locked",
                Component.translatable(requested.translationKey())), true);
            return false;
        }
        if (requested != state.summonedSpirit) {
            discardSpirit(player, player.serverLevel(), state);
            state.summonedSpirit = requested;
        }
        refreshSpirit(player, state);
        ModNetworking.sendState(player);
        String message = requested == SpiritSoulKind.NONE ? "command.dragonking.spirit_dismissed"
            : "command.dragonking.spirit_summoned";
        player.displayClientMessage(Component.translatable(message, Component.translatable(requested.translationKey())), true);
        return true;
    }

    public static boolean cycleSpirit(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected()) return false;
        PlayerSoulState state = state(player);
        SpiritSoulKind next = state.summonedSpirit.nextUnlocked(state);
        if (state.summonedSpirit == SpiritSoulKind.NONE && next == SpiritSoulKind.NONE) {
            player.displayClientMessage(Component.translatable("command.dragonking.spirit_unavailable"), true);
            return false;
        }
        return summonSpirit(player, next);
    }

    public static boolean contractSpirit(ServerPlayer player, SpiritSoulKind kind) {
        if (kind == SpiritSoulKind.NONE || !player.isAlive() || player.isSpectator() || player.hasDisconnected()) return false;
        PlayerSoulState state = state(player);
        if (kind.contracted(state.spiritContractMask)
            || !kind.eligibleForManualContract(state.trainingMode, state.rank, state.spiritPower, state.rings)) return false;
        if (!player.isCreative() && !state.trainingMode) {
            var inventory = player.getInventory();
            int cost = kind.crystalCost();
            if (inventory.countItem(ModItems.BEAST_SOUL_CRYSTAL) < cost) {
                player.displayClientMessage(Component.translatable("progression.dragonking.contract.crystals", cost), true);
                return false;
            }
            int remaining = cost;
            for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.is(ModItems.BEAST_SOUL_CRYSTAL)) {
                    int take = Math.min(remaining, stack.getCount());
                    inventory.removeItem(slot, take);
                    remaining -= take;
                }
            }
            inventory.setChanged();
        }
        state.spiritContractMask |= kind.bit();
        SoulProgression.addSpiritPower(state, 30);
        if (state.summonedSpirit != kind) discardSpirit(player, player.serverLevel(), state);
        state.summonedSpirit = kind;
        refreshSpirit(player, state);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE,
            SoundSource.PLAYERS, .9f, 1f);
        SoulProgression.sync(player);
        player.displayClientMessage(Component.translatable("progression.dragonking.contract.bound",
            Component.translatable(kind.translationKey())), true);
        return true;
    }

    public static void grantWellSpiritContract(ServerPlayer player) {
        PlayerSoulState state = state(player);
        SpiritSoulKind kind = SpiritSoulKind.QILUO_TULIP;
        if (kind.contracted(state.spiritContractMask)) return;
        state.spiritContractMask |= kind.bit();
        player.displayClientMessage(Component.translatable("story.dragonking.ch9.qiluo_contract"), true);
    }

    private static void refreshSpirit(ServerPlayer player, PlayerSoulState state) {
        ServerLevel level = player.serverLevel();
        if (!state.summonedSpirit.unlocked(state)) {
            state.summonedSpirit = SpiritSoulKind.NONE;
            discardSpirit(player, level, state);
            ModNetworking.sendState(player);
        }
        if (state.summonedSpirit == SpiritSoulKind.NONE) return;
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected()) {
            if (state.activeSpirit != null) removeSpirit(player, level);
            return;
        }
        SpiritSoulEntity current = activeSpirit(player, level, state.activeSpirit);
        if (current != null && current.kind() == state.summonedSpirit) {
            current.rejoinIfDistant(player);
            return;
        }
        discardSpirit(player, level, state);
        SpiritSoulEntity spirit = ModEntities.SPIRIT_SOUL.create(level);
        if (spirit == null) return;
        spirit.bind(player, state.summonedSpirit);
        if (level.addFreshEntity(spirit)) state.activeSpirit = spirit.getUUID();
    }

    private static SpiritSoulEntity activeSpirit(ServerPlayer player, ServerLevel level, UUID id) {
        return id != null && level.getEntity(id) instanceof SpiritSoulEntity spirit && spirit.ownedBy(player) ? spirit : null;
    }

    private static void discardSpirit(ServerPlayer player, ServerLevel level, PlayerSoulState state) {
        Entity spirit = activeSpirit(player, level, state.activeSpirit);
        if (spirit != null) spirit.discard();
        state.activeSpirit = null;
    }

    private static void removeSpirit(ServerPlayer player, ServerLevel level) {
        PlayerSoulState state = state(player);
        discardSpirit(player, level, state);
        state.spiritCombatTarget = null;
    }

    private static void rememberSpiritTarget(ServerPlayer player, LivingEntity target) {
        if (player.isSpectator() || !canHit(player, target) || allied(player, target)) return;
        if (target instanceof ServerPlayer other && other.isCreative()) return;
        PlayerSoulState state = state(player);
        state.spiritCombatTarget = target.getUUID();
        state.spiritCombatUntil = player.serverLevel().getGameTime() + 100;
    }

    public static LivingEntity spiritTarget(ServerPlayer player, SpiritSoulKind kind, int range) {
        PlayerSoulState state = state(player);
        ServerLevel level = player.serverLevel();
        if (state.spiritCombatTarget != null && level.getGameTime() < state.spiritCombatUntil
            && level.getEntity(state.spiritCombatTarget) instanceof LivingEntity target
            && canHit(player, target) && !allied(player, target) && player.distanceToSqr(target) <= range * range
            && player.hasLineOfSight(target) && !(target instanceof ServerPlayer other && other.isCreative())
            && (kind != SpiritSoulKind.THUNDER_VINE_SOUL || !isThunderImmune(target))) return target;
        if (kind == SpiritSoulKind.JIN_YU) return null;
        LivingEntity closest = null;
        double distance = range * range;
        for (LivingEntity enemy : enemies(player, player.position(), range)) {
            if (kind == SpiritSoulKind.THUNDER_VINE_SOUL && isThunderImmune(enemy)) continue;
            if (!(enemy instanceof Mob mob) || (mob.getTarget() != player
                && (kind != SpiritSoulKind.THUNDER_VINE_SOUL || !(enemy instanceof Enemy)))) continue;
            double candidateDistance = player.distanceToSqr(enemy);
            if (candidateDistance <= distance) {
                closest = enemy;
                distance = candidateDistance;
            }
        }
        return closest;
    }

    public static List<LivingEntity> spiritAllies(ServerPlayer owner, int range) {
        return allies(owner, owner.position(), range);
    }

    public static void restoreSpiritPower(ServerPlayer owner) {
        PlayerSoulState state = state(owner);
        state.soulPower = Math.min(state.soulCapacity(), state.soulPower + .5f);
    }

    public static void select(ServerPlayer player, System system, int slot) {
        if (slot < 0 || slot > 8) return;
        PlayerSoulState state = state(player);
        if (state.activeSystem == system && state.selectedSlot == slot) return;
        state.activeSystem = system;
        state.selectedSlot = slot;
        ModNetworking.sendState(player);
        ModNetworking.broadcastVisual(player);
    }

    public static void setTraining(ServerPlayer player, boolean enabled) {
        PlayerSoulState state = state(player);
        state.trainingMode = enabled;
        if (enabled) state.soulPower = state.bloodlinePower = PlayerSoulState.CAPACITY;
        SoulProgression.refresh(player, state);
        player.displayClientMessage(Component.translatable(enabled ? "command.dragonking.training_on" : "command.dragonking.training_off"), true);
    }

    public static boolean reset(ServerPlayer player, boolean trainingOnly) {
        PlayerSoulState state = state(player);
        if (player.isSpectator() || (!state.trainingMode && (trainingOnly || !player.hasPermissions(2)))) {
            player.displayClientMessage(Component.translatable("command.dragonking.reset_requires_training"), true);
            return false;
        }
        RingAbsorption.cancel(player, state, false);
        SoulProgression.stopMeditation(state);
        removeTangPotion(player, MobEffects.NIGHT_VISION, 200, 0);
        removeTangPotion(player, MobEffects.MOVEMENT_SPEED, 60, 1);
        state.reset();
        SoulProgression.syncAttributes(player);
        SoulScaleManager.resetImmediate(player);
        for (DarkGoldConstructEntity construct : player.serverLevel().getEntitiesOfClass(DarkGoldConstructEntity.class,
            player.getBoundingBox().inflate(24), LivingEntity::isAlive)) {
            construct.setHealth(construct.getMaxHealth());
            construct.removeEffect(ModEffects.ENTANGLED);
            construct.removeEffect(ModEffects.PARALYSIS);
            construct.removeEffect(ModEffects.DRAGON_REND);
        }
        ModNetworking.sendState(player);
        ModNetworking.broadcastVisual(player);
        player.displayClientMessage(Component.translatable("command.dragonking.reset"), true);
        return true;
    }

    public static final int ABSORPTION_TICKS = RingAbsorption.DURATION;

    public static void syncAttributes(ServerPlayer player) { SoulProgression.syncAttributes(player); }

    public static boolean fuseBone(ServerPlayer player, SoulBoneType type) {
        PlayerSoulState state = state(player);
        SoulBoneType previous = state.bone(type.slot);
        if (previous == type) return false;
        state.setBone(type.slot, type);
        if (previous != SoulBoneType.NONE) {
            giveOrDrop(player, new ItemStack(ModItems.soulBone(previous)));
        }
        SoulProgression.bonesChanged(player, state);
        player.displayClientMessage(Component.translatable("soul_bone.dragonking.fused", Component.translatable(type.key)), true);
        var level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, .8f);
        Vec3 center = player.position().add(0, .9, 0);
        dust(level, center, type.coreColor, 1.2f, 18, .35);
        dust(level, center, type.accentColor, .85f, 12, .5);
        return true;
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (player.getInventory().getFreeSlot() >= 0) {
            player.getInventory().placeItemBackInInventory(stack);
        } else {
            var drop = player.spawnAtLocation(stack);
            if (drop != null) drop.setTarget(player.getUUID());
        }
    }

    public static boolean unequipBone(ServerPlayer player, SoulBoneSlot slot) {
        if (slot == null || !player.isAlive() || player.isSpectator() || player.hasDisconnected()) return false;
        PlayerSoulState state = state(player);
        SoulBoneType current = state.bone(slot);
        if (current == SoulBoneType.NONE) return false;

        state.setBone(slot, SoulBoneType.NONE);
        Item boneItem = ModItems.soulBone(current);
        if (boneItem != null && boneItem != Items.AIR) giveOrDrop(player, new ItemStack(boneItem));
        SoulProgression.bonesChanged(player, state);
        player.displayClientMessage(Component.translatable("soul_bone.dragonking.unequipped", Component.translatable(current.key)), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .85f, .65f);
        return true;
    }

    public static void clearBones(ServerPlayer player) {
        PlayerSoulState state = state(player);
        for (SoulBoneSlot slot : SoulBoneSlot.values()) state.setBone(slot, SoulBoneType.NONE);
        SoulProgression.bonesChanged(player, state);
    }

    public static void grantBloodline(ServerPlayer player, float amount) {
        PlayerSoulState state = state(player);
        state.bloodlinePower = Math.min(state.bloodlineCapacity(), state.bloodlinePower + amount);
        ModNetworking.sendState(player);
    }

    public static boolean consumeSealSuppressor(ServerPlayer player, int whaleGlueAgeBonus, int stabilizerCharges,
                                                int spiritBonus, int xpBonus, boolean clearDebuffs) {
        if (!player.isAlive() || player.isSpectator()) return false;
        PlayerSoulState state = state(player);
        if (whaleGlueAgeBonus > 0) state.addWhaleGlueBonus(whaleGlueAgeBonus);
        if (stabilizerCharges > 0) state.addSealStabilizers(stabilizerCharges);
        if (spiritBonus > 0) SoulProgression.addSpiritPower(state, spiritBonus);
        state.bloodlinePower = Math.min(state.bloodlineCapacity(), state.bloodlinePower + 35f);
        if (clearDebuffs) {
            player.removeEffect(ModEffects.DRAGON_REND);
            player.removeEffect(MobEffects.WITHER);
            player.clearFire();
        }
        if (state.bloodlineBerserkTicks() > 0) {
            state.clearBerserk();
            player.displayClientMessage(Component.translatable("progression.dragonking.berserk_calmed"), false);
        }
        if (xpBonus > 0) SoulProgression.awardXp(player, xpBonus);
        dust(player.serverLevel(), player.position().add(0, 1, 0), clearDebuffs ? 0x6cebff : 0xffca66, 1.15f, 24, .65);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, .8f, 1.2f);
        player.displayClientMessage(Component.translatable("progression.dragonking.suppressor_used",
            state.sealStabilizerCharges(), state.whaleGlueBonus()), true);
        com.dragonking.story.TangWulinStoryManager.onSealSuppressorConsumed(player, clearDebuffs);
        ModNetworking.sendState(player);
        return true;
    }

    public static boolean castTridentWave(ServerPlayer player, InteractionHand hand, ItemStack trident) {
        return castTridentStance(player, hand, trident, 0);
    }

    public static boolean hasTwinArtifacts(ServerPlayer player) {
        return (player.getMainHandItem().is(ModItems.SEA_GOD_TRIDENT) && player.getOffhandItem().is(ModItems.GOLDEN_DRAGON_SPEAR))
            || (player.getMainHandItem().is(ModItems.GOLDEN_DRAGON_SPEAR) && player.getOffhandItem().is(ModItems.SEA_GOD_TRIDENT));
    }

    public static void onBigAppetiteMeal(ServerPlayer player, PlayerSoulState state) {
        if (!player.isAlive() || player.isSpectator()) return;
        float prevBlood = state.bloodlinePower;
        state.bloodlinePower = Math.min(state.bloodlineCapacity(), state.bloodlinePower + 6.5f);
        state.soulPower = Math.min(state.soulCapacity(), state.soulPower + 2.5f);
        player.heal(1.0f);
        if (state.bloodlineBerserkTicks() > 0) state.bloodlineBerserkTicks = Math.max(0, state.bloodlineBerserkTicks - 12);
        if (prevBlood < state.bloodlineCapacity() * 0.45f) {
            player.displayClientMessage(Component.translatable("progression.dragonking.big_appetite_meal"), true);
        }
        ModNetworking.sendState(player);
    }

    public static boolean castTridentStance(ServerPlayer player, InteractionHand hand, ItemStack trident, int stance) {
        if (!trident.is(ModItems.SEA_GOD_TRIDENT) || !canUseCombatItem(player, hand, trident)
            || stance < 0 || stance >= SeaGodTridentItem.STANCE_COUNT) return false;
        PlayerSoulState state = state(player);
        int trial = state.story().tridentTrial();
        int requiredTrial = switch (stance) {
            case 1 -> 3;
            case 2 -> 6;
            case 3 -> 9;
            default -> 0;
        };
        boolean inStory = state.story().active();
        if (!state.trainingMode) {
            if (inStory && trial < requiredTrial) {
                player.displayClientMessage(Component.translatable("item.dragonking.sea_god_trident.need_trial", requiredTrial, trial), true);
                return false;
            }
            if (!inStory && !canWieldDivineArtifact(player, state)) {
                player.displayClientMessage(Component.translatable("item.dragonking.sea_god_trident.need_rank"), true);
                return false;
            }
        }
        boolean twin = hasTwinArtifacts(player);
        float trialPenalty = !state.trainingMode && state.story().active() && trial < 9 ? 10f : 0f;
        float cost = ((switch (stance) {
            case 1 -> 26f;
            case 2 -> 32f;
            case 3 -> 45f;
            default -> 22f;
        }) + trialPenalty) * (twin ? 0.65f : 1.0f);
        if (!state.trainingMode && state.soulPower < cost) {
            player.displayClientMessage(Component.translatable("combat.dragonking.resource"), true);
            return false;
        }
        if (!state.trainingMode) state.soulPower -= cost;
        player.getCooldowns().addCooldown(trident.getItem(), stance == 3 ? 90 : stance == 2 ? 75 : 65);
        interruptMeditation(player);
        player.swing(hand, true);
        float twinAmp = twin ? 1.25f : 1.0f;
        boolean hitEnemy = false;

        Vec3 forward = player.getLookAngle().normalize();
        Vec3 origin = player.getEyePosition();
        ServerLevel level = player.serverLevel();
        DamageSource source = player.damageSources().indirectMagic(player, player);

        switch (stance) {
            case 1 -> {
                // Stance 2: 千载空悠 (A Thousand Years Empty) - Wide crescent sweep + heavy slow
                float dmg = (21f + state.bloodlineSeals() * 0.75f + state.rank * 0.14f) * twinAmp;
                Vec3 flat = new Vec3(forward.x, 0, forward.z).normalize();
                for (LivingEntity target : enemies(player, player.position().add(flat.scale(4.5)), 9)) {
                    Vec3 dir = target.position().subtract(player.position());
                    if (!isArtifactEnemy(player, target) || !player.hasLineOfSight(target)
                        || (dir.horizontalDistanceSqr() > 0.1 && dir.multiply(1, 0, 1).normalize().dot(flat) < -0.25)) continue;
                    if (hurtWithArtifact(player, target, source, dmg, 0x73e8ff)) {
                        hitEnemy = true;
                        effect(player, target, MobEffects.MOVEMENT_SLOWDOWN, 90, 2);
                        effect(player, target, ModEffects.DRAGON_REND, 60, 0);
                        knockAway(target, player.position(), -1.1);
                    }
                }
                for (int i = -6; i <= 6; i++) {
                    double yawRad = Math.toRadians(player.getYRot() + 90 + i * 14);
                    Vec3 p = player.position().add(Math.cos(yawRad) * 4.5, 1.0, Math.sin(yawRad) * 4.5);
                    dust(level, p, i % 2 == 0 ? 0xffd257 : 0x5ce8ff, 1.25f, 3, .12);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2, SoundSource.PLAYERS, .95f, 1.0f);
            }
            case 2 -> {
                // Stance 3: 一去不返 (Point of No Return) - 24-block piercing golden beam
                float dmg = (27f + state.bloodlineSeals() * 0.85f + state.rank * 0.16f) * twinAmp;
                Vec3 end = clipTangRay(player, origin, forward, 24);
                for (LivingEntity target : weaponRayTargets(player, origin, end, 1.45)) {
                    if (isArtifactEnemy(player, target) && hurtWithArtifact(player, target, source, dmg, 0xffe46b)) {
                        hitEnemy = true;
                        effect(player, target, ModEffects.DRAGON_REND, 80, 1);
                    }
                }
                for (int i = 0; i <= 28; i++) {
                    Vec3 p = origin.lerp(end, i / 28.0);
                    dust(level, p, i % 3 == 0 ? 0xffffff : 0xffcd46, 1.3f, 2, .08);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 1.0f, 1.45f);
            }
            case 3 -> {
                // Stance 13: 身戟合一 (Body-Trident Unity) - Dash meteor strike + AoE explosion
                float dmg = (34f + state.bloodlineSeals() * 0.95f + state.rank * 0.18f) * twinAmp;
                Vec3 flat = new Vec3(forward.x, 0, forward.z).normalize();
                player.setDeltaMovement(flat.scale(1.45).add(0, 0.35, 0));
                player.hurtMarked = player.hasImpulse = true;
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 2, false, false, true));
                Vec3 center = clipTangRay(player, origin, flat, 3.0).subtract(0, player.getEyeHeight(), 0);
                for (LivingEntity target : enemies(player, center, 8)) {
                    if (isArtifactEnemy(player, target) && player.hasLineOfSight(target)
                        && hurtWithArtifact(player, target, source, dmg, 0xffdf59)) {
                        hitEnemy = true;
                        effect(player, target, ModEffects.PARALYSIS, 80, 1);
                        effect(player, target, ModEffects.DRAGON_REND, 90, 1);
                    }
                }
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1.0, center.z, 1, 0, 0, 0, 0);
                spearRadialImpact(level, center);
                level.playSound(null, player.blockPosition(), ModSounds.GOLDEN_DRAGON_ROAR, SoundSource.PLAYERS, 1.0f, 0.95f);
            }
            default -> {
                // Stance 1: 无定风波 (Unfixed Wind Wave)
                Vec3 end = clipTangRay(player, origin, forward, 12);
                float dmg = (18f + state.rank * 0.14f) * twinAmp;
                for (LivingEntity target : weaponRayTargets(player, origin, end, 1.75)) {
                    if (isArtifactEnemy(player, target) && hurtWithArtifact(player, target, source, dmg, 0x44e6ff)) {
                        hitEnemy = true;
                        effect(player, target, ModEffects.ENTANGLED, 70, 0);
                    }
                }
                for (int i = 0; i <= 16; i++) {
                    Vec3 p = origin.lerp(end, i / 16.0);
                    dust(level, p, i % 2 == 0 ? 0x44e6ff : 0xffd257, 1.15f, 3, .14);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, .85f, 1.1f);
            }
        }
        if (twin && hitEnemy) {
            ItemStack spear = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            GoldenDragonSpearItem.addDevour(spear, 12);
            player.heal(2.5f);
            player.displayClientMessage(Component.translatable("tooltip.dragonking.twin_resonance"), true);
        }
        trident.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
        ModNetworking.sendState(player);
        return true;
    }

    private static boolean validateMecha(ServerPlayer player, PlayerSoulState state) {
        Item core = switch (state.mechaTier()) {
            case 1 -> ModItems.BLACK_MECHA_CORE;
            case 2 -> ModItems.RED_MECHA_CORE;
            case 3 -> ModItems.DRAGON_KING_MECHA_CORE;
            default -> null;
        };
        if (core == null || player.getInventory().countItem(core) > 0 && meetsMechaRequirement(player, state, state.mechaTier())) return false;
        state.setMechaTier(0);
        SoulProgression.syncBattleArmor(player, state);
        SoulScaleManager.syncPlayer(player, state);
        player.displayClientMessage(Component.translatable("progression.dragonking.mecha_off"), true);
        return true;
    }

    private static boolean meetsMechaRequirement(ServerPlayer player, PlayerSoulState state, int tier) {
        if (state.trainingMode || player.isCreative()) return true;
        return switch (tier) {
            case 1 -> state.rank >= 40 || state.story().hasFlag(com.dragonking.story.TangWulinStoryState.FLAG_ENLISTED);
            case 2 -> state.rank >= 70 || state.battleArmorWord() >= 3;
            case 3 -> state.rank >= 90 && state.spiritPower >= SpiritRealm.LING_YU.minPower();
            default -> false;
        };
    }

    public static boolean useMechaCore(ServerPlayer player, int coreTier, boolean sneaking) {
        if (!player.isAlive() || player.isSpectator()) return false;
        PlayerSoulState state = state(player);
        if (sneaking) {
            if (state.mechaTier() == 0) return false;
            state.setMechaTier(0);
            SoulProgression.refresh(player, state);
            SoulScaleManager.syncPlayer(player, state);
            player.displayClientMessage(Component.translatable("progression.dragonking.mecha_off"), true);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, .85f, .9f);
            return true;
        }
        if (state.mechaTier() != coreTier) {
            if (!meetsMechaRequirement(player, state, coreTier)) {
                player.displayClientMessage(Component.translatable("progression.dragonking.mecha_req." + coreTier), true);
                return false;
            }
            state.setMechaTier(coreTier);
            SoulProgression.refresh(player, state);
            SoulScaleManager.syncPlayer(player, state);
            dust(player.serverLevel(), player.position().add(0, 1.0, 0), coreTier >= 2 ? 0xff4655 : 0x4cc7ff, 1.35f, 28, .7);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, .9f, 1.25f);
            player.displayClientMessage(Component.translatable("progression.dragonking.mecha_on",
                Component.translatable("hud.dragonking.mecha." + coreTier)), false);
            return true;
        }
        // A deployed core can fire the shoulder cannon.
        if (player.hasEffect(ModEffects.PARALYSIS)) return false;
        if (state.mechaCooldown() > 0) {
            player.displayClientMessage(Component.translatable("combat.dragonking.cooldown",
                Component.translatable("hud.dragonking.mecha." + coreTier), (state.mechaCooldown() + 19) / 20), true);
            return false;
        }
        float cost = 14f + coreTier * 4f;
        if (!state.trainingMode && state.soulPower < cost) {
            player.displayClientMessage(Component.translatable("combat.dragonking.resource"), true);
            return false;
        }
        if (!state.trainingMode) state.soulPower -= cost;
        state.setMechaCooldown(34 - coreTier * 4);
        interruptMeditation(player);
        Vec3 eye = player.getEyePosition();
        Vec3 forward = player.getLookAngle().normalize();
        Vec3 hitPos = clipTangRay(player, eye, forward, 22 + coreTier * 4);
        ServerLevel level = player.serverLevel();
        float beamDmg = 14f + coreTier * 8f + state.rank * 0.1f;
        int beamColor = coreTier == 3 ? 0xffcd46 : (coreTier == 2 ? 0xff425c : 0x47dcff);
        DamageSource source = player.damageSources().indirectMagic(player, player);
        int blastRadius = 3 + coreTier;
        for (LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, hitPos).inflate(blastRadius),
            living -> isEnemy(player, living) && player.hasLineOfSight(living))) {
            boolean direct = inWeaponRay(eye, hitPos, enemy, 1.15);
            if (!direct && enemy.getBoundingBox().getCenter().distanceToSqr(hitPos) > blastRadius * blastRadius) continue;
            if (hurtWithPopup(player, enemy, source, beamDmg * (direct ? 1f : .85f), beamColor) && coreTier == 3) {
                effect(player, enemy, ModEffects.DRAGON_REND, 50, 0);
            }
        }
        for (int i = 0; i <= 24; i++) {
            dust(level, eye.lerp(hitPos, i / 24.0), beamColor, 1.1f + coreTier * 0.15f, 2, .05);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, hitPos.x, hitPos.y, hitPos.z, 2, .3, .3, .3, .02);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, .95f, .75f);
        ModNetworking.sendState(player);
        return true;
    }

    public static boolean fireTangHiddenWeapon(ServerPlayer player, TangHiddenWeaponItem.WeaponKind kind,
                                               InteractionHand hand, ItemStack stack) {
        if (!player.isAlive() || player.isSpectator() || player.hasEffect(ModEffects.PARALYSIS)) return false;
        PlayerSoulState state = state(player);
        if (!state.trainingMode && state.soulPower < kind.soulCost) {
            player.displayClientMessage(Component.translatable("tang_art.dragonking.need_soul", kind.soulCost), true);
            return false;
        }
        if (!state.trainingMode) state.soulPower -= kind.soulCost;
        player.getCooldowns().addCooldown(stack.getItem(), kind.cooldownTicks);
        interruptMeditation(player);
        player.swing(hand, true);
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 forward = player.getLookAngle().normalize();
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        if (side.lengthSqr() < 0.01) side = new Vec3(1, 0, 0);
        else side = side.normalize();
        DamageSource source = kind == TangHiddenWeaponItem.WeaponKind.BUDDHA_LOTUS
            ? player.damageSources().indirectMagic(player, player) : player.damageSources().playerAttack(player);

        float tangAmp = state.xuanTianTicks() > 0 ? 1.18f : 1.0f;
        switch (kind) {
            case ZHUGE_CROSSBOW -> {
                float boltDmg = (8.5f + SpiritRealm.ofPower(state.spiritPower).ordinal() * 1.2f) * tangAmp;
                Set<LivingEntity> hit = new HashSet<>();
                for (int b = -2; b <= 2; b++) {
                    Vec3 dir = forward.add(side.scale(b * 0.11)).normalize();
                    Vec3 end = clipTangRay(player, eye, dir, 16);
                    for (LivingEntity enemy : weaponRayTargets(player, eye, end, .55)) {
                        if (hit.add(enemy)) hurtWithPopup(player, enemy, source, boltDmg, 0xffd266);
                    }
                    for (int s = 1; s <= 10; s++) dust(level, eye.lerp(end, s / 10.0), 0xffd266, 0.85f, 1, .03);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0f, 1.25f);
            }
            case RAIN_OF_PEAR_BLOSSOMS -> {
                float stormDmg = (17f + SpiritRealm.ofPower(state.spiritPower).ordinal() * 2.2f + state.rank * 0.1f) * tangAmp;
                Vec3 end = clipTangRay(player, eye, forward, 18);
                for (LivingEntity enemy : weaponRayTargets(player, eye, end, 1.25)) {
                    if (hurtWithPopup(player, enemy, source, stormDmg, 0xd8f3ff)) {
                        effect(player, enemy, ModEffects.DRAGON_REND, 60, 0);
                    }
                }
                for (int s = 1; s <= 18; s++) {
                    Vec3 p = eye.lerp(end, s / 18.0);
                    dust(level, p.add(side.scale(((s % 3) - 1) * 0.35)), 0xd8f3ff, 1.05f, 2, .12);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ARROW_HIT, SoundSource.PLAYERS, 1.0f, 1.55f);
            }
            case BUDDHA_LOTUS -> {
                Vec3 blastCenter = clipTangRay(player, eye, forward, 20);
                float lotusDmg = (50f + state.rank * 0.35f) * tangAmp;
                for (LivingEntity enemy : enemies(player, blastCenter, 8)) {
                    if (!player.hasLineOfSight(enemy)) continue;
                    if (hurtWithPopup(player, enemy, source, lotusDmg, 0xff5a28)) {
                        effect(player, enemy, ModEffects.DRAGON_REND, 100, 1);
                        effect(player, enemy, ModEffects.PARALYSIS, 50, 0);
                    }
                }
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, blastCenter.x, blastCenter.y + 0.5, blastCenter.z, 2, 0.4, 0.4, 0.4, 0);
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12.0;
                    Vec3 petal = blastCenter.add(Math.cos(a) * 4.2, 0.6, Math.sin(a) * 4.2);
                    dust(level, petal, i % 2 == 0 ? 0xff462b : 0xffd54f, 1.4f, 3, .14);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.15f, 0.9f);
            }
        }
        if (!player.isCreative()) {
            if (kind == TangHiddenWeaponItem.WeaponKind.BUDDHA_LOTUS) stack.shrink(1);
            else stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
        }
        ModNetworking.sendState(player);
        return true;
    }

    public static void onTridentHit(ServerPlayer player, LivingEntity target) {
        if (!isArtifactEnemy(player, target) || !player.hasLineOfSight(target)) return;
        PlayerSoulState state = state(player);
        if (!state.story().active() && !canWieldDivineArtifact(player, state)) return;
        target.addEffect(new MobEffectInstance(ModEffects.PARALYSIS, 30), player);
        grantBloodline(player, 3);
    }

    public static void onCanonSpearHit(ServerPlayer player, LivingEntity target, CanonSpearItem.Kind kind) {
        if (!isArtifactEnemy(player, target) || !player.hasLineOfSight(target)) return;
        PlayerSoulState state = state(player);
        if (!canWieldDivineArtifact(player, state)) return;
        if (kind == CanonSpearItem.Kind.SILVER_DRAGON) {
            state.soulPower = Math.min(state.soulCapacity(), state.soulPower + 4f);
            target.addEffect(new MobEffectInstance(ModEffects.PARALYSIS, 30), player);
            dust(player.serverLevel(), target.getBoundingBox().getCenter(), 0xc4b0ff, 1.0f, 8, .35);
        } else {
            target.addEffect(new MobEffectInstance(ModEffects.DRAGON_REND, 35), player);
            dust(player.serverLevel(), target.getBoundingBox().getCenter(), 0xffd25a, 1.0f, 8, .35);
        }
        ModNetworking.sendState(player);
    }

    public static boolean castCanonSpear(ServerPlayer player, InteractionHand hand, ItemStack stack, CanonSpearItem.Kind kind) {
        if (!(stack.getItem() instanceof CanonSpearItem spear) || spear.kind() != kind
            || !canUseCombatItem(player, hand, stack)) return false;
        PlayerSoulState state = state(player);
        if (!canWieldDivineArtifact(player, state)) {
            player.displayClientMessage(Component.translatable("item.dragonking.canon_spear.need_rank"), true);
            return false;
        }
        if (!state.trainingMode && state.soulPower < 24f) {
            player.displayClientMessage(Component.translatable("combat.dragonking.resource"), true);
            return false;
        }
        if (!state.trainingMode) state.soulPower -= 24f;
        player.getCooldowns().addCooldown(stack.getItem(), 45);
        interruptMeditation(player);
        player.swing(hand, true);
        Vec3 eye = player.getEyePosition();
        Vec3 forward = player.getLookAngle().normalize();
        Vec3 end = clipTangRay(player, eye, forward, 16);
        boolean silver = kind == CanonSpearItem.Kind.SILVER_DRAGON;
        int beamColor = silver ? 0xd9c2ff : 0xffdb6e;
        float dmg = (silver ? 20f : 23f) + state.rank * 0.18f;
        DamageSource source = silver ? player.damageSources().indirectMagic(player, player) : player.damageSources().playerAttack(player);
        boolean resonated = false;
        for (LivingEntity target : weaponRayTargets(player, eye, end, silver ? 1.35 : .85)) {
            if (isArtifactEnemy(player, target) && hurtWithArtifact(player, target, source, dmg, beamColor)) {
                effect(player, target, silver ? ModEffects.PARALYSIS : ModEffects.DRAGON_REND, 60, silver ? 0 : 1);
                if (!silver) knockAway(target, player.position(), .85);
                resonated = true;
            }
        }
        if (silver && resonated && !state.trainingMode) state.soulPower = Math.min(state.soulCapacity(), state.soulPower + 8);
        for (int i = 0; i <= 20; i++) dust(player.serverLevel(), eye.lerp(end, i / 20.0), beamColor, 1.2f, 2, .08);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, .85f, 1.3f);
        stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
        ModNetworking.sendState(player);
        return true;
    }

    private static void onSpearDevourHit(ServerPlayer player, LivingEntity target, ItemStack spear, float lifeLost) {
        if (!player.isAlive() || lifeLost <= 0) return;
        PlayerSoulState state = state(player);
        boolean twin = hasTwinArtifacts(player);
        boolean abyssal = target instanceof AbyssalFiendEntity
            || (target instanceof StoryNpcEntity npc && npc.npcKind() == StoryNpcKind.ABYSSAL_SOVEREIGN);
        float dmgRatio = abyssal ? 0.20f : 0.12f;
        float attackDamage = (float) player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        player.heal(Math.min(lifeLost, attackDamage) * dmgRatio);
        state.bloodlinePower = Math.min(state.bloodlineCapacity(), state.bloodlinePower + (abyssal ? 7f : 4f));
        state.soulPower = Math.min(state.soulCapacity(), state.soulPower + (abyssal ? 5f : 2.5f));
        GoldenDragonSpearItem.addDevour(spear, abyssal ? 16 : 8);
        combatBurst(player.serverLevel(), target.getBoundingBox().getCenter(), 0xffba48, ParticleTypes.CRIT, 12, .38);
        if (isArtifactEnemy(player, target)) {
            target.addEffect(new MobEffectInstance(ModEffects.DRAGON_REND, 40), player);
            if (twin) target.addEffect(new MobEffectInstance(ModEffects.PARALYSIS, 30), player);
            if (abyssal || twin) {
                target.hurt(player.damageSources().indirectMagic(player, player),
                    (abyssal ? 4.5f : 3.5f) + state.bloodlineSeals() * 0.25f);
            }
        }
        ModNetworking.sendState(player);
    }

    public static boolean channelSpearDevour(ServerPlayer player, InteractionHand hand, ItemStack spear) {
        if (!spear.is(ModItems.GOLDEN_DRAGON_SPEAR) || !canUseCombatItem(player, hand, spear)) return false;
        int stored = GoldenDragonSpearItem.devour(spear);
        if (stored < 50) {
            player.displayClientMessage(Component.translatable("tooltip.dragonking.spear.devour_need", stored, 50), true);
            return false;
        }
        PlayerSoulState state = state(player);
        GoldenDragonSpearItem.addDevour(spear, -50);
        interruptMeditation(player);
        state.addSealStabilizers(1);
        state.bloodlinePower = state.bloodlineCapacity();
        state.soulPower = Math.min(state.soulCapacity(), state.soulPower + 35f);
        player.heal(8.0f);
        if (state.bloodlineBerserkTicks() > 0) state.clearBerserk();
        player.getCooldowns().addCooldown(spear.getItem(), 40);
        dust(player.serverLevel(), player.position().add(0, 1.0, 0), 0xffcb45, 1.35f, 28, .7);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, .9f, 1.15f);
        player.displayClientMessage(Component.translatable("tooltip.dragonking.spear.devour_refined", state.sealStabilizerCharges()), true);
        ModNetworking.sendState(player);
        return true;
    }

    public static boolean thrustSpear(ServerPlayer player, InteractionHand hand, ItemStack spear) {
        if (!spear.is(ModItems.GOLDEN_DRAGON_SPEAR) || !canUseCombatItem(player, hand, spear)) return false;
        PlayerSoulState state = state(player);
        if (!state.trainingMode && state.bloodlinePower < 18) {
            player.displayClientMessage(Component.translatable("combat.dragonking.resource"), true);
            return false;
        }
        if (!state.trainingMode) state.bloodlinePower -= 18;
        player.getCooldowns().addCooldown(spear.getItem(), 50);
        interruptMeditation(player);
        player.swing(hand, true);

        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 lateral = new Vec3(-forward.z, 0, forward.x);
        Vec3 origin = player.position().add(0, player.getBbHeight() * .52, 0);
        Vec3 end = clipTangRay(player, origin, forward, 4.8);
        double reach = origin.distanceTo(end);
        player.setDeltaMovement(forward.scale(.95).add(0, player.getDeltaMovement().y, 0));
        player.hurtMarked = player.hasImpulse = true;

        ServerLevel level = player.serverLevel();
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, end).inflate(.8, 1, .8),
            target -> isSpearEnemy(player, target) && player.hasLineOfSight(target)
                && inThrustCorridor(target.getBoundingBox(), origin, forward, lateral, reach)
                && level.clip(new ClipContext(origin, target.getBoundingBox().getCenter(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS);
        float total = 0;
        int drained = 0;
        boolean twin = hasTwinArtifacts(player);
        float damage = (16 + state.bloodlineSeals() * .6f) * (twin ? 1.20f : 1.0f);
        if (state.bone(SoulBoneSlot.LEFT_ARM) == SoulBoneType.TITAN_LEFT_ARM) damage *= 1.15f;
        DamageSource source = player.damageSources().playerAttack(player);
        for (LivingEntity target : targets) {
            float before = drainableHealth(target);
            float beforeWithAbsorption = target.getHealth() + target.getAbsorptionAmount();
            if (!hurtWithBones(player, target, source, damage, false, twin ? 0x5be3ff : 0xff8f4d)) continue;
            float lost = lifeLost(target, before);
            if (lost > 0) {
                total += lost;
                drained++;
                if (drained <= 4) {
                    combatBurst(level, target.getBoundingBox().getCenter(), 0xffb945, ParticleTypes.ELECTRIC_SPARK, 14, .4);
                }
            }
            if (isArtifactEnemy(player, target) && beforeWithAbsorption > target.getHealth() + target.getAbsorptionAmount()) {
                effect(player, target, ModEffects.DRAGON_REND, 60, 1);
                if (twin) effect(player, target, ModEffects.PARALYSIS, 40, 0);
            }
        }
        if (player.isAlive() && total > 0) {
            player.heal(Math.min(10f, total * .25f));
            state.bloodlinePower = Math.min(state.bloodlineCapacity(), state.bloodlinePower + 3f);
            GoldenDragonSpearItem.addDevour(spear, 10 * Math.min(4, drained));
            if (state.bloodlineBerserkTicks() > 0) {
                state.clearBerserk();
                player.displayClientMessage(Component.translatable("progression.dragonking.berserk_calmed"), false);
            }
        }
        ModNetworking.sendState(player);
        spear.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
        for (int i = 0; i <= 12; i++) {
            Vec3 at = origin.lerp(end, i / 12.0).add(lateral.scale(i % 2 == 0 ? .54 : -.54));
            dust(level, at, i % 3 == 0 ? 0xff3548 : 0xffbf45, 1.0f, 2, .07);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1, 1.25f);
        return true;
    }

    private static boolean inThrustCorridor(AABB box, Vec3 origin, Vec3 forward, Vec3 lateral, double reach) {
        Vec3 offset = box.getCenter().subtract(origin);
        double length = offset.dot(forward);
        double halfLength = (Math.abs(forward.x) * box.getXsize() + Math.abs(forward.z) * box.getZsize()) * .5;
        double halfWidth = (Math.abs(lateral.x) * box.getXsize() + Math.abs(lateral.z) * box.getZsize()) * .5;
        return reach > .1 && length + halfLength >= 0 && length - halfLength <= reach && Math.abs(offset.dot(lateral)) <= .8 + halfWidth;
    }

    private static boolean canUseCombatItem(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger()
            && !player.hasEffect(ModEffects.PARALYSIS) && player.getItemInHand(hand) == stack
            && !player.getCooldowns().isOnCooldown(stack.getItem());
    }

    private static boolean canWieldDivineArtifact(ServerPlayer player, PlayerSoulState state) {
        return state.trainingMode || state.rank >= 70 || state.resonantSetWord(player) >= 3;
    }

    private static boolean isArtifactEnemy(ServerPlayer player, LivingEntity target) {
        return !(target instanceof DarkGoldConstructEntity) && isEnemy(player, target)
            && (!(target instanceof StoryNpcEntity npc) || npc.isTrialFor(player))
            && (!(target instanceof SpiritBeastEntity beast) || beast.trialOwner() == null || player.getUUID().equals(beast.trialOwner()));
    }

    private static boolean isSpearEnemy(ServerPlayer player, LivingEntity target) {
        return target instanceof DarkGoldConstructEntity ? isEnemy(player, target) : isArtifactEnemy(player, target);
    }

    private static float drainableHealth(LivingEntity target) {
        return TargetHealth.canDrainLife(target) ? target.getHealth() : 0;
    }

    private static float lifeLost(LivingEntity target, float before) {
        // A completed story trial immediately restores the opponent's health.
        float after = target instanceof StoryNpcEntity npc && !npc.isTrialHostile() ? 1f : target.getHealth();
        return Math.max(0, before - after);
    }

    private static boolean hurtWithArtifact(ServerPlayer player, LivingEntity target, DamageSource source, float damage, int color) {
        float before = target.getHealth() + target.getAbsorptionAmount();
        return target.hurt(source, damage) && reportDamage(player, target, before, color) > 0;
    }

    static void dust(ServerLevel level, Vec3 at, int color, float size, int count, double spread) {
        var tint = new Vector3f((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
        level.sendParticles(new DustParticleOptions(tint, size), at.x, at.y, at.z, count, spread, spread, spread, 0);
    }

    private static void spearRadialImpact(ServerLevel level, Vec3 center) {
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            Vec3 ray = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            for (int step = 1; step <= 6; step++) {
                Vec3 at = center.add(ray.scale(step * .72)).add(0, .3 + step * .05, 0);
                dust(level, at, step == 6 ? 0xfff1a3 : step == 2 ? 0xff462b : 0xfeb52e, 1.2f, 1, .06);
            }
            Vec3 tip = center.add(ray.scale(4.32)).add(0, .6, 0);
            Vec3 edge = new Vec3(-ray.z, 0, ray.x).scale(.28);
            Vec3 shoulder = tip.subtract(ray.scale(.48));
            dust(level, shoulder.add(edge), 0xffd273, 1.1f, 1, .04);
            dust(level, shoulder.subtract(edge), 0xffd273, 1.1f, 1, .04);
        }
    }

    public static void toggleMeditation(ServerPlayer player) { SoulProgression.toggleMeditation(player); }

    public static void interruptMeditation(ServerPlayer player) {
        if (SoulProgression.stopMeditation(state(player))) SoulProgression.sync(player);
    }

    public static boolean startAbsorption(ServerPlayer player, SpiritRingOrbEntity orb) {
        return RingAbsorption.start(player, orb.ring(), orb, null, ItemStack.EMPTY);
    }

    public static boolean startAbsorption(ServerPlayer player, InteractionHand hand, ItemStack stack, RingSlot ring) {
        return RingAbsorption.start(player, ring, null, hand, stack);
    }

    public static boolean absorbInstant(ServerPlayer player, RingSlot ring) { return RingAbsorption.instant(player, ring); }

    public static boolean ascendRing(ServerPlayer player, int slot) { return RingAbsorption.ascendSlot(player, slot); }

    public static boolean ascendSpiritBond(ServerPlayer player, SpiritSoulKind kind) {
        return RingAbsorption.ascendSpiritBond(player, kind);
    }

    public static boolean infuseCore(ServerPlayer player, ItemStack stack) { return RingAbsorption.infuseCore(player, stack); }

    public static int grantAscensionEnergy(ServerPlayer player, int amount) {
        int gained = SoulProgression.addAscensionEnergy(state(player), amount);
        ModNetworking.sendState(player);
        return gained;
    }

    public static boolean breakSeal(ServerPlayer player) { return SoulProgression.breakSeal(player); }

    public static boolean condenseSoulCore(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return false;
        PlayerSoulState state = state(player);
        if (!SoulRealm.canCondenseCore(state.soulCores, state.rank, state.trainingMode, state.spiritPower,
            state.bloodlineSeals, state.soulPower, state.soulCapacity())) return false;
        if (!state.trainingMode) state.soulPower *= .5f;
        state.soulCores++;
        state.bottleneckReminded = false;
        int previousRank = state.rank;
        SoulProgression.advanceXp(state, 0);
        SoulProgression.refresh(player, state);
        if (state.rank != previousRank) SoulProgression.awakenEmpress(player, false);
        Vec3 center = player.position().add(0, 1, 0);
        for (int i = 0; i < 20; i++) {
            double angle = i * Math.PI / 10;
            Vec3 offset = new Vec3(Math.cos(angle) * .8, Math.sin(angle * 2) * .25, Math.sin(angle) * .8);
            dust(player.serverLevel(), center.add(offset), i < 10 ? 0x8449de : 0xffe6a0, 1.35f, 3, .09);
        }
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, 1f, .75f);
        player.displayClientMessage(Component.translatable("progression.dragonking.core_condensed", state.soulCores), false);
        return true;
    }

    public static void setSoulCores(ServerPlayer player, int cores) {
        PlayerSoulState state = state(player);
        state.setSoulCores(cores);
        state.bottleneckReminded = false;
        SoulProgression.advanceXp(state, 0);
        SoulProgression.refresh(player, state);
        player.displayClientMessage(Component.translatable("progression.dragonking.cores_set", state.soulCores), true);
    }

    public static void setSpiritPower(ServerPlayer player, int power) {
        PlayerSoulState state = state(player);
        state.setSpiritPower(power);
        ModNetworking.sendState(player);
        player.displayClientMessage(Component.translatable("progression.dragonking.spirit_set", state.spiritPower,
            Component.translatable(SpiritRealm.ofPower(state.spiritPower).key())), true);
    }

    public static void selectTangArt(ServerPlayer player, int ordinal) {
        if (!TangSectArt.validOrdinal(ordinal) || !player.isAlive() || player.isSpectator()) return;
        PlayerSoulState state = state(player);
        if (!TangSectArt.byOrdinal(ordinal).unlocked(state)) return;
        state.setSelectedTangArt(ordinal);
        ModNetworking.sendState(player);
    }

    public static boolean castTangArt(ServerPlayer player, int ordinal) {
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected()
            || player.hasEffect(ModEffects.PARALYSIS) || ordinal >= 0 && !TangSectArt.validOrdinal(ordinal)) return false;
        PlayerSoulState state = state(player);
        TangSectArt art = TangSectArt.byOrdinal(ordinal < 0 ? state.selectedTangArt : ordinal);
        if (!art.unlocked(state)) {
            player.displayClientMessage(Component.translatable("tang_art.dragonking.need_rank", art.requiredRank()), true);
            return false;
        }
        if (ordinal >= 0) state.setSelectedTangArt(ordinal);
        Component name = Component.translatable(art.key());
        int cooldown = state.tangCooldown(art);
        if (cooldown > 0) {
            player.displayClientMessage(Component.translatable("combat.dragonking.cooldown", name, (cooldown + 19) / 20), true);
            ModNetworking.sendState(player);
            return false;
        }
        boolean jade = art == TangSectArt.MYSTERIOUS_JADE_HAND;
        float cost = jade ? (state.jadeHandActive ? 0 : 4f) : art.soulCost();
        if (state.soulPower < cost) {
            player.displayClientMessage(Component.translatable("tang_art.dragonking.need_soul", cost), true);
            ModNetworking.sendState(player);
            return false;
        }
        state.soulPower -= cost;
        state.setTangCooldown(art, art.cooldownTicks());
        if (!jade || !state.jadeHandActive) SoulProgression.stopMeditation(state);
        switch (art) {
            case MYSTERIOUS_JADE_HAND -> {
                state.jadeHandActive = !state.jadeHandActive;
                SoulProgression.syncAttributes(player);
                if (state.jadeHandActive) player.removeEffect(MobEffects.POISON);
                player.displayClientMessage(Component.translatable(state.jadeHandActive
                    ? "tang_art.dragonking.jade_on" : "tang_art.dragonking.jade_off"), true);
            }
            case PURPLE_DEMON_EYES -> castVioletGaze(player, state);
            case GHOST_SHADOW_STEP -> castGhostStep(player, state);
            case CRANE_CAPTURE -> castCraneCapture(player);
            case XUAN_TIAN_GONG -> {
                state.setXuanTianTicks(240);
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.WEAKNESS);
                dust(player.serverLevel(), player.position().add(0, 1.0, 0), 0x73f2ff, 1.25f, 26, .65);
                combatBurst(player.serverLevel(), player.position().add(0, .2, 0), 0xc3fff6, ParticleTypes.END_ROD, 14, .8);
                player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, .8f, 1.2f);
                player.displayClientMessage(Component.translatable("tang_art.dragonking.xuan_tian_on"), true);
            }
        }
        SoulProgression.sync(player);
        return true;
    }

    private static void combatBurst(ServerLevel level, Vec3 center, int color, SimpleParticleType particle, int count, double spread) {
        dust(level, center, color, 1.1f, count, spread);
        level.sendParticles(particle, center.x, center.y, center.z, count, spread, spread * .65, spread, .12);
    }

    private static void castVioletGaze(ServerPlayer player, PlayerSoulState state) {
        grantTangPotion(player, MobEffects.NIGHT_VISION, 200, 0);
        Vec3 eye = player.getEyePosition();
        int perception = SpiritRealm.ofPower(state.spiritPower).ordinal();
        Vec3 end = clipTangRay(player, eye, player.getLookAngle(), 12 + perception * 2);
        float damage = 5f + perception * 1.8f;
        boolean trained = false;
        for (LivingEntity enemy : player.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(.55),
            living -> isEnemy(player, living) && player.hasLineOfSight(living))) {
            AABB corridor = enemy.getBoundingBox().inflate(.55);
            if (!corridor.contains(eye) && corridor.clip(eye, end).isEmpty()) continue;
            enemy.removeEffect(MobEffects.INVISIBILITY);
            if (perception >= SpiritRealm.LING_HAI.ordinal()) effect(player, enemy, MobEffects.GLOWING, 100, 0);
            if (hurtForResonance(player, enemy, player.damageSources().indirectMagic(player, player), damage)) {
                effect(player, enemy, ModEffects.PARALYSIS, 50, 0);
                applySpiritCoercion(player, state, enemy);
                if (!trained) combatBurst(player.serverLevel(), enemy.getEyePosition(), 0xe799ff, ParticleTypes.WITCH, 15, .35);
                trained = true;
            }
        }
        if (trained) SoulProgression.addSpiritPower(state, 6);
        int steps = Math.max(1, (int) Math.ceil(eye.distanceTo(end) * 2));
        for (int i = 0; i <= steps; i++) {
            dust(player.serverLevel(), eye.lerp(end, i / (double) steps), 0xb358ff, 1.05f, 3, .06);
        }
        combatBurst(player.serverLevel(), end, 0xe799ff, ParticleTypes.END_ROD, 8, .22);
    }

    private static void castGhostStep(ServerPlayer player, PlayerSoulState state) {
        Vec3 start = player.position();
        Vec3 center = player.getBoundingBox().getCenter();
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 end = clipTangRay(player, center, forward, 7);
        player.stopRiding();
        player.move(MoverType.SELF, end.subtract(center));
        if (player.position().distanceToSqr(start) > .0001) {
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        }
        grantTangPotion(player, MobEffects.MOVEMENT_SPEED, 60, 1);
        state.ghostDodgeTicks = 40;
        for (int i = 0; i <= 10; i++) {
            Vec3 at = start.lerp(player.position(), i / 10.0).add(0, .85, 0);
            dust(player.serverLevel(), at, 0x6354ac, 1.15f, 4, .18);
        }
        combatBurst(player.serverLevel(), start.add(0, .4, 0), 0x8e71d7, ParticleTypes.SMOKE, 10, .35);
        combatBurst(player.serverLevel(), player.position().add(0, .3, 0), 0xb9aeff, ParticleTypes.POOF, 12, .48);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1, SoundSource.PLAYERS, .7f, 1.35f);
    }

    private static void castCraneCapture(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position().add(0, .6, 0);
        for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(16),
            target -> target.distanceToSqr(player) <= 16 * 16
                && (target instanceof ItemEntity || target instanceof ExperienceOrb
                    || target instanceof SpiritRingOrbEntity orb && orb.absorbingBy() < 0))) {
            Vec3 offset = center.subtract(entity.position());
            entity.setDeltaMovement(offset.normalize().scale(Math.min(.85, offset.length() * .28)));
            entity.hurtMarked = true;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 end = clipTangRay(player, eye, player.getLookAngle(), 14);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, new AABB(eye, end).inflate(1),
            entity -> entity instanceof LivingEntity living && isEnemy(player, living), eye.distanceToSqr(end));
        if (hit != null && hit.getEntity() instanceof LivingEntity enemy) {
            hurtForResonance(player, enemy, player.damageSources().playerAttack(player), 3.5f);
            Vec3 pull = center.subtract(enemy.position()).multiply(1, 0, 1).normalize().scale(.9);
            enemy.setDeltaMovement(pull.add(0, .42, 0));
            enemy.hurtMarked = true;
        }
        for (int step = 1; step <= 5; step++) {
            dust(level, center.lerp(hit == null ? end : hit.getLocation(), step / 5.0), 0x73dfd7, 1f, 4, .19);
        }
        combatBurst(level, center, 0xb4ffec, ParticleTypes.CLOUD, 12, .6);
    }

    private static List<LivingEntity> weaponRayTargets(ServerPlayer player, Vec3 start, Vec3 end, double width) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(width),
            living -> isEnemy(player, living) && player.hasLineOfSight(living) && inWeaponRay(start, end, living, width));
    }

    private static boolean inWeaponRay(Vec3 start, Vec3 end, LivingEntity target, double width) {
        AABB box = target.getBoundingBox().inflate(width);
        return start.distanceToSqr(end) > .01 && (box.contains(start) || box.clip(start, end).isPresent());
    }

    private static Vec3 clipTangRay(ServerPlayer player, Vec3 start, Vec3 direction, double range) {
        return player.serverLevel().clip(new ClipContext(start, start.add(direction.scale(range)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
    }

    private static void grantTangPotion(ServerPlayer player, MobEffect effect, int duration, int amplifier) {
        MobEffectInstance current = player.getEffect(effect);
        // The art uses its own particles. Keep vanilla potion visuals when merging with another source.
        boolean artOwned = current == null || isTangPotion(current, duration, amplifier);
        player.addEffect(new MobEffectInstance(effect, duration, amplifier, artOwned, !artOwned, true));
    }

    private static void removeTangPotion(ServerPlayer player, MobEffect effect, int duration, int amplifier) {
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && isTangPotion(current, duration, amplifier)) player.removeEffect(effect);
    }

    private static boolean isTangPotion(MobEffectInstance effect, int duration, int amplifier) {
        return effect.isAmbient() && !effect.isVisible() && effect.showIcon()
            && effect.getAmplifier() == amplifier && effect.getDuration() <= duration;
    }

    public static boolean drinkElixir(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return false;
        PlayerSoulState state = state(player);
        SoulProgression.awardXp(player, 400);
        state.soulPower = state.soulCapacity();
        ModNetworking.sendState(player);
        return true;
    }

    public static void setRank(ServerPlayer player, int rank) {
        PlayerSoulState state = state(player);
        state.rank = Mth.clamp(rank, 1, SoulRealm.MAX_RANK);
        state.soulXp = 0;
        state.bottleneckReminded = false;
        SoulProgression.refresh(player, state);
        player.displayClientMessage(Component.translatable("progression.dragonking.rank", state.rank,
            Component.translatable(SoulRealm.ofRank(state.rank).key())), true);
    }

    public static void setSeals(ServerPlayer player, int seals) { SoulProgression.setSeals(player, seals); }

    public static void setBattleArmorWord(ServerPlayer player, int word) {
        PlayerSoulState state = state(player);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ARMOR) continue;
            ItemStack equipped = player.getItemBySlot(slot);
            if (equipped.getItem() instanceof BattleArmorItem) {
                player.setItemSlot(slot, ItemStack.EMPTY);
                giveOrDrop(player, equipped);
            }
        }
        returnVaultArmor(player, state);
        if (word > 0) {
            for (BattleArmorItem piece : ModItems.battleArmorSet(word)) {
                state.armorVault[piece.getEquipmentSlot().getIndex()] = new ItemStack(piece);
            }
        }
        state.battleArmorManifested = true;
        refreshVault(player, state);
    }

    public static boolean fuseArmorToVault(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        if (!player.isAlive() || player.isSpectator() || player.getItemInHand(hand) != stack
            || !(stack.getItem() instanceof BattleArmorItem armor)) return false;
        PlayerSoulState state = state(player);
        int index = armor.getEquipmentSlot().getIndex();
        ItemStack previous = state.armorVault[index];
        ItemStack fused = player.isCreative() ? stack.copyWithCount(1) : stack.split(1);
        BattleArmorHelper.ensureLivingTrait(fused, armor.word(), player.getRandom());
        state.armorVault[index] = fused;
        if (!previous.isEmpty()) giveOrDrop(player, previous);
        state.battleArmorManifested = true;
        refreshVault(player, state);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE,
            SoundSource.PLAYERS, .85f, 1.15f);
        player.displayClientMessage(Component.translatable("armor.dragonking.fused_vault", fused.getDisplayName()), true);
        return true;
    }

    public static void toggleBattleArmor(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        PlayerSoulState state = state(player);
        if (!state.hasVaultArmor()) {
            player.displayClientMessage(Component.translatable("armor.dragonking.vault_empty"), true);
            return;
        }
        state.battleArmorManifested = !state.battleArmorManifested;
        refreshVault(player, state);
        var level = player.serverLevel();
        Vec3 center = player.position().add(0, 1, 0);
        dust(level, center, 0xffca65, .9f, 14, .45);
        dust(level, center, 0x73d6ff, .8f, 10, .4);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
            .8f, state.battleArmorManifested ? 1.35f : .85f);
        player.displayClientMessage(Component.translatable(state.battleArmorManifested
            ? "armor.dragonking.manifested" : "armor.dragonking.recalled"), true);
    }

    public static void extractVaultArmor(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        PlayerSoulState state = state(player);
        if (!state.hasVaultArmor()) {
            player.displayClientMessage(Component.translatable("armor.dragonking.vault_empty"), true);
            return;
        }
        returnVaultArmor(player, state);
        state.battleArmorManifested = true;
        refreshVault(player, state);
        player.displayClientMessage(Component.translatable("armor.dragonking.extracted"), true);
    }

    private static void returnVaultArmor(ServerPlayer player, PlayerSoulState state) {
        for (int i = 0; i < state.armorVault.length; i++) {
            ItemStack stack = state.armorVault[i];
            state.armorVault[i] = ItemStack.EMPTY;
            if (!stack.isEmpty()) giveOrDrop(player, stack);
        }
    }

    private static void refreshVault(ServerPlayer player, PlayerSoulState state) {
        if (!SoulProgression.syncBattleArmor(player, state)) {
            SoulProgression.syncAttributes(player);
            SoulProgression.sync(player);
        }
    }

    public static void onHammerStrike(ServerPlayer player, LivingEntity target, int forgePower) {
        if (!isArtifactEnemy(player, target) || !player.hasLineOfSight(target)) return;
        PlayerSoulState state = state(player);
        ServerLevel level = player.serverLevel();
        int stacks = state.recordHammerStrike(level.getGameTime());
        Vec3 center = target.getBoundingBox().getCenter();
        level.playSound(null, target.blockPosition(), SoundEvents.ANVIL_HIT, SoundSource.PLAYERS,
            .45f, .72f + Math.min(18, stacks) * .06f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 4 + forgePower + Math.min(24, stacks), .22, .24, .22, .07);
        if (stacks > 0 && stacks % 9 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 0.5, center.z, 12, .35, .25, .35, .05);
            player.displayClientMessage(Component.translatable("combat.dragonking.hammer_stacks", stacks), true);
        }
        // A separate damage type bypasses the melee hit's hurt timer without invoking the item attack again.
        var type = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(HAMMER_SHOCK);
        hurtWithPopup(player, target, new DamageSource(type, player), .8f * Math.min(18, stacks), HAMMER_DAMAGE_COLOR);
    }

    public static boolean chaosHammerSmash(ServerPlayer player, InteractionHand hand, ItemStack stack, int forgePower) {
        if (!(stack.getItem() instanceof ForgingHammerItem hammer) || !canUseCombatItem(player, hand, stack)) return false;
        PlayerSoulState state = state(player);
        float cost = 10f;
        if (!player.isCreative() && !state.trainingMode) {
            if (state.bloodlinePower >= cost) state.bloodlinePower -= cost;
            else if (state.soulPower >= cost) state.soulPower -= cost;
            else {
                player.displayClientMessage(Component.translatable("combat.dragonking.resource"), true);
                return false;
            }
        }
        if (SoulProgression.stopMeditation(state)) ModNetworking.broadcastVisual(player);

        ServerLevel level = player.serverLevel();
        int stacks = state.consumeHammerSmash(level.getGameTime());
        int waveTier = stacks / 9;
        double radius = 3.8 + Math.min(4.2, .32 * Math.min(18, stacks)) + waveTier * 0.25;
        float damage = 5.5f + Math.min(20, stacks) * 1.15f + waveTier * 3.0f + forgePower * 3f;
        Vec3 center = player.position();
        for (LivingEntity target : targets(player, center, radius, radius)) {
            if (!isArtifactEnemy(player, target) || target.distanceToSqr(center) > radius * radius) continue;
            if (target instanceof Player defender && defender.isBlocking()) defender.disableShield(true);
            if (hurtWithPopup(player, target, player.damageSources().playerAttack(player), damage, HAMMER_DAMAGE_COLOR)) {
                knockAway(target, center, 1.1 + Math.min(1.5, .10 * Math.min(18, stacks)));
                effect(player, target, MobEffects.MOVEMENT_SLOWDOWN, 40, 0);
            }
        }

        player.getCooldowns().addCooldown(hammer, forgePower > 1 ? 26 : 34);
        player.swing(hand, true);
        ModNetworking.sendHammerSmash(player);
        stack.hurtAndBreak(1, player, owner -> owner.broadcastBreakEvent(hand));
        level.playSound(null, player.blockPosition(), ModSounds.SPIRIT_FORGE_SWEET, SoundSource.PLAYERS, .9f, .75f);
        level.playSound(null, player.blockPosition(), ModSounds.GOLDEN_DRAGON_ROAR, SoundSource.PLAYERS, .75f, 1.15f);
        hammerShockwaveParticles(level, center, radius);
        ModNetworking.sendState(player);
        return true;
    }

    private static void hammerShockwaveParticles(ServerLevel level, Vec3 center, double radius) {
        DustParticleOptions gold = new DustParticleOptions(new Vector3f(1f, .76f, .29f), 1.3f);
        DustParticleOptions amber = new DustParticleOptions(new Vector3f(1f, .49f, .13f), 1f);
        for (int i = 0; i < 24; i++) {
            double angle = Mth.TWO_PI * i / 24;
            double x = Math.cos(angle) * radius;
            double z = Math.sin(angle) * radius;
            level.sendParticles(gold, center.x + x, center.y + .27, center.z + z, 1, 0, .08, 0, 0);
            level.sendParticles(amber, center.x + x * .65, center.y + .42, center.z + z * .65, 1, 0, .08, 0, 0);
        }
    }

    public static boolean spendForgePower(ServerPlayer player) {
        PlayerSoulState state = state(player);
        if (!player.isCreative() && !state.trainingMode) {
            int cost = 8 - state.blacksmithRank().soulCostReduction();
            if (state.soulPower < cost) return false;
            state.soulPower -= cost;
        }
        if (SoulProgression.stopMeditation(state)) ModNetworking.broadcastVisual(player);
        ModNetworking.sendState(player);
        return true;
    }

    public static void awardForgeComboXp(ServerPlayer player, int xp) {
        if (xp > 0) SoulProgression.awardXp(player, xp);
    }

    public static void completeForge(ServerPlayer player, int xp, int word) {
        PlayerSoulState state = state(player);
        if (state.forgedCount < Integer.MAX_VALUE) state.forgedCount++;
        if (word > 0) state.recordForgedWord(word);
        if (word == 4) state.forgedCount = Math.max(state.forgedCount, BlacksmithRank.RANK_9.requiredCount());
        SoulProgression.addSpiritPower(state, 8 * word);
        SoulProgression.awardXp(player, xp);
        TangWulinStoryManager.onForgeCompleted(player);
    }

    public static void setBlacksmithRank(ServerPlayer player, BlacksmithRank rank) {
        PlayerSoulState state = state(player);
        state.forgedCount = rank.requiredCount();
        int requiredWord = rank == BlacksmithRank.RANK_9 ? 4 : rank.ordinal() >= 6 ? 3 : rank.ordinal() >= 4 ? 2 : 1;
        state.highestForgedWord = Math.max(state.highestForgedWord, requiredWord);
        ModNetworking.sendState(player);
    }

    public static void armorJumpInput(ServerPlayer player, boolean held) {
        SoulProgression.armorJumpInput(player, state(player), held);
    }

    public static void setRing(ServerPlayer player, int slot, RingSlot ring) {
        PlayerSoulState state = state(player);
        RingAbsorption.cancel(player, state, false);
        state.rings[slot] = ring;
        state.bottleneckReminded = false;
        SoulProgression.advanceXp(state, 0);
        SoulProgression.refresh(player, state);
    }

    public static void clearRings(ServerPlayer player) {
        PlayerSoulState state = state(player);
        RingAbsorption.cancel(player, state, false);
        Arrays.fill(state.rings, RingSlot.EMPTY);
        state.bottleneckReminded = false;
        SoulProgression.refresh(player, state);
    }

    public static void castHotbar(ServerPlayer player, int index) {
        requestCast(player, SoulSkillRegistry.byId(state(player).equippedSkill(index)));
    }

    public static void equipHotbar(ServerPlayer player, int index, Skill skill) {
        PlayerSoulState state = state(player);
        if (!player.isSpectator() && state.canCast(skill)) {
            state.hotbar[index] = skill.id();
            ModNetworking.sendState(player);
        }
    }

    public static void requestCast(ServerPlayer player, Skill skill) {
        PlayerSoulState state = state(player);
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || state.cast != null || state.absorption != null
            || (ModEffects.restrained(player) && !skill.id().equals("dg-8"))) return;
        if (!state.canCast(skill)) {
            player.displayClientMessage(Component.translatable(skill.system() == System.BLUE_SILVER
                ? "combat.dragonking.need_ring" : "progression.dragonking.need_seals", skill.unlockLevel()), true);
            return;
        }
        if (state.cooldown(skill) > 0) {
            player.displayClientMessage(Component.translatable("combat.dragonking.cooldown",
                Component.translatable(skill.key("name")), (state.cooldown(skill) + 19) / 20), true);
            return;
        }
        boolean spendsSoul = skill.resource() == Resource.SOUL_POWER;
        float cost = state.skillCost(skill);
        if ((spendsSoul ? state.soulPower : state.bloodlinePower) < cost) {
            player.displayClientMessage(Component.translatable("combat.dragonking.resource"), true);
            return;
        }

        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        if (!skill.legacyCast()) {
            Vec3 focus = skillCenter(player, skill, forward);
            beginCast(player, state, skill, cost, forward, null, focus, focus);
            return;
        }

        Combat combat = skill.style();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockHitResult block = player.serverLevel().clip(new ClipContext(eye, eye.add(look.scale(skill.range())),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end,
            player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.3),
            entity -> entity instanceof LivingEntity living && canHit(player, living), eye.distanceToSqr(end));

        LivingEntity target = hit == null ? null : (LivingEntity) hit.getEntity();
        if (target == null && combat == Combat.ENTANGLE) {
            player.displayClientMessage(Component.translatable("combat.dragonking.target"), true);
            return;
        }
        Vec3 focus = target == null ? end : target.getBoundingBox().getCenter();
        if (combat == Combat.CLAW) {
            Vec3 dashEnd = player.position().add(forward.scale(10));
            if (target != null && target.position().subtract(player.position()).dot(forward) > 0) {
                dashEnd = player.position().add(forward.scale(Math.max(0,
                    Math.min(10, target.position().subtract(player.position()).dot(forward) - 1.6))));
            }
            focus = dashEnd.add(0, .9, 0);
        } else if (target == null && block.getType() == HitResult.Type.MISS && Math.abs(look.y) < .23) {
            focus = player.position().add(forward.scale(combat == Combat.THUNDER ? 9 : 6));
        }
        Vec3 floor = ground(player, target != null && combat != Combat.CLAW ? target.position() : focus);
        beginCast(player, state, skill, cost, forward, target, focus, floor);
    }

    private static void beginCast(ServerPlayer player, PlayerSoulState state, Skill skill, float cost,
                                  Vec3 forward, LivingEntity target, Vec3 focus, Vec3 floor) {
        SoulProgression.stopMeditation(state);
        if (skill.resource() == Resource.SOUL_POWER) state.soulPower -= cost;
        else state.bloodlinePower -= cost;
        state.activeSystem = skill.system();
        state.selectedSlot = skill.slot();
        if (skill.system() == System.GOLDEN_DRAGON && !state.trainingMode
            && (skill.id().equals("dg-4") || skill.id().equals("dg-6") || skill.id().equals("dg-8") || skill.id().equals("dg-9"))
            && state.bloodlinePower < 18f && state.sealStabilizerCharges() == 0 && state.bloodlineSeals() < 10) {
            state.triggerBerserk(140);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 1, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 0, false, false, true));
            player.displayClientMessage(Component.translatable("progression.dragonking.berserk_triggered"), false);
            player.serverLevel().playSound(null, player.blockPosition(), ModSounds.GOLDEN_DRAGON_ROAR, SoundSource.PLAYERS, 1.0f, 0.72f);
        }
        boolean spearEmpowered = (skill.id().equals("dg-6") || skill.id().equals("dg-9"))
            && player.isHolding(ModItems.GOLDEN_DRAGON_SPEAR);
        state.cast = new Cast(skill, state.skillCooldown(player, skill), ++state.castSequence, player.level().dimension(), player.position(), forward,
            target == null ? null : target.getUUID(), focus, floor, spearEmpowered);
        DragonGodTransformation.trySkillIgnition(player, state, skill.id());
        DragonKingAudio.play(player.serverLevel(), player.position(), skill, CastPhase.IGNITION);
        ModNetworking.sendState(player);
        ModNetworking.broadcastVisual(player);
    }

    private static void tick(ServerPlayer player) {
        PlayerSoulState state = state(player);
        DragonGodTransformation.tick(player, state);
        for (int i = 0; i < state.skillCooldowns.length; i++) {
            if (state.skillCooldowns[i] > 0) state.skillCooldowns[i]--;
        }
        for (int i = 0; i < state.tangCooldowns.length; i++) {
            if (state.tangCooldowns[i] > 0) state.tangCooldowns[i]--;
        }
        if (state.ghostDodgeTicks > 0) {
            state.ghostDodgeTicks--;
            if (player.isAlive() && !player.isSpectator() && state.ghostDodgeTicks % 5 == 0) {
                dust(player.serverLevel(), player.position().add(0, .65, 0), 0x6354ac, .8f, 5, .25);
            }
        }
        if (state.xuanTianTicks > 0) {
            state.xuanTianTicks--;
            if (player.isAlive() && !player.isSpectator() && state.xuanTianTicks % 15 == 0) {
                dust(player.serverLevel(), player.position().add(0, .9, 0), 0x73f2ff, .75f, 4, .35);
            }
        }
        if (state.jadeHandActive && player.isAlive() && !player.isSpectator()) {
            if (!TangSectArt.MYSTERIOUS_JADE_HAND.unlocked(state) || state.soulPower < .2f) {
                state.jadeHandActive = false;
                SoulProgression.syncAttributes(player);
                SoulProgression.sync(player);
            } else {
                player.removeEffect(MobEffects.POISON);
                if (player.tickCount % 20 == 0) state.soulPower -= .2f;
            }
        }
        state.goldenClawTicks = Math.max(0, state.goldenClawTicks - 1);
        state.blueSilverActiveTicks = Math.max(0, state.blueSilverActiveTicks - 1);
        if (state.armorSaveCooldown > 0) state.armorSaveCooldown--;
        if (state.mechaCooldown() > 0) state.setMechaCooldown(state.mechaCooldown() - 1);
        if (state.bloodlineBerserkTicks() > 0) {
            state.bloodlineBerserkTicks--;
            if (player.tickCount % 5 == 0) {
                dust(player.serverLevel(), player.position().add(0, 1.0, 0), 0xff2e24, 1.2f, 5, .35);
            }
            if (state.bloodlineBerserkTicks % 20 == 0 && player.getHealth() > 4.0f) {
                player.hurt(player.damageSources().magic(), 0.75f);
            }
        }
        if (player.tickCount % 20 == 0 && validateMecha(player, state)) SoulProgression.sync(player);
        if (state.mechaTier() > 0 && player.tickCount % 12 == 0) {
            dust(player.serverLevel(), player.position().add(0, 1.1, 0),
                state.mechaTier() >= 2 ? 0xff4655 : 0x4cc7ff, 0.9f, 3, .45);
        }
        if (player.isAlive() && !player.isSpectator()
            && com.dragonking.world.DouluoGeography.isDouluoWorld(player.serverLevel())) {
            boolean underGoldenTree = player.distanceToSqr(-352.0, 72.0, 0.0) <= 22.0 * 22.0;
            boolean inLifeLake = player.distanceToSqr(-155.0, 70.0, 128.0) <= 18.0 * 18.0;
            if (underGoldenTree || inLifeLake) {
                if (state.bloodlineBerserkTicks() > 0) {
                    state.bloodlineBerserkTicks = Math.max(0, state.bloodlineBerserkTicks - 4);
                }
                if (player.tickCount % 20 == 0) {
                    player.heal(1.5f);
                    state.soulPower = Math.min(state.soulCapacity(), state.soulPower + 6f);
                    state.bloodlinePower = Math.min(state.bloodlineCapacity(), state.bloodlinePower + 4f);
                    if (state.meditating()) SoulProgression.addSpiritPower(state, 8);
                    dust(player.serverLevel(), player.position().add(0, 1.2, 0),
                        underGoldenTree ? 0xffe373 : 0x57f29b, 1.0f, 6, .55);
                }
            }
        }
        SoulProgression.tick(player, state);
        RingAbsorption.tick(player, state);
        refreshSpirit(player, state);
        int mask = state.buffMask();
        tickBuffs(player, state);
        if (mask != state.buffMask()) SoulProgression.sync(player);
        SoulScaleManager.syncPlayer(player, state);
        TangWulinStoryManager.tickPlayer(player);
        if (state.cast != null) advance(player, state, state.cast);
        if (player.tickCount % 10 == 0) ModNetworking.sendState(player);
        if (state.cast == null && state.absorption == null && player.tickCount % 100 == 0) ModNetworking.broadcastVisual(player);
    }

    private static void advance(ServerPlayer player, PlayerSoulState state, Cast cast) {
        int tick = ++cast.tick;
        Skill skill = SoulSkillRegistry.byId(cast.skillId);
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || !player.level().dimension().equals(cast.dimension)
            || !state.canCast(skill)) {
            interruptCast(player, state);
            return;
        }

        boolean legacy = skill.legacyCast();
        if (legacy && tick < CastPhase.IMPACT.tick && cast.combat == Combat.ENTANGLE) {
            LivingEntity target = target(player, cast);
            if (target != null) {
                cast.focus = target.getBoundingBox().getCenter();
                cast.ground = target.position();
            }
        }
        if (!legacy && tick <= CastPhase.IMPACT.tick) cast.focus = cast.ground = skillCenter(player, skill, cast.forward);
        CastPhase phase = CastPhase.at(tick);
        if (legacy && phase == CastPhase.RELEASE && cast.combat == Combat.CLAW && (tick - phase.tick) % 2 == 0) {
            dashStep(player, cast);
        }
        if (tick == CastPhase.END) {
            state.cast = null;
            ModNetworking.sendState(player);
            ModNetworking.broadcastVisual(player);
            return;
        }
        if (tick == phase.tick) {
            switch (phase) {
                case MANIFESTATION -> {
                    if (legacy && cast.combat == Combat.CLAW) state.goldenClawTicks = 104;
                    else if (skill.system() == System.BLUE_SILVER) state.blueSilverActiveTicks = 96;
                }
                case RELEASE -> {
                    if (legacy && cast.combat == Combat.CLAW && player.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT) {
                        player.swing(InteractionHand.OFF_HAND, true);
                    } else {
                        player.swing(InteractionHand.MAIN_HAND, true);
                    }
                }
                case IMPACT -> {
                    if (legacy) impact(player, cast, skill);
                    else impactExtended(player, state, cast, skill);
                }
                case RECOVERY -> state.skillCooldowns[SoulSkillRegistry.indexOf(cast.skillId)] = cast.cooldownTicks;
                default -> { }
            }
            DragonKingAudio.play(player.serverLevel(), phase == CastPhase.IMPACT ? cast.ground : player.position(), skill, phase);
            ModNetworking.sendState(player);
        }
        if (tick == phase.tick || tick % 4 == 0) ModNetworking.broadcastVisual(player);
    }

    private static void interruptCast(ServerPlayer player, PlayerSoulState state) {
        Cast cast = state.cast;
        if (cast == null) return;
        if (cast.tick <= CastPhase.RECOVERY.tick) {
            state.skillCooldowns[SoulSkillRegistry.indexOf(cast.skillId)] = cast.cooldownTicks;
        }
        state.cast = null;
        state.goldenClawTicks = state.blueSilverActiveTicks = 0;
        SoulProgression.sync(player);
    }

    public static void suppressActions(LivingEntity target) {
        if (target instanceof ServerPlayer player) {
            interruptCast(player, state(player));
            interruptMeditation(player);
        }
        target.stopUsingItem();
        if (target instanceof Mob mob) mob.getNavigation().stop();
    }

    private static void dashStep(ServerPlayer player, Cast cast) {
        double distance = cast.focus.subtract(player.position()).dot(cast.forward);
        if (distance < .03) return;
        Vec3 previous = player.position();
        player.move(MoverType.SELF, cast.forward.scale(Math.min(1.5, distance)));
        if (player.position().distanceToSqr(previous) > .0001) {
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        }
    }

    private static void impact(ServerPlayer player, Cast cast, Skill skill) {
        switch (cast.combat) {
            case ENTANGLE -> {
                LivingEntity target = target(player, cast);
                if (target != null && player.distanceToSqr(target) <= 14 * 14 && player.hasLineOfSight(target)) {
                    cast.focus = target.getBoundingBox().getCenter();
                    cast.ground = target.position();
                    strike(player, target, skill);
                }
            }
            case SPIKES -> {
                Set<LivingEntity> hit = new HashSet<>();
                spike(player, skill, cast.ground, 0, 0, 4.5, hit);
                for (int i = 0; i < BlueSilverSpikeEntity.OUTER_COUNT; i++) {
                    double angle = i * Math.PI * 2 / BlueSilverSpikeEntity.OUTER_COUNT;
                    double radius = BlueSilverSpikeEntity.OUTER_RADIUS;
                    Vec3 at = ground(player, cast.ground.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius));
                    float lean = i % 2 == 0 ? 11 + i % 3 * 4 : -13 - i % 3 * 3;
                    spike(player, skill, at, (float) (Math.toDegrees(angle) - 90), lean, 1.0, hit);
                }
            }
            case THUNDER -> {
                for (LivingEntity target : targets(player, cast.ground, 12, 4)) {
                    if (strike(player, target, skill)) {
                        effect(player, target, ModEffects.DRAGON_REND, skill.effectTicks(), 0);
                    }
                }
            }
            case CLAW -> {
                cast.focus = player.position().add(cast.forward.scale(2.2)).add(0, 1, 0);
                cast.ground = ground(player, cast.focus);
                combatBurst(player.serverLevel(), cast.focus, 0xffc24d, ParticleTypes.SWEEP_ATTACK, 1, .1);
                boolean impactShown = false;
                for (LivingEntity target : targets(player, cast.ground, 3.6, 2.1)) {
                    if (target.position().subtract(player.position()).dot(cast.forward) < -.30) continue;
                    if (strike(player, target, skill)) {
                        if (!impactShown) {
                            combatBurst(player.serverLevel(), target.getBoundingBox().getCenter(), 0xff9a37, ParticleTypes.FLAME, 16, .45);
                            impactShown = true;
                        }
                        Vec3 away = target.position().subtract(player.position());
                        target.knockback(1.85, -away.x, -away.z);
                        Vec3 velocity = target.getDeltaMovement();
                        target.setDeltaMovement(velocity.x, Math.max(.37, velocity.y), velocity.z);
                        target.hurtMarked = true;
                        target.hasImpulse = true;
                    }
                }
            }
        }
    }

    private static Vec3 skillCenter(ServerPlayer player, Skill skill, Vec3 forward) {
        Vec3 center = player.position();
        if (skill.id().equals("bs-3")) {
            Vec3 ahead = center.add(forward.scale(2));
            Vec3 eye = player.getEyePosition();
            if (player.serverLevel().clip(new ClipContext(eye, eye.add(forward.scale(2)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                center = ahead;
            }
        }
        return ground(player, center);
    }

    private static void impactExtended(ServerPlayer player, PlayerSoulState state, Cast cast, Skill skill) {
        Vec3 center = player.position();
        int duration = skill.durationTicks();
        switch (skill.id()) {
            case "bs-3" -> {
                state.goldenDomainTicks = duration;
                state.domainCenter = cast.ground;
                effect(player, player, MobEffects.DAMAGE_RESISTANCE, duration, 0);
                goldenDomainPulse(player, state, skill);
            }
            case "bs-4" -> {
                for (LivingEntity enemy : enemies(player, center, skill.range())) {
                    damage(player, enemy, skill, true);
                    knockAway(enemy, center, .65);
                }
                state.overlordTicks = duration;
                effect(player, player, skill.effect().effect(), duration, 1);
                effect(player, player, MobEffects.DAMAGE_RESISTANCE, duration, 0);
            }
            case "bs-5" -> {
                state.natureTicks = duration;
                state.natureCenter = cast.ground;
                natureField(player, state, skill);
            }
            case "bs-6" -> {
                // Ambient yuan-qi provides a baseline even when no enemy is present.
                float drained = 0;
                for (LivingEntity enemy : enemies(player, center, skill.range())) {
                    if (!player.hasLineOfSight(enemy) || !damage(player, enemy, skill, true)) continue;
                    Vec3 inward = center.subtract(enemy.position());
                    enemy.knockback(.45, -inward.x, -inward.z);
                    enemy.hurtMarked = true;
                    effect(player, enemy, skill.effect().effect(), skill.effectTicks(), 0);
                    if (drained >= 18) continue;
                    float essence = Math.min(6, 18 - drained);
                    if (enemy instanceof ServerPlayer other) {
                        PlayerSoulState victim = state(other);
                        essence = Math.min(essence, victim.soulPower);
                        victim.soulPower -= essence;
                        if (essence > 0) ModNetworking.sendState(other);
                    }
                    drained += essence;
                }
                state.soulPower = Math.min(state.soulCapacity(), state.soulPower + 10 + drained);
                state.bloodlinePower = Math.min(state.bloodlineCapacity(), state.bloodlinePower + 6 + drained * .5f);
                player.heal(2 + drained / 6);
            }
            case "bs-7" -> {
                for (LivingEntity enemy : enemies(player, center, skill.range())) {
                    damage(player, enemy, skill, true);
                    knockAway(enemy, center, .9);
                }
                state.trueFormTicks = duration;
            }
            case "bs-8" -> {
                for (LivingEntity enemy : enemies(player, center, skill.range())) {
                    if (!damage(player, enemy, skill, true)) continue;
                    effect(player, enemy, skill.effect().effect(), skill.effectTicks(), 0);
                    effect(player, enemy, MobEffects.MOVEMENT_SLOWDOWN, skill.effectTicks(), 1);
                }
                effect(player, player, MobEffects.ABSORPTION, duration, 2);
                effect(player, player, MobEffects.REGENERATION, duration, 1);
            }
            case "dg-2" -> {
                state.invincibleTicks = duration;
                state.tyrantCharge = 0;
                effect(player, player, skill.effect().effect(), duration, 2);
                effect(player, player, MobEffects.ABSORPTION, duration, 1);
            }
            case "dg-3" -> {
                for (LivingEntity enemy : enemies(player, center, skill.range())) {
                    if (!player.hasLineOfSight(enemy) || !damage(player, enemy, skill, true)) continue;
                    knockAway(enemy, center, 1.75);
                    if (enemy.isAlive() && enemy.addEffect(
                        new MobEffectInstance(ModEffects.PARALYSIS, skill.effectTicks(), 0, false, false, true), player)) {
                        suppressActions(enemy);
                    }
                    effect(player, enemy, MobEffects.MOVEMENT_SLOWDOWN, 60, 1);
                }
            }
            case "dg-4" -> {
                state.berserkTicks = duration;
                effect(player, player, skill.effect().effect(), duration, 2);
                effect(player, player, MobEffects.MOVEMENT_SPEED, duration, 1);
                berserkPulse(player, skill);
            }
            case "dg-5" -> {
                for (LivingEntity enemy : enemies(player, center, skill.range())) {
                    if (enemy instanceof ServerPlayer other && other.isBlocking()) other.disableShield(true);
                    if (!damage(player, enemy, skill, false)) continue;
                    effect(player, enemy, skill.effect().effect(), skill.effectTicks(), 1);
                    enemy.setDeltaMovement(enemy.getDeltaMovement().add(0, .55, 0));
                    enemy.hurtMarked = enemy.hasImpulse = true;
                }
            }
            case "dg-6" -> {
                ItemStack spear = cast.spearEmpowered ? heldGoldenSpear(player) : ItemStack.EMPTY;
                int devourHits = 0;
                if (!spear.isEmpty()) spearRadialImpact(player.serverLevel(), center);
                for (LivingEntity enemy : enemies(player, center, skill.range())) {
                    if (!player.hasLineOfSight(enemy) || (!spear.isEmpty() && !isSpearEnemy(player, enemy))) continue;
                    float before = spear.isEmpty() ? 0 : drainableHealth(enemy);
                    if (!damage(player, enemy, skill, true, spear.isEmpty() ? 1f : 1.20f)) continue;
                    effect(player, enemy, MobEffects.WITHER, 80, 1);
                    effect(player, enemy, skill.effect().effect(), skill.effectTicks(), 1);
                    if (devourHits < 3 && lifeLost(enemy, before) > 0) devourHits++;
                }
                if (player.isAlive() && devourHits > 0) {
                    GoldenDragonSpearItem.addDevour(spear, devourHits * 8);
                    state.bloodlinePower = Math.min(state.bloodlineCapacity(), state.bloodlinePower + devourHits * 4);
                    player.heal(devourHits * 1.5f);
                }
            }
            case "dg-7" -> {
                state.trueDragonTicks = duration;
                effect(player, player, MobEffects.DAMAGE_BOOST, duration, 2);
                effect(player, player, skill.effect().effect(), duration, 1);
                effect(player, player, MobEffects.FIRE_RESISTANCE, duration, 0);
            }
            case "dg-8" -> {
                state.waterfallTicks = duration;
                for (MobEffect harmful : List.copyOf(player.getActiveEffectsMap().keySet())) {
                    if (harmful.getCategory() == MobEffectCategory.HARMFUL) player.removeEffect(harmful);
                }
                effect(player, player, skill.effect().effect(), duration, 2);
                for (LivingEntity enemy : enemies(player, center, skill.range())) {
                    damage(player, enemy, skill, true);
                    knockAway(enemy, center, 1.5);
                }
            }
            case "dg-9" -> {
                boolean spearEmpowered = cast.spearEmpowered && !heldGoldenSpear(player).isEmpty();
                float damage = state.skillDamage(skill) * (spearEmpowered ? 1.25f : 1f);
                DamageSource source = player.damageSources().indirectMagic(player, player);
                if (spearEmpowered) spearRadialImpact(player.serverLevel(), center);
                for (LivingEntity enemy : enemies(player, center, skill.range())) {
                    if (spearEmpowered && (!isSpearEnemy(player, enemy) || !player.hasLineOfSight(enemy))) continue;
                    if (!hurtWithBones(player, enemy, source, damage, false, skillDamageColor(state, skill))) continue;
                    effect(player, enemy, skill.effect().effect(), skill.effectTicks(), 2);
                    effect(player, enemy, ModEffects.PARALYSIS, 50, 0);
                    knockAway(enemy, center, 2.0);
                }
            }
            default -> throw new IllegalArgumentException("Unknown skill " + skill.id());
        }
    }

    private static void tickBuffs(ServerPlayer player, PlayerSoulState state) {
        if (!player.isAlive() || player.isSpectator()) {
            if (state.buffMask() != 0) state.clearBuffs();
            return;
        }
        if (state.counterCooldown > 0) state.counterCooldown--;
        if (state.mountainGravityCooldown > 0) state.mountainGravityCooldown--;
        if (state.goldenDomainTicks > 0 && --state.goldenDomainTicks % 20 == 0 && state.goldenDomainTicks > 0) {
            goldenDomainPulse(player, state, SoulSkillRegistry.byId("bs-3"));
        }
        if (state.natureTicks > 0 && --state.natureTicks % 20 == 0) {
            player.heal(1.5f);
            state.soulPower = Math.min(state.soulCapacity(), state.soulPower + 4);
            if (state.natureTicks > 0) natureField(player, state, SoulSkillRegistry.byId("bs-5"));
        }
        if (state.berserkTicks > 0 && --state.berserkTicks % 20 == 0 && state.berserkTicks > 0) {
            berserkPulse(player, SoulSkillRegistry.byId("dg-4"));
        }
        if (state.overlordTicks > 0) state.overlordTicks--;
        if (state.trueFormTicks > 0) state.trueFormTicks--;
        if (state.invincibleTicks > 0 && --state.invincibleTicks == 0) state.tyrantCharge = 0;
        if (state.trueDragonTicks > 0) state.trueDragonTicks--;
        if (state.waterfallTicks > 0) state.waterfallTicks--;
    }

    private static void goldenDomainPulse(ServerPlayer player, PlayerSoulState state, Skill skill) {
        for (LivingEntity enemy : enemies(player, state.domainCenter, skill.range())) {
            effect(player, enemy, MobEffects.WEAKNESS, skill.effectTicks(), 1);
            effect(player, enemy, skill.effect().effect(), skill.effectTicks(), 0);
            damage(player, enemy, skill, true);
        }
    }

    private static void natureField(ServerPlayer player, PlayerSoulState state, Skill skill) {
        for (LivingEntity ally : allies(player, state.natureCenter, skill.range())) {
            effect(player, ally, MobEffects.REGENERATION, 35, 1);
        }
        for (LivingEntity enemy : enemies(player, state.natureCenter, skill.range())) {
            effect(player, enemy, skill.effect().effect(), skill.effectTicks(), 0);
        }
    }

    private static void berserkPulse(ServerPlayer player, Skill skill) {
        for (LivingEntity ally : allies(player, player.position(), skill.range())) {
            if (ally instanceof ServerPlayer) effect(player, ally, skill.effect().effect(), 22, 0);
        }
    }

    private static ItemStack heldGoldenSpear(ServerPlayer player) {
        if (player.getMainHandItem().is(ModItems.GOLDEN_DRAGON_SPEAR)) return player.getMainHandItem();
        return player.getOffhandItem().is(ModItems.GOLDEN_DRAGON_SPEAR) ? player.getOffhandItem() : ItemStack.EMPTY;
    }

    public static void onMitigatedHit(ServerPlayer player, DamageSource source, float tyrantPrevented) {
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == player || !isEnemy(player, attacker)) return;
        PlayerSoulState state = state(player);
        if (player.invulnerableTime <= 10 && (state.battleArmorManifested || state.resonantSetWord(player) > 0)) {
            combatBurst(player.serverLevel(), player.getBoundingBox().getCenter(), 0x73d6ff, ParticleTypes.ELECTRIC_SPARK, 10, .45);
        }
        if (tyrantPrevented > 0) {
            state.tyrantCharge = Math.min(12f, state.tyrantCharge + tyrantPrevented);
            if (state.counterCooldown == 0) {
                state.counterCooldown = 10;
                Vec3 center = player.position();
                for (LivingEntity enemy : enemies(player, center, SoulSkillRegistry.byId("dg-2").range())) {
                    knockAway(enemy, center, 1.25);
                }
                DragonKingAudio.counter(player.serverLevel(), center);
                ModNetworking.broadcastVisual(player);
            }
        }
        if (source.getDirectEntity() == attacker) applyMountainGravity(player, state, attacker);
    }

    private static void applyMountainGravity(ServerPlayer player, PlayerSoulState state, LivingEntity target) {
        if (state.mountainGravityCooldown > 0 || state.bone(SoulBoneSlot.TORSO) != SoulBoneType.MOUNTAIN_DRAGON_TORSO
            || !target.isAlive() || player.distanceToSqr(target) > 36 || !isEnemy(player, target)) return;
        state.mountainGravityCooldown = 60;
        effect(player, target, MobEffects.MOVEMENT_SLOWDOWN, 45, 2);
        if (!target.onGround() && !target.isInWater() && !target.isPassenger()) {
            Vec3 motion = target.getDeltaMovement();
            target.setDeltaMovement(motion.x * .45, Math.min(motion.y, -.35), motion.z * .45);
            target.hurtMarked = target.hasImpulse = true;
        }
        dust(player.serverLevel(), target.position().add(0, .2, 0), 0xd4a452, 1.05f, 12, .55);
    }

    public static boolean waterfallDeflects(ServerPlayer player, DamageSource source) {
        return state(player).waterfallTicks > 0 && source.is(DamageTypeTags.IS_PROJECTILE)
            && source.getDirectEntity() instanceof Projectile
            && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    public static boolean tyrantGuard(ServerPlayer player, DamageSource source) {
        return state(player).invincibleTicks > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            && source.getEntity() instanceof LivingEntity attacker && source.getDirectEntity() == attacker
            && attacker != player && attacker.distanceToSqr(player) <= 36;
    }

    private static List<LivingEntity> enemies(ServerPlayer player, Vec3 center, int range) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(range),
            living -> isEnemy(player, living) && living.distanceToSqr(center) <= range * range);
    }

    private static boolean isEnemy(ServerPlayer player, LivingEntity living) {
        return canHit(player, living) && !allied(player, living)
            && !(living instanceof ServerPlayer other && other.isCreative())
            && (living instanceof Enemy || living instanceof ServerPlayer || living instanceof DarkGoldConstructEntity
                || (living instanceof com.dragonking.entity.StoryNpcEntity npc && npc.isTrialHostile()));
    }

    static void repelTribulationMobs(ServerPlayer player) {
        for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(4),
            entity -> entity.isAlive() && !allied(player, entity) && player.distanceToSqr(entity) <= 16)) {
            knockAway(mob, player.position(), .85);
        }
    }

    private static List<LivingEntity> allies(ServerPlayer player, Vec3 center, int range) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(range),
            living -> living != player && living.isAlive() && living.distanceToSqr(center) <= range * range && allied(player, living));
    }

    private static boolean allied(ServerPlayer player, LivingEntity entity) {
        if (player.isAlliedTo(entity)) return true;
        if (entity instanceof StoryNpcEntity npc && npc.isCompanionOf(player)) return true;
        if (entity instanceof OwnableEntity ownable) {
            LivingEntity owner = ownable.getOwner();
            return owner == player || owner != null && player.isAlliedTo(owner);
        }
        return false;
    }

    private static void effect(ServerPlayer player, LivingEntity target, MobEffect effect, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, false, true), player);
    }

    private static boolean damage(ServerPlayer player, LivingEntity target, Skill skill, boolean magic) {
        return damage(player, target, skill, magic, 1f);
    }

    private static boolean damage(ServerPlayer player, LivingEntity target, Skill skill, boolean magic, float multiplier) {
        if (skill.style() == Combat.THUNDER && isThunderImmune(target)) return false;
        DamageSource source = magic ? player.damageSources().indirectMagic(player, player) : player.damageSources().playerAttack(player);
        PlayerSoulState state = state(player);
        float dmg = state.skillDamage(skill) * multiplier;
        if (state.battleArmorWord() == 0) dmg *= 1f + state.partialArmorBonusPercent(player) / 100f;
        int traitBonus = state.vaultTraitSkillBonus(player);
        if (traitBonus > 0) dmg *= 1f + traitBonus / 100f;
        if (state.bloodlineBerserkTicks() > 0) dmg *= 1.32f;
        if (state.mechaTier() > 0) dmg *= 1f + 0.08f * state.mechaTier();
        if ((skill.system() == System.BLUE_SILVER || skill.style() == Combat.THUNDER)
            && (player.getMainHandItem().is(ModItems.SEA_GOD_TRIDENT) || player.getOffhandItem().is(ModItems.SEA_GOD_TRIDENT))) {
            dmg *= hasTwinArtifacts(player) ? 1.32f : 1.20f;
        }
        if (skill.system() == System.GOLDEN_DRAGON && hasTwinArtifacts(player)) {
            dmg *= 1.15f;
        }
        return hurtWithBones(player, target, source, dmg, false, skillDamageColor(state, skill));
    }

    private static boolean isThunderImmune(LivingEntity target) {
        return target instanceof SpiritBeastEntity beast && beast.thunderAffinity();
    }

    private static int skillDamageColor(PlayerSoulState state, Skill skill) {
        if (state.dragonGodTicks() > 0) return 0xfff1a6;
        return skill.system() == System.BLUE_SILVER ? 0x4cc7ff : 0xffca54;
    }

    private static boolean hurtForResonance(ServerPlayer player, LivingEntity target, DamageSource source, float damage) {
        float before = target.getHealth() + target.getAbsorptionAmount();
        if (!target.hurt(source, damage)) return false;
        if (reportDamage(player, target, before, TANG_DAMAGE_COLOR) > 0) {
            DragonGodTransformation.onDragonGodHit(player, target, state(player));
        }
        return true;
    }

    public static boolean hurtWithPopup(ServerPlayer player, LivingEntity target, DamageSource source, float damage, int color) {
        float before = target.getHealth() + target.getAbsorptionAmount();
        if (!target.hurt(source, damage)) return false;
        reportDamage(player, target, before, color);
        return true;
    }

    private static float reportDamage(ServerPlayer player, LivingEntity target, float before, int color) {
        float dealt = before - (target.getHealth() + target.getAbsorptionAmount());
        if (color != 0 && dealt >= .05f) ModNetworking.sendDamagePopup(player, target, dealt, color);
        return dealt;
    }

    public static boolean hurtWithBones(ServerPlayer player, LivingEntity target, DamageSource source, float damage, boolean melee) {
        PlayerSoulState state = state(player);
        int color = 0;
        if (!melee || TargetHealth.isInspectable(target) || player.getMainHandItem().is(ModItems.GOLDEN_DRAGON_SPEAR)
            || state.externalBone() != SoulBoneType.NONE || state.bone(SoulBoneSlot.RIGHT_ARM) == SoulBoneType.DRAGON_RIGHT_ARM
            || state.dragonGodTicks() > 0) {
            color = 0xff8f4d;
        }
        if (player.getMainHandItem().getItem() instanceof ForgingHammerItem) color = HAMMER_DAMAGE_COLOR;
        return hurtWithBones(player, target, source, damage, melee, color);
    }

    public static boolean hurtPrimaryAttack(ServerPlayer player, LivingEntity target, DamageSource source, float damage) {
        ItemStack weapon = player.getMainHandItem();
        boolean enemy = isEnemy(player, target);
        float before = weapon.is(ModItems.GOLDEN_DRAGON_SPEAR) && isArtifactEnemy(player, target) && player.hasLineOfSight(target)
            ? drainableHealth(target) : 0;
        boolean hit = hurtWithBones(player, target, source, damage, true);
        if (hit && before > 0) onSpearDevourHit(player, target, weapon, lifeLost(target, before));
        if (hit && enemy) {
            PlayerSoulState state = state(player);
            Vec3 center = target.getBoundingBox().getCenter();
            if (state.jadeHandActive && weapon.isEmpty()) {
                combatBurst(player.serverLevel(), center, 0x7df5c6, ParticleTypes.ENCHANTED_HIT, 12, .33);
            }
            if (state.battleArmorManifested || state.resonantSetWord(player) > 0) {
                combatBurst(player.serverLevel(), center, 0xffd78a, ParticleTypes.ELECTRIC_SPARK, 9, .36);
            }
        }
        return hit;
    }

    private static boolean hurtWithBones(ServerPlayer player, LivingEntity target, DamageSource source, float damage,
                                         boolean melee, int color) {
        PlayerSoulState state = state(player);
        float charge = melee && isEnemy(player, target) ? state.tyrantCharge : 0;
        float healthBefore = target.getHealth();
        float before = healthBefore + target.getAbsorptionAmount();
        if (!target.hurt(source, damage + charge)) return false;
        if (reportDamage(player, target, before, color) <= 0 && target.isAlive()) return true;
        if (charge > 0) state.tyrantCharge = 0;
        if (melee) applyMountainGravity(player, state, target);
        if (!melee) applySpiritCoercion(player, state, target);
        if (state.externalBone() == SoulBoneType.EIGHT_SPIDER_LANCES) {
            effect(player, target, MobEffects.POISON, 60, 1);
            if (player.isAlive() && TargetHealth.canDrainLife(target) && healthBefore > target.getHealth()) player.heal(1.5f);
        }
        if (melee && state.bone(SoulBoneSlot.RIGHT_ARM) == SoulBoneType.DRAGON_RIGHT_ARM) {
            effect(player, target, ModEffects.DRAGON_REND, 40, 0);
        }
        DragonGodTransformation.onDragonGodHit(player, target, state);
        return true;
    }

    private static void applySpiritCoercion(ServerPlayer player, PlayerSoulState state, LivingEntity target) {
        if (!target.isAlive() || target instanceof StoryNpcEntity || target.getMaxHealth() > 180f) return;
        SpiritRealm realm = SpiritRealm.ofPower(state.spiritPower);
        if (realm.ordinal() < SpiritRealm.LING_YUAN_ABYSS.ordinal()) return;
        int slowTicks = realm == SpiritRealm.SHEN_YUAN ? 70 : realm == SpiritRealm.LING_YU ? 50 : 35;
        effect(player, target, MobEffects.MOVEMENT_SLOWDOWN, slowTicks, realm == SpiritRealm.SHEN_YUAN ? 1 : 0);
        if (realm.ordinal() >= SpiritRealm.LING_YU.ordinal()) {
            effect(player, target, MobEffects.WEAKNESS, slowTicks, realm == SpiritRealm.SHEN_YUAN ? 1 : 0);
        }
        player.serverLevel().sendParticles(new DustParticleOptions(new Vector3f(.72f, .44f, 1f), 1.05f),
            target.getX(), target.getY(.75), target.getZ(), 5, .25, .25, .25, 0);
    }

    private static void knockAway(LivingEntity entity, Vec3 center, double strength) {
        Vec3 offset = center.subtract(entity.position());
        entity.knockback(strength, offset.x, offset.z);
        entity.hurtMarked = true;
    }

    private static void spike(ServerPlayer player, Skill skill, Vec3 at, float yaw, float lean, double radius, Set<LivingEntity> hit) {
        BlueSilverSpikeEntity spike = ModEntities.BLUE_SILVER_SPIKE.create(player.serverLevel());
        if (spike == null) return;
        spike.place(at, yaw, lean);
        if (player.serverLevel().addFreshEntity(spike)) spike.erupt(player, skill, hit, radius);
    }

    private static LivingEntity target(ServerPlayer player, Cast cast) {
        Entity entity = cast.target == null ? null : player.serverLevel().getEntity(cast.target);
        return entity instanceof LivingEntity living && canHit(player, living) ? living : null;
    }

    public static List<LivingEntity> targets(ServerPlayer player, Vec3 center, double radius, double height) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, height, radius),
            living -> canHit(player, living) && player.hasLineOfSight(living)
                && living.position().subtract(center).horizontalDistanceSqr() <= radius * radius);
    }

    private static boolean canHit(ServerPlayer player, LivingEntity living) {
        return living != player && living.isAlive() && !living.isSpectator() && !living.isInvulnerable()
            && !allied(player, living)
            && (!(living instanceof ServerPlayer other) || player.server.isPvpAllowed() && player.canHarmPlayer(other));
    }

    public static boolean strike(ServerPlayer player, LivingEntity target, Skill skill) {
        if (!damage(player, target, skill, false)) return false;
        if (skill.effectTicks() > 0) target.addEffect(new MobEffectInstance(skill.effect().effect(), skill.effectTicks(), 0, false, false, true), player);
        player.serverLevel().getChunkSource().broadcast(target, new ClientboundAnimatePacket(target, 4));
        return true;
    }

    public static Vec3 ground(ServerPlayer player, Vec3 point) {
        BlockHitResult result = player.serverLevel().clip(new ClipContext(point.add(0, 1.2, 0), point.add(0, -5, 0),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return result.getType() == HitResult.Type.MISS ? point : result.getLocation().add(0, .025, 0);
    }
}
