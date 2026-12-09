package com.dragonking.client.render;

import com.dragonking.ModEffects;
import com.dragonking.client.ClientOptions;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleFunction;

final class StatusEffectRenderer {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final int BLUE = ManifestationRenderer.BLUE;
    private static final int CYAN = ManifestationRenderer.CYAN;
    private static final int GOLD = ManifestationRenderer.PALE_GOLD;

    private StatusEffectRenderer() {}

    static void render(PoseStack pose, MultiBufferSource buffers, LivingEntity mob, int flags, float time,
                       float unfolding, boolean thirdPerson) {
        float height = mob.getBbHeight();
        double radius = mob.getBbWidth() * .63 + .16;
        if (unfolding > 0) {
            double spread = radius * (.65 + .35 * unfolding);
            lotusCage(pose, buffers, Math.max(1.45, height * 1.16) * (.26 + .74 * unfolding),
                spread, time, .90f * unfolding, thirdPerson);
            double ringRadius = spread * 1.14;
            VfxGeometry.bevelRing(pose, VfxGeometry.solid(buffers), 32,
                a -> VfxGeometry.polar(ringRadius * (.96 + .04 * Math.cos(4 * a)), a, .044),
                .041, .019, ManifestationRenderer.BLUE, unfolding * .58f);
            VfxGeometry.bevelRing(pose, VfxGeometry.hot(buffers), 32,
                a -> VfxGeometry.polar(ringRadius * (.96 + .04 * Math.cos(4 * a)), a, .065),
                .026, .014, CYAN, unfolding * .72f);
            VfxGeometry.runeBandRing(pose, buffers, new Vec3(0, .063, 0), 44,
                ringRadius * .86, ringRadius * 1.15, .027, 3, CYAN, unfolding * .84f, true);
        }
        if ((flags & ModEffects.VISUAL_PARALYSIS) != 0) {
            for (int i = 0; i < 2; i++) {
                double a = time * .037 + i * Math.PI;
                Vec3 start = VfxGeometry.polar(radius * 1.21, a, height * .12);
                Vec3 end = VfxGeometry.polar(radius * 1.08, a + .71, height * .79);
                ManifestationRenderer.heldBolt(pose, buffers, start, end, time, 43 + i * 71, .56f, .32, false);
            }
        }
        if ((flags & ModEffects.VISUAL_REND) != 0) {
            rendScars(pose, buffers, height, radius, time, mob.getId() * .71f);
        }
    }

    private static void rendScars(PoseStack pose, MultiBufferSource buffers, float height, double radius, float time,
                                  float yaw) {
        double pulse = .5 + .5 * Math.sin(time * .108);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(yaw % (float) VfxGeometry.TAU));
        pose.translate(-radius * .75, height * .46 + .065 * pulse, radius * 1.02);
        double span = Math.min(radius * .62, .72);
        double rise = Math.min(height * .31, 1.1);
        for (int sign = -1; sign <= 1; sign += 2) {
            int diagonal = sign;
            DoubleFunction<Vec3> scar = f -> new Vec3(span * (2 * f - 1) + .046 * Math.sin(VfxGeometry.TAU * f),
                diagonal * rise * (2 * f - 1), .065 * Math.sin(Math.PI * f) + diagonal * .013);
            VfxGeometry.rift(pose, buffers, 12, scar, .016, .30f + .33f * (float) pulse);
            VfxGeometry.flowRibbon(pose, buffers, 17, scar, UP,
                f -> .026 + .091 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .25),
                3.6f, sign > 0 ? 0xff6233 : GOLD, .34f + .30f * (float) pulse, true);
        }
        pose.popPose();
    }

    private static void lotusCage(PoseStack pose, MultiBufferSource buffers, double height, double radius,
                                  float time, float alpha, boolean thirdPerson) {
        int steps = ClientOptions.highVfx ? 22 : 16;
        for (int i = 0; i < 10; i++) {
            double angle = i * VfxGeometry.TAU / 10;
            double rise = height * (i % 2 == 0 ? 1.09 : .94);
            DoubleFunction<Vec3> keel = f -> VfxGeometry.polar(
                radius * (.59 + .79 * Math.sin(Math.PI * f * .86) - .41 * f * f * f),
                angle + f * (.36 + .18 * Math.sin(time * .12 + angle + 2.5 * f)), .07 + rise * f);
            VfxGeometry.grassBlade(pose, buffers, ClientOptions.highVfx ? 8 : 6, keel, f -> radius * .23, -.42,
                BlueSilverSpikeRenderer.ROOT, i % 2 == 0 ? 0x268eac : 0x3158bb, CYAN, GOLD, alpha * .72f);
        }
        VfxGeometry.blossomFlower(pose, buffers, new Vec3(0, .14, 0), UP, radius * .53, BLUE, GOLD, alpha * .84f);
        for (int i = 0; i < 3; i++) {
            double phase = time * -.061 + i * VfxGeometry.TAU / 3;
            DoubleFunction<Vec3> stem = f -> VfxGeometry.polar(radius * (1.02 + .29 * Math.sin(Math.PI * f)),
                phase + VfxGeometry.TAU * 1.31 * f, .10 + height * .93 * f);
            vine(pose, buffers, stem, steps, radius * .091, alpha, 5, i == 1);
        }
        if (thirdPerson) {
            double phase = time * .078;
            Vec3 spirit = VfxGeometry.polar(radius * 1.51 + .36, phase,
                height * (.43 + .25 * Math.sin(phase * 1.02)));
            ManifestationRenderer.jinYu(pose, buffers, spirit, VfxGeometry.polar(1, phase + Math.PI / 2, 0),
                time, alpha);
        }
    }

    static void vine(PoseStack pose, MultiBufferSource buffers, DoubleFunction<Vec3> path, int steps,
                     double width, float alpha, int leaves, boolean golden) {
        if (width <= 0 || alpha < 1 / 255f) return;
        VfxGeometry.loft(pose, VfxGeometry.shell(buffers), steps, 5, path, f -> width * taper(f), .78,
            golden ? 0x9d7436 : 0x247e68, alpha * .82f);
        DoubleFunction<Vec3> seam = f -> seamPoint(path, f, width, f * 4.6);
        VfxGeometry.wire(pose, VfxGeometry.hot(buffers), steps, seam, f -> width * .26 * taper(f),
            golden ? GOLD : CYAN, alpha * .79f);
        for (int i = 1; i <= leaves; i++) {
            double f = i / (double) (leaves + 1);
            double angle = f * 4.6 + (i % 2 == 0 ? 1.24 : -1.18);
            Vec3 at = path.apply(f);
            Vec3 root = seamPoint(path, f, width, angle);
            Vec3 radial = root.subtract(at).normalize();
            Vec3 along = path.apply(Math.min(1, f + .025)).subtract(path.apply(Math.max(0, f - .025))).normalize();
            double length = width * (2.8 + .68 * (i % 3)) * (1 - .38 * f);
            DoubleFunction<Vec3> leaf = t -> root.add(radial.scale(length * (1.29 * t - .39 * t * t * t)))
                .add(along.scale(length * (.37 * Math.sin(Math.PI * t) + .63 * t * t)))
                .add(0, length * .22 * Math.sin(Math.PI * t), 0);
            VfxGeometry.grassBlade(pose, buffers, ClientOptions.highVfx ? 4 : 3, leaf, t -> length * .24, .34, BlueSilverSpikeRenderer.ROOT,
                golden ? 0x559d71 : BlueSilverSpikeRenderer.LEAF, CYAN, golden ? GOLD : 0xd9fbff, alpha * .88f);
            if (i % 2 == 0 || i == leaves) {
                Vec3 flower = root.add(radial.scale(length * .41));
                VfxGeometry.blossomFlower(pose, buffers, flower, radial.add(0, .75, 0),
                    width * 1.25, golden ? 0x82d7d9 : 0x4e85e8, GOLD, alpha * .88f);
            }
        }
    }

    private static double taper(double f) {
        return .09 + .91 * Math.pow(1 - f, .39);
    }

    private static Vec3 seamPoint(DoubleFunction<Vec3> path, double f, double width, double phase) {
        Vec3 along = path.apply(Math.min(1, f + .012)).subtract(path.apply(Math.max(0, f - .012))).normalize();
        Vec3 across = along.cross(UP).normalize();
        if (across.lengthSqr() < .001) across = along.cross(EAST).normalize();
        Vec3 radial = across.scale(Math.cos(phase)).add(along.cross(across).scale(Math.sin(phase)));
        return path.apply(f).add(radial.scale(width * .96 * taper(f)));
    }
}
