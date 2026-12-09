package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.EmeraldFalconEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class EmeraldFalconModel extends BeastModel<EmeraldFalconEntity> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart bill;
    private final ModelPart tail;
    private final ModelPart[] wings = new ModelPart[2];
    private final ModelPart[] tips = new ModelPart[2];
    private final ModelPart[] talons = new ModelPart[2];

    public EmeraldFalconModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = body.getChild("head");
        bill = head.getChild("bill");
        tail = body.getChild("tail");
        for (int i = 0; i < wings.length; i++) {
            wings[i] = body.getChild("wing_" + i);
            tips[i] = wings[i].getChild("outer");
            talons[i] = body.getChild("talon_" + i);
        }
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 15.25f, 0);
        box(body, "torso", 0, 0, -3.5f, -3.5f, -5, 7, 7, 13);
        box(body, "breast", 43, 0, -2.75f, .5f, -6, 6, 4, 9);
        PartDefinition head = pivot(body, "head", 0, -3.4f, -5.4f, .12f, 0, 0);
        box(head, "crown", 0, 23, -3, -3.5f, -4.5f, 6, 6, 7);
        PartDefinition crest = pivot(head, "crest", 0, -3.2f, -.5f, .38f, 0, 0);
        box(crest, "plume", 29, 23, -1, -1.1f, -1, 2, 2, 7);
        box(crest, "side_plume", 48, 23, -2, -.5f, 0, 4, 1, 5);
        box(head, "upper_beak", 68, 23, -1.5f, -.2f, -7.3f, 3, 2, 3);
        box(head, "hook", 82, 23, -1, .9f, -7.7f, 2, 2, 1);
        PartDefinition bill = pivot(head, "bill", 0, 1.5f, -4.15f);
        box(bill, "lower_beak", 91, 23, -1, 0, -2.6f, 2, 1, 3);
        PartDefinition tail = pivot(body, "tail", 0, .3f, 6.3f, -.13f, 0, 0);
        for (int i = -2; i <= 2; i++) {
            PartDefinition blade = pivot(tail, "blade_" + i, i * .8f, Math.abs(i) * -.2f, -Math.abs(i), 0, i * .20f, 0);
            box(blade, "rectrix", 26, 66, -1, -.3f, 0, 2, 1, 9);
        }
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            PartDefinition brow = pivot(head, "brow_" + i, side * 2.91f, -2.35f, -3.5f, -.12f, -side * 1.06f, -side * .31f);
            box(brow, "guard", 100, 108, -1.65f, -1, -1, 3, 2, 2);
            eyeSocket(brow, -1.5f, .78f, -.91f);
            PartDefinition wing = pivot(body, "wing_" + i, side * 2.9f, -1.9f, -2.2f, 0, -side * .14f, side * -.13f);
            box(wing, "scapulars", 0, 39, side < 0 ? -10 : 0, -1, -1.75f, 10, 2, 7);
            for (int j = 0; j < 4; j++) {
                PartDefinition covert = pivot(wing, "covert_" + j, side * (2 + j * 2), .2f, 3.1f,
                    0, side * (.27f + .05f * j), 0);
                box(covert, "secondary", 36, 39, -1, -.25f, 0, 3, 1, 7);
            }
            PartDefinition outer = pivot(wing, "outer", side * 9, 0, .25f, 0, side * -.14f, side * .2f);
            box(outer, "cover", 58, 39, side < 0 ? -8 : 0, -.55f, -.7f, 8, 2, 4);
            for (int j = 0; j < 5; j++) {
                PartDefinition feather = pivot(outer, "feather_" + j, side * (2.2f + j * 1.28f), j * -.12f, 1.9f - j * .5f,
                    0, side * (.64f + .15f * j), 0);
                box(feather, "primary", 0, 59, -1, -.35f, -Math.abs(j - 3) * .65f, 2, 1, 9);
            }
            PartDefinition talon = pivot(body, "talon_" + i, side * 2.05f, 2.7f, 2.7f, -.54f, 0, 0);
            box(talon, "shin", 54, 66, -.75f, 0, -.6f, 2, 4, 2);
            for (int j = -1; j <= 1; j++) {
                box(talon, "claw_" + j, 64, 66, j * .85f - .5f, 3.15f, -2, 1, 1, 2);
            }
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(EmeraldFalconEntity beast, float limbSwing, float amount, float age) {
        boolean perched = beast.onGround();
        float flap = Mth.sin(age * .86f);
        body.xRot += perched ? -.09f : Mth.clamp((float) -beast.getDeltaMovement().y, -.38f, .38f);
        tail.xRot += Mth.sin(age * .39f) * .12f - attackTime * .2f;
        bill.xRot += Mth.sin(attackTime * Mth.PI) * .55f;
        for (int i = 0; i < wings.length; i++) {
            int side = i == 0 ? -1 : 1;
            if (perched) {
                wings[i].yRot -= side * .94f;
                wings[i].zRot += side * .35f;
                tips[i].yRot -= side * .96f;
                talons[i].xRot += .78f + Mth.cos(limbSwing + i * Mth.PI) * amount * .5f;
            } else {
                wings[i].zRot += side * (flap * (.59f - attackTime * .42f) - attackTime * .52f);
                tips[i].zRot += side * Mth.sin(age * .86f - .65f) * .46f;
                wings[i].yRot += side * attackTime * .26f;
                talons[i].xRot += attackTime * .96f;
            }
        }
    }
}
