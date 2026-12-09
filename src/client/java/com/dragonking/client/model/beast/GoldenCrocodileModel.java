package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.GoldenCrocodileEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class GoldenCrocodileModel extends BeastModel<GoldenCrocodileEntity> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart[] tail = new ModelPart[3];

    public GoldenCrocodileModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < 4; i++) legs[i] = root.getChild("leg_" + i);
        tail[0] = body.getChild("tail_0");
        tail[1] = tail[0].getChild("tail_1");
        tail[2] = tail[1].getChild("tail_2");
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = pivot(root, "body", 0, 18.0f, 0);
        box(body, "trunk", 0, 0, -5, -3, -7, 10, 6, 16);
        box(body, "scutes", 54, 0, -3.5f, -4.5f, -5.5f, 7, 2, 12);
        PartDefinition head = pivot(body, "head", 0, -.5f, -7.2f);
        box(head, "skull", 0, 24, -4, -2.5f, -6, 8, 5, 7);
        box(head, "snout", 32, 24, -3, -.6f, -15, 6, 3, 10);
        PartDefinition jaw = pivot(head, "jaw", 0, 1.8f, -5.0f);
        box(jaw, "mandible", 66, 24, -3, 0, -9.8f, 6, 2, 10);
        palate(jaw, -2.5f, 0, -9.5f, 5, 9);
        for (int side : new int[]{-1, 1}) {
            PartDefinition brow = pivot(head, "brow_" + iSide(side), side * 2.8f, -2.6f, -4.8f, 0, -side * .25f, -side * .22f);
            box(brow, "ridge", 0, 56, -1.5f, -1, -1, 3, 2, 2);
            eyeSocket(brow, -1.5f, .62f, -.92f);
            curvedFang(head, "fang_" + iSide(side), side, 2.3f, 1.6f, -13.5f, 3, false);
            toothRow(jaw, side, 2.2f, 0, -9.2f, 1.6f, 5);
        }
        for (int i = 0; i < 4; i++) {
            int side = (i & 1) == 0 ? -1 : 1;
            boolean front = i < 2;
            PartDefinition leg = pivot(root, "leg_" + i, side * 5.2f, 18.5f, front ? -4.5f : 5.5f, 0, 0, -side * .35f);
            box(leg, "limb", 0, 40, -2, -1, -2, 4, 5, 4);
            box(leg, "foot", 18, 40, -2, 3.2f, -3.2f, 4, 2, 5);
        }
        PartDefinition t0 = pivot(body, "tail_0", 0, -.2f, 8.2f);
        box(t0, "seg", 38, 40, -3, -2.5f, 0, 6, 5, 9);
        PartDefinition t1 = pivot(t0, "tail_1", 0, .2f, 8.2f);
        box(t1, "seg", 70, 40, -2, -2, 0, 4, 4, 9);
        PartDefinition t2 = pivot(t1, "tail_2", 0, .2f, 8.2f);
        box(t2, "seg", 98, 40, -1, -1.5f, 0, 2, 3, 8);
        return predatorLayer(mesh);
    }

    private static int iSide(int side) { return side < 0 ? 0 : 1; }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(GoldenCrocodileEntity beast, float limbSwing, float amount, float age) {
        if (beast.isInWater()) {
            for (int i = 0; i < 4; i++) legs[i].xRot = .65f + Mth.sin(age * .25f + i) * .18f;
        } else {
            walk(legs, limbSwing * .85f, Math.min(amount, 1) * .78f);
        }
        float swim = beast.isInWater() ? .28f : .14f;
        float phase = age * .24f + limbSwing * .55f + beast.variant();
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot = Mth.sin(phase - i * .72f) * (swim + amount * .22f);
        }
        snarl(jaw, age, .15f);
    }
}
