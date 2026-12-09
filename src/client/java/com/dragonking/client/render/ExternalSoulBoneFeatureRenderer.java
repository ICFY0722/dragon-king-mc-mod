package com.dragonking.client.render;

import com.dragonking.client.ClientSoulState;
import com.dragonking.combat.SoulBoneType;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class ExternalSoulBoneFeatureRenderer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static boolean doll;

    public ExternalSoulBoneFeatureRenderer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    public static void drawDoll(Runnable render) {
        boolean previous = doll;
        doll = true;
        try {
            render.run();
        } finally {
            doll = previous;
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float swing,
                       float swingAmount, float partial, float age, float yaw, float pitch) {
        Minecraft client = Minecraft.getInstance();
        if (player.isSpectator() || player.isInvisible() || !doll && client.options.getCameraType().isFirstPerson()) return;
        var visual = ClientSoulState.visual(player);
        SoulBoneType type = player == client.player ? ClientSoulState.resources().equippedExternalBone()
            : visual == null ? SoulBoneType.NONE : visual.equippedExternalBone();
        if (type == SoulBoneType.NONE) return;

        var effects = ManifestationRenderer.entityEffects();
        boolean capture = VfxBloomPipeline.pauseCapture();
        try {
            if (type == SoulBoneType.EIGHT_SPIDER_LANCES) {
                pose.pushPose();
                try {
                    getParentModel().body.translateAndRotate(pose);
                    float time = doll ? player.tickCount + client.getFrameTime() : age;
                    spiderLances(pose, effects, time, swing, swingAmount, player.getAttackAnim(partial));
                } finally {
                    pose.popPose();
                }
            } else {
                gauntlet(pose, effects, getParentModel().rightArm, -1);
            }
            ManifestationRenderer.finishEntityEffects(effects);
        } finally {
            VfxBloomPipeline.restoreCapture(capture);
        }
    }

    private static void spiderLances(PoseStack pose, MultiBufferSource buffers, float age, float gait, float speed, float attack) {
        int purple = 0x7433b9;
        int crimson = 0xf34668;
        int gold = 0xeaa24e;
        VfxGeometry.astralCrystal(pose, buffers, new Vec3(0, .05, .174), new Vec3(0, .47, .23), .16, 7, 0x43204e, 1, false);
        for (int side : new int[]{-1, 1}) {
            for (int leg = 0; leg < 4; leg++) {
                double sway = .06 * Mth.sin(age * .11f + leg * .9f + side) + .10 * speed * Mth.sin(gait * .7f + leg + side);
                double elevation = -.64 + leg * .45;
                Vec3 root = new Vec3(side * .14, .14 + leg * .075, .185);
                Vec3 shoulder = new Vec3(side * (.49 + leg * .09), elevation * .54 + .11 + sway, .35);
                Vec3 elbow = new Vec3(side * (1.06 + .18 * Math.sin((leg + .5) * Math.PI / 4)), elevation + sway, .48 - attack * .16);
                Vec3 knee = elbow.add(side * .24, .19, -.13 - attack * .12);
                Vec3 tip = knee.add(side * (.21 - .07 * leg), leg == 0 ? -.20 : .28, -.21 - attack * .25);
                VfxGeometry.astralLoft(pose, buffers, 14, 6, VfxGeometry.spline(root, shoulder, elbow),
                    f -> .029 + .035 * Math.sin((1 - f * .72) * Math.PI * .5), .72, purple, 1, false);
                VfxGeometry.astralCrystal(pose, buffers, elbow.lerp(shoulder, .2), elbow.lerp(knee, .45), .056, 5, gold, 1, false);
                VfxGeometry.astralLoft(pose, buffers, 10, 5, VfxGeometry.spline(elbow, knee, tip),
                    f -> .045 * (1 - f) + .001, .61, crimson, 1, false);
                VfxGeometry.astralCrystal(pose, buffers, knee.lerp(tip, .31), tip, .021, 4, 0xffa17c, .83f, true);
            }
        }
    }

    private static void gauntlet(PoseStack pose, MultiBufferSource buffers, ModelPart arm, int side) {
        pose.pushPose();
        try {
            arm.translateAndRotate(pose);
            Vec3 outward = new Vec3(side * .88, 0, -.48);
            Vec3 top = new Vec3(side * .08, .17, -.005);
            Vec3 wrist = new Vec3(side * .15, .62, -.033);
            VfxGeometry.astralArmorPlate(pose, buffers, top, wrist, outward, .29, .087, 0x302226, 0xb98832, 1, false);
            VfxGeometry.astralArmorPlate(pose, buffers, top.add(outward.scale(.069)).add(0, .09, 0),
                wrist.add(outward.scale(.09)), outward, .163, .036, 0x9f6327, 0xffcc66, 1, false);
            for (int finger = 0; finger < 3; finger++) {
                Vec3 root = wrist.add(side * (.075 + finger * .035), -.13 + finger * .05, -.12 + finger * .10);
                Vec3 bend = root.add(side * .13, .32 + finger * .034, 0);
                Vec3 tip = bend.add(side * -.07, .24 + .07 * (finger == 1 ? 1 : 0), -.095);
                VfxGeometry.astralLoft(pose, buffers, 10, 5, VfxGeometry.spline(root, bend, tip),
                    f -> .069 * (1 - f) + .002, .46, 0xa26e32, 1, false);
                VfxGeometry.astralCrystal(pose, buffers, bend.add(outward.scale(.018)), tip, .038, 4, 0xffbd4c, .85f, true);
            }
        } finally {
            pose.popPose();
        }
    }
}
