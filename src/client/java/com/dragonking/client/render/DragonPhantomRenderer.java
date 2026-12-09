package com.dragonking.client.render;

import com.dragonking.client.ClientOptions;
import com.dragonking.combat.CastPhase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleFunction;
import java.util.function.DoubleUnaryOperator;

public final class DragonPhantomRenderer {
    private static final int OBSIDIAN = 0x1b1218;
    private static final int BRONZE = 0x3d2614;
    private static final int EMBER = 0xe0321f;
    private static final int GOLD = 0xffae24;
    private static final int WHITE_GOLD = 0xfff6cf;
    private static final double[] BODY_RADII = {.012, .12, .22, .34, .53, .78, 1.27, 1.48, 1.17, .69, .59, .76};
    private static final Vec3[] WING_TIPS = {
        new Vec3(9.40, 8.27, -1.32), new Vec3(7.64, 5.73, -.67), new Vec3(5.65, 3.91, -.21),
        new Vec3(3.19, 3.83, -.30), new Vec3(1.02, 5.45, -.29)
    };

    private static final DoubleFunction<Vec3> BODY_SPINE = VfxGeometry.spline(
        new Vec3(5.04, .10, -3.48), new Vec3(3.27, -.49, -4.15), new Vec3(.28, -.68, -4.32),
        new Vec3(-2.16, .04, -3.88), new Vec3(-2.33, .71, -3.12), new Vec3(-.88, 1.72, -2.88),
        new Vec3(.25, 3.37, -3.07), new Vec3(.17, 5.39, -1.23), new Vec3(0, 7.12, -.59),
        new Vec3(0, 8.25, -1.20), new Vec3(0, 9.53, -.65), new Vec3(0, 10.56, .42));

    private DragonPhantomRenderer() {}

    public static void render(PoseStack pose, MultiBufferSource buffers, float time, float alpha,
                              float overdrive, float roarTravel, boolean panel) {
        float breath = Mth.sin(time * .068f);
        float shellAlpha = alpha * .74f;
        pose.pushPose();
        DoubleFunction<Vec3> spine = f -> BODY_SPINE.apply(spineParameter(f)).add(spineSway(f, time));
        double start = panel ? .43 : 0;
        VfxGeometry.astralLoft(pose, buffers, panel ? 24 : 36, 10, f -> spine.apply(Mth.lerp(f, start, 1)),
            f -> bodyRadius(Mth.lerp(f, start, 1)), f -> Math.min(1, Mth.lerp(f, start, 1) * 4.2),
            1.15, 0x8b4b1d, shellAlpha, false);
        armorRidges(pose, buffers, spine, start, alpha);
        if (!panel) tailMist(pose, buffers, spine, time, alpha);
        Vec3 shoulderSway = spineSway(.546, time);
        pose.pushPose();
        pose.translate(shoulderSway.x, shoulderSway.y, shoulderSway.z);
        for (int sign : new int[]{-1, 1}) {
            if (!panel) wing(pose, buffers, sign, breath * .17 + overdrive * .21, time, alpha);
            forearm(pose, buffers, sign, breath, overdrive, alpha);
            shoulderSilks(pose, buffers, sign, time, panel ? alpha * .56f : alpha);
        }
        pose.popPose();
        pose.pushPose();
        Vec3 head = spine.apply(1);
        Vec3 neck = spine.apply(.96);
        pose.translate(head.x, head.y, head.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(head.x - neck.x, head.z - neck.z)));
        pose.mulPose(Axis.ZP.rotation(.081f * breath));
        skull(pose, buffers, time, breath, overdrive, alpha);
        if (!panel && roarTravel > 0 && roarTravel < 1) roarRing(pose, buffers, time, overdrive, roarTravel, alpha);
        pose.popPose();
        if (!panel) mist(pose, buffers, time, overdrive, alpha);
        pose.popPose();
    }

    // Camera-local geometry. Keep the silhouette on either side of the aiming cone.
    static void firstPersonAura(PoseStack pose, MultiBufferSource buffers, float age, float time) {
        float aura = SoulRingRenderer.window(age, CastPhase.MANIFESTATION.tick, CastPhase.MANIFESTATION.tick + 5,
            CastPhase.IMPACT.tick - 1, CastPhase.IMPACT.tick + 6);
        if (aura <= 0) return;
        var glow = VfxGeometry.hot(buffers);
        var molten = VfxGeometry.solid(buffers);
        int steps = ClientOptions.highVfx ? 14 : 10;
        for (int sign = -1; sign <= 1; sign += 2) {
            final int side = sign;
            double beat = .105 * Math.sin(time * .23 + sign * .18);
            DoubleFunction<Vec3> wingArc = f -> new Vec3(side * (1.42 + .86 * f + .15 * Math.sin(Math.PI * f)),
                -.60 + (.34 + beat) * f * f + .14 * Math.sin(Math.PI * f), 1.40 + 1.20 * f);
            VfxGeometry.mistWaveRibbon(pose, glow, steps, wingArc,
                f -> .064 + .23 * Math.sin(Math.PI * f), .47, GOLD, EMBER, aura * .77f);
            rim(pose, buffers, wingArc, steps, .034, WHITE_GOLD, aura, f -> VfxGeometry.endFade(f, .25));
            for (int rib = 0; rib < 2; rib++) {
                double root = .22 + rib * .20;
                DoubleFunction<Vec3> feather = f -> wingArc.apply(root + (.59 - root * .42) * f)
                    .add(side * .19 * f, -.39 * f * f, -.14 * f);
                VfxGeometry.mistWaveRibbon(pose, glow, steps, feather,
                    f -> .034 + .081 * Math.sin(Math.PI * f), .54, GOLD, EMBER, aura * .61f);
                VfxGeometry.wire(pose, glow, steps, feather, f -> .017 * VfxGeometry.endFade(f, .24),
                    WHITE_GOLD, aura * .58f);
            }
        }

        float swipe = SoulRingRenderer.window(age, CastPhase.RELEASE.tick, CastPhase.RELEASE.tick + 4,
            CastPhase.IMPACT.tick - 4, CastPhase.IMPACT.tick);
        if (swipe <= 0) return;
        double travel = Mth.clamp((age - CastPhase.RELEASE.tick)
            / (CastPhase.IMPACT.tick - CastPhase.RELEASE.tick), 0, 1);
        Vec3 palm = new Vec3(1.38 + .31 * travel, -.83 + .19 * travel, 1.30 + .54 * travel);
        Vec3 knuckles = palm.add(.13, .094, .24);
        VfxGeometry.astralArmorPlate(pose, buffers, palm, knuckles, new Vec3(0, 0, -1),
            .19, .052, 0xe38a29, GOLD, swipe * .46f, false);
        for (int finger = 0; finger < 3; finger++) {
            Vec3 root = knuckles.add(finger * .108 - .068, -.065 * finger, -.028 * finger);
            double reach = (.53 - .065 * finger) * (.74 + travel * .26);
            DoubleFunction<Vec3> talon = f -> root.add(.16 * f - .19 * f * f,
                reach * (.94 * f - .45 * f * f), reach * f + .18 * Math.sin(Math.PI * f));
            VfxGeometry.loft(pose, molten, steps, 6, talon,
                f -> .006 + .075 * (1 - f * f), .64, 0xf69d36, swipe * .49f);
            rim(pose, buffers, f -> talon.apply(f).add(0, .025, -.028),
                steps, .027, WHITE_GOLD, swipe * .73f, f -> VfxGeometry.endFade(f, .18));
        }
    }

    private static void roarRing(PoseStack pose, MultiBufferSource buffers, float time, float roar, float progress,
                                 float alpha) {
        double mouthY = -.32 - .28 * roar;
        for (int i = 0; i < 3; i++) {
            double wave = (progress - i * .15) / .73;
            if (wave <= 0 || wave >= 1) continue;
            float pulse = (float) Math.sin(Math.PI * wave) * roar * alpha;
            pose.pushPose();
            pose.translate(0, mouthY + .18 * wave, 1.60 + 7.6 * wave);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            double radius = .38 + (3.65 - .29 * i) * wave;
            int steps = ClientOptions.highVfx ? 60 : 44;
            int color = i == 0 ? WHITE_GOLD : GOLD;
            pose.mulPose(Axis.YP.rotation(time * .035f - i * .37f));
            VfxGeometry.runeBandRing(pose, buffers, Vec3.ZERO, steps, radius * .86, radius,
                .055, 4, color, pulse * .89f, true);
            DoubleFunction<Vec3> fire = f -> VfxGeometry.polar(radius * (1.08 + .075 * Math.sin(13 * f * VfxGeometry.TAU)),
                f * VfxGeometry.TAU, .11 * Math.sin(7 * f * VfxGeometry.TAU));
            VfxGeometry.flowRibbon(pose, buffers, steps, fire, new Vec3(0, 1, .6),
                f -> .12 + radius * (.10 + .035 * Math.sin(48 * f)), f -> .79 + .21 * Math.sin(24 * f),
                6.3f, i == 0 ? GOLD : EMBER, pulse, true);
            for (int sheet = 0; sheet < 3; sheet++) {
                double latitude = (sheet - 1) * .47;
                DoubleFunction<Vec3> pressure = f -> VfxGeometry.polar(radius * 1.22 * Math.cos(latitude),
                    f * VfxGeometry.TAU, radius * Math.sin(latitude));
                VfxGeometry.flowRibbon(pose, buffers, steps, pressure, new Vec3(0, 1, 0),
                    f -> .20 + radius * .20, f -> .69 + .31 * Math.sin(20 * f + latitude),
                    5.5f, 0xe6a97a, pulse * .36f, false);
            }
            pose.popPose();
        }

        float pulse = (float) Math.sin(Math.PI * progress) * roar * alpha;
        double travel = 9.5 * (1 - Math.pow(1 - progress, 2.65));
        int steps = ClientOptions.highVfx ? 36 : 24;
        DoubleFunction<Vec3> breath = f -> new Vec3(.13 * Math.sin(Math.PI * f) * Math.sin(time * .096),
            mouthY + .32 * f, 1.47 + travel * f);
        VfxGeometry.multiShellBeam(pose, buffers, steps, breath, 1.25, .43, .14,
            EMBER, GOLD, WHITE_GOLD, pulse);
        for (int i = 0; i < 5; i++) {
            double phase = time * .37 + i * VfxGeometry.TAU / 5;
            DoubleFunction<Vec3> curl = f -> {
                double a = phase - f * VfxGeometry.TAU * 2.35;
                double r = .095 + .76 * f + .26 * Math.sin(Math.PI * f);
                return breath.apply(f).add(r * Math.cos(a), r * Math.sin(a), 0);
            };
            VfxGeometry.flowRibbon(pose, buffers, steps, curl, new Vec3(0, 1, 0),
                f -> .12 + .62 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .22),
                4.8f, i % 2 == 0 ? GOLD : EMBER, pulse * .88f, true);
            rim(pose, buffers, curl, steps, .040, WHITE_GOLD, pulse * .83f, f -> VfxGeometry.endFade(f, .26));
        }
    }

    private static Vec3 spineSway(double f, float time) {
        double wave = time * .06 - f * 4.4;
        double span = .31 + .77 * (1 - f);
        return new Vec3(span * Math.sin(wave), .34 * Math.sin(wave + 1.8) + .11 * Math.sin(time * .082),
            .28 * Math.sin(wave - .64));
    }

    private static double spineParameter(double f) {
        return f + .19 * Math.sin(Math.PI * f);
    }

    private static void tailMist(PoseStack pose, MultiBufferSource buffers, DoubleFunction<Vec3> spine,
                                 float time, float alpha) {
        for (int i = 0; i < 4; i++) {
            double phase = time * .11 + i * VfxGeometry.TAU / 4;
            DoubleFunction<Vec3> trail = f -> spine.apply(.38 * f)
                .add(VfxGeometry.polar(.33 + .34 * Math.sin(Math.PI * f), phase + f * 9, .21 * Math.sin(phase + f * 11)))
                .add(1.48 * (1 - f) * (1 - f), 0, .89 * (1 - f) * (1 - f));
            VfxGeometry.flowRibbon(pose, buffers, 27, trail, new Vec3(0, 1, 0),
                f -> .19 + .65 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .32), 4.8f,
                i % 3 == 0 ? WHITE_GOLD : GOLD, alpha * .51f, i % 2 == 0);
        }
    }

    private static double bodyRadius(double f) {
        double at = spineParameter(f) * (BODY_RADII.length - 1);
        int i = Math.min((int) at, BODY_RADII.length - 2);
        double t = at - i;
        return Mth.lerp(t * t * (3 - 2 * t), BODY_RADII[i], BODY_RADII[i + 1]);
    }

    private static void armorRidges(PoseStack pose, MultiBufferSource buffers, DoubleFunction<Vec3> spine,
                                    double start, float alpha) {
        for (int i = 0; i < 10; i++) {
            double f = .12 + i * .09;
            if (f < start + .042) continue;
            Vec3 at = spine.apply(f);
            double r = bodyRadius(f);
            float opacity = alpha * (float) Math.min(1, f * 4.2);
            Vec3 root = at.add(0, .29 * r, -.87 * r);
            Vec3 tip = spine.apply(f - .073).add(0, .41 * r, -1.13 * r);
            drapedScale(pose, buffers, root, tip, new Vec3(0, .3, -1), r * .49, OBSIDIAN, opacity);
            for (int sign : new int[]{-1, 1}) {
                Vec3 chest = at.add(sign * .15 * r, -.22 * r, .99 * r);
                Vec3 flank = spine.apply(f - .053).add(sign * 1.05 * r, .15 * r, .56 * r);
                drapedScale(pose, buffers, chest, flank, mirror(sign, .38, 0, 1), r * .31, BRONZE, opacity);
                Vec3 collar = at.add(sign * .76 * r, .13 * r, .50 * r);
                Vec3 edge = spine.apply(f - .068).add(sign * 1.18 * r, .12 * r, -.14 * r);
                drapedScale(pose, buffers, collar, edge, mirror(sign, 1, .10, .3), r * .21, OBSIDIAN, opacity * .88f);
            }
        }
    }

    private static void drapedScale(PoseStack pose, MultiBufferSource buffers, Vec3 root, Vec3 tip, Vec3 outward,
                                    double width, int metal, float alpha) {
        Vec3 normal = outward.normalize();
        DoubleFunction<Vec3> curve = f -> root.lerp(tip, f).add(normal.scale(width * (.24 + .54 * Math.sin(Math.PI * f))));
        DoubleUnaryOperator taper = f -> width * (.035 + .965 * Math.pow(Math.sin(Math.PI * f), .78));
        int steps = ClientOptions.highVfx ? 6 : 4;
        VfxGeometry.astralLoft(pose, buffers, steps, 6, curve, taper, .31,
            VfxGeometry.mix(metal, GOLD, .39), alpha * .86f, false);
        VfxGeometry.flowRibbon(pose, buffers, steps,
            f -> curve.apply(f).add(normal.scale(taper.applyAsDouble(f) * .33)), normal,
            f -> width * .12, f -> VfxGeometry.endFade(f, .24), 1.9f, WHITE_GOLD, alpha * .61f, true);
    }

    private static void forearm(PoseStack pose, MultiBufferSource buffers, int sign, float breath, float reach, float alpha) {
        Vec3 shoulder = mirror(sign, .93, 7.04, -.14);
        Vec3 bicep = mirror(sign, 1.83, 6.59, .14);
        Vec3 elbow = mirror(sign, 2.64, 6.10 + .09 * breath, .78);
        Vec3 wrist = mirror(sign, 2.28 + .18 * reach, 6.14 - .23 * reach, 2.18 + .30 * reach);
        Vec3 palm = wrist.add(0, -.11, .49);
        DoubleFunction<Vec3> arm = VfxGeometry.spline(shoulder, bicep, elbow, elbow.lerp(wrist, .48), wrist, palm);
        VfxGeometry.astralLoft(pose, buffers, 16, 10, arm,
            f -> .27 + .56 * Math.pow(1 - f, 1.3) + .11 * Math.sin(4 * Math.PI * f), .79, 0xb16824, alpha * .72f, false);
        for (int i = 0; i < 5; i++) {
            double f = .19 + .135 * i;
            Vec3 at = arm.apply(f).add(sign * .21, .30 - .028 * i, .16);
            Vec3 tip = arm.apply(f - .16).add(sign * (.46 - .034 * i), .43 - .043 * i, .025);
            VfxGeometry.astralArmorPlate(pose, buffers, at, tip, mirror(sign, .45, 1, .20),
                .31 - .033 * i, .18, OBSIDIAN, WHITE_GOLD, alpha * .95f, false);
        }
        VfxGeometry.astralArmorPlate(pose, buffers, palm.add(0, .17, .12), wrist.add(sign * .35, .44, -.30),
            new Vec3(0, 1, .28), .37, .21, BRONZE, WHITE_GOLD, alpha * .9f, false);
        for (int i = 0; i < 4; i++) {
            double spread = i - 1.5;
            double length = 1 - .13 * Math.abs(spread);
            Vec3 base = palm.add(sign * spread * .215, -.03 - .043 * Math.abs(spread), -.055 * spread);
            Vec3 first = base.add(sign * spread * .11, -.13, .36 * length);
            Vec3 second = first.add(sign * spread * .042, -.15 - reach * .14, .25 * length);
            Vec3 heel = second.add(0, -.24 - .15 * reach, .12 * length);
            Vec3 point = heel.add(-sign * .05, -.31 * length, -.15 - .09 * reach);
            DoubleFunction<Vec3> finger = VfxGeometry.spline(base, first, second, heel);
            VfxGeometry.astralLoft(pose, buffers, 8, 6, finger,
                f -> .078 + .064 * (1 - f), .85, 0xa76628, alpha * .73f, false);
            VfxGeometry.astralArmorPlate(pose, buffers, first.add(0, .12, .03), base.add(0, .17, -.08),
                new Vec3(0, 1, .22), .13, .067, OBSIDIAN, WHITE_GOLD, alpha, false);
            VfxGeometry.astralArmorPlate(pose, buffers, second.add(0, .10, .06), first.add(0, .13, -.06),
                new Vec3(0, 1, .23), .09, .055, BRONZE, WHITE_GOLD, alpha, false);
            curvedArmor(pose, buffers, VfxGeometry.spline(heel, heel.lerp(point, .52).add(0, -.025, .085), point),
                f -> .005 + .106 * (1 - f), 9, 0xa8732e, alpha, alpha * .72f, sign);
        }
    }

    private static void skull(PoseStack pose, MultiBufferSource buffers, float time, float breath, float roar, float alpha) {
        float bone = alpha * .94f;
        DoubleFunction<Vec3> skull = VfxGeometry.spline(
            new Vec3(0, .23, -.79), new Vec3(0, .25, -.29), new Vec3(0, .13, .34),
            new Vec3(0, -.09, 1.19), new Vec3(0, -.13, 1.91));
        VfxGeometry.astralLoft(pose, buffers, 16, 10, skull,
            f -> .24 + .77 * Math.sin(Math.PI * Math.pow(f, .72)), .72, 0xa26726, bone * .80f, false);
        for (int i = 0; i < 5; i++) {
            double z = .18 + i * .34;
            drapedScale(pose, buffers, new Vec3(0, .42 - i * .075, z + .24),
                new Vec3(0, .60 - i * .072, z - .30), new Vec3(0, 1, .07),
                .40 - i * .051, BRONZE, alpha);
        }
        DoubleFunction<Vec3> snoutRidge = VfxGeometry.spline(new Vec3(0, .68, -.49),
            new Vec3(0, .61, .35), new Vec3(0, .35, .91), new Vec3(0, .23, 1.54), new Vec3(0, .08, 1.95));
        VfxGeometry.astralLoft(pose, buffers, 14, 8, snoutRidge,
            f -> .026 + .185 * Math.sin(Math.PI * f), .56, 0xd29238, bone * .89f, false);
        curvedArmor(pose, buffers, VfxGeometry.spline(new Vec3(0, .03, 1.40), new Vec3(0, .33, 1.47),
            new Vec3(0, .61, 1.36), new Vec3(0, .78, 1.13)), f -> .008 + .18 * (1 - f),
            11, BRONZE, bone, alpha * .87f, 1);

        double gape = .16 + .58 * roar + .065 * breath;
        DoubleFunction<Vec3> jaw = VfxGeometry.spline(new Vec3(0, -.43, -.42), new Vec3(0, -.56, .14),
            new Vec3(0, -.55 - gape * .55, .94), new Vec3(0, -.45 - gape, 1.84));
        VfxGeometry.astralLoft(pose, buffers, 12, 8, jaw, f -> .14 + .61 * Math.sin(Math.PI * f), .39, 0x955316, bone * .76f, false);

        for (int sign : new int[]{-1, 1}) {
            DoubleFunction<Vec3> horn = VfxGeometry.spline(mirror(sign, .61, .59, -.36), mirror(sign, 1.05, 1.45, -.69),
                mirror(sign, 1.64, 2.14, -1.33), mirror(sign, 1.53, 2.67, -1.62),
                mirror(sign, 1.20, 3.03, -1.95), mirror(sign, 1.37 + .08 * breath, 3.42, -2.23));
            curvedArmor(pose, buffers, horn, f -> .012 + .34 * Math.pow(1 - f, .86), 19, BRONZE, bone, alpha * .86f, sign);
            for (int i = 0; i < 2; i++) {
                Vec3 fork = horn.apply(.34 + i * .26);
                double reach = i == 0 ? .86 : -.39;
                double sweep = .24 + i * .62;
                DoubleFunction<Vec3> tine = VfxGeometry.spline(fork,
                    fork.add(sign * reach * .38, .23, -sweep * .18),
                    fork.add(sign * reach * .87, .52, -sweep * .63),
                    fork.add(sign * reach, .72 - i * .05, -sweep));
                double width = .17 - i * .041;
                curvedArmor(pose, buffers, tine, f -> .005 + width * Math.pow(1 - f, .84),
                    12, 0x432c18, bone, alpha * .76f, sign);
            }
            drapedScale(pose, buffers, mirror(sign, .56, .34, .83), mirror(sign, 1.20, .84, -.61),
                mirror(sign, .82, .48, .26), .34, BRONZE, alpha);
            DoubleFunction<Vec3> cheek = VfxGeometry.spline(mirror(sign, .82, .45, -.39), mirror(sign, .96, .14, .17),
                mirror(sign, .70, -.18, .88), mirror(sign, .43, -.14, 1.54));
            curvedArmor(pose, buffers, cheek, f -> .085 + .19 * Math.sin(Math.PI * f),
                10, BRONZE, bone, alpha * .70f, sign);

            DoubleFunction<Vec3> eye = VfxGeometry.spline(mirror(sign, .91, .20, .10),
                mirror(sign, .96, .24, .42), mirror(sign, .80, .17, .77));
            VfxGeometry.loft(pose, VfxGeometry.solid(buffers), 12, 8, eye,
                f -> .012 + .114 * Math.sin(Math.PI * f), .58, WHITE_GOLD, alpha);
            rim(pose, buffers, f -> eye.apply(f).add(sign * .095, .015, 0), 11, .073,
                WHITE_GOLD, alpha * .93f, f -> Math.sin(Math.PI * f));
            Vec3 iris = eye.apply(.60).add(sign * .112, -.005, 0);
            VfxGeometry.softOrb(pose, VfxGeometry.hot(buffers), iris, mirror(sign, 1, .13, .08), .32, GOLD, alpha * .64f);
            VfxGeometry.loft(pose, VfxGeometry.solid(buffers), 6, 6,
                f -> iris.add(sign * .040, (f - .51) * .158, .019 * (1 - 2 * f)),
                f -> .029 * Math.sin(Math.PI * f), .65, OBSIDIAN, alpha);
            rim(pose, buffers, f -> eye.apply(f).add(sign * .02, .11 - .065 * f, -.04),
                9, .022, GOLD, alpha * .78f, f -> Math.sin(Math.PI * f));
            rim(pose, buffers, f -> jaw.apply(f).add(sign * (.12 + .56 * Math.sin(Math.PI * f)), .07, .01),
                10, .024, GOLD, alpha * .81f, f -> .25 + .75 * Math.sin(Math.PI * f));

            for (int i = 0; i < 7; i++) {
                double f = .26 + .111 * i;
                double z = -.09 + 1.55 * f;
                Vec3 upper = mirror(sign, .60 - .36 * f * f, -.30, z);
                Vec3 lower = jaw.apply(f).add(sign * (.13 + .49 * Math.sin(Math.PI * f)), .11, 0);
                boolean major = i == 1 || i == 5;
                double length = (major ? .33 : .145 + .025 * (i % 2)) + .057 * roar;
                var teeth = VfxGeometry.solid(buffers);
                VfxGeometry.crystal(pose, teeth, upper, upper.add(-sign * .065, -length, -.09),
                    major ? .077 : .040, 5, WHITE_GOLD, alpha * .92f);
                VfxGeometry.crystal(pose, teeth, lower, lower.add(-sign * .045, length * .65, -.026),
                    major ? .053 : .033, 5, 0xefbb60, alpha * .90f);
            }

            double breeze = Math.sin(time * .058 + sign * .40);
            DoubleFunction<Vec3> whisker = VfxGeometry.spline(mirror(sign, .58, -.15, 1.46),
                mirror(sign, 1.12, -.36, 1.89), mirror(sign, 1.83, -.24, 1.94),
                mirror(sign, 2.37, .17 + .18 * breeze, 1.19), mirror(sign, 2.90, .14 + .29 * breeze, .24),
                mirror(sign, 3.42, -.30 + .35 * breeze, -.57), mirror(sign, 3.82, -.40 + .48 * breeze, -1.47));
            VfxGeometry.astralLoft(pose, buffers, 20, 6, whisker, f -> .005 + .081 * Math.pow(1 - f, .82), .66, GOLD, bone * .78f, false);
            rim(pose, buffers, f -> whisker.apply(f).add(0, .048 * (1 - f), 0), 23, .016,
                WHITE_GOLD, alpha * .74f, f -> 1 - f);
            for (int i = 0; i < 6; i++) {
                double stage = i / 5.0;
                double phase = time * .16 + i * .83 + sign * .31;
                Vec3 root = mirror(sign, .79 - .14 * stage, -.46 - gape * .36 + 1.41 * stage, .46 - 1.04 * stage);
                DoubleFunction<Vec3> plume = f -> root.add(sign * f * (1.21 + .65 * stage + .38 * Math.sin(phase - f * 7)),
                    f * (-.86 + 1.23 * stage + .49 * Math.sin(phase - f * 6)), -(2.2 + stage * .91) * f);
                VfxGeometry.flowRibbon(pose, buffers, 18, plume, new Vec3(0, 1, .31),
                    f -> .025 + (.23 + .18 * stage) * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .21) * (1 - .45 * f),
                    3.6f, i % 3 == 0 ? WHITE_GOLD : GOLD, alpha * .94f, true);
            }
        }
    }

    private static Vec3 mirror(int sign, double x, double y, double z) {
        return new Vec3(sign * x, y, z);
    }

    private static void curvedArmor(PoseStack pose, MultiBufferSource buffers, DoubleFunction<Vec3> path,
                                    DoubleUnaryOperator radius, int steps, int metal, float bodyAlpha, float glow, int sign) {
        VfxGeometry.astralLoft(pose, buffers, steps, 8, path, radius, .82, VfxGeometry.mix(metal, GOLD, .41), bodyAlpha * .76f, false);
        DoubleFunction<Vec3> seam = f -> {
            Vec3 axis = path.apply(Math.min(1, f + .02)).subtract(path.apply(Math.max(0, f - .02))).normalize();
            Vec3 across = axis.cross(new Vec3(sign * .63, .19, .74)).normalize();
            return path.apply(f).add(across.cross(axis).scale(radius.applyAsDouble(f) * 1.025));
        };
        rim(pose, buffers, seam, steps, .041, WHITE_GOLD, glow, f -> .11 + .89 * (1 - f));
    }

    private static void wing(PoseStack pose, MultiBufferSource buffers, int sign, double lift, float time, float alpha) {
        double shoulderBeat = Math.sin(time * .09);
        double elbowBeat = Math.sin(time * .09 - .45);
        double wristBeat = Math.sin(time * .09 - .90);
        Vec3 root = mirror(sign, 1.01, 6.63 + .28 * shoulderBeat, -.47);
        Vec3 elbow = mirror(sign, 2.54 + .27 * elbowBeat, 8.21 + lift * .38 + .76 * elbowBeat, -1.07 + .29 * elbowBeat);
        Vec3 wrist = mirror(sign, 4.37 + .64 * wristBeat, 9.15 + lift + 1.38 * wristBeat, -1.76 + .62 * wristBeat);
        DoubleFunction<Vec3> arm = VfxGeometry.spline(root, elbow, wrist);
        curvedArmor(pose, buffers, arm, f -> .46 - .24 * f, 12, BRONZE, alpha * .76f, alpha * .83f, sign);
        for (Vec3 joint : new Vec3[]{elbow, wrist}) {
            DoubleFunction<Vec3> spur = VfxGeometry.spline(joint, joint.add(sign * .18, .33, -.26),
                joint.add(sign * .22, .80, -.50), joint.add(sign * .07, 1.01, -.75));
            curvedArmor(pose, buffers, spur, f -> .006 + .21 * (1 - f), 10, BRONZE, alpha * .90f, alpha * .70f, sign);
        }
        DoubleFunction<Vec3> prior = null;
        for (int i = 0; i < WING_TIPS.length; i++) {
            Vec3 t = WING_TIPS[i];
            double wingBeat = Math.sin(time * .09 - (i + 3) * .45);
            Vec3 tip = mirror(sign, t.x + .085 * t.x * wingBeat,
                t.y + lift * t.x * .34 + (1.17 + .13 * t.x) * wingBeat, t.z + .94 * wingBeat);
            Vec3 knuckle = wrist.lerp(tip, .43).add(sign * .17, .36 - i * .12, -.33);
            Vec3 bend = wrist.lerp(tip, .76).add(sign * .14, .29 - i * .067, -.15);
            Vec3 secondaryJoint = bend.lerp(tip, .55).add(sign * .06, .13, -.05);
            DoubleFunction<Vec3> rib = VfxGeometry.spline(wrist, knuckle, bend, secondaryJoint, tip);
            double width = .17 - i * .019;
            curvedArmor(pose, buffers, rib, f -> .006 + width * Math.pow(1 - f, .86), 14,
                BRONZE, alpha * .86f, alpha * (i == 0 ? .95f : .78f), sign);
            drapedScale(pose, buffers, bend, knuckle, new Vec3(0, .47, 1), width, OBSIDIAN, alpha);
            if (prior != null) membrane(pose, buffers, prior, rib, wrist, i, time, alpha);
            prior = rib;
            double phase = time * .24 - i * 1.17 + sign * .35;
            double reach = 3.2 - .26 * i;
            for (int j = 0; j < 2; j++) {
                Vec3 quill = rib.apply(.64 + .28 * j);
                int pinion = j;
                double flutter = phase + pinion * 1.2;
                double span = 2.28 - .21 * i + .63 * j;
                DoubleFunction<Vec3> feather = f -> quill.add(sign * f * (.44 + .33 * pinion + .39 * Math.sin(flutter - 5 * f)),
                    f * (.25 - .76 * f + .47 * Math.sin(flutter - 8 * f)), -span * f);
                VfxGeometry.grassBlade(pose, buffers, ClientOptions.highVfx ? 8 : 6, feather, f -> .21 + .12 * pinion, .31,
                    EMBER, GOLD, 0xffb851, WHITE_GOLD, alpha * .83f);
                VfxGeometry.flowRibbon(pose, buffers, 12, feather, new Vec3(0, 1, .31),
                    f -> .04 + .30 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .22), 3.6f,
                    j == 0 ? GOLD : EMBER, alpha * .61f, true);
            }
            int steps = ClientOptions.highVfx ? 14 : 10;
            DoubleFunction<Vec3> streamer = f -> tip.add(sign * f * (.79 + .44 * Math.sin(phase - 5.4 * f)),
                f * (-.74 + .83 * Math.sin(phase - 7.1 * f)), -reach * f);
            VfxGeometry.flowRibbon(pose, buffers, steps, streamer, new Vec3(sign, .8, 0),
                f -> .033 + .62 * Math.sin(Math.PI * f) * (1 - .76 * f),
                f -> (1 - f) * (.66 + .34 * Math.sin(Math.PI * f)), 3.6f, i % 2 == 0 ? GOLD : 0x71d5a0, alpha * .91f, true);
            rim(pose, buffers, streamer, steps, .031, WHITE_GOLD, alpha * .86f,
                f -> VfxGeometry.endFade(f, .24) * (1 - .53 * f));
        }
        DoubleFunction<Vec3> inner = VfxGeometry.spline(wrist, elbow, root, mirror(sign, .82, 5.94, -.54));
        membrane(pose, buffers, prior, inner, wrist, 5, time, alpha);
    }

    private static void membrane(PoseStack pose, MultiBufferSource buffers, DoubleFunction<Vec3> a, DoubleFunction<Vec3> b,
                                 Vec3 root, int index, float time, float alpha) {
        double wind = time * .11 - index * .38;
        int steps = ClientOptions.highVfx ? 14 : 10;
        int strips = ClientOptions.highVfx ? 3 : 2;
        for (int i = 0; i < strips; i++) {
            double left = i / (double) strips;
            double right = (i + 1.0) / strips;
            int color = VfxGeometry.mix(EMBER, GOLD, .70 - .40 * Math.sin(Math.PI * (left + right) * .5));
            VfxGeometry.flowStrip(pose, buffers, steps, f -> membranePoint(a, b, root, left, f, wind),
                f -> membranePoint(a, b, root, right, f, wind),
                f -> Math.sin(Math.PI * f) * (.97 - .38 * f), 2.9f + .4f * index, color, alpha * .79f, false);
        }
        DoubleFunction<Vec3> edge = f -> membranePoint(a, b, root, f, 1, wind)
            .add(0, .11 * Math.sin(17 * f), -.19 * Math.sin(23 * f));
        VfxGeometry.flowRibbon(pose, buffers, steps, edge, new Vec3(0, 0, 1),
            f -> .09 + .34 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .24),
            2.4f, EMBER, alpha * .77f, true);
        rim(pose, buffers, edge, steps, .025, GOLD, alpha * .66f, f -> VfxGeometry.endFade(f, .21));
    }

    private static Vec3 membranePoint(DoubleFunction<Vec3> a, DoubleFunction<Vec3> b, Vec3 root, double u, double f, double wind) {
        double scallop = Math.sin(Math.PI * u);
        double teeth = .07 * Math.sin(u * VfxGeometry.TAU * 3);
        return a.apply(f).lerp(b.apply(f), u).lerp(root, scallop * Math.pow(f, 3) * (.24 + teeth))
            .add(0, scallop * f * .28 * Math.sin(wind + f * 7 + u * 4),
                scallop * Math.sin(Math.PI * f) * (.51 + .29 * Math.sin(wind - 6 * f)));
    }

    private static void shoulderSilks(PoseStack pose, MultiBufferSource buffers, int sign, float time, float alpha) {
        for (int i = 0; i < 2; i++) {
            double phase = time * .085 + i * 1.7 + sign * .61;
            double span = 4.4 + i * 1.34;
            DoubleFunction<Vec3> silk = f -> mirror(sign, 1.08 + span * f + .45 * f * Math.sin(phase - f * 7),
                7.18 - (1.25 + span * .20) * f + .68 * f * Math.sin(phase - f * 9), -.12 - 3.08 * f);
            VfxGeometry.flowRibbon(pose, buffers, 24, silk, new Vec3(0, 1, .4),
                f -> .025 + (.24 + span * .027) * Math.sin(Math.PI * f),
                f -> .88 * VfxGeometry.endFade(f, .22), 2.1f, i == 0 ? 0x2cbd8a : 0xffd99a, alpha * .71f, false);
            if (i == 1) rim(pose, buffers, silk, 21, .032, WHITE_GOLD, alpha * .43f, f -> VfxGeometry.endFade(f, .22));
        }
    }

    private static void rim(PoseStack pose, MultiBufferSource buffers, DoubleFunction<Vec3> path, int steps,
                            double width, int color, float alpha, DoubleUnaryOperator taper) {
        VfxGeometry.wire(pose, VfxGeometry.hot(buffers), steps, path,
            f -> width * taper.applyAsDouble(f), color, alpha);
    }

    private static void mist(PoseStack pose, MultiBufferSource buffers, float time, float roar, float alpha) {
        int steps = ClientOptions.highVfx ? 18 : 12;
        for (int i = 0; i < 4; i++) {
            double phase = i * Math.PI * .5 - time * .021;
            double radius = 3.0 + (i % 2) * 2.7 + .42 * roar;
            double height = .39 + (i % 2) * 1.16;
            DoubleFunction<Vec3> wave = f -> VfxGeometry.polar(
                radius + .72 * Math.sin(f * 4.8 + phase), phase + f * 2.40,
                height + .44 * Math.sin(f * 5.7 + phase) + f * (.74 + .63 * roar));
            VfxGeometry.mistWaveRibbon(pose, VfxGeometry.solid(buffers), steps, wave,
                f -> .39 + .65 * Math.sin(Math.PI * f), 0x986339, OBSIDIAN, alpha * .36f);
            VfxGeometry.mistWaveRibbon(pose, VfxGeometry.hot(buffers), steps, f -> wave.apply(f).add(0, .075, 0),
                f -> .067 + .095 * Math.sin(Math.PI * f), GOLD, EMBER, alpha * .19f);
        }
    }
}
