package com.dragonking.client.render;

import com.dragonking.entity.beast.EarthKingScorpionEntity;
import com.dragonking.entity.beast.SpiritBeastEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleFunction;

import static com.dragonking.client.render.VfxGeometry.TAU;
import static com.dragonking.client.render.VfxGeometry.polar;

final class BeastSpecialRenderer {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int[] VIOLET_BLADE = {0xffdfff, 0xd78bff, 0xae42ef, 0x6a21b0, 0x37134d, 0xf398ff};
    private static final int[] CRIMSON_BLADE = {0xffe4ec, 0xff8aac, 0xf74477, 0xb4154d, 0x49142e, 0xff6c9b};

    private BeastSpecialRenderer() {}

    static void render(SpiritBeastEntity beast, PoseStack pose, MultiBufferSource effects, float partial) {
        double progress = Mth.clamp(1 - (beast.specialTicks() - partial) / SpiritBeastEntity.SPECIAL_DURATION, 0, 1);
        float alpha = (float) Math.pow(1 - progress, .8);
        double time = beast.tickCount + partial;
        Vec3 origin = new Vec3(beast.xOld, beast.yOld, beast.zOld).lerp(beast.position(), partial);
        Vec3 target = beast.specialTarget().subtract(origin);
        double eye = beast.getEyeHeight();
        switch (beast.specialKind()) {
            case SpiritBeastEntity.WYRM_BREATH -> breath(pose, effects, new Vec3(0, eye, 0), target, progress, alpha);
            case SpiritBeastEntity.APE_SLAM -> nova(pose, effects, target, progress, alpha, 0x481c72, 0xc883ff, true);
            case SpiritBeastEntity.PYTHON_BEAM -> python(pose, effects, new Vec3(0, beast.getBbHeight() * .72, 0),
                target, time, progress, alpha);
            case SpiritBeastEntity.TIGER_CLEAVE -> cleave(pose, effects, target, beast.getBbHeight(), progress, alpha);
            case SpiritBeastEntity.SCORPION_NOVA -> {
                boolean magma = beast instanceof EarthKingScorpionEntity;
                nova(pose, effects, target, progress, alpha, magma ? 0x942318 : 0x297caa,
                    magma ? 0xffa938 : 0xa3fff2, false);
            }
            case SpiritBeastEntity.THUNDER_ARC -> VfxGeometry.branchingLightning(pose, effects,
                new Vec3(0, eye, 0), target, time * .75, .091, 0x6c29e8, 0xba6cff, 0xf7dcff, alpha);
            case SpiritBeastEntity.PHOENIX_GALE -> phoenixGale(pose, effects, new Vec3(0, eye, 0), target, time, progress, alpha);
            case SpiritBeastEntity.MASTIFF_INFERNO -> breath(pose, effects, new Vec3(0, eye, 0), target, progress, alpha);
            case SpiritBeastEntity.DEMON_EYE_BEAM -> demonEyeBeam(pose, effects, new Vec3(0, eye, 0), target, time, progress, alpha);
            case SpiritBeastEntity.SOLAR_CLEAVE -> solarCleave(pose, effects, target, beast.getBbHeight(), progress, alpha);
            case SpiritBeastEntity.FROST_QUAKE -> nova(pose, effects, target, progress, alpha, 0x1b669e, 0x9cf7ff, true);
            case SpiritBeastEntity.SONIC_TORRENT -> sonicTorrent(pose, effects, new Vec3(0, eye, 0), target, time, progress, alpha);
            default -> { }
        }
    }

    private static void phoenixGale(PoseStack pose, MultiBufferSource effects, Vec3 start, Vec3 end,
                                    double time, double progress, float alpha) {
        Vec3 axis = end.subtract(start).normalize();
        if (axis.lengthSqr() < .001) return;
        Vec3 side = side(axis);
        Vec3 rise = axis.cross(side);
        Vec3 tip = start.lerp(end, Math.min(1, .35 + 4.5 * progress));
        for (int i = 0; i < 3; i++) {
            double phase = time * .5 + i * TAU / 3;
            VfxGeometry.flowRibbon(pose, effects, 20, f -> start.lerp(tip, f)
                    .add(side.scale(Math.cos(phase + f * 9) * .45 * Math.sin(Math.PI * f)))
                    .add(rise.scale(Math.sin(phase + f * 9) * .35 * Math.sin(Math.PI * f))),
                rise, f -> .08 + .16 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .18),
                3.8f, i == 0 ? 0xff4c36 : 0x3ef098, alpha, true);
        }
    }

    private static void demonEyeBeam(PoseStack pose, MultiBufferSource effects, Vec3 start, Vec3 end,
                                     double time, double progress, float alpha) {
        Vec3 axis = end.subtract(start).normalize();
        if (axis.lengthSqr() < .001) return;
        Vec3 side = side(axis);
        Vec3 rise = axis.cross(side);
        Vec3 tip = start.lerp(end, Math.min(1, .38 + 4.8 * progress));
        VfxGeometry.doubleLayerBeam(pose, effects, start, tip, .42, .18, .065,
            0x6a145c, 0xff3b78, 0xffd28a, alpha);
        VfxGeometry.radiantPath(pose, effects, 24, f -> start.lerp(tip, f)
                .add(side.scale(Math.cos(time * .4 + f * 12) * .32 * Math.sin(Math.PI * f)))
                .add(rise.scale(Math.sin(time * .4 + f * 12) * .32 * Math.sin(Math.PI * f))),
            f -> .038 * VfxGeometry.endFade(f, .14), 0xffe4b8, 0x98f564, 0x6a145c, alpha);
    }

    private static void solarCleave(PoseStack pose, MultiBufferSource effects, Vec3 target, double height,
                                    double progress, float alpha) {
        Vec3 forward = target.multiply(1, 0, 1).normalize();
        if (forward.lengthSqr() < .001) forward = new Vec3(0, 0, 1);
        double travel = 1 + 3.8 * progress;
        float yaw = (float) Math.atan2(-forward.z, forward.x);
        int[] goldBlade = {0xfff7dc, 0xffdf72, 0xffaa28, 0xb85a12, 0x5c2608, 0xffe896};
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            try {
                pose.translate(forward.x * travel, height * (.42 + side * .08), forward.z * travel);
                pose.mulPose(Axis.YP.rotation(yaw + side * .20f));
                pose.mulPose(Axis.XP.rotationDegrees(side * (32 + (float) progress * 22)));
                double radius = 2.25 + progress * 1.45;
                VfxGeometry.crescent(pose, effects, radius, .42, 2.2, goldBlade, goldBlade[1], goldBlade[2], alpha);
                VfxGeometry.crescentScar(pose, effects, radius + .12, .42, 2.2, goldBlade[0], goldBlade[5], goldBlade[3], alpha);
            } finally {
                pose.popPose();
            }
        }
    }

    private static void sonicTorrent(PoseStack pose, MultiBufferSource effects, Vec3 start, Vec3 end,
                                     double time, double progress, float alpha) {
        Vec3 axis = end.subtract(start).normalize();
        if (axis.lengthSqr() < .001) return;
        Vec3 side = side(axis);
        Vec3 rise = axis.cross(side);
        Vec3 tip = start.lerp(end, Math.min(1, .40 + 5.0 * progress));
        VfxGeometry.doubleLayerBeam(pose, effects, start, tip, .52, .22, .08,
            0x9e1634, 0xff456a, 0xcff8ff, alpha);
        VfxGeometry.radiantPath(pose, effects, 26, f -> start.lerp(tip, f)
                .add(side.scale(Math.cos(time * .48 + f * 15) * .38 * Math.sin(Math.PI * f)))
                .add(rise.scale(Math.sin(time * .48 + f * 15) * .38 * Math.sin(Math.PI * f))),
            f -> .042 * VfxGeometry.endFade(f, .14), 0xe6fbff, 0x4de6ff, 0xc81e46, alpha);
    }

    private static void breath(PoseStack pose, MultiBufferSource effects, Vec3 mouth, Vec3 end,
                               double progress, float alpha) {
        Vec3 axis = end.subtract(mouth).normalize();
        if (axis.lengthSqr() < .001) return;
        Vec3 side = side(axis);
        Vec3 rise = axis.cross(side);
        double reach = Math.min(11, mouth.distanceTo(end)) * Math.min(1, .30 + 4 * progress);
        for (int jet = 0; jet < 5; jet++) {
            double phase = jet * TAU / 5;
            DoubleFunction<Vec3> ribbon = f -> mouth.add(axis.scale(reach * f))
                .add(side.scale(f * (1.65 * Math.cos(phase) + .50 * Math.sin(f * 10 - progress * 9))))
                .add(rise.scale(f * (1.25 * Math.sin(phase) + .24 * Math.cos(f * 11 + phase))));
            int color = jet % 2 == 0 ? 0xff4a25 : 0xffb845;
            VfxGeometry.flowRibbon(pose, effects, 20, ribbon, jet % 2 == 0 ? rise : side,
                f -> (.10 + .51 * f) * (1 - .52 * f), f -> VfxGeometry.endFade(f, .20), 5.4f, color, alpha, true);
            Vec3 foot = mouth.add(axis.scale(.45));
            VfxGeometry.lightPillar(pose, effects, foot, ribbon.apply(.44), .19, 0xe62e23, 0xffd681, alpha * .59f);
        }
    }

    private static void python(PoseStack pose, MultiBufferSource effects, Vec3 start, Vec3 end, double time,
                               double progress, float alpha) {
        Vec3 axis = end.subtract(start).normalize();
        if (axis.lengthSqr() < .001) return;
        Vec3 side = side(axis);
        Vec3 rise = axis.cross(side);
        Vec3 tip = start.lerp(end, Math.min(1, .37 + 5 * progress));
        VfxGeometry.doubleLayerBeam(pose, effects, start, tip, .49, .21, .075,
            0x1e71dd, 0x48defe, 0xd1fbff, alpha);
        for (int i = 0; i < 2; i++) {
            double phase = time * .43 + i * Math.PI;
            VfxGeometry.radiantPath(pose, effects, 30, f -> {
                double angle = phase + f * 16;
                double spread = (.24 + .42 * f) * Math.sin(Math.PI * f);
                return start.lerp(tip, f).add(side.scale(Math.cos(angle) * spread))
                    .add(rise.scale(Math.sin(angle) * spread));
            }, f -> .045 * VfxGeometry.endFade(f, .12), 0xefffff, 0x5df4fa, 0x437bff, alpha);
        }
    }

    private static void cleave(PoseStack pose, MultiBufferSource effects, Vec3 target, double height,
                               double progress, float alpha) {
        Vec3 forward = target.multiply(1, 0, 1).normalize();
        if (forward.lengthSqr() < .001) forward = new Vec3(0, 0, 1);
        double travel = 1 + 3.7 * progress;
        float yaw = (float) Math.atan2(-forward.z, forward.x);
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            try {
                pose.translate(forward.x * travel, height * (.40 + side * .09), forward.z * travel);
                pose.mulPose(Axis.YP.rotation(yaw + side * .22f));
                pose.mulPose(Axis.XP.rotationDegrees(side * (35 + (float) progress * 20)));
                double radius = 2.15 + progress * 1.4;
                int[] palette = side < 0 ? VIOLET_BLADE : CRIMSON_BLADE;
                VfxGeometry.crescent(pose, effects, radius, .41, 2.1, palette, palette[1], palette[2], alpha);
                VfxGeometry.crescentScar(pose, effects, radius + .12, .41, 2.1, palette[0], palette[5], palette[3], alpha);
            } finally {
                pose.popPose();
            }
        }
    }

    private static void nova(PoseStack pose, MultiBufferSource effects, Vec3 center, double progress, float alpha,
                             int body, int rim, boolean gravity) {
        pose.pushPose();
        try {
            pose.translate(center.x, center.y + .16, center.z);
            double radius = .75 + 4.4 * (1 - Math.pow(1 - progress, 2.3));
            VfxGeometry.shockwave(pose, effects, radius, 40, rim, alpha);
            if (gravity) {
                VfxGeometry.shockwave(pose, effects, radius * .73, 36, body, alpha);
                VfxGeometry.shockwave(pose, effects, radius * .46, 32, rim, alpha * .76f);
            }
            int spikes = gravity ? 12 : 8;
            double lift = Math.min(1, .18 + 4.8 * progress) * (1 - .7 * progress);
            for (int i = 0; i < spikes; i++) {
                double angle = i * TAU / spikes;
                double outward = radius * (gravity && i % 2 == 0 ? .67 : .88);
                Vec3 base = polar(outward, angle, 0);
                Vec3 top = polar(outward + lift * (gravity ? .70 : 1.13), angle + Math.sin(i * 7) * .16,
                    lift * (1.3 + .72 * Math.cos(i * 5)));
                VfxGeometry.astralCrystal(pose, effects, base, top, lift * .36, 5, body, alpha, false);
                VfxGeometry.astralCrystal(pose, effects, base.lerp(top, .45), top.add(0, .15 * lift, 0),
                    lift * .14, 4, rim, alpha, true);
            }
        } finally {
            pose.popPose();
        }
    }

    private static Vec3 side(Vec3 axis) {
        return axis.cross(Math.abs(axis.y) < .96 ? UP : new Vec3(1, 0, 0)).normalize();
    }
}
