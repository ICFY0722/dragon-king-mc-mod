package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.DarkGoldBearEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class DarkGoldBearModel extends BeastModel<DarkGoldBearEntity> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart[][] talons = new ModelPart[2][3];

    public DarkGoldBearModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < 4; i++) legs[i] = root.getChild("leg_" + i);
        for (int paw = 0; paw < 2; paw++) {
            ModelPart gauntlet = legs[paw].getChild("gauntlet");
            for (int claw = 0; claw < 3; claw++) talons[paw][claw] = gauntlet.getChild("claw_" + (claw - 1));
        }
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = pivot(root, "body", 0, 5.2f, 1, -.33f, 0, 0);
        box(body, "hunch", 0, 0, -7, -6, -9, 14, 12, 17);
        box(body, "flanks", 62, 0, -5.5f, -3, 6, 11, 9, 7);
        box(body, "scarred_chest", 40, 128, -9, -4, -10, 18, 11, 2);
        for (int i = 0; i < 4; i++) {
            PartDefinition ridge = pivot(body, "ridge_" + i, 0, -5.5f, -6 + i * 3.8f, -.42f - i * .08f, 0, 0);
            box(ridge, "dorsal_blade", 116, 41, -1.5f, i < 2 ? -5 : -4, -1.5f, 3, 5, 3);
        }
        for (int side : new int[]{-1, 1}) {
            PartDefinition shoulder = pivot(body, "shoulder_" + side, side * 7.6f, -4, -6, -.24f, side * .24f, side * .43f);
            box(shoulder, "armor", 62, 16, -3.5f, -3.5f, -4.5f, 7, 7, 9);
            PartDefinition crest = pivot(shoulder, "crest", side * .9f, -2.5f, -1.4f, -.39f, 0, side * .29f);
            box(crest, "shoulder_blade", 80, 128, -2, -8, -2, 4, 9, 4);
            PartDefinition horn = pivot(crest, "shoulder_horn", 0, -7.2f, -.4f, -.57f, 0, side * .43f);
            box(horn, "hook", 96, 128, -1, -6, -1, 2, 7, 3);
            box(horn, "splinter", 110, 128, -.5f, -8.2f, .25f, 1, 4, 2);
            PartDefinition cheek = pivot(body, "gorget_" + side, side * 5.5f, .5f, -9.2f, .2f, side * -.37f, side * -.32f);
            box(cheek, "armor", 84, 41, -2, -2, -2, 4, 5, 4);
        }
        PartDefinition head = pivot(body, "head", 0, -.6f, -10.8f, .18f, 0, 0);
        box(head, "skull", 94, 16, -4.7f, -4.8f, -5.2f, 9, 7, 8);
        box(head, "snout", 46, 32, -3.1f, -.1f, -9.5f, 6, 4, 6);
        PartDefinition jaw = pivot(head, "jaw", 0, 3.45f, -2.4f);
        box(jaw, "mandible", 70, 32, -3, .8f, -6.5f, 6, 2, 6);
        palate(jaw, -2.5f, .8f, -6.4f, 5, 6);
        for (int side : new int[]{-1, 1}) {
            PartDefinition brow = pivot(head, "brow_" + side, side * 2.7f, -2.95f, -5.2f, -.19f, -side * .34f, -side * .36f);
            box(brow, "brow_armor", 46, 42, -2.3f, -1.3f, -1.25f, 5, 2, 3);
            eyeSocket(brow, -1.5f, .6f, -1.15f);
            PartDefinition ear = pivot(head, "ear_" + side, side * 3.8f, -3.6f, 1, -.47f, 0, side * .5f);
            box(ear, "razor_ear", 120, 31, -1, -2.8f, -.6f, 2, 3, 2);
            curvedFang(head, "fang_" + side, side, 2.25f, 2.45f, -8.9f, 3, false);
            curvedFang(jaw, "tusk_" + side, side, 3.1f, 1.15f, -5.2f, 5, true);
            toothRow(jaw, side, 1.9f, .8f, -6.2f, 1.35f, 4);
        }
        for (int i = 0; i < 4; i++) {
            boolean front = i < 2;
            PartDefinition leg = pivot(root, "leg_" + i, i % 2 == 0 ? -6.35f : 6.35f, front ? 7.2f : 11.8f,
                front ? -7 : 8.5f, front ? -.12f : -.23f, 0, 0);
            if (front) {
                box(leg, "forearm", 40, 144, -3.5f, -.5f, -3.1f, 7, 14, 6);
                PartDefinition paw = pivot(leg, "gauntlet", 0, 12.7f, -.7f, .13f, 0, 0);
                box(paw, "gauntlet_plate", 72, 145, -4, -.7f, -4, 8, 5, 7);
                for (int j = -1; j <= 1; j++) {
                    PartDefinition claw = pivot(paw, "claw_" + j, j * 2.18f, 1.45f, -2.9f, -.22f, -j * .14f, 0);
                    box(claw, "claw_base", 100, 41, -1, -1.4f, -5.5f, 2, 3, 6);
                    PartDefinition hook = pivot(claw, "hook", 0, .1f, -5, .49f, 0, 0);
                    box(hook, "claw_edge", 24, 44, -.6f, -.85f, j == 0 ? -3.5f : -3, 1, 2, 4);
                }
            } else {
                box(leg, "hind_paw", 104, 145, -2.7f, -.6f, -2.9f, 5, 12, 6);
            }
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    public void translateToPaw(PoseStack pose, int paw) {
        legs[paw].translateAndRotate(pose);
        legs[paw].getChild("gauntlet").translateAndRotate(pose);
    }

    public void translateToTalon(PoseStack pose, int paw, int claw) {
        talons[paw][claw].translateAndRotate(pose);
    }

    @Override
    protected void animate(DarkGoldBearEntity beast, float limbSwing, float amount, float age) {
        walk(legs, limbSwing * .62f, amount * .73f);
        body.y += Mth.sin(limbSwing * 1.24f) * amount * .55f;
        body.xRot -= attackTime * .20f;
        head.xRot += beast.isAggressive() ? .15f : .03f * Mth.sin(age * .12f);
        snarl(jaw, age, .25f);
        legs[beast.variant() == 1 ? 1 : 0].xRot -= Mth.sin(attackTime * Mth.PI) * 1.1f;
    }
}
