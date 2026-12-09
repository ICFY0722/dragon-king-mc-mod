package com.dragonking.combat;

import com.dragonking.ModSounds;
import com.dragonking.entity.SpiritRingOrbEntity;
import com.dragonking.item.SpiritRingCoreItem;
import com.dragonking.network.ModNetworking;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class RingAbsorption {
    static final int DURATION = 60;
    static final int ASCEND_COST = 100;
    private static final double ORB_REACH = 4.75;

    static final class Channel {
        final ServerLevel level;
        final Vec3 origin;
        final RingSlot ring;
        final SpiritRingOrbEntity orb;
        final InteractionHand hand;
        final ItemStack stack;
        final ItemStack expectedStack;
        final int slot;
        final int safeAge;
        int ticks = DURATION;

        Channel(ServerPlayer player, RingSlot ring, SpiritRingOrbEntity orb, InteractionHand hand, ItemStack stack,
                int slot, int safeAge) {
            this.level = player.serverLevel();
            this.origin = player.position();
            this.ring = ring;
            this.orb = orb;
            this.hand = hand;
            this.stack = stack;
            this.expectedStack = stack.copy();
            this.slot = slot;
            this.safeAge = safeAge;
        }

        boolean valid(ServerPlayer player) {
            if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.isSprinting()
                || level != player.serverLevel() || player.position().distanceToSqr(origin) > 2.25) return false;
            if (orb != null) return inReach(player, orb) && orb.claimedBy(player);
            ItemStack held = player.getItemInHand(hand);
            return held == stack && !held.isEmpty() && ItemStack.isSameItemSameTags(held, expectedStack);
        }

        boolean risky() { return ring.years() > safeAge; }
    }

    private RingAbsorption() {}

    static boolean start(ServerPlayer player, RingSlot ring, SpiritRingOrbEntity orb, InteractionHand hand, ItemStack stack) {
        PlayerSoulState state = SoulStateManager.state(player);
        int slot = eligibleSlot(player, state, ring);
        if (slot < 0) return false;
        if (orb != null && (!inReach(player, orb) || !orb.claim(player))) {
            player.displayClientMessage(Component.translatable("progression.dragonking.orb_unavailable"), true);
            return false;
        }
        SoulProgression.stopMeditation(state);
        int safe = RingAgeTier.safeAgeLimit(slot, state.rank, state.bloodlineSeals, state.battleArmorWord,
            state.spiritPower(), state.whaleGlueBonus());
        state.absorption = new Channel(player, ring, orb, hand, stack, slot, safe);
        if (state.absorption.risky()) {
            player.displayClientMessage(Component.translatable("progression.dragonking.backlash", ring.years(), safe), true);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.PLAYERS, .45f, 1.45f);
        }
        SoulProgression.sync(player);
        return true;
    }

    private static boolean inReach(ServerPlayer player, SpiritRingOrbEntity orb) {
        return !orb.isRemoved() && orb.level() == player.level()
            && player.distanceToSqr(orb) <= ORB_REACH * ORB_REACH && player.hasLineOfSight(orb);
    }

    private static boolean available(ServerPlayer player, PlayerSoulState state) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || state.cast != null) return false;
        if (state.absorption != null) {
            player.displayClientMessage(Component.translatable("progression.dragonking.absorption_busy"), true);
            return false;
        }
        return true;
    }

    private static int eligibleSlot(ServerPlayer player, PlayerSoulState state, RingSlot ring) {
        if (!available(player, state)) return -1;
        int slot = state.absorptionSlot(ring.years());
        if (slot < 0) {
            player.displayClientMessage(Component.translatable("progression.dragonking.no_ring_slot"), true);
            return -1;
        }
        return meetsRankRequirement(player, state, slot) && meetsSpiritContract(player, state, slot) ? slot : -1;
    }

    private static boolean meetsRankRequirement(ServerPlayer player, PlayerSoulState state, int slot) {
        if (state.trainingMode() || state.ring(slot).occupied()) return true;
        int required = SoulRealm.requiredRankForSlot(slot);
        if (state.rank >= required) return true;
        player.displayClientMessage(Component.translatable("progression.dragonking.ring_rank_required",
            required, state.rank, slot + 1), true);
        return false;
    }

    private static boolean meetsSpiritContract(ServerPlayer player, PlayerSoulState state, int slot) {
        if (state.trainingMode() || state.ring(slot).occupied() || player.isCreative()) return true;
        SpiritSoulKind required = null;
        for (SpiritSoulKind kind : SpiritSoulKind.values()) {
            if (kind == SpiritSoulKind.NONE || !kind.carriesSlot(slot)) continue;
            if (kind.unlocked(state)) return true;
            if (required == null) required = kind;
        }
        if (required != null) {
            player.displayClientMessage(Component.translatable("progression.dragonking.ring_spirit_required",
                slot + 1, Component.translatable(required.translationKey())), true);
            return false;
        }
        return true;
    }

    static boolean instant(ServerPlayer player, RingSlot ring) {
        PlayerSoulState state = SoulStateManager.state(player);
        int slot = eligibleSlot(player, state, ring);
        if (slot < 0) return false;
        SoulProgression.stopMeditation(state);
        completeAbsorption(player, state, slot, ring, false);
        return true;
    }

    static boolean ascendSlot(ServerPlayer player, int slot) {
        PlayerSoulState state = SoulStateManager.state(player);
        if (slot < 0 || slot >= RingSlot.COUNT || !available(player, state)) return false;
        RingSlot ring = state.ring(slot);
        if (!ring.occupied()) {
            player.displayClientMessage(Component.translatable("progression.dragonking.ascension.empty", slot + 1), true);
            return false;
        }
        if (!canGrow(player, ring, slot)) return false;
        int growth = cappedGrowth(player, state, ring, slot, Math.max(100, ring.years() / 10));
        if (growth <= 0) return false;
        int cost = state.trainingMode() ? ASCEND_COST / 2 : ASCEND_COST;
        if (state.ascensionEnergy < cost) {
            player.displayClientMessage(Component.translatable("progression.dragonking.ascension.low_energy",
                cost, state.ascensionEnergy), true);
            return false;
        }
        state.ascensionEnergy -= cost;
        growRing(player, state, slot, growth);
        return true;
    }

    static boolean infuseCore(ServerPlayer player, ItemStack stack) {
        PlayerSoulState state = SoulStateManager.state(player);
        if (!available(player, state) || !(stack.getItem() instanceof SpiritRingCoreItem) || stack.isEmpty()) return false;
        RingSlot core = SpiritRingCoreItem.ring(stack);
        if (!core.occupied()) return false;

        int slot = state.selectedSlot();
        if (!state.ring(slot).occupied()) {
            slot = 0;
            while (slot < RingSlot.COUNT && !state.ring(slot).occupied()) slot++;
            if (slot == RingSlot.COUNT) return false;
        }
        RingSlot ring = state.ring(slot);
        if (!canGrow(player, ring, slot)) return false;
        int growth = cappedGrowth(player, state, ring, slot, Math.max(20, core.years() / 2));
        if (growth <= 0) return false;
        stack.shrink(1);
        growRing(player, state, slot, growth);
        return true;
    }

    private static int cappedGrowth(ServerPlayer player, PlayerSoulState state, RingSlot ring, int slot, int desired) {
        if (state.trainingMode()) return desired;
        int safeAge = RingAgeTier.safeAgeLimit(slot, state.rank, state.bloodlineSeals, state.battleArmorWord,
            state.spiritPower(), state.whaleGlueBonus());
        if (ring.years() >= safeAge) {
            player.displayClientMessage(Component.translatable("progression.dragonking.ascension.safe_limit", safeAge), true);
            return 0;
        }
        return Math.min(desired, safeAge - ring.years());
    }

    static boolean ascendSpiritBond(ServerPlayer player, SpiritSoulKind kind) {
        PlayerSoulState state = SoulStateManager.state(player);
        if (kind == SpiritSoulKind.NONE || !kind.unlocked(state) || !available(player, state)) return false;
        int[] slots = kind.carriedSlots();
        boolean canGrow = false;
        int firstBlockedSafe = 0;
        for (int slot : slots) {
            RingSlot ring = state.ring(slot);
            if (!ring.occupied() || ring.years() >= Integer.MAX_VALUE) continue;
            if (state.trainingMode()) {
                canGrow = true;
            } else {
                int safeAge = RingAgeTier.safeAgeLimit(slot, state.rank, state.bloodlineSeals, state.battleArmorWord,
                    state.spiritPower(), state.whaleGlueBonus());
                if (ring.years() < safeAge) canGrow = true;
                else if (firstBlockedSafe == 0) firstBlockedSafe = safeAge;
            }
        }
        if (!canGrow) {
            player.displayClientMessage(firstBlockedSafe > 0
                ? Component.translatable("progression.dragonking.ascension.safe_limit", firstBlockedSafe)
                : Component.translatable("progression.dragonking.bond.no_growth"), true);
            return false;
        }
        int cost = SpiritSoulKind.bondAscensionCost(state.trainingMode());
        if (state.ascensionEnergy < cost) {
            player.displayClientMessage(Component.translatable("progression.dragonking.ascension.low_energy",
                cost, state.ascensionEnergy), true);
            return false;
        }

        state.ascensionEnergy -= cost;
        int grown = 0;
        int reward = 25;
        for (int slot : slots) {
            RingSlot ring = state.ring(slot);
            if (!ring.occupied() || ring.years() == Integer.MAX_VALUE) continue;
            int step = Math.max(80, ring.years() / 12);
            if (!state.trainingMode()) {
                int safeAge = RingAgeTier.safeAgeLimit(slot, state.rank, state.bloodlineSeals, state.battleArmorWord,
                    state.spiritPower(), state.whaleGlueBonus());
                if (ring.years() >= safeAge) continue;
                step = Math.min(step, safeAge - ring.years());
            }
            RingSlot evolved = evolveRing(ring, step);
            state.rings[slot] = evolved;
            if (evolved.tier() != ring.tier()) reward += 100;
            grown++;
        }
        SoulProgression.stopMeditation(state);
        boolean spiritEvolved = false;
        if ((kind == SpiritSoulKind.JIN_YU || kind == SpiritSoulKind.TYRANT_REX) && state.spiritEvolution() < 3) {
            state.setSpiritEvolution(state.spiritEvolution() + 1);
            spiritEvolved = true;
            if (state.spiritEvolution() >= 2 && (state.rank() >= 30 || state.unlockedRings() >= 3)
                && !SpiritSoulKind.TYRANT_REX.contracted(state.spiritContractMask())) {
                state.spiritContractMask |= SpiritSoulKind.TYRANT_REX.bit();
            }
        }
        SoulProgression.addSpiritPower(state, reward);
        SoulProgression.advanceXp(state, reward);
        SoulProgression.refresh(player, state);
        SoulProgression.awakenEmpress(player, false);

        ServerLevel level = player.serverLevel();
        DustParticleOptions emerald = new DustParticleOptions(new Vector3f(.22f, .88f, .55f), 1.15f);
        DustParticleOptions gold = new DustParticleOptions(new Vector3f(1f, .78f, .32f), 1.15f);
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12;
            level.sendParticles(i % 2 == 0 ? emerald : gold, player.getX() + 1.25 * Math.cos(angle),
                player.getY() + .55, player.getZ() + 1.25 * Math.sin(angle), 2, .05, .32, .05, .03);
        }
        level.playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, .9f, 1f);
        if (spiritEvolved) {
            player.displayClientMessage(Component.translatable("progression.dragonking.spirit_evolved",
                Component.translatable(kind.translationKey(state.spiritEvolution())), state.spiritEvolution()), false);
        } else {
            player.displayClientMessage(Component.translatable("progression.dragonking.bond.evolved",
                Component.translatable(kind.translationKey(state.spiritEvolution())), grown), true);
        }
        return true;
    }

    private static boolean canGrow(ServerPlayer player, RingSlot ring, int slot) {
        if (ring.years() < Integer.MAX_VALUE) return true;
        player.displayClientMessage(Component.translatable("progression.dragonking.ascension.max_age", slot + 1), true);
        return false;
    }

    private static void growRing(ServerPlayer player, PlayerSoulState state, int slot, int growth) {
        RingSlot previous = state.ring(slot);
        RingSlot evolved = evolveRing(previous, growth);
        int years = evolved.years();
        RingAgeTier tier = evolved.tier();
        state.rings[slot] = evolved;
        boolean wasMeditating = SoulProgression.stopMeditation(state);
        if (tier != previous.tier()) {
            SoulProgression.advanceXp(state, 100);
            SoulProgression.refresh(player, state);
            playCompletion(player, tier);
            player.displayClientMessage(Component.translatable("progression.dragonking.ascension.evolved",
                slot + 1, Component.translatable(tier.key()), years), true);
        } else {
            if (wasMeditating) SoulProgression.sync(player);
            else ModNetworking.sendState(player);
            player.displayClientMessage(Component.translatable("progression.dragonking.ascension.grown",
                slot + 1, years - previous.years(), years), true);
        }
    }

    private static RingSlot evolveRing(RingSlot ring, int growth) {
        int years = (int) Math.min(Integer.MAX_VALUE, (long) ring.years() + growth);
        return new RingSlot(ring.tier().afterEvolution(years), years, ring.beastKey(), ring.thunderAffinity());
    }

    static void tick(ServerPlayer player, PlayerSoulState state) {
        Channel channel = state.absorption;
        if (channel == null) return;
        if (!channel.valid(player) || state.absorptionSlot(channel.ring.years()) != channel.slot) {
            cancel(player, state, true);
            return;
        }
        if (!meetsRankRequirement(player, state, channel.slot)) {
            cancel(player, state, false);
            SoulProgression.sync(player);
            return;
        }
        int remaining = --channel.ticks;
        if (channel.risky() && (remaining == 45 || remaining == 25 || remaining == 5 && channel.ring.years() > channel.safeAge * 2L)) {
            backlash(player, channel);
            if (!player.isAlive()) {
                cancel(player, state, false);
                return;
            }
        }
        if (remaining == 0) {
            state.absorption = null;
            if (channel.orb != null) channel.orb.discard();
            else if (!player.isCreative()) channel.stack.shrink(1);
            completeAbsorption(player, state, channel.slot, channel.ring, channel.risky());
        } else if (remaining % 5 == 0) {
            SoulProgression.sync(player);
        }
    }

    static void cancel(ServerPlayer player, PlayerSoulState state, boolean notify) {
        Channel channel = state.absorption;
        if (channel == null) return;
        state.absorption = null;
        if (channel.orb != null) channel.orb.release(player);
        if (notify) {
            player.displayClientMessage(Component.translatable("progression.dragonking.absorption_cancelled"), true);
            SoulProgression.sync(player);
        }
    }

    private static void backlash(ServerPlayer player, Channel channel) {
        float pressure = Math.min(5f, 2f + (float) Math.log10((double) channel.ring.years() / channel.safeAge) * 2f);
        // Above one heart, leave room for the player to survive even an extreme ring.
        float health = player.getHealth();
        player.hurt(player.damageSources().magic(), health > 2 ? Math.min(health - 2, pressure) : Math.min(2, pressure));
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, .72f, 1.3f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.1, player.getZ(), 32,
            .48, .68, .48, .18);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + .9, player.getZ(), 8,
            .3, .5, .3, .12);
    }

    private static void completeAbsorption(ServerPlayer player, PlayerSoulState state, int slot, RingSlot ring, boolean risky) {
        RingSlot previous = state.ring(slot);
        int years = ring.years();
        if (risky) years = (int) Math.min(Integer.MAX_VALUE, (long) years + Math.max(1, Math.min(5000, years / 20)));
        RingSlot absorbed = new RingSlot(risky ? ring.tier().afterEvolution(years) : ring.tier(), years, ring.beastKey(),
            ring.thunderAffinity() || previous.thunderAffinity());
        int previousCap = SoulRealm.maxAllowedRank(state.unlockedRings());
        state.rings[slot] = absorbed;
        int occupied = state.unlockedRings();
        for (SpiritSoulKind kind : SpiritSoulKind.values()) {
            if (kind.meetsRingMilestone(occupied)) state.spiritContractMask |= kind.bit();
        }
        if (state.rank == previousCap && state.rank < SoulRealm.maxAllowedRank(occupied)) {
            state.soulXp = Math.max(state.soulXp, state.xpToNext());
        }
        state.bottleneckReminded = false;
        SoulProgression.advanceXp(state, risky ? 150 + Math.min(350, years / 500) : 0);
        SoulProgression.addSpiritPower(state, 30);
        SoulProgression.refresh(player, state);

        playCompletion(player, absorbed.tier());
        player.displayClientMessage(Component.translatable(previous.occupied() ? "progression.dragonking.evolved"
            : "progression.dragonking.absorbed", slot + 1, Component.translatable(absorbed.tier().key()), years, state.rank), true);
        SoulProgression.awakenEmpress(player, false);
    }

    private static void playCompletion(ServerPlayer player, RingAgeTier tier) {
        int color = tier.highlightColor;
        DustParticleOptions sparkle = new DustParticleOptions(new Vector3f((color >> 16 & 255) / 255f,
            (color >> 8 & 255) / 255f, (color & 255) / 255f), 1.2f);
        player.serverLevel().sendParticles(sparkle, player.getX(), player.getY() + 1, player.getZ(), 36, .55, .65, .55, .10);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE, SoundSource.PLAYERS, .8f, 1f);
    }
}
