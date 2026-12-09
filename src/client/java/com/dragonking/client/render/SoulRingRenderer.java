package com.dragonking.client.render;

import com.dragonking.client.ClientOptions;
import com.dragonking.client.ClientSoulState;
import com.dragonking.combat.CastPhase;
import com.dragonking.combat.RingAgeTier;
import com.dragonking.combat.SoulSkillRegistry.Combat;
import com.dragonking.combat.SoulSkillRegistry.System;
import com.dragonking.network.ModNetworking.ViewCast;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.function.DoubleFunction;
import java.util.function.UnaryOperator;

public final class SoulRingRenderer {
    private record Palette(int core, int highlight, int aura) {}

    private static final Palette CRIMSON = new Palette(0xff203c, 0xffd0d8, 0xb8122d);
    private static final Palette EMERALD = new Palette(0x38f59a, 0xffe27a, 0x168f73);
    private static final Palette IMPERIAL = new Palette(0xffad26, 0xfff2b3, 0xe36522);
    private static final Palette[] CANOPY = {CRIMSON, CRIMSON, CRIMSON, CRIMSON, EMERALD, IMPERIAL, IMPERIAL, IMPERIAL, IMPERIAL};
    private static final Palette IMPERIAL_DARK = new Palette(0xe88525, 0xffd789, 0x9f3f1c);
    private static final Palette[] AGE_PALETTES = java.util.Arrays.stream(RingAgeTier.values())
        .map(tier -> new Palette(tier.coreColor, tier.highlightColor, tier.auraColor)).toArray(Palette[]::new);
    private static final Palette AZURE = new Palette(0x36a5ff, 0xffdc82, 0x124eca);
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final double[] RADII = {2.4, 3.15, 3.95, 4.85, 5.77, 6.81, 7.98, 9.23, 10.62};

    public record Sightline(Vec3 eye, Vec3 forward) {}

    private SoulRingRenderer() {}

    public static void render(PoseStack pose, MultiBufferSource buffers, System system, int slot, float time,
                              ViewCast cast, float age, Vec3 direction, boolean panel,
                              boolean firstPerson, Sightline sightline, UnaryOperator<Vec3> ground) {
        render(pose, buffers, system, slot, time, cast, age, direction, panel, firstPerson, sightline, ground, true, null, 18);
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, System system, int slot, float time,
                              ViewCast cast, float age, Vec3 direction, boolean panelShowcase,
                              boolean firstPerson, Sightline sightline, UnaryOperator<Vec3> ground,
                              boolean training, RingAgeTier[] absorbedTiers, int bloodlineSeals) {
        renderRings(pose, buffers, system, slot, time, cast, age, direction, panelShowcase, firstPerson, sightline,
            ground, training || panelShowcase, absorbedTiers, bloodlineSeals);
    }

    public static void renderPanel(PoseStack pose, MultiBufferSource buffers, System system, int slot, float time,
                                   boolean showcase, RingAgeTier[] tiers, int seals) {
        renderRings(pose, buffers, system, slot, time, null, 48, new Vec3(0, 0, 1),
            true, false, null, null, showcase, tiers, seals);
    }

    private static void renderRings(PoseStack pose, MultiBufferSource buffers, System system, int slot, float time,
                                    ViewCast cast, float age, Vec3 direction, boolean panel, boolean firstPerson,
                                    Sightline sightline, UnaryOperator<Vec3> ground, boolean showcase,
                                    RingAgeTier[] absorbedTiers, int bloodlineSeals) {
        Vec3 forward = new Vec3(direction.x, 0, direction.z).normalize();
        float yaw = (float) Math.atan2(forward.x, forward.z);
        // Follow the caster through the CLAW dash so the crown stays ahead of both camera distances.
        Vec3 canopyForward = forward;
        if (cast != null && sightline != null) {
            Vec3 gaze = new Vec3(sightline.forward.x, 0, sightline.forward.z);
            if (gaze.lengthSqr() > .04) canopyForward = gaze.normalize();
        }
        Vec3 canopyCenter = canopyForward.scale(2.25);
        float canopyYaw = (float) Math.atan2(canopyForward.x, canopyForward.z);
        float recovery = recoveryFade(age);

        int limit = !showcase && system == System.GOLDEN_DRAGON ? bloodlineRingCount(bloodlineSeals) : RADII.length;
        for (int i = 0; i < limit; i++) {
            RingAgeTier tier = !showcase && system == System.BLUE_SILVER && absorbedTiers != null && i < absorbedTiers.length
                ? absorbedTiers[i] : RingAgeTier.NONE;
            if (!showcase && system == System.BLUE_SILVER && (tier == null || tier == RingAgeTier.NONE)) continue;
            float ignition = CastPhase.MANIFESTATION.tick - 2 + 1.85f * i;
            float rise = cast == null ? 0 : window(age, ignition, ignition + 2.6f, ClientSoulState.VISUAL_LINGER_END, ClientSoulState.VISUAL_LINGER_END + 1);
            float flash = cast == null ? 0 : window(age, ignition, ignition + .9f, ignition + 1.4f, ignition + 4.5f);
            double idleRadius = panel ? .79 + .047 * i : .42 + .035 * i;
            float opacity = i == slot ? .94f : .66f;
            double phase = time * .40 + i * 7.5;
            Palette idle = system == System.BLUE_SILVER ? (showcase ? CANOPY[i] : AGE_PALETTES[tier.ordinal()])
                : i % 3 == 1 ? IMPERIAL_DARK : IMPERIAL;
            Palette canopy = showcase ? CANOPY[i] : idle;
            if (!firstPerson && rise < .98f) {
                int bank = i % 2 == 0 ? 1 : -1;
                Vec3 at = forward.scale(-.45).add(0, .14 + .235 * i, 0);
                Quaternionf tilt = Axis.YP.rotation(yaw)
                    .rotateX((bank * (12 + 1.75f * i) + 1.8f * Mth.sin(time * .035f + i)) * Mth.DEG_TO_RAD)
                    .rotateZ((-bank * (12 + 1.55f * (8 - i))) * Mth.DEG_TO_RAD);
                float alpha = opacity * (1 - rise * recovery);
                if (sightline != null) alpha *= clearance(sightline, at, tilt, idleRadius);
                draw(pose, buffers, at, tilt, phase, idleRadius, idle, alpha, false, i >= 4, 0);
            }
            if (rise > 0) {
                double radius = RADII[i] * (Mth.lerp(rise, .54, 1) + .08 * flash);
                Vec3 at = canopyCenter.add(0, Mth.lerp(rise, 5.6, 6.4) + i * .45, 0);
                float bank = i % 2 == 0 ? 1 : -1;
                Quaternionf canopyPlane = Axis.YP.rotation(canopyYaw)
                    .rotateX(20 * Mth.DEG_TO_RAD)
                    .rotateZ(bank * 2 * Mth.DEG_TO_RAD);
                float emphasis = canopy == IMPERIAL ? .87f : 1;
                float alpha = (opacity * .55f + .45f) * rise * emphasis * recovery;
                draw(pose, buffers, at, canopyPlane, phase, radius, canopy, alpha, true, i >= 4, flash);
                if (i == RADII.length - 1) domain(pose, buffers, at, canopyPlane, radius, time, rise, recovery, ground);
            }
        }

    }

    public static int bloodlineRingCount(int bloodlineSeals) {
        return bloodlineSeals <= 0 ? 0 : Math.min(RADII.length, (bloodlineSeals + 1) / 2);
    }

    static void orbHalo(PoseStack pose, MultiBufferSource buffers, Vec3 center, RingAgeTier tier, float time, float alpha) {
        Quaternionf tilt = Axis.YP.rotationDegrees(time * 1.3f).rotateX(.40f + .18f * Mth.sin(time * .043f));
        draw(pose, buffers, center, tilt, time * 3.4, .56, AGE_PALETTES[tier.ordinal()], alpha, false, true, 0);
    }

    static void activeOrbits(PoseStack pose, MultiBufferSource buffers, Sightline sightline, float time,
                             boolean blue, boolean claw) {
        Vec3 forward = sightline.forward;
        Vec3 side = forward.cross(UP).normalize();
        if (side.lengthSqr() < .001) side = new Vec3(1, 0, 0);
        Vec3 up = side.cross(forward);
        Quaternionf plane = new Quaternionf().rotationTo(new Vector3f(0, 1, 0),
            new Vector3f((float) forward.x, (float) forward.y, (float) forward.z));
        for (int i = 0; i < 4; i++) {
            int bank = i % 2 == 0 ? -1 : 1;
            double rise = .5 + .5 * Math.sin(time * .060 + i * 1.71);
            double radius = .29 + .08 * (i / 2);
            Vec3 center = sightline.eye.add(forward.scale(2.16 + .16 * i))
                .add(side.scale(bank * (1.14 + .21 * rise))).add(up.scale(-.82 + .55 * rise + .16 * (i / 2)));
            Quaternionf tilt = new Quaternionf(plane).rotateZ(bank * .30f).rotateX(.28f);
            float alpha = clearance(sightline, center, tilt, radius) * (.15f + .12f * (float) rise);
            if (alpha < 1 / 255f) continue;
            Palette palette = blue && (!claw || bank < 0) ? AZURE : IMPERIAL;
            pose.pushPose();
            pose.translate(center.x, center.y, center.z);
            pose.mulPose(tilt);
            pose.mulPose(Axis.YP.rotationDegrees(bank * time * 1.25f));
            VfxGeometry.bevelRing(pose, VfxGeometry.shell(buffers), 32,
                a -> VfxGeometry.polar(radius, a, 0), .018, .009, palette.aura, alpha * .75f);
            VfxGeometry.runeBandRing(pose, buffers, Vec3.ZERO, 32, radius - .03, radius + .03,
                .010, 2, palette.highlight, alpha, true);
            pose.popPose();
        }
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, Vec3 at, Quaternionf tilt, double phase,
                             double radius, Palette palette, float alpha, boolean canopy, boolean major, float flash) {
        if (alpha < 1 / 255f) return;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(tilt);
        pose.mulPose(Axis.YP.rotationDegrees((float) phase));
        filigree(pose, buffers, radius, palette, alpha, canopy);
        int steps = canopy ? (ClientOptions.highVfx ? 56 : 40) : 36;
        double band = canopy ? .17 + radius * .024 : radius * .094;
        int repeats = canopy ? 3 + (int) (radius * .55) : 2;
        VfxGeometry.runeBandRing(pose, buffers, new Vec3(0, .028, 0), steps, radius - band, radius + band,
            band * .24, repeats, palette.core, alpha, true);
        if (major) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((float) (-2.17 * phase)));
            VfxGeometry.runeBandRing(pose, buffers, new Vec3(0, -band * .52, 0), steps,
                radius - 1.91 * band, radius - 1.13 * band, band * .23, repeats, palette.highlight, alpha * .73f, true);
            int shards = canopy ? (ClientOptions.highVfx ? 14 : 8) : 5;
            for (int i = 0; i < shards; i++) {
                double angle = i * VfxGeometry.TAU / shards + .18 * Math.sin(phase * .045 + i);
                double scale = canopy ? .19 + radius * .024 : .083;
                Vec3 atShard = VfxGeometry.polar(radius + band * (1.57 + .4 * Math.sin(phase * .1 + i)), angle,
                    scale * (.18 + .71 * Math.sin(phase * .092 + i)));
                Vec3 lean = VfxGeometry.polar(scale * .76, angle, scale * .66);
                VfxGeometry.astralCrystal(pose, buffers, atShard.subtract(lean.scale(.67)), atShard.add(lean),
                    scale * .45, 4, i % 3 == 0 ? palette.highlight : palette.core, alpha * .82f, true);
            }
            pose.popPose();
        }
        if (flash > 0) {
            double front = radius + band * (1.2 + 2.3 * (1 - flash));
            VfxGeometry.runeBandRing(pose, buffers, Vec3.ZERO, steps, front, front + band * .57,
                band * .10, repeats, palette.highlight, alpha * flash, true);
        }
        int plumes = canopy ? (ClientOptions.highVfx ? 4 : 3) : 2;
        for (int i = 0; i < plumes; i++) {
            double angle = phase * .009 + i * VfxGeometry.TAU / plumes;
            DoubleFunction<Vec3> fire = f -> VfxGeometry.polar(radius + band * (1.05 + .96 * Math.sin(Math.PI * f)
                + .38 * Math.sin(16 * f + angle) * f), angle - f * VfxGeometry.TAU * 1.14 / plumes,
                band * (.25 + .91 * f + .45 * Math.sin(9 * f + angle)));
            VfxGeometry.flowRibbon(pose, buffers, canopy ? 15 : 10, fire, UP,
                f -> band * (.12 + 1.55 * Math.sin(Math.PI * f)), f -> VfxGeometry.endFade(f, .25),
                2.4f, i % 2 == 0 ? palette.core : palette.aura, alpha * (.63f + .27f * flash), true);
        }
        pose.popPose();
    }

    static Vec3 palmGate(PoseStack pose, MultiBufferSource buffers, Vec3 hand, Vec3 axis, Vec3 aim,
                         Combat combat, float time, float alpha, boolean firstPerson) {
        Vec3 center = firstPerson ? hand.add(aim.scale(.20)) : hand.add(axis.scale(1.4)).add(0, .35, 0);
        Vec3 direction = firstPerson ? aim : axis.lerp(aim, .24);
        Vec3 horizontal = new Vec3(direction.x, 0, direction.z).normalize();
        if (horizontal.lengthSqr() < .001) horizontal = new Vec3(0, 0, 1);
        Vec3 normal = horizontal.add(0, Mth.clamp(direction.y, -.34, .34), 0).normalize();
        Quaternionf plane = new Quaternionf().rotationTo(new Vector3f(0, 1, 0),
            new Vector3f((float) normal.x, (float) normal.y, (float) normal.z));
        if (firstPerson) {
            pose.pushPose();
            pose.translate(center.x, center.y, center.z);
            pose.mulPose(plane);
            pose.mulPose(Axis.YP.rotationDegrees(time * .64f));
            VfxGeometry.runeBandRing(pose, buffers, Vec3.ZERO, 28, .32 * .55, .32 * .70,
                .008, 2, combat == Combat.SPIKES ? AZURE.highlight : IMPERIAL.highlight, alpha * .64f, false);
            pose.popPose();
            return center;
        }
        for (int i = 0; i < 3; i++) {
            double radius = 1.19 + .107 * i;
            Quaternionf tier = new Quaternionf(plane).rotateZ((i - 1) * .077f).rotateX((1 - i) * .05f);
            Vec3 at = center.add(normal.scale((i - 1) * .153));
            Palette palette = i == 1 ? IMPERIAL : combat == Combat.SPIKES ? AZURE : CRIMSON;
            draw(pose, buffers, at, tier, time * (i == 1 ? -.83 : .64) + i * 19, radius,
                palette, alpha * (i == 2 ? 1 : .79f), false, i == 2, 0);
        }
        return center;
    }

    private static void domain(PoseStack pose, MultiBufferSource buffers, Vec3 center, Quaternionf tilt,
                               double radius, float time, float rise, float recovery, UnaryOperator<Vec3> ground) {
        float alpha = .14f * rise * recovery * Mth.clamp((rise - .62f) / .38f, 0, 1);
        if (alpha < .004f) return;
        for (int i = 0; i < 8; i++) {
            double angle = i * VfxGeometry.TAU / 8 + time * .008;
            Vec3 rim = VfxGeometry.polar(radius, angle, 0);
            Vector3f corner = tilt.transform(new Vector3f((float) rim.x, 0, (float) rim.z));
            Vec3 top = center.add(corner.x, corner.y, corner.z);
            Vec3 base = ground == null ? new Vec3(top.x, 0, top.z) : ground.apply(new Vec3(top.x, 0, top.z));
            double height = top.y - base.y - 1.8;
            if (height <= 0) continue;
            Palette palette = i % 2 == 0 ? CRIMSON : IMPERIAL;
            Vec3 radial = VfxGeometry.polar(1, angle, 0);
            DoubleFunction<Vec3> filament = f -> top.add(radial.scale(.12 * Math.sin(f * Math.PI))).add(0, -height * f, 0);
            VfxGeometry.flowRibbon(pose, buffers, 18, filament, radial, f -> .02 + .035 * Math.sin(Math.PI * f),
                f -> VfxGeometry.endFade(f, .30), 4.7f, palette.highlight, alpha * .55f, true);
        }
    }

    private static float clearance(Sightline sightline, Vec3 center, Quaternionf tilt, double radius) {
        float visible = 1;
        Vector3f local = new Vector3f();
        double ornament = radius * .30;
        Vec3 offset = center.subtract(sightline.eye);
        for (int i = 0; i < 32; i++) {
            double angle = i * VfxGeometry.TAU / 32;
            tilt.transform(local.set((float) (radius * Math.cos(angle)), 0, (float) (radius * Math.sin(angle))));
            double x = offset.x + local.x(), y = offset.y + local.y(), z = offset.z + local.z();
            double lengthSquared = x * x + y * y + z * z;
            if (lengthSquared < (.31 + ornament) * (.31 + ornament)) return 0;
            double depth = x * sightline.forward.x + y * sightline.forward.y + z * sightline.forward.z;
            if (depth <= 0) continue;
            double radial = Math.sqrt(Math.max(0, lengthSquared - depth * depth));
            double margin = .20 + ornament + .058 * depth;
            visible = Math.min(visible, (float) Mth.clamp((radial - margin) / .25, 0, 1));
        }
        return visible * visible * (3 - 2 * visible);
    }

    private static double canopyOrnamentSize(double radius) {
        return Math.min(.72, .29 + .039 * radius);
    }

    static void wrist(PoseStack pose, MultiBufferSource buffers, Vec3 hand, Vec3 arm,
                      double diameter, int tone, float time, float alpha) {
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0),
            new Vector3f((float) arm.x, (float) arm.y, (float) arm.z).normalize()));
        pose.mulPose(Axis.YP.rotationDegrees(time * .52f));
        filigree(pose, buffers, diameter * .5,
            new Palette(tone, VfxGeometry.mix(tone, 0xfff2df, .66), VfxGeometry.tint(tone, .57)), alpha, false);
        pose.popPose();
    }

    private static void filigree(PoseStack pose, MultiBufferSource buffers, double radius, Palette palette,
                                 float alpha, boolean canopy) {
        int nodes = canopy ? (ClientOptions.highVfx && radius > 5.7 ? 12 : 8) : 6;
        int steps = nodes * 4;
        double size = canopy ? canopyOrnamentSize(radius) : radius * .26;
        double wire = canopy ? .026 + .018 * Mth.clamp((radius - 2.4) / 8.22, 0, 1) : radius * .026;
        var dark = VfxGeometry.solid(buffers);
        var light = VfxGeometry.hot(buffers);
        int rail = 0x161013;
        VfxGeometry.filament(pose, dark, steps, radius - size * .17, wire * 2.35, wire * 1.45, rail, alpha * .96f);
        if (!canopy) {
            VfxGeometry.filament(pose, light, steps, radius - size * .17, wire * .64, wire * .60, palette.core, alpha * .69f);
        }

        for (int i = 0; i < nodes; i++) {
            double angle = i * VfxGeometry.TAU / nodes;
            Vec3 radial = VfxGeometry.polar(1, angle, 0);
            Vec3 tangent = VfxGeometry.polar(1, angle + Math.PI / 2, 0);
            Vec3 center = radial.scale(radius);
            Vec3 root = center.subtract(radial.scale(size * .41));
            Vec3 clasp = center.add(radial.scale(size * .36)).add(0, size * .07, 0);
            Vec3 plume = center.add(radial.scale(size * .86)).add(0, size * .12, 0);
            for (int sign : new int[]{-1, 1}) {
                Vec3 lobe = center.add(radial.scale(-size * .18)).add(tangent.scale(sign * .37 * size));
                Vec3 flank = center.add(radial.scale(size * .28)).add(tangent.scale(sign * .30 * size));
                Vec3 curl = center.add(radial.scale(size * .51)).add(tangent.scale(sign * .12 * size));
                DoubleFunction<Vec3> lotus = VfxGeometry.spline(root, lobe, flank, curl, clasp);
                VfxGeometry.wire(pose, dark, 8, lotus, f -> wire * (1.03 - .61 * f), rail, alpha);
                VfxGeometry.wire(pose, light, 7, f -> lotus.apply(f).add(0, wire * .40, 0),
                    f -> wire * (.58 - .30 * f), palette.highlight, alpha * .85f);
                if (canopy) {
                    Vec3 elbow = center.add(radial.scale(-size * .02)).add(tangent.scale(sign * .22 * size));
                    Vec3 hook = center.add(radial.scale(size * .20)).add(tangent.scale(sign * .16 * size));
                    Vec3 inward = center.add(radial.scale(size * .095)).add(tangent.scale(sign * .055 * size));
                    DoubleFunction<Vec3> scroll = VfxGeometry.spline(root, elbow, hook, inward);
                    VfxGeometry.wire(pose, light, 8, scroll, f -> wire * (.72 - .47 * f), palette.core, alpha * .76f);
                }
            }
            Vec3 jewel = center.add(0, .065 * size, 0);
            VfxGeometry.astralArmorPlate(pose, buffers, jewel.subtract(radial.scale(.18 * size)),
                jewel.add(radial.scale(.18 * size)), new Vec3(0, 1, 0), size * .105, size * .065,
                palette == EMERALD ? 0x255a4b : rail, palette.highlight, alpha, false);
            VfxGeometry.diamond(pose, light, jewel.add(0, size * .12, 0), size * .075, size * .105,
                palette.core, alpha * .63f);
            VfxGeometry.armorPlate(pose, buffers, clasp, plume, new Vec3(0, 1, 0),
                size * .064, size * .033, rail, palette.core, alpha);
        }
    }

    static float recoveryFade(float age) {
        return window(age, CastPhase.IGNITION.tick - 1, CastPhase.IGNITION.tick,
            CastPhase.RECOVERY.tick, ClientSoulState.VISUAL_LINGER_END);
    }

    public static float window(float age, float start, float open, float close, float end) {
        float entry = Mth.clamp((age - start) / (open - start), 0, 1);
        float exit = Mth.clamp((end - age) / (end - close), 0, 1);
        float value = Math.min(entry, exit);
        return value * value * (3 - 2 * value);
    }
}
