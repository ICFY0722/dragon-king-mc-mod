package com.dragonking.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class GoldenDragonSpearRenderer {
    private static final int GOLD = 0xe7a638;
    private static final int EDGE = 0xffe28a;
    private static final int BRONZE = 0x855026;

    private GoldenDragonSpearRenderer() {}

    public static void render(PoseStack handPose, MultiBufferSource buffers, boolean firstPerson, boolean left) {
        PoseStack pose = firstPerson ? new PoseStack() : handPose;
        var sightline = firstPerson ? VfxGeometry.protectSightline(pose, Vec3.ZERO, new Vec3(0, 0, -1)) : null;
        pose.pushPose();
        boolean capture = firstPerson && VfxBloomPipeline.pauseCapture();
        try {
            if (firstPerson) {
                // Follow the hand's position while keeping the long blade aimed out of the center of the screen.
                Vector3f hand = handPose.last().pose().getTranslation(new Vector3f());
                int side = left ? -1 : 1;
                // Scale the hand-space mesh and its distance together to keep the same projected size.
                // The extra depth lets the near-field sightline guard preserve the visible shaft and blade.
                pose.scale(2.8f, 2.8f, 2.8f);
                pose.translate(side * Math.max(.46f, side * hand.x), Math.min(-.29f, hand.y), Math.min(-.48f, hand.z));
                pose.mulPose(Axis.ZP.rotationDegrees(-side * 19));
                pose.mulPose(Axis.XP.rotationDegrees(-35));
                pose.scale(.61f, .61f, .61f);
            } else {
                pose.mulPose(Axis.ZP.rotationDegrees(left ? 10 : -10));
                pose.mulPose(Axis.XP.rotationDegrees(25));
            }
            sculpt(pose, buffers);
        } finally {
            if (firstPerson) {
                VfxBloomPipeline.restoreCapture(capture);
                VfxGeometry.restoreSightline(sightline);
            }
            pose.popPose();
        }
    }

    private static void sculpt(PoseStack pose, MultiBufferSource buffers) {
        VfxGeometry.astralLoft(pose, buffers, 20, 8, f -> new Vec3(0, -.88 + 1.52 * f, 0),
            f -> .027 + .008 * Math.pow(Math.sin(f * Math.PI * 19), 2), 1, GOLD, 1, false);
        VfxGeometry.astralLoft(pose, buffers, 12, 8, f -> new Vec3(0, -.19 + .35 * f, 0),
            f -> .039 + .004 * Math.cos(f * Math.PI * 16), 1, BRONZE, 1, false);
        VfxGeometry.astralCrystal(pose, buffers, new Vec3(0, -.81, 0), new Vec3(0, -.99, 0), .051, 6, GOLD, 1, false);
        VfxGeometry.astralCrystal(pose, buffers, new Vec3(0, .67, 0), new Vec3(0, 1.38, 0), .12, 4, GOLD, 1, false);
        VfxGeometry.astralCrystal(pose, buffers, new Vec3(0, .73, -.048), new Vec3(0, 1.33, 0), .068, 4, EDGE, .86f, true);
        VfxGeometry.astralLoft(pose, buffers, 8, 10, f -> new Vec3(0, .52 + f * .19, 0),
            f -> .083 * Math.sin(Math.PI * f), 1, 0xb61c34, 1, false);

        for (int side : new int[]{-1, 1}) {
            // Mirrored dragon jaws cradle the core. Raised horns frame the blade collar.
            var jaw = VfxGeometry.spline(new Vec3(0, .5, 0), new Vec3(side * .15, .53, 0),
                new Vec3(side * .19, .65, -.033), new Vec3(side * .115, .72, -.07));
            VfxGeometry.astralLoft(pose, buffers, 12, 7, jaw, f -> .012 + .041 * Math.sin(Math.PI * f), .78, GOLD, 1, false);
            VfxGeometry.astralCrystal(pose, buffers, jaw.apply(.66), new Vec3(side * .25, .82, .015), .033, 5, EDGE, 1, false);
            VfxGeometry.astralCrystal(pose, buffers, jaw.apply(.85), new Vec3(side * .072, .67, -.094), .022, 4, EDGE, 1, false);
            Vec3 eye = jaw.apply(.72).add(0, .014, -.033);
            VfxGeometry.astralCrystal(pose, buffers, eye, eye.add(-side * .04, .013, -.008), .016, 4, 0xff4642, 1, true);
            VfxGeometry.softOrb(pose, VfxGeometry.hot(buffers), new Vec3(0, .615, side * .074),
                new Vec3(0, 0, side), .077, 0xff4b53, .78f);
        }
    }
}
