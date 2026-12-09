package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.BloodBatEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class BloodBatModel extends BeastModel<BloodBatEntity> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart[] wings = new ModelPart[2];
    private final ModelPart[] outerWings = new ModelPart[2];
    private final ModelPart[] ears = new ModelPart[2];

    public BloodBatModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        tail = body.getChild("tail");
        for (int i = 0; i < wings.length; i++) {
            wings[i] = body.getChild("wing_" + i);
            outerWings[i] = wings[i].getChild("outer");
            ears[i] = head.getChild("ear_" + i);
        }
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 15.5f, 0);
        box(body, "fur", 0, 0, -3.2f, -2.7f, -4, 6, 6, 9);
        PartDefinition tail = pivot(body, "tail", 0, 2, 3.2f, -.32f, 0, 0);
        box(tail, "uropatagium", 32, 0, -2.5f, -.5f, 0, 5, 1, 6);
        box(tail, "tip", 56, 0, -.5f, -.4f, 4.4f, 1, 1, 3);
        PartDefinition head = pivot(body, "head", 0, -1.45f, -3.8f);
        box(head, "mask", 0, 20, -3.6f, -3, -5.1f, 7, 6, 6);
        box(head, "nose", 30, 20, -1.55f, -.55f, -6.05f, 3, 2, 2);
        PartDefinition jaw = pivot(head, "jaw", 0, 1.5f, -.9f);
        box(jaw, "mouth", 43, 20, -2.5f, 0, -4.6f, 5, 2, 5);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            PartDefinition brow = pivot(head, "brow_" + i, side * 2f, -2.05f, -5.18f, 0, -side * .19f, -side * .39f);
            box(brow, "guard", 100, 108, -1.65f, -1, -1, 3, 2, 2);
            eyeSocket(brow, -1.5f, .78f, -.94f);
            box(head, "fang_" + i, 76, 20, side * 1.89f - .5f, 1, -5.65f, 1, 2, 1);
            PartDefinition ear = pivot(head, "ear_" + i, side * 2.3f, -2.2f, -.6f, -.48f, 0, side * .39f);
            box(ear, "radar", 86, 0, -1.5f, -3.7f, -.85f, 3, 5, 2);
            box(ear, "lobe", 99, 0, -.55f, -4.95f, -.52f, 1, 2, 1);
            PartDefinition claw = pivot(body, "hind_claw_" + i, side * 1.9f, 2.2f, 3.9f, -.54f, 0, 0);
            box(claw, "heel", 86, 18, -.9f, 0, -.65f, 2, 4, 2);
            box(claw, "hook", 97, 18, -.65f, 2.8f, -2.15f, 1, 2, 2);

            PartDefinition wing = pivot(body, "wing_" + i, side * 2.8f, -.7f, -2.5f, 0, -side * .28f, side * .12f);
            box(wing, "inner_membrane", 0, 43, side < 0 ? -9 : 0, -.15f, 0, 9, 1, 9, side < 0);
            box(wing, "forearm", 40, 43, side < 0 ? -9 : 0, -.65f, -1.1f, 9, 2, 2);
            box(wing, "thumb", 67, 43, side * 8.4f - .5f, -1.0f, -2.65f, 1, 1, 3);
            PartDefinition outer = pivot(wing, "outer", side * 8.8f, -.25f, .3f, 0, -side * .20f, 0);
            box(outer, "outer_membrane", 0, 65, side < 0 ? -10 : 0, -.12f, .25f, 10, 1, 10, side < 0);
            PartDefinition tip = pivot(outer, "tip", side * 9.8f, -.2f, 1.9f, 0, -side * .25f, 0);
            box(tip, "tip_membrane", 44, 65, side < 0 ? -5 : 0, -.1f, 0, 5, 1, 6, side < 0);
            for (int j = 0; j < 4; j++) {
                PartDefinition spar = pivot(outer, "finger_" + j, side * .25f, -.38f, .3f, 0,
                    side * (1.42f - j * .4f), 0);
                box(spar, "bone", 69, 65, -.45f, -.5f, 0, 1, 1, 11);
            }
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(BloodBatEntity beast, float limbSwing, float amount, float age) {
        float phase = age * 1.28f;
        float gape = Mth.sin(attackTime * Mth.PI);
        body.y += Mth.sin(phase) * .65f;
        body.xRot += Mth.clamp((float) -beast.getDeltaMovement().y, -.38f, .36f);
        tail.xRot += Mth.cos(phase - .65f) * .23f;
        jaw.xRot += gape * .92f;
        for (int i = 0; i < wings.length; i++) {
            int side = i == 0 ? -1 : 1;
            wings[i].zRot += side * (Mth.sin(phase) * .84f - gape * .25f);
            outerWings[i].zRot += side * Mth.sin(phase - .65f) * .62f;
            outerWings[i].yRot += side * Mth.cos(phase) * .18f;
            ears[i].zRot += side * (Mth.sin(age * .29f + i * .31f) * .09f - gape * .14f);
        }
    }
}
