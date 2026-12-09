package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.ThreeHeadedMastiffEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class ThreeHeadedMastiffModel extends BeastModel<ThreeHeadedMastiffEntity> {
    private final ModelPart[] heads = new ModelPart[3];
    private final ModelPart[] jaws = new ModelPart[3];
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart[] shins = new ModelPart[4];
    private final ModelPart tail;
    private final ModelPart tailFlame;

    public ThreeHeadedMastiffModel(ModelPart root) {
        super(root);
        for (int i = 0; i < 3; i++) {
            ModelPart neck = root.getChild("neck_" + i);
            heads[i] = neck.getChild("head");
            jaws[i] = heads[i].getChild("jaw");
        }
        for (int i = 0; i < 4; i++) {
            legs[i] = root.getChild("leg_" + i);
            shins[i] = legs[i].getChild("shin");
        }
        tail = root.getChild("tail");
        tailFlame = tail.getChild("flame");
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = pivot(root, "body", 0, 8.0f, 1, -.12f, 0, 0);
        box(body, "chest", 0, 0, -5.5f, -5, -8, 11, 10, 14);
        box(body, "rump", 52, 0, -4.5f, -3.8f, 4, 9, 8, 10);
        box(body, "mane", 0, 25, -6.5f, -6.5f, -10, 13, 11, 7);
        for (int i = 0; i < 4; i++) {
            PartDefinition spine = pivot(body, "spine_" + i, 0, -5.2f, -6 + i * 4.5f, -.45f, 0, 0);
            box(spine, "blade", 40, 128, -1, -6.5f, -1.5f, 2, 7, 3);
        }
        float[] headX = {0f, -5.2f, 5.2f};
        float[] headY = {6.2f, 7.2f, 7.2f};
        float[] headYaw = {0f, .28f, -.28f};
        for (int h = 0; h < 3; h++) {
            PartDefinition neck = pivot(root, "neck_" + h, headX[h], headY[h], -9.2f, -.18f, headYaw[h], 0);
            box(neck, "neck_muscle", 42, 25, -2.5f, -2.5f, -7, 5, 5, 8);
            PartDefinition head = pivot(neck, "head", 0, -.5f, -6.8f, .18f, 0, 0);
            box(head, "skull", 70, 25, -3.5f, -4.2f, -5.5f, 7, 7, 8);
            box(head, "snout", 0, 45, -2.5f, -.6f, -10.5f, 5, 3, 6);
            PartDefinition jaw = pivot(head, "jaw", 0, 2.2f, -3.5f);
            box(jaw, "mandible", 24, 45, -2.5f, 0, -6, 5, 2, 6);
            palate(jaw, -2, 0, -5.8f, 4, 5);
            for (int side : new int[]{-1, 1}) {
                PartDefinition ear = pivot(head, "ear_" + side, side * 2.5f, -3.5f, -.2f, -.48f, 0, side * .32f);
                box(ear, "ear", 48, 45, -1, -4, -.8f, 2, 4, 2);
                PartDefinition brow = pivot(head, "brow_" + side, side * 2.2f, -2.6f, -5.4f, -.12f, -side * .35f, -side * .34f);
                box(brow, "guard", 58, 45, -1.5f, -1, -1, 3, 2, 2);
                eyeSocket(brow, -1.5f, .68f, -.98f);
                curvedFang(head, "fang_" + side, side, 1.9f, 1.5f, -9.2f, 3, false);
                toothRow(jaw, side, 1.8f, 0, -5.6f, 1.4f, 3);
            }
        }
        for (int i = 0; i < 4; i++) {
            boolean front = i < 2;
            PartDefinition leg = pivot(root, "leg_" + i, i % 2 == 0 ? -5.0f : 5.0f, front ? 8.5f : 9.2f,
                front ? -6.5f : 8.5f, front ? .08f : -.35f, 0, 0);
            box(leg, "thigh", 70, 45, -2, -1, -2, 4, 9, 4);
            PartDefinition shin = pivot(leg, "shin", 0, 7.5f, 0, front ? -.10f : .52f, 0, 0);
            box(shin, "cannon", 88, 45, -1.5f, 0, -1.5f, 3, 7, 3);
            box(shin, "paw", 102, 45, -2, 5.5f, -3.5f, 4, 2, 5);
        }
        PartDefinition tail = pivot(root, "tail", 0, 8.2f, 12.2f, .42f, 0, 0);
        box(tail, "whip", 0, 60, -1.5f, -1.5f, 0, 3, 3, 10);
        PartDefinition flame = pivot(tail, "flame", 0, -.2f, 9.2f, .35f, 0, 0);
        box(flame, "torch", 28, 60, -1, -2.5f, 0, 2, 4, 7);
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return heads[0]; }

    @Override
    protected void animate(ThreeHeadedMastiffEntity beast, float limbSwing, float amount, float age) {
        walk(legs, limbSwing * .78f, Math.min(amount, 1) * .85f);
        for (int i = 0; i < 4; i++) shins[i].xRot += Math.abs(legs[i].xRot) * .32f;
        for (int i = 0; i < 3; i++) {
            if (i > 0) {
                heads[i].yRot += Mth.sin(age * .12f + i * 2.1f) * .25f;
                heads[i].xRot += Mth.cos(age * .14f + i * 1.6f) * .12f;
            }
            snarl(jaws[i], age + i * 4f, .20f);
        }
        tail.yRot = Mth.sin(age * .18f + beast.variant()) * (.24f + amount * .22f);
        tailFlame.xRot = .22f + Mth.cos(age * .32f) * .18f;
    }
}
