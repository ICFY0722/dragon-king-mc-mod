package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.EmeraldSwanEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class EmeraldSwanModel extends BeastModel<EmeraldSwanEntity> {
    private final ModelPart body;
    private final ModelPart neckLower;
    private final ModelPart neckUpper;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart[] wings = new ModelPart[2];
    private final ModelPart[] outerWings = new ModelPart[2];
    private final ModelPart[] feet = new ModelPart[2];

    public EmeraldSwanModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        neckLower = body.getChild("neck_lower");
        neckUpper = neckLower.getChild("neck_upper");
        head = neckUpper.getChild("head");
        tail = body.getChild("tail");
        for (int i = 0; i < 2; i++) {
            wings[i] = body.getChild("wing_" + i);
            outerWings[i] = wings[i].getChild("outer");
            feet[i] = body.getChild("foot_" + i);
        }
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 15.0f, 0);
        box(body, "torso", 0, 0, -4, -3.5f, -6, 8, 7, 13);
        PartDefinition neckLower = pivot(body, "neck_lower", 0, -1.5f, -5.5f, .35f, 0, 0);
        box(neckLower, "stem", 44, 0, -1.5f, -7.5f, -1.5f, 3, 8, 3);
        PartDefinition neckUpper = pivot(neckLower, "neck_upper", 0, -7.2f, 0, -.52f, 0, 0);
        box(neckUpper, "arch", 44, 0, -1.5f, -7.2f, -1.5f, 3, 8, 3);
        PartDefinition head = pivot(neckUpper, "head", 0, -7.0f, -.8f, .18f, 0, 0);
        box(head, "crown", 58, 0, -2.5f, -4.0f, -4.5f, 5, 5, 6);
        box(head, "beak", 82, 0, -1, -1.0f, -8.2f, 2, 2, 4);
        PartDefinition crest = pivot(head, "crest", 0, -3.8f, -1, .32f, 0, 0);
        box(crest, "plume", 96, 0, -1, -2.5f, -.5f, 2, 3, 5);
        PartDefinition tail = pivot(body, "tail", 0, -.5f, 6.8f, .18f, 0, 0);
        for (int i = -1; i <= 1; i++) {
            PartDefinition blade = pivot(tail, "fan_" + i, i * 1.4f, 0, 0, 0, i * .26f, 0);
            box(blade, "feather", 0, 38, -1.5f, -.4f, 0, 3, 1, 7);
        }
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            PartDefinition brow = pivot(head, "brow_" + i, side * 2.1f, -2.2f, -3.6f, 0, -side * .86f, -side * .20f);
            box(brow, "guard", 34, 38, -1.5f, -1, -1, 3, 2, 2);
            eyeSocket(brow, -1.5f, .70f, -.90f);

            PartDefinition wing = pivot(body, "wing_" + i, side * 3.8f, -2.2f, -3.0f, 0, -side * .12f, side * -.12f);
            box(wing, "inner_wing", 0, 24, side < 0 ? -11 : 0, -1, -1.5f, 11, 2, 7, side < 0);
            PartDefinition outer = pivot(wing, "outer", side * 10.2f, 0, .2f, 0, side * -.12f, side * .18f);
            box(outer, "pinion", 38, 24, side < 0 ? -10 : 0, -.8f, -1, 10, 2, 6, side < 0);
            for (int f = 0; f < 4; f++) {
                PartDefinition feather = pivot(outer, "feather_" + f, side * (2.5f + f * 2.1f), 0, 2.2f - f * .4f,
                    0, side * (.45f + f * .14f), 0);
                box(feather, "primary", 72, 24, -1, -.4f, 0, 2, 1, 9);
            }
            PartDefinition foot = pivot(body, "foot_" + i, side * 2.2f, 3.0f, 2.5f, -.32f, 0, 0);
            box(foot, "web", 22, 38, -1, 0, -1.5f, 2, 4, 3);
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(EmeraldSwanEntity beast, float limbSwing, float amount, float age) {
        boolean perched = beast.onGround();
        float flap = Mth.sin(age * .68f);
        body.xRot = perched ? 0f : Mth.clamp((float) -beast.getDeltaMovement().y * .7f, -.32f, .32f);
        neckLower.xRot = .35f + Mth.sin(age * .12f) * .08f;
        neckUpper.xRot = -.52f - Mth.sin(age * .12f) * .06f;
        tail.xRot = .18f + Mth.sin(age * .25f) * .10f;
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            if (perched) {
                wings[i].yRot = -side * .95f;
                wings[i].zRot = side * .32f;
                outerWings[i].yRot = -side * .88f;
                feet[i].xRot = Mth.cos(limbSwing + i * Mth.PI) * amount * .55f;
            } else {
                wings[i].zRot = side * flap * .58f;
                outerWings[i].zRot = side * Mth.sin(age * .68f - .65f) * .42f;
                feet[i].xRot = .48f;
            }
        }
    }
}
