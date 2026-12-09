package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.ShadowEvilTigerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

import java.util.Set;

public final class ShadowEvilTigerModel extends BeastModel<ShadowEvilTigerEntity> {
    private final ModelPart body;
    private final ModelPart shoulders;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart[] paws = new ModelPart[4];
    private final ModelPart[] wings = new ModelPart[2];
    private final ModelPart[] wingtips = new ModelPart[2];
    private final ModelPart[] tail = new ModelPart[5];

    public ShadowEvilTigerModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        shoulders = body.getChild("shoulders");
        head = shoulders.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < 4; i++) {
            legs[i] = (i < 2 ? shoulders : body).getChild("leg_" + i);
            paws[i] = legs[i].getChild("paw");
        }
        for (int i = 0; i < 2; i++) {
            wings[i] = shoulders.getChild("wing_" + i);
            wingtips[i] = wings[i].getChild("wingtip");
        }
        tail[0] = body.getChild("tail_0");
        for (int i = 1; i < tail.length; i++) tail[i] = tail[i - 1].getChild("tail_" + i);
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 10, 0);
        box(body, "sinewy_ribs", 1, 1, -5.5f, -4.5f, -6, 11, 9, 17);
        box(body, "haunch", 57, 39, -5.25f, -3.7f, 6, 11, 9, 7);
        PartDefinition shoulders = pivot(body, "shoulders", 0, -1.5f, -5.8f, .09f, 0, 0);
        box(shoulders, "mantle", 59, 1, -7, -5.1f, -3, 14, 10, 10);
        PartDefinition head = pivot(shoulders, "head", 0, -1.9f, -3.6f, -.16f, 0, 0);
        box(head, "mask", 1, 45, -5, -4.3f, -6.4f, 10, 8, 8);
        box(head, "snout", 67, 57, -3.55f, -.6f, -8.7f, 7, 4, 5);
        box(head, "nose", 1, 90, -1.75f, -.65f, -9.1f, 4, 2, 2);
        PartDefinition evilEye = pivot(head, "evil_eye", 0, -2.7f, -6.7f, -.16f, 0, Mth.PI / 4);
        box(evilEye, "socket", 23, 73, -2, -2, -.18f, 4, 4, 2);
        box(evilEye, "pupil", 8, 128, -1.5f, -1.5f, -.65f, 3, 3, 1);
        PartDefinition jaw = pivot(head, "jaw", 0, 3.2f, -1.9f);
        box(jaw, "mandible", 39, 57, -3, 0, -7, 6, 2, 7);
        palate(jaw, -2.5f, 0, -6.8f, 5, 6);
        for (int i = 0; i < 2; i++) {
            int side = i * 2 - 1;
            PartDefinition brow = pivot(head, "brow_" + i, side * 3.45f, -2.05f, -6.45f, 0, -side * .23f, -side * .4f);
            box(brow, "ridge", 1, 90, -1.8f, -1.1f, -.35f, 4, 2, 2);
            eyeSocket(brow, -1.5f, .53f, -.66f);
            PartDefinition ear = pivot(head, "ear_" + i, side * 3.7f, -3.25f, -.5f, -.22f, 0, side * .42f);
            box(ear, "razor_ear", 117, 39, -1.15f, -4, -.7f, 3, 4, 2);
            box(ear, "tip", 49, 52, -.5f, -5.4f, -.25f, 1, 2, 1);
            curvedFang(head, "saber_" + i, side, 2.85f, 2.6f, -8.4f, 5, false);
            toothRow(jaw, side, 2.15f, 0, -6.6f, 1.45f, 4);
            PartDefinition spine = pivot(shoulders, "blade_" + i, side * 4.6f, -4.5f, 4.8f, -.57f, 0, side * .42f);
            box(spine, "blade", 40, 128, -1, -7.5f, -1.3f, 2, 8, 3);
            PartDefinition wing = pivot(shoulders, "wing_" + i, side * 5.5f, -3.3f, -.7f,
                -.13f, -side * .26f, -side * .45f);
            membrane(wing, 1, 29, 13, side < 0);
            box(wing, "leading_edge", 1, 84, side < 0 ? -13 : 0, -.9f, -1.1f, 13, 2, 2);
            PartDefinition tip = pivot(wing, "wingtip", side * 12.4f, 0, -.15f, 0, -side * .16f, side * .29f);
            membrane(tip, 59, 23, 16, side < 0);
            box(tip, "spar", 23, 68, side < 0 ? -15 : 0, -.7f, -.9f, 15, 1, 2);
            PartDefinition claw = pivot(tip, "wing_claw", side * 1.3f, 0, -1, -.26f, side * .45f, 0);
            box(claw, "thumb", 39, 45, -.72f, -.6f, -3.4f, 2, 1, 4);
        }
        for (int i = 0; i < 4; i++) {
            int side = (i & 1) * 2 - 1;
            boolean front = i < 2;
            PartDefinition leg = pivot(front ? shoulders : body, "leg_" + i, side * 4.7f,
                1.5f, front ? -.2f : 8.1f, front ? -.1f : -.4f, 0, -side * .10f);
            box(leg, "tendon", 95, 39, -2.3f, -2.5f, -2.1f, 5, 9, 5);
            PartDefinition paw = pivot(leg, "paw", 0, 5.7f, .1f, front ? .23f : .56f, 0, 0);
            box(paw, "shin", 109, 12, -1.5f, -.5f, -1.6f, 3, 6, 3);
            box(paw, "pad", 1, 74, -2.5f, 4.8f, -3.8f, 5, 3, 5);
            for (int claw = 0; claw < 3; claw++) {
                box(paw, "claw_" + claw, 23, 63, -1.92f + claw * 1.41f, 5.5f, -4.6f, 1, 1, 2);
            }
        }
        PartDefinition tail = pivot(body, "tail_0", 0, -1.4f, 11.4f, .90f, 0, 0);
        box(tail, "segment", 95, 55, -2.5f, -2.2f, 0, 5, 4, 7);
        for (int i = 1; i < 5; i++) {
            tail = pivot(tail, "tail_" + i, 0, 0, i == 1 ? 6.2f : 4.8f, .51f, 0, 0);
            box(tail, "segment", 1, 63, -1.8f, -1.5f, -.2f, 4, 3, 6);
        }
        PartDefinition blade = pivot(tail, "blade", 0, 0, 5, .53f, 0, .4f);
        box(blade, "scorpion_blade", 109, 1, -1.7f, -2, -.2f, 4, 4, 5);
        box(blade, "blade_tip", 117, 47, -.6f, -1.15f, 3.8f, 1, 2, 4);
        return predatorLayer(mesh);
    }

    private static void membrane(PartDefinition wing, int u, int v, int width, boolean mirror) {
        // The cutout model draws both sides of this single membrane face.
        wing.addOrReplaceChild("membrane", CubeListBuilder.create().texOffs(u, v).mirror(mirror)
            .addBox(mirror ? -width : 0, -.25f, -.5f, width, 0, 14, Set.of(Direction.UP)), PartPose.ZERO);
    }

    @Override protected ModelPart head() { return head; }

    public void translateToHead(PoseStack pose) {
        body.translateAndRotate(pose);
        shoulders.translateAndRotate(pose);
        head.translateAndRotate(pose);
    }

    public void translateToWingTip(PoseStack pose, int wing) {
        body.translateAndRotate(pose);
        shoulders.translateAndRotate(pose);
        wings[wing].translateAndRotate(pose);
        wingtips[wing].translateAndRotate(pose);
        pose.translate((wing * 2 - 1) * 14.6 / 16, 0, 0);
    }

    public void translateToStinger(PoseStack pose) {
        body.translateAndRotate(pose);
        for (ModelPart segment : tail) segment.translateAndRotate(pose);
        tail[tail.length - 1].getChild("blade").translateAndRotate(pose);
        pose.translate(0, 0, .33);
    }

    @Override
    protected void animate(ShadowEvilTigerEntity beast, float limbSwing, float amount, float age) {
        float phase = limbSwing * .86f;
        float strike = Mth.sin(attackTime * Mth.PI);
        walk(legs, phase, .87f * amount);
        for (int i = 0; i < legs.length; i++) paws[i].xRot += Math.max(0, -legs[i].xRot) * .61f;
        body.y += Mth.sin(phase * 2) * amount * .61f;
        shoulders.xRot += strike * .24f;
        snarl(jaw, age, .24f);
        for (int i = 0; i < 2; i++) {
            int side = i * 2 - 1;
            wings[i].zRot += side * (Mth.cos(age * .12f) * .12f - strike * .45f + amount * .24f);
            wingtips[i].zRot += side * (Mth.cos(age * .12f - .55f) * .15f - strike * .16f);
            wingtips[i].yRot += side * amount * .48f;
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i].xRot += Mth.cos(age * .145f - i * .6f) * .11f + strike * .16f;
            tail[i].yRot += Mth.sin(age * .127f - i * .5f) * .16f;
        }
    }
}
