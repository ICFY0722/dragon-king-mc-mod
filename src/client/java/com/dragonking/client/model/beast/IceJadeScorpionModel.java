package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.IceJadeScorpionEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class IceJadeScorpionModel extends BeastModel<IceJadeScorpionEntity> {
    private final ModelPart head;
    private final ModelPart[] legs = new ModelPart[6];
    private final ModelPart[] feet = new ModelPart[6];
    private final ModelPart[] pincers = new ModelPart[2];
    private final ModelPart[] jaws = new ModelPart[2];
    private final ModelPart[] tail = new ModelPart[4];
    private final ModelPart stinger;

    public IceJadeScorpionModel(ModelPart root) {
        super(root, RenderType::entityTranslucent);
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        for (int i = 0; i < legs.length; i++) {
            legs[i] = body.getChild("leg_" + i);
            feet[i] = legs[i].getChild("foot");
        }
        for (int i = 0; i < pincers.length; i++) {
            pincers[i] = body.getChild("pincer_" + i);
            jaws[i] = pincers[i].getChild("claw").getChild("jaw");
        }
        tail[0] = body.getChild("tail_0");
        for (int i = 1; i < tail.length; i++) tail[i] = tail[i - 1].getChild("tail_" + i);
        stinger = tail[3].getChild("stinger");
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 18, 0);
        box(body, "belly", 0, 0, -5, -1, -6, 10, 5, 13);
        box(body, "carapace", 50, 0, -6.5f, -4.5f, -5.5f, 13, 5, 12);
        for (int i = 0; i < 3; i++) {
            PartDefinition plate = pivot(body, "plate_" + i, 0, -4.1f + i * .12f, -4.4f + i * 3.3f, -.14f, 0, 0);
            box(plate, "ridge", 0, 21, -5.75f, -1.4f, 0, 12, 2, 3);
        }
        PartDefinition head = pivot(body, "head", 0, -.1f, -5.7f);
        box(head, "frost_guard", 34, 21, -4.25f, -2.8f, -3.8f, 8, 5, 5);
        PartDefinition core = pivot(head, "core", 0, .65f, -3.95f, 0, 0, Mth.PI / 4);
        box(core, "gem", 66, 22, -1.4f, -1.4f, -.85f, 3, 3, 2);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            PartDefinition brow = pivot(head, "brow_" + i, side * 2.65f, -2.14f, -3.98f, 0, -side * .22f, -side * .34f);
            box(brow, "guard", 100, 108, -1.65f, -1, -1, 3, 2, 2);
            eyeSocket(brow, -1.5f, .78f, -.91f);
            PartDefinition arm = pivot(body, "pincer_" + i, side * 4.8f, .4f, -4.9f,
                0, side * -.43f, 0);
            box(arm, "forearm", 0, 35, -1.4f, -1.3f, -5.8f, 3, 3, 6);
            PartDefinition claw = pivot(arm, "claw", 0, 0, -5, .12f, side * .23f, 0);
            box(claw, "palm", 22, 35, -2.7f, -1.65f, -2, 5, 4, 4);
            PartDefinition fixed = pivot(claw, "fixed", side * 1.35f, 0, -1.75f, 0, side * .17f, 0);
            box(fixed, "finger", 43, 35, -1.15f, -1.1f, -5.7f, 2, 3, 6);
            PartDefinition jaw = pivot(claw, "jaw", side * -1.45f, 0, -1.85f, 0, -side * .38f, 0);
            box(jaw, "finger", 43, 35, -.9f, -1.1f, -5.3f, 2, 3, 6);
            for (int j = 0; j < 3; j++) {
                box(fixed, "tooth_" + j, 62, 35, side * -1.22f - .5f, -.48f, -2 - j * 1.45f, 1, 1, 1);
                box(jaw, "tooth_" + j, 62, 35, side * 1.12f - .5f, -.48f, -2 - j * 1.45f, 1, 1, 1);
            }
        }
        for (int i = 0; i < 6; i++) {
            int side = (i & 1) == 0 ? -1 : 1;
            int row = i / 2;
            PartDefinition leg = pivot(body, "leg_" + i, side * 5, .3f, -2.8f + row * 3.15f,
                0, side * (.42f - row * .44f), side * -.35f);
            box(leg, "shank", 0, 48, side < 0 ? -5 : 0, -1, -1, 5, 2, 2);
            PartDefinition foot = pivot(leg, "foot", side * 4.8f, 0, 0, 0, 0, side * 1.26f);
            box(foot, "tibia", 17, 48, side < 0 ? -6 : 0, -.68f, -.8f, 6, 2, 2);
            box(foot, "nail", 36, 48, side * 6.2f - .75f, -.35f, -.5f, 2, 1, 1);
        }
        PartDefinition tail = pivot(body, "tail_0", 0, -.9f, 6, .95f, 0, 0);
        box(tail, "segment", 0, 60, -2.8f, -2.25f, -.45f, 6, 4, 6);
        for (int i = 1; i < 4; i++) {
            tail = pivot(tail, "tail_" + i, 0, 0, 4.8f, i == 1 ? .63f : .51f, 0, 0);
            box(tail, "segment", 26, 60, -2, -1.65f, -.35f, 4, 3, 6);
            box(tail, "keel", 48, 60, -1, -2.23f, .6f, 2, 1, 4);
        }
        PartDefinition stinger = pivot(tail, "stinger", 0, 0, 4.65f, .69f, 0, Mth.PI / 4);
        box(stinger, "diamond", 63, 60, -1.9f, -1.9f, 0, 4, 4, 4);
        box(stinger, "point", 82, 60, -.9f, -.9f, 3.25f, 2, 2, 3);
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(IceJadeScorpionEntity beast, float limbSwing, float amount, float age) {
        float strike = Mth.sin(attackTime * Mth.PI);
        for (int i = 0; i < legs.length; i++) {
            int side = (i & 1) == 0 ? -1 : 1;
            float phase = limbSwing * 1.35f + ((i & 1) + i / 2) * Mth.PI;
            legs[i].yRot += side * Mth.cos(phase) * amount * .39f;
            legs[i].zRot -= side * Math.max(0, Mth.sin(phase)) * amount * .36f;
            feet[i].zRot += side * Mth.cos(phase + .4f) * amount * .2f;
        }
        for (int i = 0; i < pincers.length; i++) {
            int side = i == 0 ? -1 : 1;
            pincers[i].xRot += Mth.cos(age * .16f + i) * .10f - strike * .23f;
            jaws[i].yRot += side * (Mth.sin(age * .24f + i) * .11f + strike * .41f);
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i].xRot += Mth.cos(age * .18f - i * .58f) * .10f + strike * (.12f + i * .055f);
            tail[i].yRot += Mth.sin(age * .14f - i * .49f) * .1f;
        }
        stinger.xRot += strike * .65f;
    }
}
