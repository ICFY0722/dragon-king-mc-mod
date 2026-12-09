package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.EarthKingScorpionEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class EarthKingScorpionModel extends BeastModel<EarthKingScorpionEntity> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart[] legs = new ModelPart[6];
    private final ModelPart[] feet = new ModelPart[6];
    private final ModelPart[] pincers = new ModelPart[2];
    private final ModelPart[] jaws = new ModelPart[2];
    private final ModelPart[] tail = new ModelPart[4];
    private final ModelPart stinger;

    public EarthKingScorpionModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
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
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 16, 0);
        box(body, "abdomen", 1, 1, -7, -2, -6, 14, 6, 16);
        box(body, "carapace", 63, 1, -7.5f, -5, -7, 15, 5, 15);
        for (int row = 0; row < 3; row++) {
            PartDefinition plate = pivot(body, "plate_" + row, 0, -4.8f, -4 + row * 4, -.27f, 0, 0);
            box(plate, "ridge", 49, 38, -6, -2, 0, 12, 3, 3);
            for (int side : new int[] {-1, 1}) {
                PartDefinition shard = pivot(plate, "shard_" + side, side * (2.4f - row * .3f), -1, .85f,
                    -.42f, 0, side * .39f);
                box(shard, "molten_blade", 40, 128, -1, -7 + row, -1, 2, 8, 2);
            }
        }
        PartDefinition head = pivot(body, "head", 0, -1.2f, -6.5f);
        box(head, "face", 95, 23, -5, -3.5f, -4, 10, 6, 5);
        for (int i = 0; i < 2; i++) {
            int side = i * 2 - 1;
            PartDefinition brow = pivot(head, "brow_" + i, side * 2.65f, -1.95f, -3.9f, 0, 0, -side * .33f);
            box(brow, "shield", 19, 51, -2.1f, -1.5f, -.3f, 4, 2, 2);
            eyeSocket(brow, -1.5f, .36f, -.75f);
            PartDefinition arm = pivot(body, "pincer_" + i, side * 6, .9f, -5, 0, -side * .54f, 0);
            box(arm, "forearm", 1, 25, -2, -2, -7, 4, 4, 8);
            PartDefinition claw = pivot(arm, "claw", 0, 0, -6, -.10f, side * .45f, 0);
            box(claw, "gauntlet", 63, 23, -4, -3, -5, 8, 6, 7);
            PartDefinition fixed = pivot(claw, "fixed", side * 2.8f, 0, -4.1f, 0, side * .25f, 0);
            PartDefinition jaw = pivot(claw, "jaw", -side * 2.8f, .15f, -4.1f, 0, -side * .38f, 0);
            for (PartDefinition finger : new PartDefinition[] {fixed, jaw}) {
                box(finger, "blade", 27, 38, -1.6f, -2, -6.1f, 3, 4, 7);
                box(finger, "hook", 81, 38, -1, -.9f, -8, 2, 2, 3);
            }
            for (int tooth = 0; tooth < 3; tooth++) {
                box(fixed, "tooth_" + tooth, 33, 51, -side * 2.0f - .75f, -1.2f, -2 - tooth * 1.5f, 2, 2, 1);
                box(jaw, "tooth_" + tooth, 33, 51, side * 2.0f - .75f, -1.2f, -2 - tooth * 1.5f, 2, 2, 1);
            }
        }
        for (int i = 0; i < 6; i++) {
            int side = (i & 1) * 2 - 1;
            PartDefinition leg = pivot(body, "leg_" + i, side * 6.4f, 1.4f, -3.6f + i / 2 * 4.35f,
                0, side * (.53f - i / 2 * .58f), -side * .33f);
            box(leg, "armored_shank", 49, 46, side < 0 ? -6 : 0, -1.5f, -1.5f, 6, 3, 3);
            box(leg, "elbow_spike", 53, 25, side * 5.6f - 1, -3.5f, -.85f, 2, 3, 2);
            PartDefinition foot = pivot(leg, "foot", side * 5.7f, 0, 0, 0, 0, side * 1.43f);
            box(foot, "shin", 69, 46, side < 0 ? -8 : 0, -1, -1, 8, 2, 2);
            box(foot, "talon", 69, 52, side * 8.1f - 1.3f, -.6f, -.6f, 3, 1, 1);
        }
        PartDefinition tail = pivot(body, "tail_0", 0, -2, 7.5f, .95f, 0, 0);
        box(tail, "segment", 95, 36, -3.2f, -2.5f, 0, 6, 5, 7);
        for (int i = 1; i < 4; i++) {
            tail = pivot(tail, "tail_" + i, 0, 0, i == 1 ? 6 : 5.5f, .64f, 0, 0);
            box(tail, "segment", 27, 25, -2.5f, -2, -.5f, 5, 4, 7);
            box(tail, "barb", 81, 38, -1, 1.8f, 1, 2, 2, 3);
        }
        PartDefinition stinger = pivot(tail, "stinger", 0, 0, 5.8f, .55f, 0, Mth.PI / 4);
        box(stinger, "socket", 1, 39, -2.5f, -2.5f, -.5f, 5, 5, 4);
        box(stinger, "molten_spear", 1, 50, -1.5f, -1.5f, 2, 3, 3, 5);
        box(stinger, "spear_tip", 53, 32, -.5f, -.5f, 6.5f, 1, 1, 3);
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(EarthKingScorpionEntity beast, float limbSwing, float amount, float age) {
        float strike = Mth.sin(attackTime * Mth.PI);
        body.y += strike * 1.1f;
        for (int i = 0; i < legs.length; i++) {
            int side = (i & 1) * 2 - 1;
            float phase = limbSwing * 1.43f + ((i & 1) + i / 2) * Mth.PI;
            legs[i].yRot += side * Mth.cos(phase) * amount * .46f;
            legs[i].zRot -= side * Math.max(0, Mth.sin(phase)) * amount * .31f;
            feet[i].zRot += side * Mth.cos(phase + .42f) * amount * .22f;
        }
        for (int i = 0; i < pincers.length; i++) {
            int side = i * 2 - 1;
            pincers[i].xRot += Mth.cos(age * .13f + i) * .08f + strike * .35f;
            pincers[i].yRot += side * strike * .24f;
            jaws[i].yRot += side * (Mth.sin(age * .19f + i) * .12f + strike * .52f);
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i].xRot += Mth.cos(age * .14f - i * .58f) * .085f + strike * .16f;
            tail[i].yRot += Mth.sin(age * .11f - i * .48f) * .13f;
        }
        stinger.xRot += strike * .46f;
    }
}
