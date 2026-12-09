package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.ManFacedSpiderEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class ManFacedSpiderModel extends BeastModel<ManFacedSpiderEntity> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart abdomen;
    private final ModelPart[] fangs = new ModelPart[2];
    private final ModelPart[] upperLegs = new ModelPart[8];
    private final ModelPart[] lowerLegs = new ModelPart[8];

    public ManFacedSpiderModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = body.getChild("head");
        abdomen = body.getChild("abdomen");
        for (int i = 0; i < fangs.length; i++) fangs[i] = head.getChild("fang_" + i);
        for (int i = 0; i < upperLegs.length; i++) {
            upperLegs[i] = body.getChild("leg_" + i);
            lowerLegs[i] = upperLegs[i].getChild("lower");
        }
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 17.5f, 0);
        box(body, "cephalothorax", 52, 0, -4.5f, -3, -6, 9, 6, 9);
        PartDefinition abdomen = pivot(body, "abdomen", 0, -.7f, 2, -.10f, 0, 0);
        box(abdomen, "mask_shell", 0, 0, -6.5f, -6, 0, 13, 8, 12);
        box(abdomen, "death_mask", 64, 144, -5.5f, -7.1f, 1, 11, 2, 10);
        box(abdomen, "spindle", 0, 22, -2, .6f, 11.5f, 4, 3, 2);
        PartDefinition head = pivot(body, "head", 0, -.1f, -5);
        box(head, "face", 24, 23, -3.5f, -2.5f, -4, 7, 5, 5);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            curvedFang(head, "fang_" + i, side, 2.15f, 1, -3.6f, 3, false);
            PartDefinition brow = pivot(head, "brow_" + i, side * 1.55f, -1.95f, -4.25f, 0, -side * .16f, -side * .39f);
            box(brow, "guard", 100, 108, -1.65f, -1, -1, 3, 2, 2);
            eyeSocket(brow, -1.5f, .78f, -.91f);
            for (int j = 0; j < 3; j++) {
                box(head, "small_eye_" + i + "_" + j, 116, 114, side * (2.5f + j * .33f) - .5f,
                    -2.8f + j * .96f, -4.19f, 1, 1, 1);
            }
        }
        for (int i = 0; i < 8; i++) {
            int side = (i & 1) == 0 ? -1 : 1;
            int row = i / 2;
            PartDefinition upper = pivot(body, "leg_" + i, side * 3.8f, .45f, -5.1f + row * 2.05f,
                0, side * (.76f - row * .52f), side * -.47f);
            box(upper, "thigh", 0, 39, side < 0 ? -7 : 0, -1, -1, 7, 2, 2);
            box(upper, "joint", 20, 39, side * 6.5f - 1, -1.25f, -1.5f, 2, 3, 3);
            PartDefinition lower = pivot(upper, "lower", side * 6.6f, 0, 0, 0, 0, side * 1.37f);
            box(lower, "shin", 0, 47, side < 0 ? -7 : 0, -.85f, -.85f, 7, 2, 2);
            PartDefinition hook = pivot(lower, "hook", side * 6.6f, 0, 0, 0, side * .39f, -side * .32f);
            box(hook, "tip", 40, 128, side < 0 ? -3 : 0, -.5f, -.55f, 3, 1, 1);
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(ManFacedSpiderEntity beast, float limbSwing, float amount, float age) {
        float stride = beast.onClimbable() ? Math.max(amount, .55f) : amount;
        float phase = beast.onClimbable() ? age * .72f : limbSwing * 1.45f;
        for (int i = 0; i < upperLegs.length; i++) {
            int side = (i & 1) == 0 ? -1 : 1;
            float step = phase + ((i & 1) + i / 2) * Mth.PI;
            upperLegs[i].yRot += side * Mth.cos(step) * stride * .36f;
            upperLegs[i].zRot -= side * Math.max(0, Mth.sin(step)) * stride * .4f;
            lowerLegs[i].zRot -= side * Mth.sin(step + .7f) * stride * .29f;
        }
        body.xRot -= beast.onClimbable() ? .24f : 0;
        abdomen.xRot += Mth.sin(age * .17f) * .075f - attackTime * .26f;
        fangs[0].zRot -= attackTime * .48f;
        fangs[1].zRot += attackTime * .48f;
    }
}
