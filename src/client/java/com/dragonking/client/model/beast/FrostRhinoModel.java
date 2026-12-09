package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.FrostRhinoEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class FrostRhinoModel extends BeastModel<FrostRhinoEntity> {
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart[] legs = new ModelPart[4];

    public FrostRhinoModel(ModelPart root) {
        super(root, RenderType::entityTranslucent);
        head = root.getChild("head");
        tail = root.getChild("tail");
        for (int i = 0; i < 4; i++) legs[i] = root.getChild("leg_" + i);
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = pivot(root, "body", 0, 9, 2, -.12f, 0, 0);
        box(body, "core", 0, 0, -7, -6, -11, 14, 13, 21);
        box(body, "rear_plate", 70, 0, -6, -5, 2, 12, 11, 12);
        box(body, "shoulder_crest", 0, 34, -6, -10, -10, 12, 8, 11);
        for (int i = 0; i < 5; i++) {
            int side = i % 2 * 2 - 1;
            PartDefinition spike = pivot(body, "spike_" + i, side * .8f, i < 2 ? -8 : -5, -9 + 4.7f * i,
                -.35f - i * .10f, .67f, side * .14f);
            box(spike, "ice_spire", 40, 128, -2, -11, -2, 4, 13, 4);
            PartDefinition point = pivot(spike, "point", 0, -10.7f, 0, -.22f, -.43f, side * .18f);
            box(point, "ice_point", 56, 128, -1, -5, -1, 2, 6, 2);
            box(spike, "split_crystal", 66, 128, side * 1.8f - 1, -6.6f, -.9f, 2, 7, 2);
        }
        for (int side : new int[]{-1, 1}) {
            for (int i = 0; i < 3; i++) {
                PartDefinition plate = pivot(body, "flank_" + side + "_" + i, side * (i == 2 ? 5.9f : 7.25f), -2.5f,
                    -8 + 7 * i, -.2f + i * .12f, -side * .28f, side * (.44f - .10f * i));
                box(plate, "glacial_plate", 82, 44, -2, -5, -4, 4, 10, 8);
            }
        }
        PartDefinition head = pivot(root, "head", 0, 13, -12.25f, .25f, 0, 0);
        box(head, "skull", 70, 23, -4.7f, -5.5f, -9.6f, 9, 9, 12);
        box(head, "muzzle", 24, 59, -3.6f, .2f, -14, 7, 4, 8);
        box(head, "jaw_guard", 46, 44, -4.2f, 2, -12.2f, 8, 5, 10);
        PartDefinition horn = pivot(head, "nasal_horn", 0, 1, -11.4f, 1.18f, .06f, 0);
        box(horn, "horn_keel", 80, 128, -2.4f, -14, -2.5f, 5, 15, 5);
        PartDefinition facet = pivot(horn, "facet", 0, -12.6f, 0, .25f, -.55f, .10f);
        box(facet, "horn_facet", 102, 128, -1.55f, -7, -1.65f, 3, 8, 3);
        PartDefinition tip = pivot(facet, "tip", 0, -6.5f, -.2f, .23f, .38f, -.10f);
        box(tip, "horn_tip", 116, 128, -.7f, -6, -.65f, 1, 7, 2);
        for (int side : new int[]{-1, 1}) {
            PartDefinition brow = pivot(head, "brow_" + side, side * 3.35f, -3.05f, -8.7f, -.22f, -side * .62f, -side * .34f);
            box(brow, "brow_armor", 106, 59, -2.35f, -2.7f, -1.45f, 5, 4, 4);
            eyeSocket(brow, -1.5f, 1.08f, -1.42f);
            PartDefinition tusk = pivot(head, "tusk_" + side, side * 3.7f, 3, -8.2f, 1.27f, side * -.35f, side * .18f);
            box(tusk, "blade", 62, 147, -1.4f, -8, -1.6f, 3, 9, 3);
            PartDefinition curve = pivot(tusk, "curve", 0, -7.1f, 0, -.45f, 0, side * -.24f);
            box(curve, "tip", 76, 147, -.7f, -4.9f, -.75f, 1, 6, 2);
        }
        for (int i = 0; i < 4; i++) {
            PartDefinition leg = pivot(root, "leg_" + i, i % 2 == 0 ? -5.7f : 5.7f, 14, i < 2 ? -6.5f : 9);
            box(leg, "pillar", 0, 53, -2.8f, -2, -3, 6, 10, 6);
            box(leg, "hoof", 54, 59, -3, 7, -4, 6, 3, 5);
        }
        PartDefinition tail = pivot(root, "tail", 0, 9, 14, -.36f, 0, 0);
        box(tail, "tail_shaft", 46, 34, -1.5f, -1, 0, 3, 2, 7);
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(FrostRhinoEntity beast, float limbSwing, float amount, float age) {
        walk(legs, limbSwing * .63f, amount * .68f);
        tail.yRot += Mth.sin(age * .13f) * .22f;
        head.xRot += Mth.sin(limbSwing * .63f) * amount * .10f + attackTime * .38f;
    }
}
