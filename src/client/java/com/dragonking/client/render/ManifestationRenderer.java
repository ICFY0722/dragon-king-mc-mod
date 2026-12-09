package com.dragonking.client.render;

import com.dragonking.ModEffects;
import com.dragonking.client.ClientOptions;
import com.dragonking.client.ClientSoulState;
import com.dragonking.combat.CastPhase;
import com.dragonking.entity.SpiritRingOrbEntity;
import com.dragonking.combat.SoulSkillRegistry;
import com.dragonking.combat.SoulSkillRegistry.Buff;
import com.dragonking.combat.SoulSkillRegistry.Combat;
import com.dragonking.combat.SoulSkillRegistry.Skill;
import com.dragonking.entity.BlueSilverSpikeEntity;
import com.dragonking.network.ModNetworking.ViewCast;
import com.dragonking.network.ModNetworking.Visual;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.DoubleFunction;
import java.util.function.ToDoubleFunction;

public final class ManifestationRenderer {
    private static final int[] DRAGON_GOD_COLORS = {0xff5445, 0x89efff, 0x5af0a9, 0xffb34e, 0xffdf78, 0x8653c8, 0xfff5e0};
    static final int NAVY = 0x0b2242;
    static final int BLUE = 0x38a6ff;
    static final int CYAN = 0xc4f4ff;
    static final int PALE_GOLD = 0xffe27a;
    static final int GOLD = 0xffad26;
    static final int VIOLET = 0xa840ff;
    static final int LAVENDER = 0xe8d6ff;
    private static final int STORM = 0x1c1537;
    private static final int WHITE_HOT = 0xfff6cf;
    private static final int EMBER = 0xe0321f;
    private static final int EMERALD = 0x32d897;
    private static final int CRIMSON = 0xbe2444;
    private static final double ARRAY_HEIGHT = 14.5;
    private static final double THUNDER_RADIUS = 8.4;
    private static final double PRISON_RADIUS = 4.36;
    private static final double PRISON_RAIL_SPACING = 3.2;
    private static final double CLAW_SWEEP = 1.94;
    private static final double LOTUS_TIP = .845;
    private static final int LIGHTNING_HOLD_TICKS = 5;
    private static final int TRAIL_SAMPLES = 5;
    private static final int TRIAL_BOUNDARY_SEGMENTS = 160;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private record Sample(Vec3 position, float age) {}
    private record TrialBoundary(Vec3 center, float radius, long sampledAt, Vec3[] ground) {}

    private static final class Trail {
        final int sequence;
        final ArrayDeque<Sample> poses = new ArrayDeque<>(TRAIL_SAMPLES);
        Sample last;

        Trail(ViewCast cast) {
            sequence = cast.sequence();
            last = new Sample(cast.origin(), CastPhase.RELEASE.tick);
        }
    }

    private static final Map<Integer, Trail> TRAILS = new HashMap<>();
    private static final ClientVfxParticles PARTICLES = new ClientVfxParticles();
    private static final Map<Integer, Terrain> TERRAIN = new HashMap<>();
    private static final Map<AbstractClientPlayer, AuraGround> AURA_GROUND = new WeakHashMap<>();
    private static final Map<Integer, Integer> ENTANGLED_SINCE = new HashMap<>();
    private static ClientLevel currentLevel;
    private static TrialBoundary trialBoundary;
    private static PlayerModel<AbstractClientPlayer> regularGhost;
    private static PlayerModel<AbstractClientPlayer> slimGhost;
    private static boolean collectingEntities;
    private static VfxGeometry.Sightline preEntitySightline;
    private static boolean entitySightlineActive;

    private static final class Batches {
        static final MultiBufferSource.BufferSource WORLD = VfxGeometry.orderedBatches();
        static final MultiBufferSource.BufferSource DETACHED_ENTITY = VfxGeometry.orderedBatches();
    }

    private ManifestationRenderer() {}

    public static void beginEntityEffects(WorldRenderContext context) {
        collectingEntities = true;
        var pose = context.matrixStack();
        if (entitySightlineActive) VfxGeometry.restoreSightline(preEntitySightline);
        entitySightlineActive = pose != null;
        if (entitySightlineActive) preEntitySightline = protectCamera(pose, context.camera(), context.tickDelta());
        VfxShaders.setFrameTime(((context.world().getGameTime() % 72000L) + context.tickDelta()) / 20f);
        VfxBloomPipeline.beginCapture(Batches.WORLD);
    }

    static MultiBufferSource.BufferSource entityEffects() {
        return collectingEntities ? Batches.WORLD : Batches.DETACHED_ENTITY;
    }

    static void finishEntityEffects(MultiBufferSource.BufferSource source) {
        if (source == Batches.DETACHED_ENTITY) flushEffects(source);
    }

    private static void flushEffects(MultiBufferSource.BufferSource source) {
        float fogStart = RenderSystem.getShaderFogStart();
        float fogEnd = RenderSystem.getShaderFogEnd();
        boolean worldPass = source == Batches.WORLD;
        try {
            RenderSystem.setShaderFogStart(Math.max(fogStart, 48f));
            RenderSystem.setShaderFogEnd(Math.max(fogEnd, 112f));
            var mainTarget = worldPass && VfxBloomPipeline.shouldRun() ? Minecraft.getInstance().getMainRenderTarget() : null;
            if (mainTarget != null) mainTarget.bindWrite(true);
            source.endBatch();
            if (mainTarget != null) VfxBloomPipeline.render(mainTarget);
        } finally {
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
            if (worldPass) VfxBloomPipeline.endCapture();
        }
    }

    public static void tick(Minecraft client) {
        PARTICLES.tick(client);
        if (currentLevel != client.level) {
            TRAILS.clear();
            TERRAIN.clear();
            AURA_GROUND.clear();
            ENTANGLED_SINCE.clear();
            trialBoundary = null;
            currentLevel = client.level;
        }
        if (currentLevel == null) return;
        TRAILS.keySet().removeIf(id -> !(currentLevel.getEntity(id) instanceof AbstractClientPlayer player)
            || ClientSoulState.age(player, 0) >= CastPhase.END);
        TERRAIN.keySet().removeIf(id -> !(currentLevel.getEntity(id) instanceof AbstractClientPlayer player)
            || ClientSoulState.visualCast(player) == null);
        ENTANGLED_SINCE.keySet().removeIf(id -> !(currentLevel.getEntity(id) instanceof LivingEntity mob)
            || (ModEffects.visualFlags(mob) & ModEffects.VISUAL_ENTANGLED) == 0);
        for (AbstractClientPlayer player : currentLevel.players()) {
            var visual = ClientSoulState.visual(player);
            if (visual == null || visual.cast() == null || !visual.cast().skillId().equals("dg-1")) continue;
            float age = ClientSoulState.age(player, 0);
            if (age < CastPhase.RELEASE.tick || age > CastPhase.IMPACT.tick + 1) continue;
            ViewCast cast = visual.cast();
            Trail trail = TRAILS.get(player.getId());
            if (trail == null || trail.sequence != cast.sequence()) {
                trail = new Trail(cast);
                TRAILS.put(player.getId(), trail);
            }
            Vec3 at = player.position();
            double distance = trail.last.position.distanceTo(at);
            if (distance < 1.30 && (age < CastPhase.IMPACT.tick || distance < .42)) continue;
            int count = Mth.clamp((int) Math.ceil(distance / 1.65), 1, 3);
            for (int i = 0; i < count; i++) {
                double f = i / (double) count;
                if (trail.poses.size() == TRAIL_SAMPLES) trail.poses.removeFirst();
                trail.poses.addLast(new Sample(trail.last.position.lerp(at, f), (float) Mth.lerp(f, trail.last.age, age)));
            }
            trail.last = new Sample(at, age);
        }
    }

    private static VfxGeometry.Sightline protectCamera(PoseStack pose, Camera camera, float partial) {
        Vec3 look = cameraVector(camera.getLookVector());
        if (Minecraft.getInstance().options.getCameraType().isFirstPerson() || camera.getEntity() == null) {
            return VfxGeometry.protectSightline(pose, Vec3.ZERO, look);
        }
        Vec3 subject = camera.getEntity() instanceof AbstractClientPlayer player
            ? ClientSoulState.position(player, partial) : camera.getEntity().getPosition(partial);
        double clearDepth = camera.getPosition().distanceTo(subject.add(0, 1.2, 0)) + 1.4;
        return VfxGeometry.protectThirdPersonSightline(pose, Vec3.ZERO, look, clearDepth);
    }

    public static void renderWorld(WorldRenderContext context) {
        if (entitySightlineActive) {
            VfxGeometry.restoreSightline(preEntitySightline);
            entitySightlineActive = false;
            preEntitySightline = null;
        }
        collectingEntities = false;
        var pose = context.matrixStack();
        MultiBufferSource.BufferSource bs = Batches.WORLD;
        if (pose == null) {
            flushEffects(bs);
            return;
        }
        Minecraft client = Minecraft.getInstance();
        Camera camera = context.camera();
        Vec3 eye = camera.getPosition();
        float partial = context.tickDelta();
        float time = (context.world().getGameTime() % 72000L) + partial;
        boolean firstPersonView = client.options.getCameraType().isFirstPerson();
        Vec3 look = cameraVector(camera.getLookVector());
        var sightlineMask = protectCamera(pose, camera, partial);
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        try {
            renderTrialBoundary(pose, bs, client.player, eye);
            for (AbstractClientPlayer player : context.world().players()) {
                var view = ClientSoulState.visual(player);
                if (view == null || player.isInvisible() || player.distanceToSqr(eye) > 80 * 80) continue;
                Vec3 position = ClientSoulState.position(player, partial);
                float age = ClientSoulState.visualAge(player, partial);
                ViewCast cast = ClientSoulState.visualCast(player);
                boolean firstPerson = player == client.player && firstPersonView;
                if (cast != null && context.frustum() != null) {
                    AABB bounds = new AABB(cast.origin(), cast.ground()).minmax(new AABB(position, cast.focus()))
                        .inflate(18, 0, 18).expandTowards(0, -6, 0).expandTowards(0, 22, 0);
                    if (!context.frustum().isVisible(bounds)) continue;
                }
                pose.pushPose();
                pose.translate(position.x, position.y, position.z);
                boolean blue = ClientSoulState.blueActive(player);
                boolean claw = ClientSoulState.claw(player);
                var skill = cast != null ? SoulSkillRegistry.byId(cast.skillId())
                    : SoulSkillRegistry.get(view.system(), view.slot());
                float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
                Vec3 facing = Vec3.directionFromRotation(0, yaw);
                SoulRingRenderer.Sightline sightline = player == client.player
                    ? new SoulRingRenderer.Sightline(eye.subtract(position), look) : null;
                if (cast != null) {
                    SoulRingRenderer.render(pose, bs, skill.system(), skill.slot(), time, cast, age, cast.forward(),
                        false, firstPerson, sightline, at -> terrain(player, cast).point(position.add(at), 0).subtract(position),
                        view.training(), view.tiers(), view.bloodlineSeals());
                }
                boolean capturePaused = VfxBloomPipeline.pauseCapture();
                try {
                    if (cast == null && !firstPerson) {
                        SoulRingRenderer.render(pose, bs, skill.system(), skill.slot(), time, null, age, facing,
                            false, false, sightline, null, view.training(), view.tiers(), view.bloodlineSeals());
                    }
                    if (firstPerson && (blue || claw)) SoulRingRenderer.activeOrbits(pose, bs, sightline, time, blue, claw);
                    lingeringAura(pose, bs, player, position, facing, camera, time, firstPerson, blue, claw);
                } finally {
                    VfxBloomPipeline.restoreCapture(capturePaused);
                }
                lingeringAura(pose, bs, player, position, facing, view, time, partial);
                if (view.dragonGodTicks() > 0 && player.isAlive() && !firstPerson && !(firstPersonView && camera.getEntity() == player)) {
                    dragonGodAura(pose, bs, player.getBbHeight(), time, view.dragonGodTicks());
                }
                if (view.meditating()) cultivationCircle(pose, bs, time);
                if (view.absorbingOrbId() > 0 && view.absorbingTicks() > 0
                    && context.world().getEntity(view.absorbingOrbId()) instanceof SpiritRingOrbEntity orb
                    && orb.absorbingBy() == player.getId()) {
                    absorptionTether(pose, bs, orb, position, time, partial, firstPerson);
                }
                if (cast != null) renderCast(pose, bs, player, camera, position, cast, age, time, firstPerson);
                pose.popPose();
            }
            renderStatusEffects(context, pose, bs, eye, partial, time, firstPersonView);
            PARTICLES.render(pose, bs, eye, look, partial, firstPersonView, false);
            boolean capturePaused = VfxBloomPipeline.pauseCapture();
            try {
                PARTICLES.render(pose, bs, eye, look, partial, firstPersonView, true);
            } finally {
                VfxBloomPipeline.restoreCapture(capturePaused);
            }
        } finally {
            pose.popPose();
            VfxGeometry.restoreSightline(sightlineMask);
            // Fixed buffers keep dark surfaces and mist ahead of the highlights.
            flushEffects(bs);
        }
        DamagePopupManager.render(client, pose, camera, partial);
    }

    private static void dragonGodAura(PoseStack pose, MultiBufferSource buffers, float height, float time, int ticks) {
        float strength = Mth.clamp(ticks / 20f, .25f, 1f);
        double crownY = height + .13;
        var glow = VfxGeometry.hot(buffers);
        double turn = time * .043;
        VfxGeometry.runeBandRing(pose, buffers, new Vec3(0, crownY, 0), 48, .43, .52, .027, 6, 0xc9e7ff, .84f * strength, false);
        VfxGeometry.bevelRing(pose, glow, 48, angle -> VfxGeometry.polar(.58, angle, crownY + .13 + .045 * Math.cos(6 * (angle + turn))),
            .022, .016, 0xffd78b, .8f * strength);
        VfxGeometry.RingSurface lower = (radius, angle, bevel) ->
            VfxGeometry.polar(radius, angle, height * .31 + Math.sin(angle - turn) * .19 + bevel);
        VfxGeometry.runeBandRing(pose, buffers, lower, 52, .98, 1.08, .025, 8, 0xb5d3f2, .57f * strength, false);
        VfxGeometry.bevelRing(pose, glow, 52, angle -> lower.point(1.08, angle, .025), .012, .01, 0xffd68b, .65f * strength);
        for (int element = 0; element < DRAGON_GOD_COLORS.length; element++) {
            double angle = turn + element * VfxGeometry.TAU / DRAGON_GOD_COLORS.length;
            double lift = height * .57 + Math.sin(angle * 2 + turn) * height * .25;
            Vec3 base = VfxGeometry.polar(1.31, angle, lift - .16);
            Vec3 tip = VfxGeometry.polar(1.53, angle + .09, lift + .24);
            VfxGeometry.astralCrystal(pose, buffers, base, tip, .107, 5, DRAGON_GOD_COLORS[element], .87f * strength, true);
        }
        for (int point = 0; point < 5; point++) {
            double angle = -turn + point * VfxGeometry.TAU / 5;
            VfxGeometry.astralCrystal(pose, buffers, VfxGeometry.polar(.46, angle, crownY),
                VfxGeometry.polar(.66, angle, crownY + .28 + (point == 0 ? .10 : 0)), .065, 4,
                point % 2 == 0 ? 0xffdf9c : 0xd6f2ff, .81f * strength, true);
        }
    }

    private static void renderTrialBoundary(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, Vec3 eye) {
        if (!ClientSoulState.trialActive() || player == null) {
            trialBoundary = null;
            return;
        }
        Vec3 center = ClientSoulState.trialCenter();
        float radius = ClientSoulState.trialRadius();
        long now = player.level().getGameTime();
        if (trialBoundary == null || !trialBoundary.center().equals(center)
            || trialBoundary.radius() != radius || now - trialBoundary.sampledAt() >= 20) {
            Vec3[] ground = new Vec3[TRIAL_BOUNDARY_SEGMENTS];
            for (int i = 0; i < ground.length; i++) {
                Vec3 at = center.add(VfxGeometry.polar(radius, i * Math.PI * 2 / ground.length, 0));
                if (!player.level().hasChunkAt(BlockPos.containing(at))) continue;
                var hit = player.level().clip(new ClipContext(at.add(0, 6, 0), at.add(0, -8, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                if (hit.getType() == HitResult.Type.BLOCK) ground[i] = hit.getLocation().add(0, .037, 0);
            }
            trialBoundary = new TrialBoundary(center, radius, now, ground);
        }
        Vec3[] ground = trialBoundary.ground();
        VertexConsumer out = VfxGeometry.solid(buffers);
        for (int i = 0; i < ground.length; i++) {
            Vec3 from = ground[i];
            Vec3 to = ground[(i + 1) % ground.length];
            if (from == null || to == null || Math.abs(from.y - to.y) > .75) continue;
            boolean mark = i % 5 == 0;
            double thickness = mark ? .47 : .13;
            Vec3 fromInner = from.lerp(new Vec3(center.x, from.y, center.z), thickness / radius);
            Vec3 toInner = to.lerp(new Vec3(center.x, to.y, center.z), thickness / radius);
            float alpha = (float) Mth.clamp((from.distanceTo(eye) - .6) / 2.5, 0, 1);
            VfxGeometry.face(pose, out, from, to, toInner, fromInner,
                mark ? PALE_GOLD : EMERALD, EMERALD, alpha * .82f, alpha * .34f);
        }
    }

    static void hitBurst(Vec3 pos, float amount, int colorRgb) {
        PARTICLES.hitBurst(pos, amount, colorRgb);
    }

    public static void swingBurst(AbstractClientPlayer player, int tintRgb) {
        PARTICLES.swingBurst(player, tintRgb);
    }

    private static void cultivationCircle(PoseStack pose, MultiBufferSource buffers, float time) {
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(time * .66f));
        Vec3 floor = new Vec3(0, .045, 0);
        float pulse = .82f + .16f * Mth.sin(time * .09f);
        VfxGeometry.runeBandRing(pose, buffers, floor, 44, .92, 1.12, .030, 4, CYAN, pulse, true);
        VfxGeometry.runeBandRing(pose, buffers, floor.add(0, .018, 0), 38, .66, .74, .022, 3, PALE_GOLD, pulse, true);
        for (int i = 0; i < 8; i++) {
            double ang = i * VfxGeometry.TAU / 8;
            Vec3 star = floor.add(VfxGeometry.polar(.82, ang, .09 + .05 * Mth.sin(time * .13f + i)));
            VfxGeometry.astralCrystal(pose, buffers, star, star.add(0, .14, 0), .028, 4,
                i % 2 == 0 ? CYAN : PALE_GOLD, pulse, true);
            if (i % 2 == 0) {
                double spin = time * .055 + ang;
                VfxGeometry.flowRibbon(pose, buffers, 14,
                    f -> VfxGeometry.polar(1.02 - .22 * f, spin + f * 3.1, .06 + 1.48 * f),
                    UP, f -> .028 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .22),
                    2.4f, i % 4 == 0 ? CYAN : PALE_GOLD, pulse * .65f, true);
            }
        }
        pose.popPose();
    }

    private static void absorptionTether(PoseStack pose, MultiBufferSource buffers, SpiritRingOrbEntity orb,
                                         Vec3 playerPosition, float time, float partial, boolean firstPerson) {
        Vec3 start = new Vec3(orb.xOld, orb.yOld, orb.zOld).lerp(orb.position(), partial)
            .subtract(playerPosition).add(0, orb.hoverHeight(partial), 0);
        Vec3 end = new Vec3(0, firstPerson ? .96 : 1.28, 0);
        Vec3 axis = end.subtract(start);
        if (axis.lengthSqr() < .01) return;
        Vec3 side = axis.cross(UP).normalize();
        if (side.lengthSqr() < .01) side = new Vec3(1, 0, 0);
        Vec3 coilSide = side;
        Vec3 coilUp = coilSide.cross(axis).normalize();
        var tier = orb.ring().tier();
        float opacity = firstPerson ? .42f : .78f;
        VfxGeometry.multiShellBeam(pose, buffers, 24, t -> start.lerp(end, t), .105, .038, .014,
            tier.auraColor, tier.coreColor, tier.highlightColor, opacity);
        for (int i = 0; i < 2; i++) {
            double phase = i * Math.PI - time * .28;
            VfxGeometry.radiantPath(pose, buffers, 26, t -> {
                double angle = phase + t * VfxGeometry.TAU * 2.25;
                double radius = .22 * Math.sin(Math.PI * t);
                return start.lerp(end, t).add(coilSide.scale(radius * Math.cos(angle))).add(coilUp.scale(radius * Math.sin(angle)));
            }, t -> .028 * VfxGeometry.endFade(t, .19), tier.highlightColor, tier.coreColor, tier.auraColor, opacity);
        }
        if (!firstPerson) {
            VfxGeometry.runeBandRing(pose, buffers, new Vec3(0, .06, 0), 36, 1.02, 1.18, .024, 4,
                tier.coreColor, opacity * .85f, true);
            VfxGeometry.shockwave(pose, buffers, 1.15 + .25 * Mth.sin(time * .18f), 28, tier.highlightColor, opacity * .6f);
        }
    }

    private static void renderStatusEffects(WorldRenderContext context, PoseStack pose, MultiBufferSource buffers,
                                            Vec3 eye, float partial, float time, boolean firstPersonView) {
        boolean capturePaused = VfxBloomPipeline.pauseCapture();
        try {
            for (Entity entity : context.world().entitiesForRendering()) {
                if (!(entity instanceof LivingEntity mob) || mob.isInvisible() || mob.distanceToSqr(eye) > 56 * 56) continue;
                if (firstPersonView && mob == context.camera().getEntity()) continue;
                int flags = ModEffects.visualFlags(mob);
                if (flags == 0) continue;
                float unfolding = 0;
                if ((flags & ModEffects.VISUAL_ENTANGLED) != 0) {
                    int start = ENTANGLED_SINCE.computeIfAbsent(mob.getId(), id -> mob.tickCount);
                    float elapsed = Mth.clamp((mob.tickCount - start + partial) / 7, 0, 1);
                    unfolding = elapsed * elapsed * (3 - 2 * elapsed);
                }
                Vec3 at = new Vec3(mob.xOld, mob.yOld, mob.zOld).lerp(mob.position(), partial);
                pose.pushPose();
                pose.translate(at.x, at.y, at.z);
                StatusEffectRenderer.render(pose, buffers, mob, flags, time + mob.getId() * .37f, unfolding, !firstPersonView);
                pose.popPose();
            }
        } finally {
            VfxBloomPipeline.restoreCapture(capturePaused);
        }
    }

    private static final class AuraGround {
        Terrain berserkTerrain;
        private final double[] heights = new double[5];
        private Vec3 position;
        private int tick;

        double height(AbstractClientPlayer player, Vec3 at, Vec3 offset, int sample) {
            if (position == null || player.tickCount - tick >= 4
                || position.subtract(at).horizontalDistanceSqr() > .25 * .25
                || Math.abs(position.y - at.y) > .5) {
                position = at;
                tick = player.tickCount;
                Arrays.fill(heights, Double.NaN);
            }
            if (Double.isNaN(heights[sample])) heights[sample] = surface(player, position.add(offset)).y;
            return heights[sample];
        }
    }

    private static void lingeringAura(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player,
                                      Vec3 position, Vec3 facing, Camera camera, float time,
                                      boolean firstPerson, boolean blue, boolean claw) {
        if (!blue && !claw) return;
        AuraGround ground = AURA_GROUND.computeIfAbsent(player, unused -> new AuraGround());
        Vec3 side = facing.cross(UP);
        if (blue) {
            for (int i = 0; i < 6; i++) {
                double a = i * VfxGeometry.TAU / 6 + .32;
                Vec3 offset = VfxGeometry.polar(.72, a, 0);
                if (i < 4) {
                    Vec3 foot = offset.add(0, ground.height(player, position, offset, i + 1) - position.y, 0);
                    BlueSilverSpikeRenderer.tuft(pose, buffers, foot, .38, a, time, 6, .74f);
                }
                int bank = i % 2 == 0 ? 1 : -1;
                double phase = time * .095 + i * 1.12;
                DoubleFunction<Vec3> runner = f -> facing.scale(-.24 - 1.85 * f)
                    .add(side.scale(bank * (.74 + .52 * Math.sin(phase + f * 4.1))))
                    .add(0, .34 + f * .74 + .32 * Math.sin(phase - f * 3.2), 0);
                StatusEffectRenderer.vine(pose, buffers, runner, 12, .054, .64f, 5, i % 3 == 0);
            }
            if (!firstPerson) {
                VfxGeometry.runeBandRing(pose, buffers, new Vec3(0, .06, 0), 36, .76, .88, .021, 4, BLUE, .38f, true);
            }
        }
        if (claw) {
            for (int i = 0; i < 7; i++) {
                double phase = time * -.12 + i * VfxGeometry.TAU / 7;
                DoubleFunction<Vec3> flame = f -> VfxGeometry.polar(.46 + .92 * f,
                    phase + f * 5.0 + .34 * Math.sin(9 * f + phase), .72 + 1.78 * f + .18 * Math.sin(phase));
                VfxGeometry.flowRibbon(pose, buffers, 16, flame, UP,
                    f -> .072 + .24 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .29),
                    3.8f, i % 2 == 0 ? GOLD : EMBER, .66f, true);
                if (i % 2 == 0) heldBolt(pose, buffers, flame.apply(.12), flame.apply(.78), time, i * 37, .48f, .31, true);
            }
            Vec3 feet = new Vec3(0, ground.height(player, position, Vec3.ZERO, 0) - position.y + .065, 0);
            double radius = 1.24 + .22 * Math.sin(time * .092);
            VfxGeometry.runeBandRing(pose, buffers, feet, 42, radius - .14, radius, .042, 5, GOLD, .42f, true);
        }
        if (firstPerson) {
            Vec3 forward = cameraVector(camera.getLookVector());
            Vec3 up = cameraVector(camera.getUpVector());
            Vec3 right = forward.cross(up);
            Vec3 eye = camera.getPosition().subtract(position);
            for (int bank : new int[]{-1, 1}) {
                double phase = time * .067 + bank;
                DoubleFunction<Vec3> mist = f -> eye.add(forward.scale(1.75 + .62 * f))
                    .add(right.scale(bank * (.89 + .72 * f)))
                    .subtract(up.scale(.66 + .20 * f + .10 * Math.sin(phase + f * 4.3)));
                VfxGeometry.flowRibbon(pose, buffers, 14, mist, up, f -> .06 + .12 * Math.sin(Math.PI * f),
                    f -> VfxGeometry.endFade(f, .26), 2.2f, blue && (!claw || bank < 0) ? CYAN : PALE_GOLD, .30f, true);
            }
        }
    }

    private static void lingeringAura(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player,
                                      Vec3 position, Vec3 facing, Visual view, float time, float partial) {
        int mask = view.buffMask();
        if (mask == 0) return;
        float glow = .55f + .09f * Mth.sin(time * .11f);
        if (Buff.GOLDEN_DOMAIN.active(mask)) goldenArray(pose, buffers, view.domainCenter().subtract(position), time, 1, glow);
        if (Buff.OVERLORD.active(mask)) overlordArmor(pose, buffers, facing, time, glow);
        if (Buff.NATURE.active(mask)) ancientTree(pose, buffers, view.natureCenter().subtract(position), time, 1, glow);
        if (Buff.TRUE_FORM.active(mask)) emperorCrown(pose, buffers, time, 1, glow);
        if (Buff.INVINCIBLE.active(mask)) {
            tyrantBarrier(pose, buffers, time, glow);
            float counter = ClientSoulState.counterTicks(player, partial);
            if (counter > 0) waveAt(pose, buffers, Vec3.ZERO.add(0, .18, 0), 6 - counter * .53, GOLD, counter * .085f);
        }
        if (Buff.BERSERK.active(mask)) {
            AuraGround ground = AURA_GROUND.computeIfAbsent(player, unused -> new AuraGround());
            Terrain terrain = ground.berserkTerrain;
            if (terrain == null || terrain.origin.distanceToSqr(position) > .36) {
                terrain = new Terrain(0, position, at -> surface(player, at).y);
                ground.berserkTerrain = terrain;
            }
            berserkHalo(pose, buffers, terrain, position, time, 1, glow);
        }
        if (Buff.TRUE_DRAGON.active(mask)) dragonWings(pose, buffers, facing, time, 1, glow);
        if (Buff.WATERFALL.active(mask)) goldenWaterfall(pose, buffers, time, 1, glow);
    }

    private static void renderCast(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, Camera camera,
                                   Vec3 position, ViewCast cast, float age, float time, boolean firstPerson) {
        Skill skill = SoulSkillRegistry.byId(cast.skillId());
        if (!skill.legacyCast()) {
            Terrain ground = skill.id().equals("dg-4") && cast.tick() < CastPhase.IMPACT.tick ? terrain(player, cast) : null;
            renderExtendedCast(pose, buffers, ground, position, cast, skill, age, time);
            return;
        }
        Vec3 forward = cast.forward();
        Vec3 right = forward.cross(UP).normalize();
        Vec3 eye = camera.getPosition().subtract(position);
        Vec3 aim = firstPerson ? cameraVector(camera.getLookVector()) : forward;
        Vec3 cameraUp = firstPerson ? cameraVector(camera.getUpVector()) : UP;
        Vec3 aimRight = aim.cross(cameraUp).normalize();
        Vec3 hand = firstPerson ? eye.add(aim.scale(1.06)).add(aimRight.scale(.97)).subtract(cameraUp.scale(.53))
            : right.scale(.39).add(forward.scale(.61)).add(0, 1.23, 0);
        Vec3 floor = cast.ground().subtract(position);
        Vec3 focus = cast.focus().subtract(position);
        float form = SoulRingRenderer.window(age, CastPhase.IGNITION.tick + 3, CastPhase.MANIFESTATION.tick + 4,
            CastPhase.RECOVERY.tick - 4, CastPhase.END);
        float recovery = SoulRingRenderer.recoveryFade(age);
        float domain = (float) ramp(age, CastPhase.MANIFESTATION.tick - 1, CastPhase.RELEASE.tick) * recovery;
        float release = SoulRingRenderer.window(age, CastPhase.RELEASE.tick, CastPhase.RELEASE.tick + 4,
            CastPhase.IMPACT.tick, CastPhase.RECOVERY.tick - 3);
        float impact = cast.tick() >= CastPhase.IMPACT.tick
            ? (float) ramp(age, CastPhase.IMPACT.tick - 1, CastPhase.IMPACT.tick + 2) * recovery : 0;
        Vec3 gate = hand;

        int tint = switch (cast.combat()) {
            case ENTANGLE, SPIKES -> CYAN;
            case THUNDER -> VIOLET;
            case CLAW -> GOLD;
        };
        float ignition = SoulRingRenderer.window(age, CastPhase.IGNITION.tick - 2, CastPhase.IGNITION.tick + 1,
            CastPhase.MANIFESTATION.tick, CastPhase.MANIFESTATION.tick + 4);
        float wrist = Math.max(form, ignition);
        if (wrist > 0) {
            double diameter = cast.combat() == Combat.ENTANGLE ? .42 : .46 + .08 * wrist;
            Vec3 arm = aim.add(aimRight.scale(firstPerson ? -.11 : .1)).add(0, firstPerson ? 0 : .14, 0).normalize();
            SoulRingRenderer.wrist(pose, buffers, hand, arm, diameter, tint, time, Math.min(1f, wrist * .95f));
        }
        if (form > 0) {
            if (cast.combat() != Combat.CLAW) {
                Vec3 target = cast.combat() == Combat.SPIKES ? floor.add(0, .19, 0) : focus;
                Vec3 delta = target.subtract(hand);
                Vec3 gateAxis = delta.lengthSqr() > .01 ? delta.normalize() : aim;
                float gateAlpha = SoulRingRenderer.window(age, CastPhase.MANIFESTATION.tick, CastPhase.RELEASE.tick - 2,
                    CastPhase.IMPACT.tick, CastPhase.RECOVERY.tick - 3);
                if (gateAlpha > 0) {
                    gate = SoulRingRenderer.palmGate(pose, buffers, hand,
                        gateAxis, aim, cast.combat(), time, gateAlpha, firstPerson);
                }
                if (!firstPerson && release > 0 && gate.distanceToSqr(hand) > .002) {
                    Vec3 aperture = gate;
                    VfxGeometry.multiShellBeam(pose, buffers, 8, f -> hand.lerp(aperture, f),
                        .26, .075, .025, tint, PALE_GOLD, WHITE_HOT, release);
                }
            }
            if (!firstPerson && cast.combat() != Combat.CLAW) {
                crown(pose, buffers, new Vec3(0, player.getBbHeight() + .20, 0),
                    (float) Math.atan2(forward.x, forward.z) * Mth.RAD_TO_DEG, time, Math.min(1f, form));
                if (cast.combat() != Combat.THUNDER) {
                    jinYu(pose, buffers, right.scale(-.94).subtract(forward.scale(.76)).add(0, .83, 0),
                        forward, time, Math.min(1f, form));
                }
            }
        }

        switch (cast.combat()) {
            case ENTANGLE -> {
                if (release > 0) vineBeam(pose, buffers, gate, focus, aimRight, age, time, release, firstPerson);
                if (impact > 0) entangleImpact(pose, buffers, terrain(player, cast), position, floor, age, time, impact);
            }
            case SPIKES -> {
                if (release > 0) trajectory(pose, buffers, gate, floor.add(0, .19, 0), aimRight,
                    age, release * .84f);
                float array = (float) ramp(age, CastPhase.RELEASE.tick - 4, CastPhase.IMPACT.tick - 3) * recovery;
                if (array > 0) {
                    Terrain ground = terrain(player, cast);
                    spikeArray(pose, buffers, ground, position, age, array);
                    if (impact > 0) spikeImpact(pose, buffers, ground, position, age, time, impact);
                }
            }
            case THUNDER -> {
                if (domain > 0) thunderSky(pose, buffers, floor, age, time, domain);
                if (release > 0) palmArc(pose, buffers, gate, focus, floor.add(0, ARRAY_HEIGHT, 0), aimRight, age, time, release);
                if (impact > 0) thunderPrison(pose, buffers, terrain(player, cast), position, floor, age, time, impact);
            }
            case CLAW -> {
                if (firstPerson) {
                    pose.pushPose();
                    pose.translate(eye.x, eye.y, eye.z);
                    pose.mulPose(Axis.YP.rotation((float) Math.atan2(aim.x, aim.z)));
                    pose.mulPose(Axis.XP.rotation((float) -Math.asin(Mth.clamp(aim.y, -1, 1))));
                    // Positive local X is screen right after yaw and pitch.
                    pose.scale(-1, 1, 1);
                    DragonPhantomRenderer.firstPersonAura(pose, buffers, age, time);
                    pose.popPose();
                }
                claw(pose, buffers, player, position, eye, cast, floor, age, time, firstPerson, domain, impact);
            }
        }
    }

    static void renderExtendedCast(PoseStack pose, MultiBufferSource buffers, Terrain terrain,
                                   Vec3 position, ViewCast cast, Skill skill, float age, float time) {
        Vec3 floor = cast.ground().subtract(position);
        Vec3 facing = cast.forward();
        float form = SoulRingRenderer.window(age, 3, 23, CastPhase.IMPACT.tick, CastPhase.END);
        boolean struck = cast.tick() >= CastPhase.IMPACT.tick;
        float elapsed = age - CastPhase.IMPACT.tick;
        float pulse = struck ? SoulRingRenderer.window(elapsed, -1, 2, 9, 34) : 0;
        double growth = .18 + .82 * ramp(age, 7, CastPhase.IMPACT.tick);
        double range = skill.range();

        if (!struck && form > 0) {
            switch (skill.id()) {
                case "bs-3" -> goldenArray(pose, buffers, floor, time, growth, form);
                case "bs-4" -> overlordArmor(pose, buffers, facing, time, form);
                case "bs-5" -> ancientTree(pose, buffers, floor, time, growth, form);
                case "bs-6" -> tulipSiphon(pose, buffers, floor, facing, time, growth, form);
                case "bs-7" -> emperorCrown(pose, buffers, time, growth, form);
                case "bs-8" -> lotusPillars(pose, buffers, floor, time, growth, form * .95f);
                case "dg-2" -> tyrantBarrier(pose, buffers, time, form);
                case "dg-4" -> berserkHalo(pose, buffers, terrain, position, time, growth, form);
                case "dg-5" -> shatterWave(pose, buffers, floor, time, 1.18 + growth * .94, form * .90f, 4);
                case "dg-6" -> executionSpears(pose, buffers, floor, time, range, 1, form * .95f);
                case "dg-7" -> dragonWings(pose, buffers, facing, time, growth, form);
                case "dg-8" -> goldenWaterfall(pose, buffers, time, growth, form);
                default -> { }
            }
        }
        if (form > 0 && skill.id().equals("dg-3")) dragonTitan(pose, buffers, floor, facing, age, time, form * .92f);
        if (form > 0 && skill.id().equals("dg-9")) cataclysm(pose, buffers, floor, facing, time, growth, form, pulse, range);
        if (pulse <= 0) return;
        double front = .4 + (range - .4) * ramp(elapsed, 0, 20);
        switch (skill.id()) {
            case "bs-3" -> waveAt(pose, buffers, floor.add(0, .08, 0), front, BLUE, pulse * .8f);
            case "bs-4" -> waveAt(pose, buffers, floor.add(0, .1, 0), front, CRIMSON, pulse);
            case "bs-5" -> waveAt(pose, buffers, floor.add(0, .1, 0), front, EMERALD, pulse);
            case "bs-6" -> tulipSiphon(pose, buffers, floor, facing, time, 1, pulse);
            case "bs-7" -> {
                waveAt(pose, buffers, floor.add(0, .09, 0), front, GOLD, pulse);
                waveAt(pose, buffers, floor.add(0, .18, 0), front * .8, BLUE, pulse * .8f);
            }
            case "bs-8" -> lotusPillars(pose, buffers, floor, time, .55 + .45 * ramp(elapsed, 0, 7), pulse);
            case "dg-2" -> waveAt(pose, buffers, floor.add(0, .15, 0), front, GOLD, pulse);
            case "dg-3" -> sonicRings(pose, buffers, floor, elapsed, time, range, pulse);
            case "dg-4" -> waveAt(pose, buffers, floor.add(0, .12, 0), front, CRIMSON, pulse);
            case "dg-5" -> shatterWave(pose, buffers, floor, time, front, pulse, 6);
            case "dg-6" -> executionSpears(pose, buffers, floor, time, range, 1 - ramp(elapsed, 0, 8), pulse);
            case "dg-8" -> waveAt(pose, buffers, floor.add(0, .11, 0), front, PALE_GOLD, pulse);
            case "dg-9" -> shatterWave(pose, buffers, floor, time, front, pulse, 12);
            default -> { }
        }
    }

    private static void band(PoseStack pose, MultiBufferSource buffers, Vec3 center, double radius, double width,
                             float time, int color, float alpha) {
        VfxGeometry.runeBandRing(pose, buffers,
            (r, a, h) -> center.add(VfxGeometry.polar(r, a + time, h)),
            ClientOptions.highVfx ? 72 : 48, Math.max(0, radius - width), radius, .04, 8, color, alpha, true);
    }

    private static void waveAt(PoseStack pose, MultiBufferSource buffers, Vec3 center, double radius, int color, float alpha) {
        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        VfxGeometry.shockwave(pose, buffers, radius, 48, color, alpha);
        pose.popPose();
    }

    private static void ribbon(PoseStack pose, MultiBufferSource buffers, DoubleFunction<Vec3> path, Vec3 axis,
                               int color, double width, float alpha) {
        VfxGeometry.flowRibbon(pose, buffers, ClientOptions.highVfx ? 24 : 16, path, axis,
            f -> .022 + width * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .24), 3.8f, color, alpha, true);
    }

    private static void goldenArray(PoseStack pose, MultiBufferSource buffers, Vec3 center, float time, double growth, float alpha) {
        double radius = 7 * growth;
        band(pose, buffers, center.add(0, .08, 0), radius, .37, time * .025f, BLUE, alpha);
        band(pose, buffers, center.add(0, .16, 0), radius * .82, .24, -time * .037f, GOLD, alpha);
        band(pose, buffers, center.add(0, .20, 0), radius * .44, .15, time * .051f, CYAN, alpha * .9f);
        for (int i = 0; i < 8; i++) {
            double angle = i * VfxGeometry.TAU / 8;
            Vec3 foot = center.add(VfxGeometry.polar(radius * .97, angle, .1));
            double height = growth * (2.5 + .45 * Math.cos(time * .14 + angle * 2));
            VfxGeometry.lightPillar(pose, buffers, foot, foot.add(0, height, 0), .27, BLUE, PALE_GOLD, alpha * .8f);
        }
    }

    private static void overlordArmor(PoseStack pose, MultiBufferSource buffers, Vec3 facing, float time, float alpha) {
        Vec3 side = facing.cross(UP);
        for (int i = 0; i < 3; i++) {
            double phase = i * VfxGeometry.TAU / 3 - time * .10;
            ribbon(pose, buffers, f -> VfxGeometry.polar(.67 + .48 * Math.sin(Math.PI * f), phase + 5.9 * f, .32 + 1.82 * f),
                UP, i == 1 ? CRIMSON : BLUE, .25, alpha);
        }
        for (int sign : new int[] {-1, 1}) {
            Vec3 root = side.scale(sign * .78).add(0, 1.48 + .10 * Mth.sin(time * .16f), 0);
            VfxGeometry.astralCrystal(pose, buffers, root, root.add(side.scale(sign * .40)).add(0, .91, 0),
                .17, 5, PALE_GOLD, alpha, true);
            ribbon(pose, buffers, f -> root.add(side.scale(sign * (2.25 * f)))
                .add(facing.scale(-.9 * f)).add(0, 1.72 * f * f, 0), UP, sign < 0 ? BLUE : CRIMSON, .18, alpha);
        }
    }

    private static void ancientTree(PoseStack pose, MultiBufferSource buffers, Vec3 center, float time, double growth, float alpha) {
        Vec3 top = center.add(0, 5.2 * growth, 0);
        VfxGeometry.astralLoft(pose, buffers, 14, 9, f -> center.lerp(top, f).add(.19 * Math.sin(f * Math.PI), 0, 0),
            f -> growth * (.56 * (1 - f) + .13), 1.12, 0xb68132, alpha * .75f, false);
        band(pose, buffers, center.add(0, .08, 0), 8 * growth, .32, time * .017f, EMERALD, alpha * .72f);
        for (int i = 0; i < 7; i++) {
            double angle = i * VfxGeometry.TAU / 7;
            Vec3 branch = center.lerp(top, .57 + .04 * (i % 3));
            Vec3 tip = top.add(VfxGeometry.polar(growth * (2.08 + .65 * (i % 2)), angle, -.17 * growth));
            VfxGeometry.astralLoft(pose, buffers, 9, 5, f -> branch.lerp(tip, f).add(0, -.5 * Math.sin(Math.PI * f), 0),
                f -> growth * (.22 - .18 * f), .88, GOLD, alpha * .79f, true);
            Vec3 blossom = tip.add(VfxGeometry.polar(.34, angle + time * .04, .26 + .21 * Math.sin(time * .09 + angle)));
            VfxGeometry.blossomFlower(pose, buffers, blossom, UP, .78 * growth, EMERALD, PALE_GOLD, alpha);
            if (i % 2 == 0) ribbon(pose, buffers, f -> center.add(VfxGeometry.polar(growth * (2.7 - .95 * f),
                angle + time * .036 + 3.4 * f, growth * (4.9 * f + .17))), UP, EMERALD, .19, alpha);
        }
    }

    private static void tulipSiphon(PoseStack pose, MultiBufferSource buffers, Vec3 floor, Vec3 facing,
                                    float time, double growth, float alpha) {
        Vec3 heart = floor.subtract(facing.scale(3.5)).add(0, 1.05 * growth, 0);
        band(pose, buffers, heart.add(0, -.16, 0), 2.05 * growth, .21, time * .045f, GOLD, alpha);
        for (int i = 0; i < 10; i++) {
            double angle = i * VfxGeometry.TAU / 10 + time * .012;
            Vec3 root = heart.add(VfxGeometry.polar(.33 * growth, angle, 0));
            Vec3 point = heart.add(VfxGeometry.polar((i % 2 == 0 ? 2.9 : 1.91) * growth, angle,
                (i % 2 == 0 ? 1.73 : 2.57) * growth));
            VfxGeometry.astralArmorPlate(pose, buffers, root, point, UP, .91 * growth, .42 * growth,
                i % 2 == 0 ? CRIMSON : GOLD, PALE_GOLD, alpha, false);
            if (i % 2 == 0 || ClientOptions.highVfx) ribbon(pose, buffers, f -> {
                double spin = (1 - f) * 2.4 + time * .06 + angle;
                Vec3 outside = floor.add(VfxGeometry.polar(8 * growth, spin, .22));
                return outside.lerp(heart, f).add(0, 1.36 * Math.sin(Math.PI * f), 0);
            }, UP, i % 2 == 0 ? GOLD : EMBER, .24, alpha);
        }
    }

    private static void emperorCrown(PoseStack pose, MultiBufferSource buffers, float time, double growth, float alpha) {
        band(pose, buffers, new Vec3(0, .12, 0), 6 * growth, .36, time * .031f, BLUE, alpha);
        band(pose, buffers, new Vec3(0, .22, 0), 4.75 * growth, .21, -time * .049f, GOLD, alpha);
        pose.pushPose();
        pose.translate(0, 2.65, 0);
        pose.scale((float) (growth * 3.8), (float) (growth * 4.9), (float) (growth * 3.8));
        crown(pose, buffers, Vec3.ZERO, time * 1.1f, time, alpha);
        pose.popPose();
    }

    private static void lotusPillars(PoseStack pose, MultiBufferSource buffers, Vec3 center, float time, double growth, float alpha) {
        band(pose, buffers, center.add(0, .13, 0), 8 * growth, .31, -time * .035f, EMERALD, alpha);
        for (int i = 0; i < 8; i++) {
            double angle = i * VfxGeometry.TAU / 8;
            Vec3 root = center.add(VfxGeometry.polar(7.7 * growth, angle, .08));
            Vec3 top = root.add(0, growth * (2.9 + .49 * Math.sin(time * .12 + angle)), 0);
            VfxGeometry.astralCrystal(pose, buffers, root, top, .27 * growth, 6, EMERALD, alpha, true);
            VfxGeometry.blossomFlower(pose, buffers, root.lerp(top, .77), UP, .76 * growth, EMERALD, PALE_GOLD, alpha);
            VfxGeometry.lightPillar(pose, buffers, root, top.add(0, .64, 0), .21, EMERALD, GOLD, alpha * .64f);
        }
    }

    private static void tyrantBarrier(PoseStack pose, MultiBufferSource buffers, float time, float alpha) {
        band(pose, buffers, new Vec3(0, .10, 0), 2.8, .22, time * .038f, GOLD, alpha);
        for (int ring = 0; ring < 2; ring++) {
            pose.pushPose();
            pose.translate(0, 1.08, 0);
            pose.mulPose(Axis.YP.rotationDegrees(time * (ring == 0 ? 4.6f : -3.1f)));
            pose.mulPose(Axis.ZP.rotationDegrees(ring == 0 ? 28 : -33));
            for (int panel = 0; panel < 6; panel++) {
                double angle = (panel + ring * .5) * VfxGeometry.TAU / 6;
                Vec3 outward = VfxGeometry.polar(1, angle, 0);
                Vec3 root = outward.scale(1.48).add(0, -.34, 0);
                Vec3 tip = outward.scale(1.54).add(0, .34, 0);
                VfxGeometry.armorPlate(pose, buffers, root, tip, outward, .29, .105,
                    ring == 0 ? 0xc48425 : 0x9b5020, PALE_GOLD, alpha);
            }
            band(pose, buffers, Vec3.ZERO, 1.54, .13, 0, GOLD, alpha);
            pose.popPose();
        }
    }

    private static void sonicRings(PoseStack pose, MultiBufferSource buffers, Vec3 floor, float elapsed, float time,
                                   double range, float alpha) {
        for (int i = 0; i < 5; i++) {
            float age = elapsed - i * 2.3f;
            if (age < 0) continue;
            double radius = .48 + (range - .48) * ramp(age, 0, 15);
            Vec3 center = floor.add(0, .15 + i * .16, 0);
            waveAt(pose, buffers, center, radius, GOLD, alpha);
            band(pose, buffers, center, radius, .20, time * .016f * (i % 2 == 0 ? 1 : -1), PALE_GOLD, alpha * .78f);
        }
    }

    private static void berserkHalo(PoseStack pose, MultiBufferSource buffers, Terrain terrain, Vec3 position,
                                    float time, double growth, float alpha) {
        moltenFissures(pose, buffers, terrain, position, 9.75 * growth, CRIMSON, GOLD, alpha * .63f);
        Vec3 floor = terrain.origin.subtract(position).add(0, .13, 0);
        band(pose, buffers, floor, 10 * growth, .3, time * .019f, CRIMSON, alpha);
        band(pose, buffers, floor.add(0, .31, 0), 8.9 * growth, .24, -time * .034f, GOLD, alpha);
    }

    private static void shatterWave(PoseStack pose, MultiBufferSource buffers, Vec3 floor, float time,
                                    double radius, float alpha, int count) {
        waveAt(pose, buffers, floor.add(0, .14, 0), radius, GOLD, alpha);
        waveAt(pose, buffers, floor.add(0, .27, 0), radius * .78, CRIMSON, alpha * .86f);
        for (int i = 0; i < count; i++) {
            pose.pushPose();
            pose.translate(floor.x, floor.y + .13 + .08 * (i % 3), floor.z);
            pose.mulPose(Axis.YP.rotationDegrees(time * .85f + i * 360f / count));
            pose.mulPose(Axis.XP.rotationDegrees(i % 2 == 0 ? 7 : -7));
            VfxGeometry.crescent(pose, buffers, radius * (i % 2 == 0 ? .98 : .86), .16, VfxGeometry.TAU * .86 / count, alpha);
            pose.popPose();
        }
    }

    private static void executionSpears(PoseStack pose, MultiBufferSource buffers, Vec3 floor, float time,
                                        double range, double elevation, float alpha) {
        band(pose, buffers, floor.add(0, .12, 0), range, .34, time * .038f, CRIMSON, alpha);
        band(pose, buffers, floor.add(0, .17, 0), range * .64, .22, -time * .044f, GOLD, alpha);
        for (int i = 0; i < 9; i++) {
            double angle = i * VfxGeometry.TAU / 9;
            Vec3 point = floor.add(VfxGeometry.polar(range * (i % 2 == 0 ? .82 : .57), angle, elevation * (8.4 + i % 3) + .13));
            Vec3 shaft = point.add(0, 4.1, 0);
            VfxGeometry.astralCrystal(pose, buffers, shaft, point, .19, 5, CRIMSON, alpha, true);
            VfxGeometry.lightPillar(pose, buffers, point, shaft.add(0, 1.35, 0), .26, EMBER, GOLD, alpha);
        }
    }

    private static void dragonWings(PoseStack pose, MultiBufferSource buffers, Vec3 facing, float time, double growth, float alpha) {
        Vec3 side = facing.cross(UP);
        Vec3 root = facing.scale(-.43).add(0, 1.55, 0);
        for (int sign : new int[] {-1, 1}) {
            for (int i = 0; i < 6; i++) {
                double feather = i / 5.0;
                double lift = (3.55 - feather * 2.6 + .26 * Mth.sin(time * .14f + i)) * growth;
                Vec3 tip = root.add(side.scale(sign * growth * (4.65 - 2.15 * feather)))
                    .subtract(facing.scale(growth * (1.55 + feather * .6))).add(0, lift, 0);
                ribbon(pose, buffers, f -> root.lerp(tip, f).add(0, Math.sin(Math.PI * f) * growth, 0),
                    side, i % 2 == 0 ? GOLD : EMBER, .34, alpha);
            }
        }
        Vec3 brow = new Vec3(0, 2.55, 0);
        band(pose, buffers, brow, 1.23 * growth, .17, time * .05f, GOLD, alpha);
        for (int i = 0; i < 7; i++) {
            double angle = i * VfxGeometry.TAU / 7 + time * .042;
            Vec3 base = brow.add(VfxGeometry.polar(1.02 * growth, angle, 0));
            Vec3 tip = brow.add(VfxGeometry.polar(1.39 * growth, angle, .98 * growth));
            VfxGeometry.astralCrystal(pose, buffers, base, tip, .12, 5, EMBER, alpha, true);
        }
    }

    private static void goldenWaterfall(PoseStack pose, MultiBufferSource buffers, float time, double growth, float alpha) {
        double radius = 4.7 * growth;
        band(pose, buffers, new Vec3(0, .10, 0), 7 * growth, .28, -time * .05f, PALE_GOLD, alpha);
        for (int i = 0; i < 8; i++) {
            double phase = i * VfxGeometry.TAU / 8 - time * .047;
            ribbon(pose, buffers, f -> VfxGeometry.polar(radius + growth * .81 * Math.sin(f * 5.7 + phase),
                phase + 1.6 * f, growth * (5.45 * (1 - f) + .12)), VfxGeometry.polar(1, phase, 0),
                i % 2 == 0 ? GOLD : PALE_GOLD, .39, alpha);
        }
    }

    private static void cataclysm(PoseStack pose, MultiBufferSource buffers, Vec3 floor, Vec3 facing, float time,
                                  double growth, float form, float pulse, double range) {
        for (int i = 0; i < 3; i++) {
            band(pose, buffers, floor.add(0, .12 + i * 1.62 * growth, 0), range * growth * (1 - i * .162),
                .48, time * (i % 2 == 0 ? .032f : -.026f), i == 1 ? GOLD : CRIMSON, form);
        }
        Vec3 point = floor.add(0, .32, 0);
        Vec3 haft = point.add(0, 16.4 * growth, 0);
        VfxGeometry.astralLoft(pose, buffers, 15, 7, f -> point.lerp(haft, f),
            f -> growth * (.11 + .52 * Math.sin(Math.PI * Math.min(1, f * 2.4))), .85, GOLD, form, true);
        VfxGeometry.lightPillar(pose, buffers, point, haft, .65 * growth, EMBER, PALE_GOLD, form * .84f);
        Vec3 dragon = floor.subtract(facing.scale(3.15)).add(0, 3.4, 0);
        pose.pushPose();
        pose.translate(dragon.x, dragon.y, dragon.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(facing.x, facing.z)));
        pose.scale(1.36f, 1.36f, 1.36f);
        DragonPhantomRenderer.render(pose, buffers, time, form, Math.max(.66f, pulse), (float) growth, false);
        pose.popPose();
    }

    private static void claw(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, Vec3 position,
                             Vec3 eye, ViewCast cast, Vec3 floor, float age, float time, boolean firstPerson,
                             float form, float impact) {
        Vec3 forward = cast.forward();
        if (form > 0) {
            AuraGround aura = AURA_GROUND.computeIfAbsent(player, unused -> new AuraGround());
            double ground = aura.height(player, position, Vec3.ZERO, 0) - position.y;
            dragonTitan(pose, buffers, new Vec3(0, ground, 0), forward, age, time, form);
        }
        if (age < CastPhase.END) renderTrail(pose, buffers, player, position, eye, cast, age, time, firstPerson);
        if (impact > 0) clawImpact(pose, buffers, terrain(player, cast), position, forward, floor, age, time, impact);
    }

    static void clawImpact(PoseStack pose, MultiBufferSource buffers, Terrain ground, Vec3 position,
                           Vec3 forward, Vec3 floor, float age, float time, float impact) {
        Vec3 side = forward.cross(UP).normalize();
        float elapsed = age - CastPhase.IMPACT.tick;
        for (int i = -1; i <= 1; i++) {
            float slashAge = elapsed - (i + 1) * 1.3f;
            float travel = Mth.clamp((slashAge + .8f) / 8, 0, 1);
            float growth = travel * travel * (3 - 2 * travel);
            if (growth <= 0) continue;
            Vec3 at = floor.add(side.scale(i * .82)).add(forward.scale(.40 + growth * 1.75))
                .add(0, 1.88 + 1.24 * growth + i * .58, 0);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(-forward.z, forward.x)));
            pose.mulPose(Axis.XP.rotationDegrees(61 + i * 9));
            pose.mulPose(Axis.ZP.rotationDegrees(5 + i * 8));
            double radius = 5.8 + growth * 1.76 + i * .19;
            double width = .42 + .16 * growth;
            VfxGeometry.crescent(pose, buffers, radius, width * impact, CLAW_SWEEP, impact * growth * .98f);
            float scar = SoulRingRenderer.window(slashAge, 3, 8, 13, 22);
            if (scar > 0) VfxGeometry.crescentScar(pose, buffers, radius, width, CLAW_SWEEP, scar * .82f);
            pose.popPose();
        }
        for (int bank : new int[]{-1, 1}) {
            float cut = SoulRingRenderer.window(elapsed, 1, 6, 13, 41);
            if (cut <= 0) continue;
            pose.pushPose();
            Vec3 origin = floor.add(forward.scale(1.1)).add(side.scale(.63 * bank)).add(0, 2.82, 0);
            pose.translate(origin.x, origin.y, origin.z);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(-forward.z, forward.x)));
            pose.mulPose(Axis.XP.rotationDegrees(56 * bank));
            pose.mulPose(Axis.ZP.rotationDegrees(32 * bank));
            VfxGeometry.crescent(pose, buffers, 5.18 + .68 * cut, .48 * cut, 1.74, impact * cut * .95f);
            VfxGeometry.crescentScar(pose, buffers, 5.18 + .68 * cut, .42, 1.74, impact * cut * .80f);
            pose.popPose();
        }
        float gust = SoulRingRenderer.window(elapsed, 0, 3, 9, 22);
        if (gust > 0) clawGusts(pose, buffers, ground, position, forward, side, elapsed, time, gust * impact);
        moltenFissures(pose, buffers, ground, position, 5.40 * ramp(elapsed, 0, 12), GOLD, EMBER, impact * .98f);
        for (int i = 0; i < 8; i++) {
            double angle = i * VfxGeometry.TAU / 8 + .17;
            float flame = (float) ramp(elapsed, i * .48f, 7 + i * .48f);
            if (flame <= 0) continue;
            Vec3 root = ground.point(2.8 + .72 * (i % 3), angle, .06).subtract(position);
            DoubleFunction<Vec3> pillar = f -> root.add(VfxGeometry.polar(
                .49 * f + .18 * Math.sin(Math.PI * f), angle + 4.8 * f + time * .12,
                (1.30 + .25 * Math.sin(angle * 3 + time * .14)) * f * flame));
            VfxGeometry.flowRibbon(pose, buffers, 18, pillar, UP,
                f -> (.065 + .15 * Math.sin(Math.PI * f)) * flame, f -> VfxGeometry.endFade(f, .26),
                4.8f, i % 2 == 0 ? GOLD : 0xef6427, impact * flame * .56f, true);
            VfxGeometry.flowRibbon(pose, buffers, 14, pillar, side,
                f -> .075 * (1 - f), f -> VfxGeometry.endFade(f, .26),
                3.7f, WHITE_HOT, impact * flame * .36f, true);
            VfxGeometry.runeBandRing(pose, buffers, root, 32, .49, .63, .022, 2, GOLD, impact * flame * .65f, true);
        }
    }

    static void dragonTitan(PoseStack pose, MultiBufferSource buffers, Vec3 ground, Vec3 forward,
                            float age, float time, float form) {
        double ascent = ramp(age, CastPhase.MANIFESTATION.tick, CastPhase.RELEASE.tick + 3);
        Vec3 at = ground.subtract(forward.scale(1.8)).add(0, Mth.lerp(ascent, 5.2, 6.8), 0);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(forward.x, forward.z)));
        pose.mulPose(Axis.XP.rotationDegrees(14));
        float roar = SoulRingRenderer.window(age, CastPhase.MANIFESTATION.tick, CastPhase.RELEASE.tick + 3,
            CastPhase.IMPACT.tick + 8, CastPhase.RECOVERY.tick + 4);
        float roarTravel = Mth.clamp((age - CastPhase.MANIFESTATION.tick)
            / (CastPhase.IMPACT.tick - CastPhase.MANIFESTATION.tick), 0, 1);
        float echoStart = CastPhase.RECOVERY.tick;
        float echoEnd = CastPhase.END + 19;
        if (age >= echoStart) {
            float echo = SoulRingRenderer.window(age, echoStart, echoStart + 7, CastPhase.END, echoEnd);
            roar = Math.max(roar, echo * .38f);
            roarTravel = Mth.clamp((age - echoStart) / (echoEnd - echoStart), 0, 1);
        }
        DragonPhantomRenderer.render(pose, buffers, time, form, roar, roarTravel, false);
        pose.popPose();
    }

    private static void clawGusts(PoseStack pose, MultiBufferSource buffers, Terrain terrain, Vec3 position,
                                  Vec3 forward, Vec3 side, float elapsed, float time, float alpha) {
        float spread = .52f + .48f * Mth.clamp(elapsed / 13, 0, 1);
        var glow = VfxGeometry.hot(buffers);
        for (int sign = -1; sign <= 1; sign += 2) {
            int bank = sign;
            DoubleFunction<Vec3> gust = f -> {
                Vec3 at = terrain.origin.add(forward.scale(spread * (3.9 * f - 1.1 * f * f)))
                    .add(side.scale(bank * (.18 + spread * (3.1 * f - .33 * f * f))));
                return terrain.point(at, .16 + .16 * Math.sin(Math.PI * f)).subtract(position);
            };
            int steps = ClientOptions.highVfx ? 22 : 14;
            VfxGeometry.flowRibbon(pose, buffers, steps, gust, UP,
                f -> .081 + .32 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .21), 3.1f, GOLD, alpha, true);
            VfxGeometry.wire(pose, glow, steps, gust, f -> .036 * VfxGeometry.endFade(f, .25),
                WHITE_HOT, alpha * .83f);
        }
        Vec3 base = terrain.point(0, 0, .18).subtract(position);
        for (int i = 0; i < 4; i++) {
            double phase = time * .32 + i * VfxGeometry.TAU / 4;
            DoubleFunction<Vec3> cyclone = f -> base.add(VfxGeometry.polar(
                spread * (2.83 - 1.62 * f + .26 * Math.sin(8 * f + phase)),
                phase + 11 * f, spread * (4.8 * f + .27 * Math.sin(8 * f))));
            VfxGeometry.flowRibbon(pose, buffers, 30, cyclone, UP,
                f -> .14 + .56 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .24),
                4.9f, i % 2 == 0 ? GOLD : EMBER, alpha * .89f, true);
        }
        int shards = ClientOptions.highVfx ? 23 : 12;
        for (int i = 0; i < shards; i++) {
            double angle = i * 2.39996;
            double distance = spread * (.87 + .37 * (i % 9));
            Vec3 at = base.add(VfxGeometry.polar(distance, angle, .34 + spread * (.25 + .66 * (i % 6))));
            Vec3 edge = VfxGeometry.polar(.17 + .11 * (i % 4), angle, .30 + .14 * (i % 3));
            int color = switch (i % 4) {
                case 0 -> 0xa77dff;
                case 1 -> 0x7ee8ff;
                case 2 -> 0xff7e44;
                default -> WHITE_HOT;
            };
            VfxGeometry.astralCrystal(pose, buffers, at.subtract(edge.scale(.48)), at.add(edge),
                .09 + .035 * (i % 3), 4, color, alpha * .82f, true);
        }
    }

    static void thunderSky(PoseStack pose, MultiBufferSource buffers, Vec3 floor,
                                   float age, float time, float alpha) {
        Vec3 sky = floor.add(0, ARRAY_HEIGHT, 0);
        double scale = Mth.lerp(ramp(age, CastPhase.MANIFESTATION.tick, CastPhase.RELEASE.tick + 4), .62, 1);
        double rotation = time * .38 * Mth.DEG_TO_RAD;
        compass(pose, buffers, (r, a, h) -> sky.add(VfxGeometry.polar(r, a + rotation, h)),
            THUNDER_RADIUS * scale, 36, STORM, VIOLET, LAVENDER, PALE_GOLD, alpha);
        for (int i = 0; i < 3; i++) {
            int tier = i;
            double radius = (THUNDER_RADIUS - tier * 2.8) * scale;
            double spin = rotation * (tier % 2 == 0 ? 1.7 : -2.8);
            Vec3 center = sky.add(0, tier * -.39, 0);
            int glyphs = ClientOptions.highVfx ? 88 : 64;
            VfxGeometry.runeBandRing(pose, buffers, (r, a, h) -> center.add(VfxGeometry.polar(r, a + spin, h)),
                glyphs, radius * .87, radius, .085, 6 - tier, tier == 1 ? 0xc166ff : PALE_GOLD, alpha, true);
            for (int j = 0; j < 9 - tier; j++) {
                double a = spin + j * VfxGeometry.TAU / (9 - tier);
                Vec3 jewel = center.add(VfxGeometry.polar(radius * 1.04, a, .22 * Math.sin(a * 3 + rotation)));
                VfxGeometry.astralCrystal(pose, buffers, jewel, jewel.add(VfxGeometry.polar(.38, a, -.43)),
                    .13 + .034 * (j % 3), 4, j % 2 == 0 ? PALE_GOLD : VIOLET, alpha * .83f, true);
            }
        }
        int clouds = 16;
        for (int i = 0; i < clouds; i++) {
            int layer = i % 3;
            double phase = -rotation * (1.8 + layer * .55) + i * VfxGeometry.TAU / clouds;
            int steps = ClientOptions.highVfx ? 32 : 22;
            DoubleFunction<Vec3> cloud = f -> sky.add(VfxGeometry.polar(
                (9.1 + .79 * layer + 1.24 * Math.sin(Math.PI * f) - 1.72 * f) * scale, phase + f * 1.8,
                .75 + .66 * layer + 1.22 * Math.sin(Math.PI * f + .35) + .49 * Math.sin(11 * f + phase)));
            VfxGeometry.flowRibbon(pose, buffers, steps, cloud, new Vec3(Math.cos(phase), 1, Math.sin(phase)),
                f -> .45 + .70 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .21),
                3.3f + layer, layer == 2 ? 0x211143 : 0x311c62, alpha * .48f, false);
            VfxGeometry.flowRibbon(pose, buffers, steps, f -> cloud.apply(f).add(0, -.26, 0), UP,
                f -> .18 + .41 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .26),
                4.5f, VIOLET, alpha * .24f, true);
        }
        for (int i = 0; i < 8; i++) {
            double angle = rotation + i * VfxGeometry.TAU / 8;
            Vec3 rim = sky.add(VfxGeometry.polar(THUNDER_RADIUS * scale, angle, .18));
            Vec3 hub = sky.add(VfxGeometry.polar(THUNDER_RADIUS * .23 * scale, angle + .39, -.20));
            Vec3 neighbor = sky.add(VfxGeometry.polar(THUNDER_RADIUS * .88 * scale,
                angle + VfxGeometry.TAU / 8, .16));
            heldBolt(pose, buffers, rim, hub, time, 97 * i + 11, alpha * .66f, 1.05, i % 2 == 0);
            heldBolt(pose, buffers, rim, neighbor, time, 67 * i + 39, alpha * .47f, .79, false);
        }
    }

    static void thunderPrison(PoseStack pose, MultiBufferSource buffers, Terrain terrain,
                                      Vec3 position, Vec3 floor, float age, float time, float alpha) {
        Vec3 sky = floor.add(0, ARRAY_HEIGHT, 0);
        Vec3 target = terrain.point(0, 0, .08).subtract(position);
        int steps = ClientOptions.highVfx ? 36 : 24;
        DoubleFunction<Vec3> axis = f -> sky.lerp(target, f)
            .add(.16 * Math.sin(f * 11 - time * .32) * Math.sin(Math.PI * f), 0,
                .16 * Math.sin(f * 13 + time * .22) * Math.sin(Math.PI * f));
        float elapsed = age - CastPhase.IMPACT.tick;
        float primary = SoulRingRenderer.window(elapsed, -1, 1, 9, 23);
        if (primary > 0) VfxGeometry.multiShellBeam(pose, buffers, steps, axis, 2.0, .43, .145,
            0xd22cff, 0xb777ff, 0xf8f5ff, alpha * primary);
        int bolts = ClientOptions.highVfx ? 14 : 12;
        for (int i = 0; i < bolts; i++) {
            double angle = i * VfxGeometry.TAU / bolts + .17;
            Vec3 top = sky.add(VfxGeometry.polar(3.35 + .75 * (i % 3), angle + .31, -.25));
            Vec3 end = terrain.point(2.85 + .52 * (i % 3), angle, .09).subtract(position);
            float delay = .48f * (i % 5);
            float strike = SoulRingRenderer.window(elapsed, -.7f + delay, 1.8f + delay, 9, 23);
            if (strike > 0) {
                heldBolt(pose, buffers, top, end, time, 251 + 73 * i, alpha * strike, 1.75, true);
                int seed = i;
                DoubleFunction<Vec3> flash = f -> top.lerp(end, f).add(VfxGeometry.polar(
                    .31 * Math.sin(Math.PI * f), angle + 29 * f + seed, 0));
                VfxGeometry.flowRibbon(pose, buffers, 24, flash, VfxGeometry.polar(1, angle, 0),
                    f -> .13 + .26 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .17),
                    5.3f, i % 2 == 0 ? VIOLET : PALE_GOLD, alpha * strike * .73f, true);
            }
        }
        VfxGeometry.smoothRimStrip(pose, buffers, steps, axis, f -> .46 + .38 * Math.sin(Math.PI * f),
            f -> .55 + .45 * Math.sin(Math.PI * f), 0x8263ff, alpha * .74f);
        for (int i = 0; i < 3; i++) {
            double phase = i * VfxGeometry.TAU / 3 - time * .40;
            DoubleFunction<Vec3> lightning = f -> axis.apply(f).add(VfxGeometry.polar(
                .34 + .72 * Math.sin(Math.PI * f) + .085 * Math.sin(61 * f + phase),
                phase + f * VfxGeometry.TAU * 2.65 + .10 * Math.sin(71 * f), 0));
            VfxGeometry.radiantPath(pose, buffers, steps, lightning,
                f -> .075 * (.35 + .65 * VfxGeometry.endFade(f, .18)), LAVENDER, PALE_GOLD, VIOLET, alpha * .85f);
            VfxGeometry.mistWaveRibbon(pose, VfxGeometry.hot(buffers), steps, lightning,
                f -> .087 + .22 * Math.sin(Math.PI * f), .85, 0xce8dff, 0xdd32f8, alpha * .41f);
        }
        for (int bank : new int[]{-1, 1}) {
            double phase = time * .30 + bank * .83;
            DoubleFunction<Vec3> whip = f -> sky.lerp(target, f)
                .add(VfxGeometry.polar(2.5 * Math.sin(Math.PI * f) * Math.sin(2 * Math.PI * f + phase),
                    phase + bank * f * 2.8, .39 * Math.sin(4 * Math.PI * f)));
            VfxGeometry.radiantPath(pose, buffers, steps, whip,
                f -> .065 * (.22 + .78 * VfxGeometry.endFade(f, .19)), LAVENDER, bank > 0 ? PALE_GOLD : VIOLET,
                VIOLET, alpha * .73f);
            VfxGeometry.flowRibbon(pose, buffers, steps, whip, UP,
                f -> .12 + .39 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .22),
                6f, bank > 0 ? PALE_GOLD : VIOLET, alpha * .69f, true);
        }
        prisonCage(pose, buffers, terrain, position, floor, time, alpha * (.48f + .52f * primary));

        double reach = ramp(age, CastPhase.IMPACT.tick - 1, CastPhase.IMPACT.tick + 7);
        moltenFissures(pose, buffers, terrain, position, .34 + 4.77 * reach, VIOLET, 0xe528bc, alpha);
        compass(pose, buffers, (r, a, h) -> terrain.point(r, a + Math.PI / 8, h).subtract(position),
            .70 + 4.40 * reach, 24, STORM, VIOLET, LAVENDER, 0xbd9a64, alpha * .63f);
        for (int i = 0; i < 2; i++) {
            float waveAge = elapsed - i * 3.5f;
            float ripple = SoulRingRenderer.window(waveAge, 0, 2, 5, 18);
            if (ripple <= 0) continue;
            double drift = Mth.clamp(waveAge / 18, 0, 1);
            double radius = 1.04 + (5.18 - .53 * i) * (1 - (1 - drift) * (1 - drift));
            groundPulse(pose, buffers, terrain, position, radius, .086, 8, VIOLET,
                i == 0 ? PALE_GOLD : LAVENDER, alpha * ripple);
        }
    }

    private static void prisonCage(PoseStack pose, MultiBufferSource buffers, Terrain terrain,
                                   Vec3 position, Vec3 floor, float time, float alpha) {
        for (int i = 0; i < 4; i++) {
            double angle = Math.PI / 4 + i * Math.PI / 2;
            Vec3 corner = floor.add(VfxGeometry.polar(PRISON_RADIUS, angle, 0));
            Vec3 next = floor.add(VfxGeometry.polar(PRISON_RADIUS, angle + Math.PI / 2, 0));
            Vec3 outward = VfxGeometry.polar(1, angle + Math.PI / 4, 0);
            Vec3 bottom = terrain.point(PRISON_RADIUS, angle, .083).subtract(position);
            Vec3 nextBottom = terrain.point(PRISON_RADIUS, angle + Math.PI / 2, .10).subtract(position);
            heldBolt(pose, buffers, bottom, nextBottom, time, i * 101 + 4, alpha * .75f, .82, true);
            Vec3 lower = corner.add(0, PRISON_RAIL_SPACING, 0);
            Vec3 upper = corner.add(0, 2 * PRISON_RAIL_SPACING, 0);
            Vec3 top = corner.add(0, ARRAY_HEIGHT - .24, 0);
            int seed = i * 79 + 17;
            VfxGeometry.runeCylinder(pose, buffers, bottom, top, 24, .16, 3, VIOLET, alpha * .32f, true);
            heldBolt(pose, buffers, top, upper, time, seed, alpha * .84f, .62, true);
            heldBolt(pose, buffers, upper, lower, time, seed + 19, alpha * .84f, .62, false);
            heldBolt(pose, buffers, lower, bottom, time, seed + 38, alpha * .84f, .62, false);

            for (int level = 1; level <= 2; level++) {
                double height = level * PRISON_RAIL_SPACING;
                double lift = .28 + .055 * Math.sin(time * .073 + i + level);
                DoubleFunction<Vec3> rail = f -> corner.lerp(next, f)
                    .add(outward.scale(.95 * (1 - Math.abs(2 * f - 1))))
                    .add(0, height + lift * Math.sin(Math.PI * f), 0);
                VfxGeometry.radiantPath(pose, buffers, 16, rail, f -> .046 + .022 * Math.sin(Math.PI * f),
                    LAVENDER, PALE_GOLD, VIOLET, alpha * .83f);
                for (int strand = 0; strand < 2; strand++) {
                    double phase = strand * Math.PI + time * .27;
                    DoubleFunction<Vec3> braid = f -> rail.apply(f).add(outward.scale(.16 * Math.cos(phase + f * 31)))
                        .add(0, .21 * Math.sin(phase + f * 31), 0);
                    VfxGeometry.flowRibbon(pose, buffers, 22, braid, outward,
                        f -> .12, f -> .48 + .52 * Math.sin(Math.PI * f), 3.4f,
                        strand == 0 ? VIOLET : PALE_GOLD, alpha * .73f, true);
                }
                for (int link = 0; link < 5; link++) {
                    double at = (link + .5) / 5;
                    double phase = time * .38 + link * .46 + i + level;
                    DoubleFunction<Vec3> loop = f -> rail.apply(at + .067 * Math.cos(f * VfxGeometry.TAU))
                        .add(outward.scale(.12 * Math.sin(f * VfxGeometry.TAU) * Math.cos(phase)))
                        .add(0, .24 * Math.sin(f * VfxGeometry.TAU), 0);
                    VfxGeometry.wire(pose, VfxGeometry.hot(buffers), 10, loop, f -> .018,
                        link % 2 == 0 ? PALE_GOLD : LAVENDER, alpha * .70f);
                }
                double at = .45 + .16 * Math.sin(time * .21 + seed);
                Vec3 branch = rail.apply(at);
                heldBolt(pose, buffers, branch, branch.add(outward.scale(-1.31)).add(0, .53 + .09 * level, 0),
                    time, seed + 67 * level, alpha * .66f, .81, false);
            }
        }
    }

    private static void spikeArray(PoseStack pose, MultiBufferSource buffers, Terrain terrain, Vec3 position,
                                   float age, float alpha) {
        double scale = Mth.lerp(ramp(age, CastPhase.RELEASE.tick - 4, CastPhase.IMPACT.tick + 1), .35, 1);
        double radius = 2.60 * scale;
        compass(pose, buffers, (r, a, h) -> terrain.point(r, a, h).subtract(position),
            radius, 24, NAVY, BLUE, CYAN, PALE_GOLD, alpha);
        glyphArray(pose, buffers, terrain, position, radius, age, BLUE, CYAN, alpha);
        float pillars = SoulRingRenderer.window(age, CastPhase.RELEASE.tick + 4, CastPhase.IMPACT.tick + 2,
            CastPhase.RECOVERY.tick, CastPhase.END);
        if (pillars <= 0) return;
        for (int i = 0; i < 8; i++) {
            double angle = i * VfxGeometry.TAU / 8;
            Vec3 node = terrain.point(radius * LOTUS_TIP, angle, .16).subtract(position);
            float pulse = .85f + .15f * Mth.sin(age * .22f + i * .65f);
            VfxGeometry.lightPillar(pose, buffers, node, node.add(0, 4.5 * pillars, 0), .28,
                BLUE, i % 2 == 0 ? PALE_GOLD : CYAN, .28f * alpha * pillars * pulse);
            VfxGeometry.diamond(pose, VfxGeometry.hot(buffers), node.add(0, .05, 0), .10, .16,
                i % 2 == 0 ? PALE_GOLD : CYAN, alpha * pillars * .74f);
        }
    }

    static void spikeImpact(PoseStack pose, MultiBufferSource buffers, Terrain terrain, Vec3 position,
                                    float age, float time, float alpha) {
        float elapsed = age - CastPhase.IMPACT.tick;
        float column = SoulRingRenderer.window(elapsed, 0, 5, CastPhase.RECOVERY.tick - CastPhase.IMPACT.tick,
            BlueSilverSpikeEntity.LIFETIME_TICKS);
        double growth = ramp(elapsed, 0, 8);
        blueSilverThicket(pose, buffers, terrain, position, 3.19, ClientOptions.highVfx ? 12 : 10, growth, time, alpha * .91f);
        int lances = ClientOptions.highVfx ? 10 : 8;
        for (int i = 0; i < lances; i++) {
            double angle = i * VfxGeometry.TAU / lances + .18;
            double emergence = ramp(elapsed, i % 4 * .65f, 8 + i % 4 * .65f);
            Vec3 root = terrain.point(1.28 + .61 * (i % 3), angle, .08).subtract(position);
            Vec3 direction = VfxGeometry.polar(.55 + .17 * (i % 3), angle, 1).normalize();
            BlueSilverSpikeRenderer.lance(pose, buffers, root, direction, emergence * (.62 + .17 * (i % 4)),
                .12 * emergence, time, angle, 3, false, alpha * (float) emergence * .59f);
        }
        if (column > 0) {
            Vec3 base = terrain.point(0, 0, .08).subtract(position);
            double rise = 1 - Math.pow(1 - Mth.clamp(elapsed / 10, 0, 1), 2);
            DoubleFunction<Vec3> axis = f -> base.add(.16 * f * f, .32 + (1.25 + 9.93 * rise) * f, -.08 * f * f);
            int steps = ClientOptions.highVfx ? 20 : 14;
            VfxGeometry.multiShellBeam(pose, buffers, steps, axis, .42, .15, .048,
                CYAN, PALE_GOLD, WHITE_HOT, alpha * column * .67f);
            BlueSilverSpikeRenderer.lance(pose, buffers, base, UP, 8.3 * rise, .24, time, .72, 3, true, alpha * column * .54f);
            for (int i = 0; i < 4; i++) {
                double phase = i * VfxGeometry.TAU / 4 - time * .37;
                int color = i % 2 == 0 ? BLUE : PALE_GOLD;
                DoubleFunction<Vec3> helix = f -> axis.apply(f).add(VfxGeometry.polar(
                    .29 + 1.12 * Math.pow(Math.sin(Math.PI * f), .82), phase + f * 17.7, 0));
                VfxGeometry.flowRibbon(pose, buffers, 40, helix, UP, f -> .04 + .13 * Math.sin(Math.PI * f),
                    f -> VfxGeometry.endFade(f, .19), 6.4f, color, alpha * column * .63f, true);
            }
        }
        for (int i = 0; i < 2; i++) {
            float waveAge = elapsed - 4 * i;
            float pulse = SoulRingRenderer.window(waveAge, 0, 2, 5, 17);
            if (pulse <= 0) continue;
            double drift = Mth.clamp(waveAge / 17, 0, 1);
            double radius = .82 + (4.35 - .67 * i) * (1 - (1 - drift) * (1 - drift));
            int rim = i == 0 ? CYAN : PALE_GOLD;
            groundPulse(pose, buffers, terrain, position, radius, .074, 0, BLUE, rim, alpha * pulse * .83f);
            VfxGeometry.flowStrip(pose, buffers, 48,
                f -> terrain.point(radius, f * VfxGeometry.TAU, .07).subtract(position),
                f -> terrain.point(radius * .70, f * VfxGeometry.TAU, pulse * (1.15 + .14 * Math.sin(f * 50))).subtract(position),
                f -> .71 + .28 * Math.sin(f * VfxGeometry.TAU * 3), 12, rim, alpha * pulse * .47f, true);
        }
    }

    private static void glyphArray(PoseStack pose, MultiBufferSource buffers, Terrain terrain, Vec3 position,
                                   double radius, float time, int color, int edge, float alpha) {
        int steps = ClientOptions.highVfx ? 72 : 48;
        for (int i = 0; i < 2; i++) {
            double spin = time * (i == 0 ? .016 : -.023);
            double r = radius * (i == 0 ? 1 : .70);
            VfxGeometry.runeBandRing(pose, buffers, (rr, angle, height) -> terrain
                .point(rr, angle + spin, height + .062).subtract(position),
                steps, r * .82, r, .043, i == 0 ? 5 : 4,
                i == 0 ? color : PALE_GOLD, alpha * (i == 0 ? 1 : .86f), true);
            VfxGeometry.radiantPath(pose, buffers, steps,
                f -> terrain.point(r, f * VfxGeometry.TAU, .088).subtract(position),
                f -> .028, WHITE_HOT, edge, color, alpha * .72f);
        }
    }

    static void entangleImpact(PoseStack pose, MultiBufferSource buffers, Terrain terrain, Vec3 position,
                               Vec3 floor, float age, float time, float impact) {
        anchorLotus(pose, buffers, floor, age, time, impact);
        double growth = ramp(age, CastPhase.IMPACT.tick - 1, CastPhase.IMPACT.tick + 6);
        blueSilverThicket(pose, buffers, terrain, position, 3.65, ClientOptions.highVfx ? 12 : 10, growth, time, impact);
        entangleDomain(pose, buffers, terrain, position, time, growth, impact);
    }

    private static void blueSilverThicket(PoseStack pose, MultiBufferSource buffers, Terrain terrain, Vec3 position,
                                          double radius, int count, double growth, float time, float alpha) {
        if (growth <= 0) return;
        for (int i = 0; i < count; i++) {
            double angle = i * VfxGeometry.TAU / count;
            double r = radius * (.76 + .15 * (i % 2));
            Vec3 base = terrain.point(r, angle, .043).subtract(position);
            double scale = growth * (.60 + .047 * Math.sin(i * 4.3));
            float strength = alpha * (float) growth * .76f;
            BlueSilverSpikeRenderer.tuft(pose, buffers, base, scale, angle, time, 4 + i % 3, strength);
            if (i % 2 == 0) BlueSilverSpikeRenderer.floweringRunner(pose, buffers, base, scale * .88, time, angle, strength * .86f);
        }
    }

    private static void entangleDomain(PoseStack pose, MultiBufferSource buffers, Terrain terrain, Vec3 position,
                                       float time, double growth, float alpha) {
        glyphArray(pose, buffers, terrain, position, 3.65, time, BLUE, CYAN, alpha);
        for (int i = 0; i < 6; i++) {
            double node = i * VfxGeometry.TAU / 6;
            Vec3 base = terrain.point(3.26, node, .06).subtract(position);
            DoubleFunction<Vec3> stalk = f -> base.add(VfxGeometry.polar(
                growth * (.15 + .72 * Math.sin(Math.PI * f)), node + f * 7.3,
                growth * (1.15 + .23 * Math.sin(node + time * .058)) * f));
            StatusEffectRenderer.vine(pose, buffers, stalk, 14, .031 * growth, alpha * .48f, 3, i % 3 == 0);
        }
    }

    private static void moltenFissures(PoseStack pose, MultiBufferSource buffers, Terrain terrain, Vec3 position,
                                       double radius, int color, int rim, float alpha) {
        int cracks = ClientOptions.highVfx ? 12 : 8;
        for (int i = 0; i < cracks; i++) {
            double angle = i * VfxGeometry.TAU / cracks;
            double length = radius * (.72 + .28 * Math.abs(Math.sin(i * 3.21 + .9)));
            DoubleFunction<Vec3> fracture = f -> terrain.point(.24 + length * f,
                angle + .14 * Math.sin(f * 30 + angle) * Math.sin(Math.PI * f), .094).subtract(position);
            VfxGeometry.flowRibbon(pose, buffers, 19, fracture, VfxGeometry.polar(1, angle + Math.PI / 2, 0),
                f -> .045 + .17 * (1 - f), f -> VfxGeometry.endFade(f, .20), 3.1f, rim, alpha, true);
            VfxGeometry.radiantPath(pose, buffers, 19, fracture, f -> .041 * (1 - .90 * f),
                WHITE_HOT, color, rim, alpha * .83f);
            if (i % 2 == 0) {
                Vec3 fork = fracture.apply(.48);
                Vec3 tip = terrain.point(length * .93, angle + .22, .094).subtract(position);
                VfxGeometry.flowRibbon(pose, buffers, 9, f -> terrain.point(fork.add(position).lerp(tip.add(position), f)
                        .add(VfxGeometry.polar(.11 * Math.sin(f * 18), angle, 0)), .092).subtract(position),
                    VfxGeometry.polar(1, angle + Math.PI / 2, 0),
                    f -> .094 * (1 - f), f -> 1 - f, 1.7f, color, alpha * .81f, true);
            }
        }
    }

    private static void groundPulse(PoseStack pose, MultiBufferSource buffers, Terrain terrain, Vec3 position,
                                    double radius, double width, int lobes, int color, int edge, float alpha) {
        int steps = ClientOptions.highVfx ? 64 : 48;
        DoubleFunction<Vec3> path = a -> terrain.point(radius * (1 - .06 * (1 - Math.cos(a * lobes))), a, .10)
            .subtract(position);
        VfxGeometry.bevelRing(pose, VfxGeometry.solid(buffers), steps, path, width, .023, color, alpha * .56f);
        VfxGeometry.radiantPath(pose, buffers, steps, f -> path.apply(f * VfxGeometry.TAU).add(0, .028, 0),
            f -> width * .66, VfxGeometry.mix(edge, 0xfffcf2, .58), edge, color, alpha * .80f);
        VfxGeometry.runeBandRing(pose, buffers, (r, a, h) -> terrain
            .point(r * (1 - .06 * (1 - Math.cos(a * lobes))), a, .108 + h).subtract(position),
            steps, radius * .88, radius, .024, 5, edge, alpha * .73f, true);
    }

    @FunctionalInterface
    private interface ArrayPlane {
        Vec3 point(double radius, double angle, double height);
    }

    private static void compass(PoseStack pose, MultiBufferSource buffers, ArrayPlane plane, double radius, int ticks,
                                int shadow, int enamel, int highlight, int metal, float alpha) {
        var dark = VfxGeometry.solid(buffers);
        var light = VfxGeometry.hot(buffers);
        int steps = ClientOptions.highVfx ? 72 : 48;
        for (double ring : new double[]{.23, .62, .89, 1}) {
            DoubleFunction<Vec3> rail = a -> plane.point(radius * ring, a, .105);
            VfxGeometry.bevelRing(pose, dark, steps, rail, .065, .033, ring == .89 ? metal : shadow, alpha * .82f);
            int railColor = ring == .89 ? metal : highlight;
            VfxGeometry.radiantPath(pose, buffers, steps, f -> rail.apply(f * VfxGeometry.TAU).add(0, .035, 0),
                f -> ring == .89 || ring == 1 ? .047 : .033,
                VfxGeometry.mix(railColor, 0xfff7ec, .58), railColor, enamel, alpha * .89f);
        }
        for (int i = 0; i < ticks; i++) {
            double angle = i * VfxGeometry.TAU / ticks;
            boolean cardinal = i % (ticks / 4) == 0;
            double length = cardinal ? .096 : (i % 3 == 0 ? .060 : .028);
            Vec3 inner = plane.point(radius * (.986 - length), angle, .139);
            Vec3 outer = plane.point(radius * .986, angle, .139);
            VfxGeometry.link(pose, light, inner, outer, cardinal ? .026 : .013,
                cardinal || i % 3 == 0 ? metal : highlight, alpha * (cardinal ? .82f : .54f));
        }

        for (int i = 0; i < 8; i++) {
            double angle = i * VfxGeometry.TAU / 8;
            for (int sign : new int[]{-1, 1}) {
                DoubleFunction<Vec3> petal = f -> plane.point(radius * (.25 + (LOTUS_TIP - .25) * f), angle +
                    sign * .255 * Math.pow(Math.sin(Math.PI * f), .86) * (1.19 - .37 * f), .134);
                VfxGeometry.wire(pose, dark, 15, petal, f -> .062 - .026 * f, enamel, alpha * .87f);
                VfxGeometry.radiantPath(pose, buffers, 13, f -> petal.apply(f).add(0, .031, 0),
                    f -> .039 - .017 * f, highlight, metal, enamel, alpha * .84f);
                DoubleFunction<Vec3> curl = f -> plane.point(radius * (.272 + .216 * Math.sin(f * 2.15)),
                    angle + sign * (.058 + .126 * Math.sin(Math.PI * f) - .020 * f), .137);
                VfxGeometry.wire(pose, light, 9, curl, f -> .026 - .012 * f, metal, alpha * .77f);
            }
            VfxGeometry.armorPlate(pose, buffers, plane.point(radius * .827, angle, .145),
                plane.point(radius * .892, angle, .149), UP, radius * .015, .037, enamel, metal, alpha);
        }
    }

    private static void trajectory(PoseStack pose, MultiBufferSource buffers, Vec3 start, Vec3 end, Vec3 side,
                                   float age, float alpha) {
        double progress = Mth.clamp((age - CastPhase.RELEASE.tick)
            / (CastPhase.IMPACT.tick - CastPhase.RELEASE.tick), .045, 1);
        DoubleFunction<Vec3> path = f -> {
            double t = f * progress;
            return start.lerp(end, t).add(side.scale(.74).add(0, -.29, 0).scale(Math.sin(Math.PI * t)));
        };
        VfxGeometry.multiShellBeam(pose, buffers, 18, path,
            .16, .042, .013, BLUE, CYAN, 0xaef4ff, alpha);
        VfxGeometry.flowRibbon(pose, buffers, 22, path, UP, f -> .08 + .13 * Math.sin(Math.PI * f),
            f -> VfxGeometry.endFade(f, .19), 3.7f, CYAN, alpha, true);
    }

    private static void vineBeam(PoseStack pose, MultiBufferSource buffers, Vec3 start, Vec3 end, Vec3 side,
                                 float age, float time, float alpha, boolean firstPerson) {
        double progress = Mth.clamp((age - CastPhase.RELEASE.tick)
            / (CastPhase.IMPACT.tick - CastPhase.RELEASE.tick), .033, 1);
        double travel = progress * progress * (3 - 2 * progress);
        Vec3 axis = end.subtract(start).normalize();
        if (axis.lengthSqr() < .001) return;
        Vec3 across = side.subtract(axis.scale(side.dot(axis))).normalize();
        if (across.lengthSqr() < .001) across = axis.cross(Math.abs(axis.y) > .9 ? new Vec3(1, 0, 0) : UP).normalize();
        Vec3 coilSide = across;
        Vec3 coilUp = axis.cross(coilSide);
        int steps = ClientOptions.highVfx ? 42 : 28;
        for (int i = 0; i < 4; i++) {
            boolean sapphire = i % 2 == 0;
            int color = sapphire ? BLUE : PALE_GOLD;
            double phase = i * Math.PI / 2 - time * .32;
            DoubleFunction<Vec3> path = f -> {
                double t = f * travel;
                double arc = Math.sin(Math.PI * t);
                double a = phase + t * VfxGeometry.TAU * 2.85;
                double radius = (.61 + .23 * t) * arc;
                return start.lerp(end, t).add(side.scale(arc * (firstPerson ? .68 : .19))).add(0, .43 * arc, 0)
                    .add(coilSide.scale(radius * Math.cos(a))).add(coilUp.scale(radius * Math.sin(a)));
            };
            double stemWidth = i < 2 ? .095 : .044;
            StatusEffectRenderer.vine(pose, buffers, path, steps, stemWidth, alpha * (i < 2 ? .94f : .79f),
                ClientOptions.highVfx ? 8 : 6, (i & 1) == 1);
            VfxGeometry.flowRibbon(pose, buffers, steps, path, coilUp,
                f -> .040 + stemWidth * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .21),
                5.4f + i * .49f, color, alpha * .53f, true);
        }
    }


    private static void anchorLotus(PoseStack pose, MultiBufferSource buffers, Vec3 floor, float age, float time,
                                    float alpha) {
        double bloom = ramp(age, CastPhase.IMPACT.tick - 1, CastPhase.IMPACT.tick + 7);
        if (bloom <= 0) return;
        Vec3 base = floor.add(0, .065, 0);
        VfxGeometry.runeBandRing(pose, buffers, base, 48, .78, 1.19, .046, 4, PALE_GOLD, alpha * .80f, true);
        for (int i = 0; i < 12; i++) {
            boolean outer = (i & 1) == 0;
            double angle = i * VfxGeometry.TAU / 12 + time * .013;
            double height = (outer ? 1.53 : 2.10) * bloom;
            DoubleFunction<Vec3> petal = f -> base.add(VfxGeometry.polar(
                .16 + bloom * f * (outer ? 1.44 : .93), angle + .26 * f * f + .08 * Math.sin(time * .12 + f * 3) * f,
                height * (.60 * f + .40 * f * f)));
            VfxGeometry.grassBlade(pose, buffers, ClientOptions.highVfx ? 12 : 8, petal,
                f -> (.29 + .32 * f) * bloom, -.55, 0x164a64,
                outer ? 0x2d84dd : 0x3b67bd, CYAN, PALE_GOLD, alpha * .84f);
        }
        for (int i = 0; i < 6; i++) {
            double phase = i * VfxGeometry.TAU / 6 + time * .026;
            Vec3 root = base.add(VfxGeometry.polar(.94, phase, .015));
            BlueSilverSpikeRenderer.tuft(pose, buffers, root, bloom * .72, phase + .84, time, 4, alpha * .78f);
        }
        VfxGeometry.blossomFlower(pose, buffers, base.add(0, .18, 0), UP,
            bloom * .64, 0x4ba8ff, PALE_GOLD, alpha);
    }

    private static void palmArc(PoseStack pose, MultiBufferSource buffers, Vec3 gate, Vec3 focus, Vec3 sky, Vec3 side,
                                float age, float time, float alpha) {
        double progress = Mth.clamp((age - CastPhase.RELEASE.tick)
            / (CastPhase.IMPACT.tick - CastPhase.RELEASE.tick), .06, 1);
        double travel = progress * progress * (3 - 2 * progress);
        DoubleFunction<Vec3> arc = f -> {
            double t = f * travel;
            double bow = Math.sin(t * Math.PI);
            return gate.lerp(focus, t).add(side.scale(2.52 * Math.sin(VfxGeometry.TAU * t)))
                .add(0, bow * (1.15 + 1.40 * t) - .74 * Math.sin(VfxGeometry.TAU * t), 0);
        };
        int steps = ClientOptions.highVfx ? 48 : 32;
        VfxGeometry.multiShellBeam(pose, buffers, steps, arc, .36, .093, .037, VIOLET, PALE_GOLD, WHITE_HOT, alpha);
        for (int i = 0; i < 2; i++) {
            double phase = i * Math.PI - time * .43;
            DoubleFunction<Vec3> plasma = f -> {
                double envelope = Math.sin(Math.PI * f * travel);
                double angle = phase + f * travel * 39;
                return arc.apply(f).add(side.scale(.36 * envelope * Math.cos(angle)))
                    .add(0, .42 * envelope * Math.sin(angle), 0);
            };
            VfxGeometry.flowRibbon(pose, buffers, steps, plasma, UP, f -> .12 + .31 * Math.sin(Math.PI * f),
                f -> VfxGeometry.endFade(f, .19), 6.2f, i == 0 ? 0x6b65ff : 0xd82dff, alpha * .94f, true);
            VfxGeometry.radiantPath(pose, buffers, steps, plasma, f -> .037 * VfxGeometry.endFade(f, .18),
                WHITE_HOT, i == 0 ? LAVENDER : PALE_GOLD, VIOLET, alpha * .85f);
            for (int j = 1; j < 5; j++) {
                double f = .16 + j * .16;
                Vec3 fork = plasma.apply(f);
                Vec3 tip = arc.apply(f + .075).add(side.scale(Math.sin(j * 9 + phase) * .69 * travel))
                    .add(0, (.24 + .20 * i) * travel, 0);
                heldBolt(pose, buffers, fork, tip, time, 113 + 59 * j + 17 * i, alpha * .72f, .67, j % 2 == 0);
            }
        }
        float charge = SoulRingRenderer.window(age, CastPhase.RELEASE.tick + 3, CastPhase.IMPACT.tick - 1,
            CastPhase.IMPACT.tick + 1, CastPhase.IMPACT.tick + 6);
        if (charge > 0) {
            Vec3 fork = arc.apply(.84);
            heldBolt(pose, buffers, fork, fork.lerp(sky, charge), time, 199, alpha * charge * .81f, 1.36, true);
        }
    }

    static void heldBolt(PoseStack pose, MultiBufferSource buffers, Vec3 start, Vec3 end, float time, int salt,
                         float alpha, double width, boolean fork) {
        if (start.distanceToSqr(end) < .003) return;
        int hold = (int) (time / LIGHTNING_HOLD_TICKS);
        float phase = (time - hold * LIGHTNING_HOLD_TICKS) / LIGHTNING_HOLD_TICKS;
        float blend = Mth.clamp((phase - .72f) / .28f, 0, 1);
        blend *= blend * (3 - 2 * blend);
        lightning(pose, buffers, start, end, hold * 19 + salt, alpha * (1 - blend), width, fork);
        if (blend > 0) lightning(pose, buffers, start, end, (hold + 1) * 19 + salt, alpha * blend, width, fork);
    }

    private static void lightning(PoseStack pose, MultiBufferSource buffers, Vec3 start, Vec3 end, int seed,
                                  float alpha, double width, boolean fork) {
        lightning(pose, buffers, start, end, seed, alpha, width, fork, VIOLET, 0xaf90cc, LAVENDER);
    }

    private static void lightning(PoseStack pose, MultiBufferSource buffers, Vec3 start, Vec3 end, int seed,
                                  float alpha, double width, boolean fork, int outer, int middle, int inner) {
        if (alpha < .007f || start.distanceToSqr(end) < .003) return;
        int count = fork ? 12 : 7;
        DoubleFunction<Vec3> path = lightningPath(start, end, seed, count);
        VfxGeometry.multiShellBeam(pose, buffers, count, path, .203 * width, .056 * width, .022 * width,
            outer, middle, inner, alpha);
        if (fork) {
            Vec3 branch = path.apply(.50);
            Vec3 axis = end.subtract(start).normalize();
            Vec3 across = axis.cross(Math.abs(axis.y) > .9 ? new Vec3(1, 0, 0) : UP).normalize();
            Vec3 tip = path.apply(.76).add(across.scale(Math.sin(seed * .31) * .49 + .25));
            VfxGeometry.multiShellBeam(pose, buffers, 5, lightningPath(branch, tip, seed + 43, 5),
                .083 * width, .029 * width, .009 * width, outer, middle, inner, alpha * .61f);
        }
    }

    private static DoubleFunction<Vec3> lightningPath(Vec3 start, Vec3 end, int seed, int count) {
        Vec3 axis = end.subtract(start).normalize();
        Vec3 side = axis.cross(Math.abs(axis.y) > .9 ? new Vec3(1, 0, 0) : UP).normalize();
        Vec3 up = axis.cross(side);
        double spread = Math.min(.48, start.distanceTo(end) * .14);
        return f -> {
            double at = count * f;
            int segment = (int) at;
            double lateral = Mth.lerp(at - segment, Math.sin(seed * .85 + segment * 8.43),
                Math.sin(seed * .85 + (segment + 1) * 8.43));
            double rise = Mth.lerp(at - segment, Math.cos(seed * .73 + segment * 2.19),
                Math.cos(seed * .73 + (segment + 1) * 2.19));
            double envelope = spread * Math.sin(f * Math.PI);
            return start.lerp(end, f).add(side.scale(lateral * envelope)).add(up.scale(rise * envelope * .64));
        };
    }

    public static void crown(PoseStack pose, MultiBufferSource buffers, Vec3 center, float yaw, float time, float alpha) {
        pose.pushPose();
        pose.translate(center.x, center.y + .018 * Math.sin(time * .049), center.z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw + 7 * Mth.sin(time * .045f)));
        for (int i = 0; i < 2; i++) {
            double phase = i * Math.PI;
            DoubleFunction<Vec3> vine = f -> VfxGeometry.polar(.317 + .035 * Math.sin(f * 3 * VfxGeometry.TAU + phase),
                f * VfxGeometry.TAU, .068 + .043 * Math.cos(f * 3 * VfxGeometry.TAU + phase));
            StatusEffectRenderer.vine(pose, buffers, vine, 26, .026, alpha, 4, i == 1);
        }
        for (int i = 0; i < 9; i++) {
            double angle = i * VfxGeometry.TAU / 9;
            double height = .19 + .24 * Math.pow(.5 + .5 * Math.sin(angle), 3);
            DoubleFunction<Vec3> petal = f -> VfxGeometry.polar(.296 + .142 * Math.sin(2.55 * f),
                angle + .32 * f + .11 * f * Math.sin(time * .12 + angle), .08 + height * (1.30 * f - .30 * f * f * f));
            VfxGeometry.grassBlade(pose, buffers, 8, petal, f -> .064 + .049 * f, -.42,
                BlueSilverSpikeRenderer.ROOT, i % 2 == 0 ? BLUE : 0x3862bb, CYAN, PALE_GOLD, alpha);
            if (i % 2 == 0) VfxGeometry.blossomFlower(pose, buffers, petal.apply(.31), VfxGeometry.polar(1, angle, .45),
                .065 + .16 * height, 0x5daafa, PALE_GOLD, alpha);
        }
        pose.popPose();
    }

    public static void jinYu(PoseStack pose, MultiBufferSource buffers, Vec3 base, Vec3 forward, float time, float alpha) {
        Vec3 side = forward.cross(UP).normalize();
        if (side.lengthSqr() < .001) return;
        double motion = time * .105;
        DoubleFunction<Vec3> path = f -> {
            double wave = motion - f * 9.8;
            return base.add(side.scale((.35 - .17 * f) * Math.sin(wave) + .105 * Math.sin(wave * 1.78)))
                .add(forward.scale(-.97 + 1.68 * f + .089 * Math.cos(wave)))
                .add(0, .48 * f + .12 * Math.sin(wave + .56) + .067 * Math.cos(2.1 * wave), 0);
        };
        var light = VfxGeometry.hot(buffers);
        VfxGeometry.astralLoft(pose, buffers, 44, 12, path,
            f -> .008 + .119 * Math.pow(f, .83) + .046 * Math.sin(Math.PI * f), .74, 0x3cac86, alpha, false);
        DoubleFunction<Vec3> ridge = f -> path.apply(f).add(0, .013 + .099 * f + .038 * Math.sin(Math.PI * f), 0);
        VfxGeometry.flowStrip(pose, buffers, 36, ridge,
            f -> ridge.apply(f).add(0, (.059 + .036 * Math.sin(28 * f - motion)) * Math.sin(Math.PI * f), 0),
            f -> VfxGeometry.endFade(f, .20), 4.6f, 0x81e2a3, alpha * .75f, false);
        VfxGeometry.wire(pose, light, 33, ridge, f -> .007 + .013 * f, PALE_GOLD, alpha * .73f);

        Vec3 tail = path.apply(0);
        Vec3 tailward = tail.subtract(path.apply(.09)).normalize();
        Vec3 fanSide = tailward.cross(UP).normalize();
        Vec3 head = path.apply(1);
        Vec3 gaze = head.subtract(path.apply(.93)).normalize();
        Vec3 cheekSide = gaze.cross(UP).normalize();
        DoubleFunction<Vec3> muzzle = VfxGeometry.spline(head.subtract(gaze.scale(.078)), head.add(0, .051, 0),
            head.add(gaze.scale(.133)).add(0, .013, 0), head.add(gaze.scale(.31)));
        VfxGeometry.astralLoft(pose, buffers, 14, 12, muzzle,
            f -> .043 + .119 * Math.sin(Math.PI * f), .70, 0x56bd87, alpha, false);
        for (int sign : new int[]{-1, 1}) {
            Vec3 outward = cheekSide.scale(sign);
            Vec3 eye = head.add(outward.scale(.127)).add(gaze.scale(.121)).add(0, .054, 0);
            VfxGeometry.softOrb(pose, light, eye, outward.add(0, .24, 0), .043, PALE_GOLD, alpha);
            Vec3 antler = head.add(outward.scale(.082)).add(0, .075, 0);
            Vec3 fork = antler.subtract(gaze.scale(.10)).add(outward.scale(.056)).add(0, .174, 0);
            Vec3 tip = fork.subtract(gaze.scale(.19)).add(outward.scale(.079)).add(0, .143, 0);
            VfxGeometry.astralLoft(pose, buffers, 13, 8, VfxGeometry.spline(antler, antler.lerp(fork, .43)
                .add(gaze.scale(.035)), fork, fork.lerp(tip, .6).add(outward.scale(.052)), tip),
                f -> .002 + .038 * Math.pow(1 - f, .74), .82, 0x62dba3, alpha, false);
            VfxGeometry.astralLoft(pose, buffers, 8, 7, VfxGeometry.spline(fork,
                fork.add(outward.scale(.081)).add(0, .066, 0), fork.add(gaze.scale(.055)).add(outward.scale(.141)).add(0, .118, 0)),
                f -> .001 + .018 * (1 - f), .82, 0x7df1ae, alpha, false);
            Vec3 cheek = eye.add(0, -.038, 0);
            DoubleFunction<Vec3> whisker = VfxGeometry.spline(cheek.add(gaze.scale(.064)),
                cheek.add(outward.scale(.19)).add(gaze.scale(.09)),
                cheek.add(outward.scale(.29)).subtract(gaze.scale(.117)).add(0, -.088, 0),
                cheek.add(outward.scale(.39)).subtract(gaze.scale(.44)).add(0, .075 * Math.sin(motion), 0));
            VfxGeometry.wire(pose, light, 16, whisker, f -> .013 * (1 - .94 * f), PALE_GOLD, alpha * .80f);
            Vec3 fin = path.apply(.78).add(outward.scale(.08));
            DoubleFunction<Vec3> rib = f -> fin.add(outward.scale(.56 * f))
                .subtract(gaze.scale(.74 * f * f)).add(0, f * (.12 + .19 * Math.sin(motion - 5 * f)), 0);
            VfxGeometry.flowStrip(pose, buffers, 17,
                f -> rib.apply(f).subtract(gaze.scale(.26 * Math.sin(Math.PI * f))),
                f -> rib.apply(f).add(gaze.scale(.13 * Math.sin(Math.PI * f))),
                f -> VfxGeometry.endFade(f, .21), 3.1f, 0x72dbaa, alpha * .79f, false);
            VfxGeometry.flowRibbon(pose, buffers, 21, f -> path.apply(1 - f)
                .add(outward.scale(.31 + .28 * f * Math.sin(motion - 8 * f))).add(0, .23 * Math.sin(8 * f + motion), 0),
                UP, f -> .018 + .096 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .25),
                3.6f, sign > 0 ? 0x72ffad : PALE_GOLD, alpha * .57f, true);
        }
        for (int i = -2; i <= 2; i++) {
            double bank = i * .20;
            DoubleFunction<Vec3> fan = f -> tail.add(tailward.scale((.96 - .09 * Math.abs(bank) * 5) * f))
                .add(fanSide.scale(bank * Math.pow(f, .80))).add(0, f * .29 * Math.sin(motion - 6.2 * f + bank), 0);
            VfxGeometry.flowStrip(pose, buffers, 18,
                f -> fan.apply(f).subtract(fanSide.scale(.15 * Math.sin(Math.PI * f))),
                f -> fan.apply(f).add(fanSide.scale(.15 * Math.sin(Math.PI * f))),
                f -> VfxGeometry.endFade(f, .24), 3.4f, i % 2 == 0 ? 0x50cba0 : PALE_GOLD, alpha * .78f, false);
            VfxGeometry.wire(pose, light, 11, fan, f -> .011 * VfxGeometry.endFade(f, .26), 0xbdffe7, alpha * .55f);
        }
    }

    private static Terrain terrain(AbstractClientPlayer player, ViewCast cast) {
        Terrain cached = TERRAIN.get(player.getId());
        if (cached == null || cached.sequence != cast.sequence() || !cached.origin.equals(cast.ground())) {
            cached = new Terrain(player, cast);
            TERRAIN.put(player.getId(), cached);
        }
        return cached;
    }

    static final class Terrain {
        private final ToDoubleFunction<Vec3> surfaceHeight;
        final int sequence;
        final Vec3 origin;
        final Map<Long, Double> heights = new HashMap<>();

        Terrain(AbstractClientPlayer player, ViewCast cast) {
            this(cast.sequence(), cast.ground(), at -> surface(player, at).y);
        }

        Terrain(int sequence, Vec3 origin, ToDoubleFunction<Vec3> surfaceHeight) {
            this.surfaceHeight = surfaceHeight;
            this.sequence = sequence;
            this.origin = origin;
        }

        Vec3 point(double radius, double angle, double lift) {
            return point(origin.add(VfxGeometry.polar(radius, angle, 0)), lift);
        }

        Vec3 point(Vec3 at, double lift) {
            // Cache at quarter-block intervals so stepped and partial collision shapes retain their profile.
            long key = ((long) Mth.floor(at.x * 4) << 32) | (Mth.floor(at.z * 4) & 0xffffffffL);
            double height = heights.computeIfAbsent(key, unused -> surfaceHeight.applyAsDouble(at));
            return new Vec3(at.x, height + lift, at.z);
        }
    }

    static Vec3 surface(AbstractClientPlayer player, Vec3 position) {
        var hit = player.level().clip(new ClipContext(position.add(0, 1.2, 0), position.add(0, -5, 0),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : position;
    }

    private static double ramp(float age, float start, float end) {
        double f = Mth.clamp((age - start) / (end - start), 0, 1);
        return f * f * (3 - 2 * f);
    }

    private static Vec3 cameraVector(Vector3f v) {
        return new Vec3(v.x(), v.y(), v.z()).normalize();
    }

    private static void renderTrail(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, Vec3 position,
                                    Vec3 camera, ViewCast cast, float age, float time, boolean localFirstPerson) {
        Trail trail = TRAILS.get(player.getId());
        if (trail == null || trail.sequence != cast.sequence() || trail.poses.isEmpty()) return;
        Minecraft client = Minecraft.getInstance();
        if (regularGhost == null) {
            var models = client.getEntityModels();
            regularGhost = new PlayerModel<>(models.bakeLayer(ModelLayers.PLAYER), false);
            slimGhost = new PlayerModel<>(models.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
        var model = player.getModelName().equals("slim") ? slimGhost : regularGhost;
        float yaw = (float) Math.atan2(-cast.forward().x, cast.forward().z) * Mth.RAD_TO_DEG;
        Vec3[] wake = new Vec3[trail.poses.size() + 1];
        int knots = 0;
        float wakeAlpha = 0;
        for (Sample sample : trail.poses) {
            Vec3 offset = sample.position.subtract(position);
            float fade = Mth.clamp(1 - (age - sample.age) / (CastPhase.IMPACT.tick - CastPhase.RELEASE.tick), 0, 1);
            if (fade <= 0) continue;
            wake[knots++] = offset;
            wakeAlpha = Math.max(wakeAlpha, fade);
            dashAfterimageEffects(pose, buffers, cast.forward(), offset, surface(player, sample.position).subtract(position),
                sample.age, time, fade);
            if (localFirstPerson) continue;
            if (offset.distanceToSqr(camera) < 3.6 || offset.lengthSqr() < .48) continue;
            fade *= VfxGeometry.boundsFade(pose, offset.add(0, .93, 0), 1.16);
            if (fade < .015f) continue;
            pose.pushPose();
            pose.translate(offset.x, offset.y, offset.z);
            pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
            pose.mulPose(Axis.XP.rotationDegrees(-16));
            pose.scale(-.96f, -.96f, .96f);
            pose.translate(0, -1.501, 0);
            model.setupAnim(player, sample.age * .73f, .91f, sample.age, 0, 0);
            model.rightArm.xRot = -1.48f;
            model.rightSleeve.copyFrom(model.rightArm);
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(player.getSkinTextureLocation(), false)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, .78f, .42f, fade * .55f);
            pose.popPose();
        }
        if (knots == 0) return;
        Vec3 dashEnd = trail.last.position.subtract(position);
        if (wake[knots - 1].distanceToSqr(dashEnd) > .04) wake[knots++] = dashEnd;
        if (knots < 2) return;
        var track = VfxGeometry.spline(java.util.Arrays.copyOf(wake, knots));
        int steps = ClientOptions.highVfx ? 30 : 20;
        float glow = wakeAlpha * .89f;
        Vec3 side = cast.forward().cross(UP).normalize();
        var light = VfxGeometry.hot(buffers);
        for (int sign = -1; sign <= 1; sign += 2) {
            int bank = sign;
            DoubleFunction<Vec3> ribbon = f -> track.apply(f).add(side.scale(bank *
                (.25 + .19 * Math.sin(time * .29 + f * 12)))).add(0, .75 + .26 * Math.sin(f * 7 + bank), 0);
            VfxGeometry.flowRibbon(pose, buffers, steps, ribbon, UP, f -> .082 + .32 * Math.sin(Math.PI * f),
                f -> VfxGeometry.endFade(f, .23), 4.2f, GOLD, glow, true);
            VfxGeometry.radiantPath(pose, buffers, steps, ribbon, f -> .053 * VfxGeometry.endFade(f, .24),
                WHITE_HOT, GOLD, EMBER, glow);
            for (int wing = 0; wing < 2; wing++) {
                double root = .32 + .24 * wing;
                double reach = 1.73 - .27 * wing;
                double lift = .89 + .29 * wing;
                DoubleFunction<Vec3> sweep = f -> track.apply(root * (1 - .83 * f))
                    .add(side.scale(bank * (.25 + reach * f + .17 * Math.sin(time * .26 + f * 8) * f)))
                    .add(0, lift + .71 * Math.sin(f * 2.1), 0);
                VfxGeometry.mistWaveRibbon(pose, light, steps, sweep, f -> .09 + .28 * Math.sin(Math.PI * f),
                    .76, GOLD, EMBER, glow * .83f);
                VfxGeometry.wire(pose, light, steps, sweep, f -> .038 * VfxGeometry.endFade(f, .28),
                    WHITE_HOT, glow * .88f);
            }
        }
    }

    private static void dashAfterimageEffects(PoseStack pose, MultiBufferSource buffers, Vec3 forward,
                                               Vec3 origin, Vec3 ground, float sampleAge, float time, float alpha) {
        Vec3 side = forward.cross(UP).normalize();
        float fade = alpha * alpha;
        for (int bank = -1; bank <= 1; bank += 2) {
            int wing = bank;
            double phase = sampleAge * .29 + time * .21 + wing;
            DoubleFunction<Vec3> cape = f -> origin.subtract(forward.scale(.13 + 1.92 * f))
                .add(side.scale(wing * (.33 + .91 * f) + .14 * f * Math.sin(phase - 7 * f)))
                .add(0, 1.43 - .73 * f + .24 * f * Math.sin(phase - 5 * f), 0);
            VfxGeometry.flowRibbon(pose, buffers, 19, cape, UP, f -> .055 + .24 * Math.sin(Math.PI * f),
                f -> 1 - f, 3.3f, bank == 1 ? GOLD : EMBER, fade * .86f, true);
        }
        Vec3 seal = ground.add(0, .085, 0);
        double radius = 1.29 + .37 * (1 - alpha);
        VfxGeometry.runeBandRing(pose, buffers, seal, 44, radius * .82, radius, .035, 3, GOLD, fade * .86f, true);
        VfxGeometry.runeBandRing(pose, buffers, seal, 40, radius * .47, radius * .57, .022, 2, PALE_GOLD,
            fade * .61f, true);
        for (int i = 0; i < 6; i++) {
            double angle = i * VfxGeometry.TAU / 6 + sampleAge * .21;
            DoubleFunction<Vec3> crack = f -> seal.add(VfxGeometry.polar(radius * (.16 + 1.01 * f),
                angle + .12 * Math.sin(21 * f + angle) * Math.sin(Math.PI * f), .026));
            VfxGeometry.flowRibbon(pose, buffers, 8, crack, VfxGeometry.polar(1, angle + Math.PI / 2, 0),
                f -> .106 * (1 - .70 * f), f -> 1 - .88 * f, 2.4f, i % 2 == 0 ? GOLD : EMBER, fade * .73f, true);
        }
    }
}
