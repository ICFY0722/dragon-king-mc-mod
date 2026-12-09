package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.NetherWolfEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class NetherWolfModel extends BeastModel<NetherWolfEntity> {
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart tailTip;
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart[] shins = new ModelPart[4];

    public NetherWolfModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        tail = root.getChild("tail");
        tailTip = tail.getChild("tip");
        for (int i = 0; i < 4; i++) {
            legs[i] = root.getChild("leg_" + i);
            shins[i] = legs[i].getChild("shin");
        }
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = pivot(root, "body", 0, 8.2f, 1, -.26f, 0, 0);
        box(body, "ribcage", 0, 0, -4, -4.5f, -8, 8, 8, 15);
        box(body, "waist", 88, 0, -2.5f, -3.6f, 4, 5, 4, 10);
        box(body, "mane", 46, 0, -6, -6, -11, 12, 10, 9);
        for (int side : new int[]{-1, 1}) {
            PartDefinition shoulder = pivot(body, "mantle_" + side, side * 5.1f, -3.8f, -6, -.38f, side * .21f, side * .4f);
            box(shoulder, "mantle_blade", 0, 23, -2, -4, -3, 4, 8, 7);
        }
        for (int i = 0; i < 5; i++) {
            PartDefinition spike = pivot(body, "spine_" + i, 0, i < 2 ? -5.8f : -4.2f, -8 + 4 * i, -.41f - i * .065f, 0, 0);
            int height = 11 - i / 2;
            box(spike, "spine_blade", 40, 128, -1, 1 - height, -1.5f, 2, height, 3);
            PartDefinition edge = pivot(spike, "hook", 0, 2 - height, -.4f, -.47f, 0, 0);
            box(edge, "edge", 54, 128, -.5f, -3, -.5f, 1, 4, 2);
        }
        PartDefinition head = pivot(root, "head", 0, 12.3f, -12.4f, .21f, 0, 0);
        box(head, "skull", 88, 15, -3.7f, -4.5f, -5.8f, 7, 7, 8);
        box(head, "snout", 100, 30, -2.7f, -.85f, -12.1f, 5, 3, 8);
        box(head, "nose", 118, 25, -1.85f, -.9f, -12.8f, 4, 2, 1);
        PartDefinition jaw = pivot(head, "jaw", 0, 2.1f, -3);
        box(jaw, "mandible", 72, 30, -2.5f, 1, -8.8f, 5, 2, 9);
        palate(jaw, -2, 1, -8.5f, 4, 8);
        for (int side : new int[]{-1, 1}) {
            PartDefinition ear = pivot(head, "ear_" + side, side * 2.65f, -3.6f, .3f, -.56f, 0, side * .29f);
            box(ear, "razor_ear", 22, 35, -1.25f, -5.2f, -.9f, 3, 5, 2);
            PartDefinition brow = pivot(head, "brow_" + side, side * 2.45f, -2.85f, -5.6f, -.14f, -side * .36f, -side * .39f);
            box(brow, "brow_armor", 0, 38, -1.9f, -1, -1.25f, 4, 2, 3);
            eyeSocket(brow, -1.5f, .75f, -1.09f);
            curvedFang(head, "saber_" + side, side, 2.1f, 1.15f, -10, 4, false);
            toothRow(jaw, side, 1.9f, 1, -8.3f, 1.6f, 4);
        }
        for (int i = 0; i < 4; i++) {
            boolean front = i < 2;
            PartDefinition leg = pivot(root, "leg_" + i, i % 2 == 0 ? -3.9f : 3.9f, front ? 8.9f : 9.4f,
                front ? -7 : 9, front ? .09f : -.44f, 0, 0);
            box(leg, "thigh", 64, 128, -1.6f, -.8f, -1.6f, 3, 10, 4);
            PartDefinition shin = pivot(leg, "shin", 0, 8.1f, 0, front ? -.13f : .66f, 0, 0);
            box(shin, "sinew", 80, 128, -1.1f, 0, -1.1f, 2, 7, 2);
            box(shin, "paw", 72, 19, -1.6f, 4.9f, -3, 3, 2, 5);
            for (int claw = -1; claw <= 1; claw++) {
                PartDefinition hook = pivot(shin, "claw_" + claw, claw, 5.3f, -2.45f, .37f, -.18f * claw, 0);
                box(hook, "claw", 96, 128, -.5f, 0, -2.4f, 1, 1, 3);
            }
        }
        PartDefinition tail = pivot(root, "tail", 0, 8.7f, 12, .38f, 0, 0);
        box(tail, "tail_shaft", 46, 19, -1.5f, -1.5f, 0, 3, 3, 10);
        PartDefinition tip = pivot(tail, "tip", 0, 0, 9, -.35f, 0, 0);
        box(tip, "tail_scythe", 22, 23, -1, -2.4f, 0, 2, 4, 8);
        for (int side : new int[] {-1, 1}) {
            PartDefinition hook = pivot(tip, "scythe_" + side, side * .7f, -1.6f, 6.2f, .91f,
                side * .42f, side * .33f);
            box(hook, "scythe_edge", 40, 144, -.5f, -5, -.5f, 1, 7, 5);
            PartDefinition point = pivot(hook, "barb", 0, -4.6f, 3.2f, .64f, 0, side * .42f);
            box(point, "barb", 54, 128, -.5f, -3, -.5f, 1, 4, 2);
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(NetherWolfEntity beast, float limbSwing, float amount, float age) {
        walk(legs, limbSwing * .75f, Math.min(amount, 1) * .88f);
        for (int i = 0; i < 4; i++) shins[i].xRot += Math.abs(legs[i].xRot) * .35f;
        tail.yRot = Mth.sin(age * .15f + beast.variant()) * (.19f + amount * .24f);
        tailTip.yRot = Mth.sin(age * .15f - .7f) * .28f;
        if (!beast.onGround()) {
            legs[0].xRot -= .38f;
            legs[1].xRot -= .38f;
            legs[2].xRot += .34f;
            legs[3].xRot += .34f;
            tail.xRot -= .2f;
        }
        head.y += amount * .75f;
        snarl(jaw, age, .24f);
    }
}
