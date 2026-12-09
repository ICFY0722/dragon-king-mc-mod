package com.dragonking.combat;

import com.dragonking.ModSounds;
import com.dragonking.entity.beast.BeastSummoning;
import com.dragonking.entity.beast.SpiritBeastEntity;
import com.dragonking.item.ModItems;
import com.dragonking.item.SpiritRingCoreItem;
import com.dragonking.item.SpiritTrialTotemItem.Encounter;
import com.dragonking.item.SpiritTrialTotemItem.Trial;
import com.dragonking.network.ModNetworking;
import com.dragonking.network.ModNetworking.TrialState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.joml.Vector3f;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AscensionPlatformManager {
    private static final int WAVE_COUNT = 3;
    private static final int DURATION = 3600;
    private static final float RADIUS = 22;
    private static final double WARNING_DISTANCE_SQUARED = 24 * 24;
    private static final double RETURN_DISTANCE_SQUARED = 30 * 30;
    private static final Map<UUID, TrialSession> ACTIVE = new HashMap<>();

    private AscensionPlatformManager() {}

    public static boolean isActive(ServerPlayer player) {
        TrialSession trial = ACTIVE.get(player.getUUID());
        return trial != null && trial.player == player && trial.level == player.serverLevel();
    }

    public static boolean start(ServerPlayer player, int tierOrdinal) {
        if (ACTIVE.containsKey(player.getUUID())) {
            tell(player, "already_active");
            return false;
        }
        Trial[] tiers = Trial.values();
        if (tierOrdinal < 0 || tierOrdinal >= tiers.length || !player.isAlive() || player.isSpectator()
            || player.hasDisconnected()) return false;
        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            tell(player, "peaceful");
            return false;
        }
        Vec3 anchor = safeLanding(level, player.blockPosition());
        if (anchor == null) {
            tell(player, "no_space");
            return false;
        }
        TrialSession session = new TrialSession(player, tiers[tierOrdinal], anchor);
        if (!spawnWave(session)) {
            session.cleanup();
            tell(player, "no_space");
            return false;
        }
        ACTIVE.put(player.getUUID(), session);
        session.bar.addPlayer(player);
        publish(session);
        tell(player, "started", session.tier.label());
        return true;
    }

    public static boolean stop(ServerPlayer player, boolean victory) {
        TrialSession session = ACTIVE.get(player.getUUID());
        if (session == null || session.player != player) return false;
        ejectPlayer(player, victory);
        if (!victory) tell(player, "stopped");
        return true;
    }

    static void abandon(ServerPlayer player) {
        TrialSession session = ACTIVE.get(player.getUUID());
        if (session == null || session.player != player) return;
        ACTIVE.remove(player.getUUID());
        session.cleanup();
        if (!player.hasDisconnected()) ModNetworking.sendTrialState(player, TrialState.INACTIVE);
    }

    public static void clearAll() {
        ACTIVE.values().forEach(TrialSession::cleanup);
        ACTIVE.clear();
    }

    public static boolean interceptFatalDamage(ServerPlayer player, float damage) {
        if (!isActive(player) || !(damage >= player.getHealth())) return false;
        ejectPlayer(player, false);
        player.setHealth(Math.max(6f, player.getMaxHealth() * .45f));
        player.clearFire();
        for (MobEffectInstance effect : List.copyOf(player.getActiveEffects())) {
            if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) player.removeEffect(effect.getEffect());
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .8f, 1f);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.15f);
        tell(player, "safe_exit");
        return true;
    }

    public static void tick(MinecraftServer server) {
        for (TrialSession session : List.copyOf(ACTIVE.values())) {
            ServerPlayer player = session.player;
            if (session.level.getServer() != server) continue;
            if (player.hasDisconnected() || !player.isAlive()) {
                abandon(player);
                continue;
            }
            if (session.level != player.serverLevel() || player.isSpectator()
                || session.level.getDifficulty() == Difficulty.PEACEFUL) {
                stop(player, false);
                continue;
            }
            double distanceSquared = player.position().distanceToSqr(session.anchor);
            if (distanceSquared > WARNING_DISTANCE_SQUARED && !session.warned) {
                session.warned = true;
                tell(player, "boundary_warning");
            }
            if (distanceSquared > RETURN_DISTANCE_SQUARED && !returnToAnchor(session)) {
                stop(player, false);
                continue;
            }
            if (session.aliveBeasts.isEmpty() && session.wave == WAVE_COUNT) {
                ejectPlayer(player, true);
                continue;
            }
            if (--session.ticksLeft <= 0) {
                ejectPlayer(player, false);
                tell(player, "time_up");
                continue;
            }
            if (session.aliveBeasts.isEmpty()) {
                session.wave++;
                if (!spawnWave(session)) {
                    ejectPlayer(player, false);
                    tell(player, "no_space");
                    continue;
                }
                publish(session);
            } else if (session.aliveBeasts.values().stream().anyMatch(Entity::isRemoved)) {
                stop(player, false);
            } else {
                for (SpiritBeastEntity beast : session.aliveBeasts.values()) {
                    if (beast.getTarget() != player) beast.setTarget(player);
                }
                if (session.ticksLeft % 20 == 0) publish(session);
            }
        }
    }

    public static boolean onBeastKilled(LivingEntity entity) {
        if (!(entity instanceof SpiritBeastEntity beast) || beast.trialOwner() == null) return false;
        TrialSession session = ACTIVE.get(beast.trialOwner());
        if (session != null && session.aliveBeasts.remove(beast.getUUID()) != null
            && beast.level() == session.level && session.player.serverLevel() == session.level
            && beast.getKillCredit() == session.player && insideArena(beast, session.anchor)
            && insideArena(session.player, session.anchor)) {
            int riotMul = session.isRiot() ? 2 : 1;
            session.earnedEnergy += SoulProgression.ascensionReward(beast.years(), true) * riotMul;
            session.earnedSpirit += SoulProgression.beastSpiritReward(beast.years()) * riotMul;
        }
        return true;
    }

    private static boolean insideArena(Entity entity, Vec3 anchor) {
        return entity.position().subtract(anchor).horizontalDistanceSqr() <= RADIUS * RADIUS;
    }

    static int waveSize(int wave) {
        return wave == 2 ? 3 : 2;
    }

    static int victoryEnergy(int tierOrdinal) {
        return 80 * (tierOrdinal + 1);
    }

    private static boolean spawnWave(TrialSession session) {
        ServerLevel level = session.level;
        List<Encounter> encounters = session.tier.encounters();
        int midpoint = encounters.size() / 2;
        int count = waveSize(session.wave) + (session.isRiot() ? 1 : 0);
        Vec3 spawnCenter = session.wave == 1 ? session.player.position() : session.anchor;
        for (int i = 0; i < count; i++) {
            boolean apex = session.wave == WAVE_COUNT && i == 0;
            int index = apex ? encounters.size() - 1 : session.wave == 1
                ? level.random.nextInt(midpoint)
                : midpoint + level.random.nextInt(encounters.size() - midpoint);
            Encounter encounter = encounters.get(index);
            int years = apex ? encounter.maxYears() : encounter.rollYears(level);
            if (session.wave > 1) years += apex ? years / 2 : years / 4;
            if (session.isRiot()) years = (int) Math.min(Integer.MAX_VALUE, years * 13L / 10L);
            float initialYaw = session.player.getYRot() + i * 360f / count;
            SpiritBeastEntity beast = null;
            for (int attempt = 0; attempt < 8 && beast == null; attempt++) {
                float yaw = initialYaw + attempt * 45f;
                double distance = 7 + level.random.nextDouble() * 4;
                beast = BeastSummoning.summon(level, encounter.species(), spawnCenter, yaw, distance, years);
            }
            if (beast == null) return false;
            beast.markTrialSummoned(session.player.getUUID());
            beast.setPersistenceRequired();
            beast.setTarget(session.player);
            session.aliveBeasts.put(beast.getUUID(), beast);
            level.sendParticles(session.isRiot() ? new DustParticleOptions(new Vector3f(1f, .16f, .25f), 1.4f) : ParticleTypes.WAX_ON,
                beast.getX(), beast.getY() + .5, beast.getZ(), 20, .6, .55, .6, .15);
            if (apex) {
                beast.setCustomName(Component.translatable("trial.dragonking.apex", beast.getDisplayName()));
                session.apexCore = new RingSlot(beast.ringTier(), beast.years(), beast.speciesKey(), beast.thunderAffinity());
            }
        }
        level.playSound(null, session.player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.18f);
        return true;
    }

    private static Vec3 safeLanding(ServerLevel level, BlockPos around) {
        for (BlockPos pos : BlockPos.withinManhattan(around, 2, 3, 2)) {
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || !level.getFluidState(pos).isEmpty()) continue;
            Vec3 landing = DismountHelper.findSafeDismountLocation(EntityType.PLAYER, level, pos, true);
            if (landing != null) return landing;
        }
        return null;
    }

    private static boolean returnToAnchor(TrialSession session) {
        ServerPlayer player = session.player;
        if (player.serverLevel() != session.level) return false;
        Vec3 destination = safeLanding(session.level, BlockPos.containing(session.anchor));
        if (destination == null) return false;
        teleport(player, destination);
        return true;
    }

    private static void teleport(ServerPlayer player, Vec3 destination) {
        player.stopRiding();
        player.teleportTo(destination.x, destination.y, destination.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }

    private static void ejectPlayer(ServerPlayer player, boolean victory) {
        TrialSession session = ACTIVE.remove(player.getUUID());
        session.cleanup();
        if (!returnToAnchor(session) && player.serverLevel() == session.level) {
            // The original floor may have been altered during combat.
            Vec3 safe = safeLanding(session.level, session.level.getSharedSpawnPos());
            if (safe != null) teleport(player, safe);
        }
        PlayerSoulState state = SoulStateManager.state(player);
        int tier = session.tier.ordinal();
        int multiplier = tier + 1;
        SoulProgression.addAscensionEnergy(state, victory ? session.earnedEnergy + victoryEnergy(tier) : session.earnedEnergy / 2);
        SoulProgression.addSpiritPower(state, victory ? session.earnedSpirit + 35 * multiplier : session.earnedSpirit / 2);
        if (victory) {
            SoulProgression.awardXp(player, 90 * multiplier);
            player.heal(8f);
            player.spawnAtLocation(tier >= 2 && session.apexCore != null
                ? SpiritRingCoreItem.create(session.apexCore) : new ItemStack(ModItems.SOUL_ELIXIR));
            player.serverLevel().playSound(null, player.blockPosition(), ModSounds.SOUL_ABSORPTION_COMPLETE,
                SoundSource.PLAYERS, 1f, 1f);
            tell(player, "victory", session.tier.label());
            com.dragonking.story.TangWulinStoryManager.onTrialVictory(player);
        }
        ModNetworking.sendTrialState(player, TrialState.INACTIVE);
        SoulProgression.sync(player);
    }

    private static void publish(TrialSession session) {
        int seconds = (session.ticksLeft + 19) / 20;
        session.bar.setName(Component.translatable("trial.dragonking.bossbar", session.wave, seconds));
        session.bar.setProgress((float) session.ticksLeft / DURATION);
        ModNetworking.sendTrialState(session.player, new TrialState(true, session.anchor, RADIUS, session.wave, session.ticksLeft));
    }

    private static void tell(ServerPlayer player, String message, Object... arguments) {
        player.displayClientMessage(Component.translatable("trial.dragonking." + message, arguments), true);
    }

    private static final class TrialSession {
        final ServerPlayer player;
        final ServerLevel level;
        final Trial tier;
        final Vec3 anchor;
        final ServerBossEvent bar;
        final Map<UUID, SpiritBeastEntity> aliveBeasts = new LinkedHashMap<>();
        int wave = 1;
        int ticksLeft = DURATION;
        int earnedEnergy;
        int earnedSpirit;
        boolean warned;
        RingSlot apexCore;

        boolean isRiot() { return tier == Trial.RIOT_PLATFORM; }

        TrialSession(ServerPlayer player, Trial tier, Vec3 anchor) {
            this.player = player;
            this.level = player.serverLevel();
            this.tier = tier;
            this.anchor = anchor;
            BossEvent.BossBarColor color = tier.ordinal() < 2 ? BossEvent.BossBarColor.YELLOW
                : tier.ordinal() == 2 ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.RED;
            this.bar = new ServerBossEvent(Component.empty(), color, BossEvent.BossBarOverlay.PROGRESS);
        }

        void cleanup() {
            bar.removeAllPlayers();
            aliveBeasts.values().forEach(Entity::discard);
            aliveBeasts.clear();
        }
    }
}
