package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.GoldenSaintTigerEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class GoldenSaintTigerModel extends BeastModel<GoldenSaintTigerEntity> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart[] tail = new ModelPart[3];

    public GoldenSaintTigerModel(ModelPart root) {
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
        PartDefinition body = pivot(root, "body", 0, 10, 0);
        box(body, "ribs", 0, 0, -5.5f, -4.5f, -7, 11, 9, 16);
        box(body, "haunch", 56, 0, -5, -4, 6, 10, 8, 8);
        box(body, "mantle", 0, 26, -6.5f, -5.2f, -9, 13, 10, 9);
        for (int side : new int[]{-1, 1}) {
            PartDefinition armor = pivot(body, "shoulder_" + side, side * 6.5f, -4.5f, -6, -.22f, 0, side * .32f);
            box(armor, "gold_plate", 0, 48, -2, -2, -3, 4, 6, 6);
        }
        PartDefinition head = pivot(body, "head", 0, -2.5f, -10.5f, .06f, 0, 0);
        box(head, "skull", 46, 26, -4.5f, -4.2f, -5.5f, 9, 8, 8);
        box(head, "snout", 82, 26, -3, -.6f, -9.2f, 6, 4, 5);
        PartDefinition gem = pivot(head, "solar_gem", 0, -3.5f, -5.8f, 0, 0, Mth.PI / 4);
        box(gem, "gem", 106, 26, -1.5f, -1.5f, -.8f, 3, 3, 2);
        PartDefinition jaw = pivot(head, "jaw", 0, 2.8f, -2.4f);
        box(jaw, "mandible", 82, 36, -3, 0, -6.5f, 6, 2, 6);
        palate(jaw, -2.5f, 0, -6.3f, 5, 6);
        for (int side : new int[]{-1, 1}) {
            PartDefinition brow = pivot(head, "brow_" + side, side * 3.1f, -2.2f, -5.6f, 0, -side * .28f, -side * .35f);
            box(brow, "guard", 116, 26, -1.5f, -1, -1, 3, 2, 2);
            eyeSocket(brow, -1.5f, .62f, -.92f);
            PartDefinition ear = pivot(head, "ear_" + side, side * 3.3f, -4.0f, -.4f, -.30f, 0, side * .38f);
            box(ear, "ear", 108, 36, -1, -3.5f, -.7f, 2, 4, 2);
            curvedFang(head, "saber_" + side, side, 2.4f, 1.8f, -8.4f, 4, false);
            toothRow(jaw, side, 2.1f, 0, -6.0f, 1.4f, 4);
        }
        for (int i = 0; i < 4; i++) {
            boolean front = i < 2;
            PartDefinition leg = pivot(root, "leg_" + i, i % 2 == 0 ? -4.5f : 4.5f, 11.2f,
                front ? -6.5f : 8.5f, front ? -.06f : -.22f, 0, 0);
            box(leg, "thigh", 22, 48, -2, -1, -2, 4, 9, 4);
            box(leg, "paw", 40, 48, -2, 7.2f, -3.4f, 4, 5, 5);
        }
        PartDefinition tail = pivot(body, "tail_0", 0, -2, 12.5f, .65f, 0, 0);
        box(tail, "seg", 60, 48, -1.5f, -1.5f, 0, 3, 3, 7);
        PartDefinition t1 = pivot(tail, "tail_1", 0, 0, 6.2f, .42f, 0, 0);
        box(t1, "seg", 60, 48, -1.5f, -1.5f, 0, 3, 3, 7);
        PartDefinition t2 = pivot(t1, "tail_2", 0, 0, 6.2f, .38f, 0, 0);
        box(t2, "seg", 60, 48, -1.5f, -1.5f, 0, 3, 3, 7);
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(GoldenSaintTigerEntity beast, float limbSwing, float amount, float age) {
        walk(legs, limbSwing * .78f, Math.min(amount, 1) * .88f);
        snarl(jaw, age, .18f);
        float sway = Mth.sin(age * .16f + beast.variant());
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += sway * (.18f + .10f * i);
            tail[i].xRot += .09f * Mth.cos(age * .14f + i);
        }
    }
}
