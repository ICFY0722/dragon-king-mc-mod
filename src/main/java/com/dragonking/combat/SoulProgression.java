package com.dragonking.combat;

import com.dragonking.ModSounds;
import com.dragonking.entity.DarkGoldConstructEntity;
import com.dragonking.entity.AbyssalFiendEntity;
import com.dragonking.entity.EvilSoulMasterEntity;
import com.dragonking.entity.ModEntities;
import com.dragonking.entity.beast.SpiritBeastEntity;
import com.dragonking.network.ModNetworking;
import com.dragonking.item.BattleArmorHelper;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.UUID;

public final class SoulProgression {
    private static final UUID HEALTH_ID = UUID.fromString("00b10d00-1ec0-4301-8000-000000000001");
    private static final UUID ATTACK_ID = UUID.fromString("00b10d00-1ec0-4301-8000-000000000002");
    private static final UUID ARMOR_ID = UUID.fromString("00b10d00-1ec0-4301-8000-000000000003");
    private static final UUID SPEED_ID = UUID.fromString("00b10d00-1ec0-4301-8000-000000000004");
    private static final UUID ARMOR_VAULT_ID = UUID.fromString("00b10d00-1ec0-4301-8000-000000000005");
    private static final int[] ASCENSION_REWARDS = {15, 45, 140, 450, 1200};

    private SoulProgression() {}

    static void awardKillXp(ServerPlayer player, LivingEntity killed) {
        if (killed instanceof Player || killed instanceof DarkGoldConstructEntity) return;
        if (killed instanceof EvilSoulMasterEntity) {
            awardCultivation(player, 45, 35, 25);
            return;
        }
        if (killed instanceof AbyssalFiendEntity) {
            awardCultivation(player, 65, 55, 40);
            return;
        }
        if (!(killed instanceof Monster) && !killed.getType().is(ModEntities.SPIRIT_BEASTS)) return;
        float health = killed.getMaxHealth();
        int xp = Math.round(10 + health * 2 + Math.max(0, health - 40) * 2);
        if (killed instanceof SpiritBeastEntity beast) {
            xp += (int) Math.round(14 * Math.sqrt(beast.years()));
            PlayerSoulState state = SoulStateManager.state(player);
            int gained = addAscensionEnergy(state, ascensionReward(beast.years(), beast.trialSummoned()));
            addSpiritPower(state, beastSpiritReward(beast.years()));
            awardXp(player, xp);
            if (gained > 0) player.displayClientMessage(Component.translatable("progression.dragonking.ascension.gain",
                gained, state.ascensionEnergy()), true);
            return;
        }
        awardXp(player, xp);
    }

    static void awardCultivation(ServerPlayer player, int xp, int energy, int spirit) {
        PlayerSoulState state = SoulStateManager.state(player);
        addAscensionEnergy(state, energy);
        addSpiritPower(state, spirit);
        if (xp > 0) awardXp(player, xp);
        else ModNetworking.sendState(player);
    }

    static int beastSpiritReward(int years) {
        return (int) Math.round(15 + 7.5 * Mth.clamp(Math.log10(Math.max(10, years)) - 1, 0, 4));
    }

    static int ascensionReward(int years, boolean trialSummoned) {
        int last = ASCENSION_REWARDS.length - 1;
        double position = Mth.clamp(Math.log10(Math.max(10, years)) - 1, 0, last);
        int decade = Math.min((int) position, last - 1);
        double reward = Mth.lerp(position - decade, ASCENSION_REWARDS[decade], ASCENSION_REWARDS[decade + 1]);
        return (int) Math.round(reward * (trialSummoned ? 1.5 : 1));
    }

    static int addAscensionEnergy(PlayerSoulState state, int amount) {
        int gained = Math.min(Math.max(0, amount), Integer.MAX_VALUE - state.ascensionEnergy);
        state.ascensionEnergy += gained;
        return gained;
    }

    public static int addSpiritPower(PlayerSoulState state, int amount) {
        int previous = state.spiritPower;
        state.setSpiritPower((int) Mth.clamp((long) previous + amount, 0L, PlayerSoulState.MAX_SPIRIT_POWER));
        return state.spiritPower - previous;
    }

    public static void awardXp(ServerPlayer player, int amount) {
        PlayerSoulState state = SoulStateManager.state(player);
        if (amount <= 0) return;
        int previous = state.rank;
        advanceXp(state, amount);
        if (state.rank != previous) {
            syncAttributes(player);
            player.displayClientMessage(Component.translatable("progression.dragonking.rank", state.rank,
                Component.translatable(SoulRealm.ofRank(state.rank).key())), true);
            ModNetworking.broadcastVisual(player);
        }
        if (state.rank >= 30 && awakenEmpress(player, false)) return;
        if (atBottleneck(state) && !state.bottleneckReminded) remindBottleneck(player, state);
        ModNetworking.sendState(player);
    }

    public static void advanceXp(PlayerSoulState state, int amount) {
        long bank = (long) state.soulXp + amount;
        int limit = Math.min(SoulRealm.maxAllowedRank(state.unlockedRings()), SoulRealm.coreGateRank(state.soulCores));
        if (limit >= SoulRealm.MAX_RANK && !SoulRealm.canAscendGod(state)) limit = 99;
        while (state.rank < limit && bank >= state.xpToNext()) {
            bank -= state.xpToNext();
            state.rank++;
            state.bottleneckReminded = false;
        }
        state.soulXp = (int) Math.min(bank, state.xpToNext());
    }

    private static boolean atBottleneck(PlayerSoulState state) {
        return state.rank < SoulRealm.MAX_RANK && state.soulXp >= state.xpToNext()
            && (atCoreGate(state) || state.rank >= SoulRealm.maxAllowedRank(state.unlockedRings())
                || (state.rank >= 99 && !SoulRealm.canAscendGod(state)));
    }

    private static boolean atCoreGate(PlayerSoulState state) {
        return SoulRealm.atCoreGate(state.rank, state.unlockedRings(), state.soulCores);
    }

    private static void remindBottleneck(ServerPlayer player, PlayerSoulState state) {
        state.bottleneckReminded = true;
        if (state.rank >= 99 && !SoulRealm.canAscendGod(state)) {
            player.displayClientMessage(Component.translatable("progression.dragonking.god_bottleneck"), true);
        } else {
            player.displayClientMessage(atCoreGate(state)
                ? Component.translatable("progression.dragonking.core_bottleneck", state.soulCores + 1)
                : Component.translatable("progression.dragonking.bottleneck", state.unlockedRings() + 1), true);
        }
    }

    static boolean stopMeditation(PlayerSoulState state) {
        if (!state.meditating) return false;
        state.meditating = false;
        state.meditationTicks = 0;
        return true;
    }

    static void toggleMeditation(ServerPlayer player) {
        PlayerSoulState state = SoulStateManager.state(player);
        if (!stopMeditation(state)) {
            if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.isSprinting()
                || state.cast != null || state.absorption != null) return;
            state.meditating = true;
        }
        if (atBottleneck(state) && !state.bottleneckReminded) remindBottleneck(player, state);
        else player.displayClientMessage(Component.translatable(state.meditating
            ? "progression.dragonking.meditation_on" : "progression.dragonking.meditation_off"), true);
        sync(player);
    }

    static void tick(ServerPlayer player, PlayerSoulState state) {
        syncBattleArmor(player, state);
        if (state.meditating && (!player.isAlive() || player.isSpectator() || player.isPassenger()
            || player.isSprinting() || player.swinging)) {
            stopMeditation(state);
            sync(player);
        }
        if (!player.isAlive() || player.isSpectator()) return;
        tickSealTribulation(player, state);
        if (!player.isAlive()) return;

        if ((!state.battleArmorManifested || state.meditating) && player.tickCount % (state.meditating ? 20 : 40) == 0) {
            for (ItemStack stack : state.armorVault) {
                if (stack.isDamageableItem() && stack.isDamaged()) stack.setDamageValue(stack.getDamageValue() - 1);
            }
        }
        refreshBoneEffects(player, state);
        tickArmorGlide(player, state);
        float meditation = state.meditating ? 4f : 1f;
        float xuanTian = state.xuanTianTicks() > 0 ? 1.65f : 1f;
        float soulRegen = (state.trainingMode ? .375f : .21f + (state.ring(5).occupied() ? .22f : 0)) * xuanTian;
        if (state.battleArmorWord == 2) soulRegen *= 1.30f;
        int traitRegen = state.vaultTraitRegenBonus(player);
        if (traitRegen > 0) soulRegen *= 1f + traitRegen / 100f;
        float bloodRegen = state.trainingMode ? .375f : .16f + state.bloodlineSeals * .012f;
        float coreRegen = state.soulCores >= 3 ? 2.15f : 1f + .40f * state.soulCores;
        state.soulPower = Math.min(state.soulCapacity(), state.soulPower + soulRegen * meditation * coreRegen);
        state.bloodlinePower = Math.min(state.bloodlineCapacity(), state.bloodlinePower + bloodRegen * meditation * coreRegen);

        if (state.meditating) {
            int elapsed = state.meditationTicks++;
            if (elapsed % 5 == 0) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 0, false, false, false));
            if (state.meditationTicks % 20 == 0) {
                addSpiritPower(state, state.xuanTianTicks() > 0 ? 6 : 4);
                awardXp(player, (state.xuanTianTicks() > 0 ? 16 : 12) + state.rank / 2);
            }
        }
        if (!state.trainingMode && state.ring(4).occupied() && player.tickCount % 60 == 0) player.heal(1f);
        if (state.battleArmorWord == 4 && player.tickCount % 40 == 0) player.heal(1f);
    }

    private static void refreshBoneEffects(ServerPlayer player, PlayerSoulState state) {
        state.boneNightVision = refreshBoneEffect(player, MobEffects.NIGHT_VISION, state.boneNightVision,
            state.bone(SoulBoneSlot.HEAD) == SoulBoneType.WISDOM_SKULL, 260, 220);
        state.boneJumpBoost = refreshBoneEffect(player, MobEffects.JUMP, state.boneJumpBoost,
            state.bone(SoulBoneSlot.RIGHT_LEG) == SoulBoneType.SHADOW_RIGHT_LEG, 20, 10);
    }

    private static MobEffectInstance refreshBoneEffect(ServerPlayer player, MobEffect effect, MobEffectInstance owned,
                                                       boolean equipped, int duration, int refreshAt) {
        MobEffectInstance current = player.getEffect(effect);
        // Vanilla can merge a potion into the same instance. Release ownership when its properties change.
        boolean fromBone = current != null && current == owned && current.isAmbient() && !current.isVisible() && !current.showIcon()
            && current.getAmplifier() == 0 && current.getDuration() > 0 && current.getDuration() <= duration;
        if (!equipped) {
            if (fromBone) player.removeEffect(effect);
            return null;
        }
        if (current == null || fromBone && current.getDuration() <= refreshAt) {
            player.addEffect(new MobEffectInstance(effect, duration, 0, true, false, false));
            return player.getEffect(effect);
        }
        return fromBone ? current : null;
    }

    static boolean syncBattleArmor(ServerPlayer player, PlayerSoulState state) {
        int rawWord = player.isAlive() ? state.effectiveSetWord(player) : 0;
        int word = Math.min(rawWord, state.armorWordLimit(player));
        boolean changed = word != state.battleArmorWord;
        if (changed) {
            state.battleArmorWord = word;
            if (rawWord > word && !state.trainingMode) {
                player.displayClientMessage(Component.translatable("armor.dragonking.realm_capped",
                    rawWord, BattleArmorHelper.requiredRank(rawWord)), true);
            }
            refresh(player, state);
        } else {
            syncVaultArmorDefense(player, state);
        }

        var abilities = player.getAbilities();
        if (player.isCreative() || player.isSpectator()) {
            state.grantedArmorFlight = false;
        } else if (word == 4 || state.mechaTier() >= 2) {
            if (!abilities.mayfly) {
                abilities.mayfly = true;
                state.grantedArmorFlight = true;
                player.onUpdateAbilities();
            }
        } else if (state.grantedArmorFlight) {
            state.grantedArmorFlight = false;
            abilities.mayfly = false;
            abilities.flying = false;
            player.onUpdateAbilities();
        }
        return changed;
    }

    static void armorJumpInput(ServerPlayer player, PlayerSoulState state, boolean held) {
        long now = player.serverLevel().getGameTime();
        boolean fresh = state.armorJumpUntil < now;
        state.armorJumpUntil = Long.MIN_VALUE;
        if (!held || state.battleArmorWord != 3 || !canGlide(player)) return;
        state.armorJumpUntil = now + 12;
        if (!fresh || state.armorLiftUsed) return;

        state.armorLiftUsed = true;
        state.armorGliding = false;
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 movement = player.getDeltaMovement().add(forward.scale(.28));
        player.setDeltaMovement(movement.x, Math.max(.36, movement.y), movement.z);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    private static void tickArmorGlide(ServerPlayer player, PlayerSoulState state) {
        if (player.onGround() || player.isInWater() || player.isInLava()) {
            state.armorLiftUsed = false;
            state.armorJumpUntil = Long.MIN_VALUE;
        }
        boolean engaged = player.isShiftKeyDown() || state.armorJumpUntil >= player.serverLevel().getGameTime();
        state.armorGliding = state.battleArmorWord == 3 && canGlide(player) && engaged
            && (state.armorGliding || player.getDeltaMovement().y < -.15 || player.fallDistance > .15f);
        if (state.armorGliding) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 8, 0, false, false, false));
        }
    }

    private static boolean canGlide(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.getAbilities().flying && !player.onGround()
            && !player.isInWater() && !player.isInLava() && !player.isPassenger() && !player.isFallFlying()
            && !player.onClimbable();
    }

    static void syncAttributes(ServerPlayer player) {
        PlayerSoulState state = SoulStateManager.state(player);
        float rank = Mth.clamp((state.rank - 10) / 90f, 0, 1);
        float seals = state.bloodlineSeals / 18f;
        float growth = (rank * .7f + seals * .3f) * (state.trainingMode ? 0 : 1);
        boolean imperial = !state.trainingMode && state.ring(7).occupied();
        float oldMaxHealth = player.getMaxHealth();
        int boneHealth = switch (state.bone(SoulBoneSlot.TORSO)) {
            case FROST_TORSO -> 10;
            case MOUNTAIN_DRAGON_TORSO -> 16;
            default -> 0;
        };
        int boneArmor = state.bone(SoulBoneSlot.TORSO) == SoulBoneType.MOUNTAIN_DRAGON_TORSO ? 6 : 0;
        int boneAttack = (state.bone(SoulBoneSlot.RIGHT_ARM) == SoulBoneType.DRAGON_RIGHT_ARM ? 5 : 0)
            + (state.externalBone() == SoulBoneType.DARK_GOLD_TERROR_CLAWS ? 4 : 0);
        float jadeAttack = state.jadeHandActive ? 2.5f : 0f;
        double boneSpeed = state.bone(SoulBoneSlot.LEFT_LEG) == SoulBoneType.NETHER_LEFT_LEG ? 1.15 : 1;
        modifier(player, Attributes.MAX_HEALTH, HEALTH_ID, growth * 24 + (imperial ? 4 : 0) + state.battleArmorWord * 2 + boneHealth,
            AttributeModifier.Operation.ADDITION);
        modifier(player, Attributes.ATTACK_DAMAGE, ATTACK_ID, growth * 10 + (!state.trainingMode && state.ring(3).occupied() ? 3 : 0) + boneAttack + jadeAttack,
            AttributeModifier.Operation.ADDITION);
        modifier(player, Attributes.ARMOR, ARMOR_ID, growth * 8 + (!state.trainingMode && state.ring(2).occupied() ? 3 : 0) + state.battleArmorWord + boneArmor,
            AttributeModifier.Operation.ADDITION);
        syncVaultArmorDefense(player, state);
        modifier(player, Attributes.MOVEMENT_SPEED, SPEED_ID, (1 + growth * .15 + (imperial ? .05 : 0)) * boneSpeed - 1,
            AttributeModifier.Operation.MULTIPLY_TOTAL);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        else if (player.isAlive() && player.getHealth() >= oldMaxHealth) player.setHealth(player.getMaxHealth());
    }

    private static void syncVaultArmorDefense(ServerPlayer player, PlayerSoulState state) {
        double bonus = 0;
        if (player.isAlive() && !player.isSpectator() && state.battleArmorManifested && state.hasVaultArmor()) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                int vaultWord = state.vaultWord(slot);
                if (vaultWord <= BattleArmorHelper.slotWord(player, slot)) continue;
                double vaultArmor = armorDefense(state.vaultArmor(slot), slot);
                double physicalArmor = armorDefense(player.getItemBySlot(slot), slot);
                bonus += Math.max(0, vaultArmor - physicalArmor);
            }
        }
        modifier(player, Attributes.ARMOR, ARMOR_VAULT_ID, bonus, AttributeModifier.Operation.ADDITION);
    }

    private static double armorDefense(ItemStack stack, EquipmentSlot slot) {
        double armor = 0;
        for (AttributeModifier modifier : stack.getAttributeModifiers(slot).get(Attributes.ARMOR)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) armor += modifier.getAmount();
        }
        return armor;
    }

    private static void modifier(ServerPlayer player, Attribute attribute, UUID id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier previous = instance.getModifier(id);
        if (previous != null) {
            if (previous.getAmount() == amount) return;
            instance.removeModifier(id);
        }
        if (amount != 0) instance.addPermanentModifier(new AttributeModifier(id, "Dragon King cultivation", amount, operation));
    }

    static boolean breakSeal(ServerPlayer player) {
        PlayerSoulState state = SoulStateManager.state(player);
        if (!player.isAlive() || player.isSpectator() || state.sealTribulationTicks > 0) return false;
        if (state.bloodlineSeals >= 18) {
            player.displayClientMessage(Component.translatable("progression.dragonking.seal_max"), true);
            return false;
        }
        if (state.trainingMode || player.isCreative()) {
            finishSeal(player, state, false);
        } else {
            state.sealTribulationTicks = 40;
            player.displayClientMessage(Component.translatable("progression.dragonking.seal_tribulation_start"), true);
            player.serverLevel().playSound(null, player.blockPosition(), ModSounds.GOLDEN_DRAGON_ROAR, SoundSource.PLAYERS, 1f, .85f);
        }
        return true;
    }

    private static void tickSealTribulation(ServerPlayer player, PlayerSoulState state) {
        if (state.sealTribulationTicks == 0 || --state.sealTribulationTicks % 10 != 0) return;
        int nextSeal = state.bloodlineSeals + 1;
        boolean midPhase = state.bloodlineSeals >= 3 && state.bloodlineSeals < 10;
        boolean highPhase = state.bloodlineSeals >= 10;
        boolean hasSuppressor = state.sealStabilizerCharges() > 0;
        boolean hasLifeGold = player.getInventory().countItem(com.dragonking.item.ModItems.LIFE_GOLD) > 0;
        boolean inSanctuary = com.dragonking.world.DouluoGeography.isDouluoWorld(player.serverLevel())
            && (player.distanceToSqr(-352.0, 72.0, 0.0) <= 22.0 * 22.0
                || player.distanceToSqr(-155.0, 70.0, 128.0) <= 18.0 * 18.0);
        boolean highHarmony = state.soulCores >= 3 || state.bone(SoulBoneSlot.TORSO) == SoulBoneType.MOUNTAIN_DRAGON_TORSO
            || hasLifeGold || inSanctuary;
        boolean stabilized = state.bloodlineSeals < 3 || (midPhase ? hasSuppressor : (hasSuppressor || highHarmony));
        SoulStateManager.dust(player.serverLevel(), player.position().add(0, 1, 0),
            stabilized ? (highPhase ? 0x67ffaa : 0x62e8ff) : 0xe62e49, 1.25f, 22, .65);
        SoulStateManager.dust(player.serverLevel(), player.position().add(0, 1, 0), 0xffc553, 1.1f, 22, .55);
        SoulStateManager.repelTribulationMobs(player);
        float recoil = (1.0f + nextSeal * 0.25f) * (state.bloodlineSeals < 3 ? 0.75f : 1.0f);
        if (midPhase) {
            if (hasSuppressor) {
                recoil *= 0.28f;
            } else {
                recoil *= 2.25f;
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0));
                if (state.sealTribulationTicks == 30) {
                    player.displayClientMessage(Component.translatable("progression.dragonking.seal_need_herbs"), true);
                }
            }
        } else if (highPhase) {
            int supportCount = (hasSuppressor ? 1 : 0) + (state.soulCores >= 3 ? 1 : 0)
                + (state.bone(SoulBoneSlot.TORSO) == SoulBoneType.MOUNTAIN_DRAGON_TORSO ? 1 : 0)
                + (hasLifeGold || inSanctuary ? 1 : 0);
            if (supportCount >= 2) {
                recoil *= 0.25f;
                if (state.sealTribulationTicks == 30) {
                    player.displayClientMessage(Component.translatable("progression.dragonking.seal_sanctuary_protect"), true);
                }
            } else if (supportCount == 1) {
                recoil *= 0.65f;
            } else {
                recoil *= 2.40f;
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                if (state.sealTribulationTicks == 30) {
                    player.displayClientMessage(Component.translatable("progression.dragonking.seal_backlash"), true);
                }
            }
        }
        player.hurt(player.damageSources().magic(), recoil);
        if (state.sealTribulationTicks == 0 && player.isAlive()) {
            if (state.bloodlineSeals >= 3 && hasSuppressor) state.consumeSealStabilizer();
            finishSeal(player, state, true);
        }
    }

    private static void finishSeal(ServerPlayer player, PlayerSoulState state, boolean survivedTribulation) {
        setSeals(player, Math.min(18, state.bloodlineSeals + 1));
        state.bloodlinePower = state.bloodlineCapacity();
        if (survivedTribulation) addSpiritPower(state, 60);
        boolean awakened = awakenEmpress(player, false);
        if (!awakened) ModNetworking.sendState(player);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, .88f, .9f);
        player.serverLevel().sendParticles(new DustParticleOptions(new Vector3f(1f, .68f, .18f), 1.35f),
            player.getX(), player.getY() + 1, player.getZ(), 48, .42, .7, .42, .08);
    }

    public static boolean awakenEmpress(ServerPlayer player, boolean force) {
        PlayerSoulState state = SoulStateManager.state(player);
        if (state.empressAwakened || !force && state.rank < 30 && (state.unlockedRings() < 3 || state.bloodlineSeals < 2)) return false;
        state.empressAwakened = true;
        addSpiritPower(state, 80);
        awardXp(player, 150);
        Vec3 center = player.position().add(0, 1, 0);
        SoulStateManager.dust(player.serverLevel(), center, 0x42ef93, 1.35f, 48, .7);
        SoulStateManager.dust(player.serverLevel(), center, 0xffdc78, 1.2f, 36, .65);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.GOLDEN_DRAGON_ROAR, SoundSource.PLAYERS, .85f, 1.1f);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, .9f, 1.15f);
        player.displayClientMessage(Component.translatable("progression.dragonking.empress_awakened"), false);
        sync(player);
        return true;
    }

    static void setSeals(ServerPlayer player, int seals) {
        PlayerSoulState state = SoulStateManager.state(player);
        state.bloodlineSeals = Mth.clamp(seals, 0, 18);
        grantSixthSealSpearIfMissing(player, state);
        refresh(player, state);
        player.displayClientMessage(Component.translatable("progression.dragonking.seals", state.bloodlineSeals), true);
    }

    private static void grantSixthSealSpearIfMissing(ServerPlayer player, PlayerSoulState state) {
        if (state.bloodlineSeals < 6 || state.story().hasFlag(com.dragonking.story.TangWulinStoryState.FLAG_SIXTH_SEAL_SPEAR)) {
            return;
        }
        state.story().addFlag(com.dragonking.story.TangWulinStoryState.FLAG_SIXTH_SEAL_SPEAR);
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(com.dragonking.item.ModItems.GOLDEN_DRAGON_SPEAR)) return;
        }
        ItemStack spear = new ItemStack(com.dragonking.item.ModItems.GOLDEN_DRAGON_SPEAR);
        if (!inv.add(spear)) player.drop(spear, false);
        player.displayClientMessage(Component.translatable("progression.dragonking.sixth_seal_spear"), false);
    }

    public static void syncPlayerFromStory(ServerPlayer player) {
        PlayerSoulState state = SoulStateManager.state(player);
        refresh(player, state);
        SoulScaleManager.syncPlayer(player, state);
    }

    public static void ensureStoryRankAndSeals(ServerPlayer player, int minRank, int minSeals) {
        PlayerSoulState state = SoulStateManager.state(player);
        if (state.rank < minRank) state.setRankDirect(minRank);
        if (state.bloodlineSeals < minSeals) state.bloodlineSeals = Mth.clamp(minSeals, 0, 18);
        grantSixthSealSpearIfMissing(player, state);
        refresh(player, state);
        SoulScaleManager.syncPlayer(player, state);
    }

    static void refresh(ServerPlayer player, PlayerSoulState state) {
        state.soulPower = Math.min(state.soulPower, state.soulCapacity());
        state.bloodlinePower = Math.min(state.bloodlinePower, state.bloodlineCapacity());
        syncAttributes(player);
        sync(player);
    }

    static void bonesChanged(ServerPlayer player, PlayerSoulState state) {
        syncAttributes(player);
        refreshBoneEffects(player, state);
        sync(player);
    }

    static void sync(ServerPlayer player) {
        ModNetworking.sendState(player);
        ModNetworking.broadcastVisual(player);
    }
}
