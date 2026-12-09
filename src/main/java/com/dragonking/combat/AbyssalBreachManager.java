package com.dragonking.combat;

import com.dragonking.entity.BreachHostileEntity;
import com.dragonking.entity.ModEntities;
import com.dragonking.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class AbyssalBreachManager {
    static final int TIMEOUT = 3000;
    static final int NATURAL_COOLDOWN = 18000;
    public static final int CRYSTAL_COOLDOWN = 400;
    static final int WAVE_COUNT = 2;
    static final float SCALE_CHANCE = .25f;
    private static final int PARTICIPANT_RADIUS = 32;
    private static final DustParticleOptions RIFT = new DustParticleOptions(new Vector3f(.52f, .16f, .94f), 1.45f);
    private static final Map<UUID, BreachSession> SESSIONS = new HashMap<>();
    private static final Map<UUID, BreachSession> INVADERS = new HashMap<>();

    private AbyssalBreachManager() {}

    public static boolean start(ServerPlayer owner) {
        return start(owner, true);
    }

    private static boolean start(ServerPlayer owner, boolean feedback) {
        if (!owner.isAlive() || owner.isSpectator() || owner.hasDisconnected()) return false;
        if (SESSIONS.containsKey(owner.getUUID())) return fail(owner, feedback, "active");
        ServerLevel level = owner.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) return fail(owner, feedback, "peaceful");
        BreachSession session = new BreachSession(level, owner.position(), level.getGameTime());
        if (!spawnWave(session, owner)) return fail(owner, feedback, "terrain");
        SESSIONS.put(owner.getUUID(), session);
        SoulStateManager.state(owner).naturalBreachAfter = naturalClock(level) + NATURAL_COOLDOWN;
        updateBossBar(session, owner, TIMEOUT);
        level.playSound(null, BlockPos.containing(session.anchor), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, .8f, .61f);
        owner.displayClientMessage(Component.translatable("breach.dragonking.opened"), true);
        return true;
    }

    public static void tick(MinecraftServer server) {
        var sessions = SESSIONS.entrySet().iterator();
        while (sessions.hasNext()) {
            var entry = sessions.next();
            BreachSession session = entry.getValue();
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            String outcome = tickSession(session, owner);
            if (outcome != null) {
                sessions.remove();
                cleanup(session);
                if (owner != null) owner.displayClientMessage(Component.translatable("breach.dragonking." + outcome), true);
            }
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.tickCount % 100 != 0 || SESSIONS.containsKey(player.getUUID())
                || !player.isAlive() || player.isSpectator() || player.isCreative()) continue;
            ServerLevel level = player.serverLevel();
            if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasFixedTime() || !level.isNight()) continue;
            PlayerSoulState state = SoulStateManager.state(player);
            if (naturalEligible(state, naturalClock(level)) && player.getRandom().nextInt(300) == 0) start(player, false);
        }
    }

    static boolean naturalEligible(PlayerSoulState state, long now) {
        return now >= state.naturalBreachAfter && (state.rank() >= 40 || state.bloodlineSeals() >= 6);
    }

    private static long naturalClock(ServerLevel level) {
        return level.getServer().overworld().getGameTime();
    }

    private static String tickSession(BreachSession session, ServerPlayer owner) {
        if (owner == null || !owner.isAlive() || owner.hasDisconnected() || owner.isSpectator()
            || owner.serverLevel() != session.level || session.level.getDifficulty() == Difficulty.PEACEFUL) return "closed";
        long remaining = session.deadline - session.level.getGameTime();
        if (remaining <= 0) return "timeout";
        if (session.waveCleared()) {
            if (session.wave == WAVE_COUNT) {
                reward(session, owner);
                return "victory";
            }
            session.wave++;
            if (!spawnWave(session, owner)) return "terrain";
        }
        if (remaining % 10 == 0) {
            Vec3 at = session.anchor;
            session.level.sendParticles(RIFT, at.x, at.y + 1, at.z, 22, .5, 1, .5, .02);
            updateBossBar(session, owner, (int) remaining);
        }
        return null;
    }

    private static boolean spawnWave(BreachSession session, ServerPlayer owner) {
        for (EntityType<? extends BreachHostileEntity> type : waveEnemies(session.wave)) {
            BreachHostileEntity mob = spawnHostile(session.level, type, session.anchor, owner, true);
            if (mob == null) {
                cleanup(session);
                return false;
            }
            session.enemies.add(mob.getUUID());
            INVADERS.put(mob.getUUID(), session);
        }
        return true;
    }

    static List<EntityType<? extends BreachHostileEntity>> waveEnemies(int wave) {
        return switch (wave) {
            case 1 -> List.of(ModEntities.ABYSSAL_FIEND, ModEntities.ABYSSAL_FIEND, ModEntities.EVIL_SOUL_MASTER);
            case 2 -> List.of(ModEntities.ABYSSAL_FIEND, ModEntities.ABYSSAL_FIEND, ModEntities.EVIL_SOUL_MASTER,
                ModEntities.EVIL_SOUL_MASTER);
            default -> throw new IllegalArgumentException("Invalid Abyssal Breach wave " + wave);
        };
    }

    public static BreachHostileEntity summonHostile(ServerPlayer player, EntityType<? extends BreachHostileEntity> type) {
        ServerLevel level = player.serverLevel();
        return level.getDifficulty() == Difficulty.PEACEFUL ? null : spawnHostile(level, type, player.position(), player, false);
    }

    private static BreachHostileEntity spawnHostile(ServerLevel level, EntityType<? extends BreachHostileEntity> type,
                                                   Vec3 anchor, ServerPlayer owner, boolean invader) {
        BreachHostileEntity mob = type.create(level);
        if (mob == null) return null;
        int minRange = invader ? 10 : 3;
        int maxRange = invader ? 15 : 7;
        for (int attempt = 0; attempt < 48; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            double range = minRange + .75 + level.random.nextDouble() * (maxRange - minRange - 1.5);
            BlockPos column = BlockPos.containing(anchor.add(Math.cos(angle) * range, 0, Math.sin(angle) * range));
            if (!level.hasChunkAt(column)) continue;
            for (int step = 0; step <= 24; step++) {
                int dy = (step + 1) / 2 * (step % 2 == 0 ? -1 : 1);
                BlockPos feet = column.offset(0, dy, 0);
                if (!level.getWorldBorder().isWithinBounds(feet) || level.isOutsideBuildHeight(feet)) continue;
                BlockPos floor = feet.below();
                if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) continue;
                mob.moveTo(feet.getX() + .5, feet.getY(), feet.getZ() + .5, level.random.nextFloat() * 360, 0);
                if (!level.noCollision(mob) || !level.isUnobstructed(mob) || level.containsAnyLiquid(mob.getBoundingBox())) continue;
                if (invader) {
                    mob.markBreachInvader();
                    if (mob.canAttack(owner)) mob.setTarget(owner);
                }
                return level.addFreshEntity(mob) ? mob : null;
            }
        }
        return null;
    }

    public static boolean isActiveInvader(BreachHostileEntity mob) {
        BreachSession session = INVADERS.get(mob.getUUID());
        return session != null && session.level == mob.level();
    }

    static void onInvaderDeath(Entity mob) {
        BreachSession session = INVADERS.remove(mob.getUUID());
        if (session != null) session.defeat(mob.getUUID());
    }

    public static void abandon(ServerPlayer owner) {
        BreachSession session = SESSIONS.remove(owner.getUUID());
        if (session != null) cleanup(session);
        SESSIONS.values().forEach(active -> active.bar.removePlayer(owner));
    }

    static void clearAll() {
        SESSIONS.values().forEach(AbyssalBreachManager::cleanup);
        SESSIONS.clear();
    }

    private static void cleanup(BreachSession session) {
        session.bar.removeAllPlayers();
        for (UUID id : session.enemies) {
            INVADERS.remove(id);
            Entity mob = session.level.getEntity(id);
            if (mob != null) mob.discard();
        }
        session.enemies.clear();
    }

    private static List<ServerPlayer> participants(BreachSession session, ServerPlayer owner) {
        return session.level.players().stream().filter(player -> player.isAlive() && !player.isSpectator()
            && !player.hasDisconnected() && (player == owner || player.distanceToSqr(session.anchor) <= PARTICIPANT_RADIUS * PARTICIPANT_RADIUS))
            .toList();
    }

    private static void updateBossBar(BreachSession session, ServerPlayer owner, int remaining) {
        session.bar.setName(Component.translatable("breach.dragonking.bar", session.wave, (remaining + 19) / 20));
        session.bar.setProgress((float) remaining / TIMEOUT);
        var players = participants(session, owner);
        for (ServerPlayer player : List.copyOf(session.bar.getPlayers())) {
            if (!players.contains(player)) session.bar.removePlayer(player);
        }
        players.forEach(session.bar::addPlayer);
    }

    private static void reward(BreachSession session, ServerPlayer owner) {
        for (ServerPlayer player : participants(session, owner)) {
            SoulProgression.awardCultivation(player, 200, 150, 120);
            if (player != owner) player.displayClientMessage(Component.translatable("breach.dragonking.victory"), true);
        }
        for (Item item : victoryLoot(session.level.random.nextFloat())) drop(session, item);
    }

    static List<Item> victoryLoot(float roll) {
        return roll < SCALE_CHANCE
            ? List.of(ModItems.ABYSSAL_CRYSTAL, ModItems.DRAGON_SEAL_CRYSTAL, ModItems.BEAST_SOUL_CRYSTAL)
            : List.of(ModItems.ABYSSAL_CRYSTAL, ModItems.DRAGON_SEAL_CRYSTAL);
    }

    private static void drop(BreachSession session, Item item) {
        Vec3 at = session.anchor;
        ItemEntity loot = new ItemEntity(session.level, at.x, at.y + .5, at.z, new ItemStack(item));
        loot.setDefaultPickUpDelay();
        session.level.addFreshEntity(loot);
    }

    private static boolean fail(ServerPlayer player, boolean feedback, String key) {
        if (feedback) player.displayClientMessage(Component.translatable("breach.dragonking." + key), true);
        return false;
    }

    private static final class BreachSession {
        private final ServerLevel level;
        private final Vec3 anchor;
        private final long deadline;
        private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.PROGRESS);
        private final Set<UUID> enemies = new HashSet<>();
        private int wave = 1;

        private BreachSession(ServerLevel level, Vec3 anchor, long now) {
            this.level = level;
            this.anchor = anchor;
            deadline = now + TIMEOUT;
        }

        private void defeat(UUID id) { enemies.remove(id); }

        private boolean waveCleared() { return enemies.isEmpty(); }
    }
}
