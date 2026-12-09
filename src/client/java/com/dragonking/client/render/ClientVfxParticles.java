package com.dragonking.client.render;

import com.dragonking.client.ClientOptions;
import com.dragonking.client.ClientSoulState;
import com.dragonking.combat.CastPhase;
import com.dragonking.combat.SoulSkillRegistry;
import com.dragonking.combat.SoulSkillRegistry.Combat;
import com.dragonking.entity.BlueSilverSpikeEntity;
import com.dragonking.network.ModNetworking.ViewCast;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

final class ClientVfxParticles {
    private static final int HIGH_CAP = 512;
    private static final int STANDARD_CAP = 192;
    private static final int TERRAIN_CAP = 48;
    private static final int RESIDUAL_STREAM_END = ClientSoulState.VISUAL_LINGER_END - 9;
    private static final float STANDARD_DENSITY = .40f;
    private static final double VIEW_DISTANCE_SQUARED = 80 * 80;
    private static final int BLUE = ManifestationRenderer.BLUE;
    private static final int CYAN = ManifestationRenderer.CYAN;
    private static final int GOLD = ManifestationRenderer.GOLD;
    private static final int CHAMPAGNE = ManifestationRenderer.PALE_GOLD;
    private static final int SCARLET = 0xff492e;
    private static final int LAVENDER = ManifestationRenderer.LAVENDER;
    private static final int VIOLET = ManifestationRenderer.VIOLET;

    private enum Kind { PRISM_PETAL, BLOSSOM, TERRAIN_FRAGMENT, SHOCKWAVE_RING, SOFT_ORB, RUNE_SPARK, ENERGY_STREAK }

    private static final class Particle {
        Kind kind;
        Vec3 previous;
        Vec3 position;
        Vec3 velocity;
        double size;
        float rotation;
        float spin;
        float turn;
        int color;
        int age;
        int life;
        boolean ambient;
    }

    private final Particle[] pool = new Particle[HIGH_CAP];
    private final Map<Integer, Integer> emittedImpact = new HashMap<>();
    private record DelayedImpact(int tick, Combat combat, Vec3 ground, int index) {}

    private final ArrayDeque<DelayedImpact> impactWaves = new ArrayDeque<>();
    private int terrainCount;
    private int tick;
    private final Random random = new Random();
    private ClientLevel level;
    private int active;

    ClientVfxParticles() {
        for (int i = 0; i < pool.length; i++) pool[i] = new Particle();
    }

    void tick(Minecraft client) {
        if (level != client.level) {
            level = client.level;
            active = 0;
            emittedImpact.clear();
            impactWaves.clear();
            terrainCount = 0;
            tick = 0;
        }
        if (level == null || client.player == null) return;

        tick++;
        while (active > availableSlots()) remove(oldest());
        for (int i = active - 1; i >= 0; i--) {
            Particle p = pool[i];
            if (++p.age >= p.life) remove(i);
            else if (p.age >= 0) move(p);
        }

        emittedImpact.keySet().removeIf(id -> !(level.getEntity(id) instanceof AbstractClientPlayer player)
            || ClientSoulState.visualCast(player) == null);
        for (AbstractClientPlayer player : level.players()) {
            if (player.isInvisible() || player.distanceToSqr(client.player) > VIEW_DISTANCE_SQUARED) continue;
            boolean blue = ClientSoulState.blueActive(player);
            boolean claw = ClientSoulState.claw(player);
            if (blue || claw) ambientStreams(player, blue, claw);
            ViewCast cast = ClientSoulState.visualCast(player);
            if (cast == null) continue;
            var skill = SoulSkillRegistry.byId(cast.skillId());
            if (skill == null) continue;
            float age = ClientSoulState.visualAge(player, 0);
            if (age >= CastPhase.MANIFESTATION.tick && age < CastPhase.END) {
                castStreams(cast, skill.id(), age);
                if (player == client.player && client.options.getCameraType().isFirstPerson()) {
                    peripheralStreams(client, cast.combat(), age);
                }
            } else if (age >= CastPhase.END && age < RESIDUAL_STREAM_END && tick % 3 == 0) {
                residualStreams(cast, age);
            }
            // The impact snapshot carries the final ground position after a claw dash.
            int impactTick = skill.legacyCast() ? cast.tick() : Math.round(age);
            if (impactTick < CastPhase.IMPACT.tick || age > CastPhase.RECOVERY.tick + 3) continue;
            Integer burst = emittedImpact.get(player.getId());
            if (burst != null && burst == cast.sequence()) continue;
            Vec3 ground = ManifestationRenderer.surface(player, cast.ground());
            emittedImpact.put(player.getId(), cast.sequence());
            impact(cast.combat(), ground, 0);
            impactWaves.add(new DelayedImpact(tick + 5, cast.combat(), ground, 1));
            impactWaves.add(new DelayedImpact(tick + 11, cast.combat(), ground, 2));
        }
        for (var iterator = impactWaves.iterator(); iterator.hasNext();) {
            DelayedImpact wave = iterator.next();
            if (wave.tick > tick) continue;
            impact(wave.combat, wave.ground, wave.index);
            iterator.remove();
        }
        for (var spike : level.getEntitiesOfClass(BlueSilverSpikeEntity.class, client.player.getBoundingBox().inflate(80))) {
            if (spike.tickCount != 2
                || spike.distanceToSqr(client.player) > VIEW_DISTANCE_SQUARED) continue;
            boolean center = spike.lean() == 0;
            terrainDebris(spike.position(), center ? 11 : 5, center ? .23 : .15, CYAN);
            sprayPetals(spike.position(), center ? 9 : 3, .53, BLUE);
        }
        if (tick % 3 == 0 && active < availableSlots() * .74) {
            playerAuraWisps(level);
            beastAmbientWisps(level, client.player);
        }
    }

    void hitBurst(Vec3 at, float amount, int colorRgb) {
        if (level == null || availableSlots() <= 0) return;
        int accent = (colorRgb & 0xffffff) == 0 ? GOLD : colorRgb;
        int sparks = density(amount >= 14f ? 11 : 6);
        for (int i = 0; i < sparks; i++) {
            double angle = (i + random.nextDouble() * .6) * VfxGeometry.TAU / sparks;
            double speed = .14 + (.22 * Math.min(2f, amount / 12f)) * random.nextDouble();
            Vec3 vel = VfxGeometry.polar(speed, angle, .04 + .18 * random.nextDouble());
            streak(at, vel, .028 + .018 * random.nextDouble(), i % 3 == 0 ? CHAMPAGNE : accent, 9 + random.nextInt(6), .03f);
            if (i % 2 == 0) {
                spawn(Kind.RUNE_SPARK, at, vel.scale(.68), .046 + .022 * random.nextDouble(),
                    i % 4 == 0 ? CHAMPAGNE : accent, 12 + random.nextInt(7));
            }
        }
        if (amount >= 10f) {
            shockwave(at.add(0, -.15, 0), 1.35 + Math.min(1.6, amount * .05), accent, 12, 0);
        }
    }

    void swingBurst(AbstractClientPlayer player, int tintRgb) {
        if (level == null || availableSlots() <= 0 || player.isSpectator()) return;
        Vec3 forward = player.getLookAngle().normalize();
        Vec3 right = forward.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() > .001 ? right.normalize() : new Vec3(1, 0, 0);
        Vec3 base = player.getEyePosition().add(forward.scale(1.65)).add(0, -.25, 0);
        int count = density(7);
        int accent = (tintRgb & 0xffffff) == 0 ? GOLD : tintRgb;
        for (int i = 0; i < count; i++) {
            double frac = (i / (double) Math.max(1, count - 1)) - .5;
            Vec3 pos = base.add(right.scale(frac * 1.45)).add(0, Math.abs(frac) * -.22, 0);
            Vec3 vel = forward.scale(.16 + random.nextDouble() * .08).add(right.scale(frac * .12)).add(0, .03, 0);
            streak(pos, vel, .032, i % 2 == 0 ? CHAMPAGNE : accent, 8 + random.nextInt(4), (float) (frac * .08));
        }
    }

    private void playerAuraWisps(ClientLevel world) {
        for (AbstractClientPlayer player : world.players()) {
            var visual = ClientSoulState.visual(player);
            if (visual == null || player.isInvisible()) continue;
            if (!visual.battleArmorManifested() && !visual.meditating() && visual.buffMask() == 0 && visual.dragonGodTicks() <= 0) continue;
            if (active >= availableSlots() * .74) return;
            Vec3 origin = player.position();
            int count = density(visual.dragonGodTicks() > 0 ? 5 : 3);
            for (int i = 0; i < count; i++) {
                double angle = tick * .29 + i * VfxGeometry.TAU / count + player.getId();
                Vec3 at = origin.add(VfxGeometry.polar(.85 + .45 * random.nextDouble(), angle, .25 + 1.35 * random.nextDouble()));
                Vec3 vel = VfxGeometry.polar(.04, angle + Math.PI / 2, .065);
                int color = visual.dragonGodTicks() > 0 ? GOLD
                    : visual.battleArmorManifested() ? CYAN
                    : visual.meditating() ? 0x62f5c4 : CHAMPAGNE;
                Particle p = spawn(i % 2 == 0 ? Kind.RUNE_SPARK : Kind.SOFT_ORB, at, vel,
                    .042 + .032 * random.nextDouble(), color, 16 + random.nextInt(8));
                if (p != null) {
                    p.ambient = true;
                    p.turn = -.055f;
                }
            }
        }
    }

    private void beastAmbientWisps(ClientLevel world, AbstractClientPlayer local) {
        for (var beast : world.getEntitiesOfClass(com.dragonking.entity.beast.SpiritBeastEntity.class,
                local.getBoundingBox().inflate(36))) {
            if (!beast.isAlive() || beast.isInvisible() || beast.distanceToSqr(local) > 36 * 36) continue;
            if (active >= availableSlots() * .74) return;
            int years = beast.years();
            if (years < 100 && random.nextInt(3) != 0) continue;
            double r = Math.max(.65, beast.getBbWidth() * .72);
            double angle = random.nextDouble() * VfxGeometry.TAU;
            Vec3 at = beast.position().add(VfxGeometry.polar(r, angle, .2 + random.nextDouble() * beast.getBbHeight() * .85));
            Vec3 vel = VfxGeometry.polar(.025, angle + 1.1, .048 + random.nextDouble() * .035);
            int color = beast.thunderAffinity() ? VIOLET : beast.ringTier().highlightColor;
            Kind kind = beast.canReceiveNatureBlessing() && random.nextBoolean() ? Kind.PRISM_PETAL
                : (years >= 1_000 ? Kind.RUNE_SPARK : Kind.SOFT_ORB);
            Particle mote = spawn(kind, at, vel, .04 + .035 * random.nextDouble(), color, 18 + random.nextInt(10));
            if (mote != null) {
                mote.ambient = true;
                mote.turn = -.045f;
            }
        }
    }

    private void ambientStreams(AbstractClientPlayer player, boolean blue, boolean claw) {
        if (active >= availableSlots() * .66) return;
        Vec3 origin = player.position();
        int count = density(7);
        for (int i = 0; i < count; i++) {
            double angle = tick * .23 + i * VfxGeometry.TAU / count + player.getId() * .41;
            boolean fire = claw && (!blue || i % 2 == 0);
            Vec3 at = origin.add(VfxGeometry.polar(.71 + .67 * random.nextDouble(), angle,
                fire ? .66 + .62 * random.nextDouble() : .12 + .72 * random.nextDouble()));
            Vec3 velocity = VfxGeometry.polar(.045 + .038 * random.nextDouble(), angle + Math.PI / 2,
                fire ? .096 + .08 * random.nextDouble() : .043 + .064 * random.nextDouble());
            Kind kind = fire ? (i % 3 == 0 ? Kind.ENERGY_STREAK : Kind.SOFT_ORB)
                : (i % 4 == 0 ? Kind.SOFT_ORB : (tick + i) % 7 == 0 ? Kind.BLOSSOM : Kind.PRISM_PETAL);
            int color = fire ? (i % 2 == 0 ? GOLD : 0xff813b)
                : kind == Kind.SOFT_ORB ? CHAMPAGNE : (i % 2 == 0 ? BLUE : CYAN);
            Particle mote = spawn(kind, at, velocity, .037 + .055 * random.nextDouble(), color, 19 + random.nextInt(12));
            if (mote != null) {
                mote.turn = -.062f;
                mote.ambient = true;
            }
        }
    }

    private void residualStreams(ViewCast cast, float age) {
        double fade = (RESIDUAL_STREAM_END - age) / (RESIDUAL_STREAM_END - (double) CastPhase.END);
        int count = (int) Math.ceil(density(8) * fade);
        int life = Math.min(18, (int) (ClientSoulState.VISUAL_LINGER_END - age));
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * VfxGeometry.TAU;
            double radius = 1 + 3.7 * random.nextDouble();
            Vec3 at = cast.ground().add(VfxGeometry.polar(radius, angle, .23 + random.nextDouble() * 1.5));
            switch (cast.combat()) {
                case ENTANGLE, SPIKES -> spawn(i % 3 == 0 ? Kind.BLOSSOM : Kind.PRISM_PETAL, at,
                    VfxGeometry.polar(.046, angle + .9, .061), .067, streamColor(cast.combat(), i % 3 == 0), life);
                case THUNDER -> streak(at, VfxGeometry.polar(.092, angle, -.13), .041, LAVENDER, Math.min(12, life), .05f);
                case CLAW -> spawn(Kind.SOFT_ORB, at, VfxGeometry.polar(.099, angle, .10), .092, GOLD, life);
            }
        }
    }

    private void castStreams(ViewCast cast, String skillId, float age) {
        int lanes = density(age >= CastPhase.RECOVERY.tick ? 14 : 24);
        Vec3 ground = cast.ground();
        boolean nature = skillId.equals("bs-5") || skillId.equals("bs-8");
        boolean crimsonGold = skillId.equals("bs-4") || skillId.equals("bs-6");
        for (int lane = 0; lane < lanes; lane++) {
            double angle = age * .31 + lane * VfxGeometry.TAU / lanes + cast.sequence() * .83;
            boolean accent = ((lane + tick / 4) & 1) == 0;
            int color = nature ? (accent ? CHAMPAGNE : 0x3ef0a4)
                : crimsonGold ? (accent ? GOLD : 0xee4562)
                : streamColor(cast.combat(), accent);
            Vec3 origin;
            Vec3 velocity;
            float turn;
            switch (cast.combat()) {
                case ENTANGLE, SPIKES -> {
                    boolean spires = cast.combat() == Combat.SPIKES;
                    double radius = spires ? (lane % 3 == 0 ? 3.83 : 1.15) : 1.06;
                    radius += .20 * Math.sin(angle * 2);
                    double height = spires ? .75 + (lane % 3) * 1.24 : .18 + (lane % 3) * .43;
                    double speed = .14 + .028 * (lane % 3);
                    origin = ground.add(VfxGeometry.polar(radius, angle, height));
                    velocity = VfxGeometry.polar(speed, angle + Math.PI / 2, spires ? .16 + .037 * (lane % 3) : .074);
                    turn = (float) (-speed / radius);
                }
                case THUNDER -> {
                    double radius = lane % 3 == 0 ? 1.14 : 4.36;
                    double height = 2.65 + (lane % 8) * 1.26 + .42 * Math.sin(angle);
                    double speed = .13 + (lane % 2) * .076;
                    origin = ground.add(VfxGeometry.polar(radius, -angle, height));
                    velocity = VfxGeometry.polar(speed, -angle - Math.PI / 2, -.22 - .12 * (lane % 3));
                    turn = (float) (speed / radius);
                }
                case CLAW -> {
                    boolean impacted = cast.tick() >= CastPhase.IMPACT.tick;
                    Vec3 across = cast.forward().cross(new Vec3(0, 1, 0)).normalize();
                    if (impacted) {
                        origin = ground.add(VfxGeometry.polar(.8 + .30 * (lane % 4), angle, .35 + .20 * (lane % 3)));
                        velocity = VfxGeometry.polar(.24 + .09 * (lane % 3), angle + .27, .09 + .085 * (lane % 3));
                        turn = -.039f;
                    } else {
                        double progress = Mth.clamp((age - CastPhase.RELEASE.tick)
                            / (CastPhase.IMPACT.tick - CastPhase.RELEASE.tick), 0, 1);
                        Vec3 run = cast.origin().lerp(ground, progress);
                        double bank = lane % 2 == 0 ? 1 : -1;
                        origin = run.add(across.scale(bank * (1.20 + .65 * Math.sin(angle))))
                            .add(0, 1.12 + .63 * Math.cos(angle), 0);
                        velocity = cast.forward().scale(.36 + .19 * progress)
                            .add(across.scale(bank * (.08 + .19 * Math.sin(angle)))).add(0, .10 * Math.cos(angle), 0);
                        turn = (float) (bank * .022);
                    }
                }
                default -> throw new IllegalStateException("Unhandled combat " + cast.combat());
            }
            streak(origin, velocity, .036 + .017 * (lane % 3), color, 11 + random.nextInt(8), turn);
            if (lane % 3 == 0 && tick % 2 == 0) {
                Kind kind = switch (cast.combat()) {
                    case ENTANGLE, SPIKES -> lane % 9 == 0 ? Kind.BLOSSOM : Kind.PRISM_PETAL;
                    case CLAW -> lane % 2 == 0 ? Kind.SOFT_ORB : Kind.RUNE_SPARK;
                    case THUNDER -> Kind.RUNE_SPARK;
                };
                Particle mote = spawn(kind, origin, velocity.scale(.53), .055 + .022 * (lane % 3),
                    color, 18 + random.nextInt(10));
                if (mote != null) mote.turn = turn * .52f;
            }
        }
    }

    private void peripheralStreams(Minecraft client, Combat combat, float age) {
        if (!ClientOptions.highVfx && tick % 2 != 0) return;
        var camera = client.gameRenderer.getMainCamera();
        var look = camera.getLookVector();
        var up = camera.getUpVector();
        Vec3 forward = new Vec3(look.x(), look.y(), look.z()).normalize();
        Vec3 vertical = new Vec3(up.x(), up.y(), up.z()).normalize();
        Vec3 right = forward.cross(vertical).normalize();
        int bands = ClientOptions.highVfx ? 6 : 3;
        for (int i = 0; i < bands; i++) {
            int bank = (i + tick) % 2 == 0 ? 1 : -1;
            double phase = age * .41 + bank * 1.7 + i * .64;
            double offset = 1.43 + .22 * Math.cos(phase);
            double drift = combat == Combat.THUNDER ? -.13 : .08;
            Vec3 at = camera.getPosition().add(forward.scale(2.1 + .28 * Math.sin(phase)))
                .add(right.scale(bank * offset)).add(vertical.scale(.64 * Math.sin(phase) - .13));
            Vec3 velocity = right.scale(bank * (.115 + .040 * Math.sin(phase))).add(vertical.scale(drift))
                .add(forward.scale(combat == Combat.CLAW ? -.07 : .045));
            streak(at, velocity, .044, streamColor(combat, (tick + i) % 3 == 0), 8 + i * 2, 0);
        }
    }

    private static int streamColor(Combat combat, boolean accent) {
        return switch (combat) {
            case ENTANGLE, SPIKES -> accent ? CHAMPAGNE : BLUE;
            case THUNDER -> accent ? LAVENDER : VIOLET;
            case CLAW -> accent ? GOLD : SCARLET;
        };
    }

    private void impact(Combat combat, Vec3 at, int wave) {
        int streamBudget = Math.max(0, availableSlots() - density(94));
        while (active > streamBudget) remove(oldest());
        switch (combat) {
            case ENTANGLE -> {
                sprayPetals(at, 19, 2.55 + wave * .52, BLUE);
                scatter(Kind.SOFT_ORB, at, 21, 2.57 + wave * .43, .08, .155, BLUE, CYAN);
                scatter(Kind.RUNE_SPARK, at, 9, 2.38, .11, .07, CYAN, CHAMPAGNE);
                terrainDebris(at, 3, .12, CYAN);
                if (wave != 0) break;
                shockwave(at, 2.57, CYAN, 18, 0);
                shockwave(at, 3.16, CHAMPAGNE, 18, 4);
            }
            case SPIKES -> {
                terrainDebris(at, 14, .38, CYAN);
                scatter(Kind.SOFT_ORB, at, 21, 2.75, .105, .29, 0x5d86cb, CYAN);
                scatter(Kind.RUNE_SPARK, at, 18, 2.86, .26, .13, BLUE, CHAMPAGNE);
                sprayPetals(at, 10, 2.7 + wave * .45, BLUE);
                if (wave < 2) shockwave(at, 4.7 - wave * .57, wave == 0 ? CYAN : CHAMPAGNE, 22, 1);
            }
            case THUNDER -> {
                terrainDebris(at, 17, .43, LAVENDER);
                scatter(Kind.RUNE_SPARK, at.add(0, wave * 1.5, 0), 21, 3.68 + wave, .27, .10, VIOLET, CHAMPAGNE);
                burst(at, 26, .39, VIOLET, LAVENDER);
                for (int i = 0, rain = density(14); i < rain; i++) {
                    double angle = random.nextDouble() * VfxGeometry.TAU;
                    Vec3 origin = at.add(VfxGeometry.polar(1.1 + 3.3 * random.nextDouble(), angle,
                        5.2 + wave + 3.6 * random.nextDouble()));
                    streak(origin, VfxGeometry.polar(.055, angle, -.27 - .24 * random.nextDouble()), .034,
                        i % 3 == 0 ? CHAMPAGNE : LAVENDER, 14 + random.nextInt(8), .035f);
                }
            }
            case CLAW -> {
                terrainDebris(at, 17, .46, GOLD);
                scatter(Kind.RUNE_SPARK, at, 16, 3.25, .32, .15, GOLD, 0x9c85ff);
                scatter(Kind.SOFT_ORB, at, 13, 2.80, .18, .18, SCARLET, GOLD);
                burst(at, 34, .54, GOLD, SCARLET);
                if (wave != 0) break;
                int rings = ClientOptions.highVfx ? 3 : 2;
                for (int i = 0; i < rings; i++) {
                    shockwave(at, 7.65 - i * .79, i == 1 ? CHAMPAGNE : GOLD, 22 - i, i * 3);
                }
            }
        }
    }

    private void scatter(Kind kind, Vec3 at, int count, double radius, double force, double size, int color, int accent) {
        for (int i = 0, total = density(count); i < total; i++) {
            double angle = (i + random.nextDouble() * .8) * VfxGeometry.TAU / total;
            Vec3 origin = at.add(VfxGeometry.polar(radius * (.19 + .81 * random.nextDouble()), angle,
                .18 + random.nextDouble() * 1.65));
            Vec3 velocity = VfxGeometry.polar(force * (.42 + .58 * random.nextDouble()), angle + .61,
                force * (.45 + random.nextDouble()));
            Particle particle = spawn(kind, origin, velocity, size * (.51 + .86 * random.nextDouble()),
                i % 3 == 0 ? accent : color, 16 + random.nextInt(13));
            if (particle != null) particle.turn = -.025f - .037f * random.nextFloat();
        }
    }

    private void burst(Vec3 at, int count, double force, int main, int accent) {
        for (int i = 0, total = density(count); i < total; i++) {
            double angle = (i + random.nextDouble() * .50) * VfxGeometry.TAU / total;
            Vec3 start = at.add(VfxGeometry.polar(.33 + random.nextDouble() * 1.45, angle, .22 + random.nextDouble() * .53));
            Vec3 velocity = VfxGeometry.polar(force * (.49 + .68 * random.nextDouble()), angle,
                .08 + .32 * random.nextDouble());
            streak(start, velocity, .038 + .024 * random.nextDouble(), i % 3 == 0 ? accent : main, 15 + random.nextInt(9), 0);
        }
    }

    private void terrainDebris(Vec3 at, int count, double force, int color) {
        BlockPos foot = BlockPos.containing(at.x, at.y - .15, at.z);
        BlockState state = level.getBlockState(foot);
        if (state.isAir() || state.getRenderShape() == RenderShape.INVISIBLE) return;
        int slots = Math.min(TERRAIN_CAP - terrainCount, availableSlots() - active);
        int total = Math.min(density(count), Math.max(0, slots));
        int soil = VfxGeometry.mix(state.getMapColor(level, foot).col, 0x4e3d31, .54);
        for (int i = 0; i < total; i++) {
            double a = random.nextDouble() * VfxGeometry.TAU;
            Vec3 start = at.add(VfxGeometry.polar(.24 + .48 * random.nextDouble(), a, .075 + random.nextDouble() * .12));
            Vec3 velocity = VfxGeometry.polar(force * (.32 + .68 * random.nextDouble()), a,
                .10 + force * random.nextDouble());
            spawn(Kind.TERRAIN_FRAGMENT, start, velocity, .055 + .13 * random.nextDouble(),
                VfxGeometry.mix(soil, color, i % 4 == 0 ? .20 : .05), 19 + random.nextInt(14));
        }
    }

    private void shockwave(Vec3 at, double radius, int color, int life, int delay) {
        Particle ring = spawn(Kind.SHOCKWAVE_RING, at.add(0, .11, 0), Vec3.ZERO, radius, color, life);
        if (ring != null) ring.age = -delay;
    }

    private void streak(Vec3 at, Vec3 velocity, double width, int color, int life, float turn) {
        Particle p = spawn(Kind.ENERGY_STREAK, at, velocity, width, color, life);
        if (p != null) p.turn = turn;
    }

    private void sprayPetals(Vec3 at, int count, double radius, int color) {
        for (int i = 0, total = density(count); i < total; i++) {
            double angle = (i + random.nextDouble() * .39) * VfxGeometry.TAU / total;
            Vec3 start = at.add(VfxGeometry.polar(radius * (.32 + .48 * random.nextDouble()), angle, .16));
            Vec3 velocity = VfxGeometry.polar(.029 + random.nextDouble() * .048, angle,
                .052 + random.nextDouble() * .035);
            Particle leaf = spawn(i % 5 == 0 ? Kind.BLOSSOM : Kind.PRISM_PETAL, start, velocity, .062 + random.nextDouble() * .067,
                i % 4 == 0 ? CHAMPAGNE : color, 26 + random.nextInt(8));
            if (leaf != null) leaf.turn = -.041f;
        }
    }

    private int density(int count) {
        if (ClientOptions.highVfx) return count;
        return Math.max(1, Math.round(count * STANDARD_DENSITY));
    }

    private int availableSlots() {
        return ClientOptions.highVfx ? HIGH_CAP : STANDARD_CAP;
    }

    private Particle spawn(Kind kind, Vec3 at, Vec3 velocity, double size, int color, int life) {
        int slots = availableSlots();
        if (kind == Kind.TERRAIN_FRAGMENT && terrainCount >= TERRAIN_CAP) return null;
        if (active >= slots) {
            if (slots == 0 || kind != Kind.SHOCKWAVE_RING) return null;
            remove(oldest());
        }
        Particle p = pool[active++];
        p.kind = kind;
        if (kind == Kind.TERRAIN_FRAGMENT) terrainCount++;
        p.previous = p.position = at;
        p.velocity = velocity;
        p.size = size;
        p.color = color;
        p.life = life;
        p.age = 0;
        p.turn = 0;
        p.ambient = false;
        p.rotation = random.nextFloat() * 360;
        p.spin = (random.nextBoolean() ? 1 : -1) * (.55f + random.nextFloat() * 1.85f);
        return p;
    }

    private int oldest() {
        int index = 0;
        float max = -1;
        for (int i = 0; i < active; i++) {
            Particle p = pool[i];
            float progress = p.age / (float) p.life - (p.kind == Kind.SHOCKWAVE_RING ? 1 : 0);
            if (progress > max) {
                index = i;
                max = progress;
            }
        }
        return index;
    }

    private void remove(int index) {
        Particle expired = pool[index];
        if (expired.kind == Kind.TERRAIN_FRAGMENT) terrainCount--;
        pool[index] = pool[--active];
        pool[active] = expired;
    }

    private static void move(Particle p) {
        p.previous = p.position;
        p.position = p.position.add(p.velocity);
        if (p.kind == Kind.SOFT_ORB) {
            p.velocity = p.velocity.yRot(p.turn).scale(.987).add(0, .0012, 0);
        } else if (p.kind == Kind.ENERGY_STREAK) {
            p.velocity = p.velocity.yRot(p.turn).scale(.976);
        } else if (p.kind == Kind.PRISM_PETAL || p.kind == Kind.BLOSSOM) {
            p.velocity = p.velocity.yRot(p.turn).scale(.96).add(0, -.0037, 0);
        } else if (p.kind == Kind.TERRAIN_FRAGMENT) {
            p.velocity = p.velocity.scale(.94).add(0, -.040, 0);
        } else if (p.kind == Kind.RUNE_SPARK) {
            p.velocity = p.velocity.yRot(p.turn).scale(.963).add(0, -.0028, 0);
        }
    }

    void render(PoseStack pose, MultiBufferSource buffers, Vec3 eye, Vec3 look, float partial,
                boolean firstPerson, boolean ambient) {
        var glow = VfxGeometry.hot(buffers);
        for (int i = 0; i < active; i++) {
            Particle p = pool[i];
            if (p.age < 0 || p.ambient != ambient) continue;
            Vec3 at = p.previous.lerp(p.position, partial);
            double distance = eye.distanceToSqr(at);
            if (distance > VIEW_DISTANCE_SQUARED || firstPerson && distance < 2.1 && p.kind != Kind.SHOCKWAVE_RING) continue;
            float progress = (p.age + partial) / p.life;
            float envelope = SoulRingRenderer.window(progress, 0, .16f, .43f, 1);
            float alpha = p.kind == Kind.SHOCKWAVE_RING ? (1 - progress) * (.85f + .15f * (1 - progress)) : envelope;
            double length = p.kind == Kind.ENERGY_STREAK ? Mth.clamp(.17 + p.velocity.length() * 2.56, .24, 1.46) : 0;
            if (firstPerson && p.kind != Kind.SHOCKWAVE_RING) {
                Vec3 center = length > 0 ? at.subtract(p.velocity.normalize().scale(length * .5)) : at;
                double extent = length > 0 ? Math.hypot(length * .5, p.size) : p.size * 1.42;
                alpha *= VfxGeometry.peripheralFade(center, eye, look, extent);
            }
            if (alpha < 1 / 255f) continue;
            float angle = p.rotation + (p.age + partial) * p.spin;
            switch (p.kind) {
                case PRISM_PETAL -> {
                    pose.pushPose();
                    pose.translate(at.x, at.y, at.z);
                    pose.mulPose(Axis.YP.rotationDegrees(angle));
                    pose.mulPose(Axis.ZP.rotationDegrees(24 + 32 * Mth.sin(angle * Mth.DEG_TO_RAD)));
                    double flutter = (p.age + partial) * .37 + p.rotation;
                    VfxGeometry.grassBlade(pose, buffers, ClientOptions.highVfx ? 4 : 3, f -> new Vec3(
                        p.size * (.38 * Math.sin(f * 2 * Math.PI) + .38 * f * Math.sin(flutter + 4 * f)),
                        p.size * (2 * f - 1 - .25 * f * f), p.size * .52 * Math.sin(f * Math.PI + flutter) * f),
                        f -> p.size * .37, .39, BlueSilverSpikeRenderer.ROOT, p.color, CYAN, CHAMPAGNE, alpha * .84f);
                    pose.popPose();
                }
                case BLOSSOM -> {
                    double rotation = angle * Mth.DEG_TO_RAD;
                    VfxGeometry.blossomFlower(pose, buffers, at, VfxGeometry.polar(.92, rotation, .43 * Math.sin(rotation * 2)),
                        p.size, p.color, CHAMPAGNE, alpha * .80f);
                }
                case TERRAIN_FRAGMENT -> {
                    Vec3 axis = VfxGeometry.polar(p.size * .73, angle * Mth.DEG_TO_RAD, p.size * .46 * Math.sin(angle * .08));
                    VfxGeometry.loft(pose, VfxGeometry.shell(buffers), 2, 5, f -> at.add(axis.scale(2 * f - 1)),
                        f -> p.size * (.32 + .68 * Math.sin(Math.PI * f)), .62, p.color, alpha);
                }
                case SHOCKWAVE_RING -> {
                    pose.pushPose();
                    pose.translate(at.x, at.y + progress * .22, at.z);
                    double radius = p.size * (.16 + .84 * (1 - Math.pow(1 - progress, 2.3)));
                    VfxGeometry.shockwave(pose, buffers, radius, ClientOptions.highVfx ? 64 : 48, p.color, alpha);
                    VfxGeometry.runeBandRing(pose, buffers, Vec3.ZERO, 48, radius * .91, radius,
                        .027, 5, p.color, alpha * .70f, true);
                    pose.popPose();
                }
                case SOFT_ORB -> {
                    Vec3 toward = eye.subtract(at).normalize();
                    if (toward.lengthSqr() > .001) VfxGeometry.softOrb(pose, glow, at, toward,
                        p.size * (.72 + .60 * progress), p.color, alpha * .48f);
                }
                case RUNE_SPARK -> {
                    pose.pushPose();
                    pose.translate(at.x, at.y, at.z);
                    pose.mulPose(Axis.YP.rotationDegrees(angle * 2.1f));
                    pose.mulPose(Axis.ZP.rotationDegrees(angle * 1.3f));
                    VfxGeometry.astralCrystal(pose, buffers, new Vec3(0, -p.size, 0), new Vec3(0, p.size * 1.32, 0),
                        p.size * .40, 4, p.color, alpha * .84f, true);
                    VfxGeometry.diamond(pose, glow, Vec3.ZERO, p.size * .21, p.size * .51,
                        VfxGeometry.mix(p.color, 0xfff5ce, .66), alpha * .78f);
                    pose.popPose();
                }
                case ENERGY_STREAK -> VfxGeometry.lightNeedle(pose, glow, at, p.velocity, p.size, length, p.color, alpha * .86f);
            }
        }
    }
}
