package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.VerdantKirinEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class VerdantKirinModel extends BeastModel<VerdantKirinEntity> {
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart plume;
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart[] hocks = new ModelPart[4];

    public VerdantKirinModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        tail = body.getChild("tail");
        plume = tail.getChild("plume");
        for (int i = 0; i < legs.length; i++) {
            legs[i] = body.getChild("leg_" + i);
            hocks[i] = legs[i].getChild("hock");
        }
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 7, 0);
        box(body, "ribcage", 1, 1, -5, -4, -7, 10, 10, 15);
        box(body, "haunch", 53, 20, -4.5f, -3.5f, 5, 9, 8, 6);
        box(body, "dorsal_ridge", 53, 1, -1.5f, -5, -6, 3, 2, 15);
        PartDefinition neck = pivot(body, "neck", 0, 0, -5.4f, .42f, 0, 0);
        box(neck, "neck", 91, 1, -3.5f, -9, -3.4f, 7, 12, 7);
        for (int i = 0; i < 4; i++) {
            PartDefinition plate = pivot(neck, "mane_" + i, 0, -8 + i * 2.5f, 2.2f, -.48f, 0, 0);
            box(plate, "blade", 1, 41, -2.5f, -1.5f, 0, 5, 3, 6);
        }
        PartDefinition head = pivot(neck, "head", 0, -8.8f, -1.8f, -.42f, 0, 0);
        box(head, "skull", 85, 22, -3.5f, -3.6f, -4.6f, 7, 7, 7);
        box(head, "snout", 43, 36, -2.75f, -.65f, -8, 5, 4, 5);
        box(head, "chin", 107, 45, -1.5f, 2.6f, -7.4f, 3, 2, 3);
        PartDefinition mark = pivot(head, "forehead", 0, -2.8f, -4.75f, -.12f, 0, Mth.PI / 4);
        box(mark, "third_eye", 107, 38, -1, -1, -.7f, 2, 2, 1);
        for (int i = 0; i < 2; i++) {
            int side = i * 2 - 1;
            PartDefinition brow = pivot(head, "brow_" + i, side * 2.45f, -1.9f, -4.5f, 0, -side * .41f, -side * .29f);
            box(brow, "guard", 100, 108, -1.65f, -1, -1, 3, 2, 2);
            box(brow, "eye", 116, 109, -1.45f, .69f, -.92f, 3, 1, 1);
            PartDefinition ear = pivot(head, "ear_" + i, side * 3.25f, -1.7f, 0, -.5f, 0, side * .86f);
            box(ear, "leaf", 43, 47, -1, -5, -.5f, 2, 5, 2);
            PartDefinition antler = pivot(head, "antler_" + i, side * 2.15f, -3.4f, -.55f, -.36f, 0, side * .42f);
            box(antler, "beam", 115, 22, -1.3f, -8, -1, 3, 8, 2);
            PartDefinition crown = pivot(antler, "crown", 0, -7, 0, -.37f, 0, -side * .24f);
            box(crown, "beam", 115, 34, -.9f, -6.1f, -.75f, 2, 7, 2);
            for (int tine = 0; tine < 3; tine++) {
                PartDefinition branch = pivot(antler, "tine_" + tine, 0, -3.5f - tine * 2.1f, 0,
                    tine == 1 ? .65f : -.10f, side * .22f, side * (.92f - tine * .23f));
                box(branch, "facet", 17, 55, -.76f, -5, -.6f, 2, 5, 2);
                box(branch, "needle", 121, 5, -.44f, -6.4f, -.38f, 1, 2, 1);
            }
            for (int row = 0; row < 3; row++) {
                PartDefinition flank = pivot(body, "flank_" + i + "_" + row, side * (4.35f - row * .13f),
                    -1.5f + row * .5f, -4 + row * 4.6f, .16f, side * -.19f, side * -.22f);
                box(flank, "scale", 25, 43, -1.25f, -1.8f, -2.8f, 3, 5, 5);
                box(flank, "lip", 1, 62, -.9f, 2.1f, -.1f, 2, 2, 3);
            }
        }
        for (int i = 0; i < 4; i++) {
            int side = (i & 1) * 2 - 1;
            boolean front = i < 2;
            PartDefinition leg = pivot(body, "leg_" + i, side * 3.7f, 2.6f, front ? -5.2f : 7.2f, front ? -.11f : -.32f, 0, 0);
            box(leg, "thigh", 25, 28, -2, -1, -2, 4, 9, 4);
            box(leg, "guard", 85, 38, -1.5f, .5f, -2.6f, 3, 5, 2);
            PartDefinition hock = pivot(leg, "hock", 0, 7, 0, front ? .18f : .50f, 0, 0);
            box(hock, "shin", 97, 38, -1, 0, -1, 2, 6, 2);
            box(hock, "hoof", 107, 45, -1.5f, 5, -2, 3, 2, 3);
        }
        PartDefinition tail = pivot(body, "tail", 0, -2.2f, 9.4f, -.63f, 0, 0);
        box(tail, "root", 65, 36, -1, -1, 0, 2, 2, 7);
        PartDefinition plume = pivot(tail, "plume", 0, -.2f, 6.3f, .7f, 0, 0);
        box(plume, "sweep", 1, 28, -2, -2, 0, 4, 4, 7);
        box(plume, "point", 1, 52, -1, -2.3f, 6, 2, 3, 5);
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(VerdantKirinEntity beast, float limbSwing, float amount, float age) {
        float phase = limbSwing * .84f;
        float strike = Mth.sin(attackTime * Mth.PI);
        walk(legs, phase, amount * .82f);
        for (int i = 0; i < legs.length; i++) hocks[i].xRot += Math.max(0, -legs[i].xRot) * .58f;
        body.y += Mth.sin(phase * 2) * amount * .48f;
        neck.xRot += Mth.sin(age * .095f) * .028f - strike * .28f;
        tail.yRot += Mth.sin(age * .125f) * (.21f + amount * .17f);
        plume.zRot += Mth.cos(age * .16f - .6f) * .2f;
    }
}
