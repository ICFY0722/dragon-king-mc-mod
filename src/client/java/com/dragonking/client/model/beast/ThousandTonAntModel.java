package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.ThousandTonAntEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class ThousandTonAntModel extends BeastModel<ThousandTonAntEntity> {
    private final ModelPart thorax;
    private final ModelPart head;
    private final ModelPart abdomen;
    private final ModelPart[] mandibles = new ModelPart[2];
    private final ModelPart[] antennae = new ModelPart[2];
    private final ModelPart[] legs = new ModelPart[6];
    private final ModelPart[] shins = new ModelPart[6];

    public ThousandTonAntModel(ModelPart root) {
        super(root);
        thorax = root.getChild("thorax");
        head = thorax.getChild("head");
        abdomen = thorax.getChild("abdomen");
        for (int i = 0; i < 2; i++) {
            mandibles[i] = head.getChild("mandible_" + i);
            antennae[i] = head.getChild("antenna_" + i);
        }
        for (int i = 0; i < 6; i++) {
            legs[i] = thorax.getChild("leg_" + i);
            shins[i] = legs[i].getChild("shin");
        }
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition thorax = pivot(mesh.getRoot(), "thorax", 0, 15.5f, 0);
        box(thorax, "vault", 0, 0, -4, -3.5f, -5, 8, 7, 10);
        PartDefinition abdomen = pivot(thorax, "abdomen", 0, -1.2f, 5.2f, .18f, 0, 0);
        box(abdomen, "gaster", 38, 0, -6, -5.5f, 0, 12, 11, 15);
        PartDefinition head = pivot(thorax, "head", 0, -.5f, -5.5f);
        box(head, "capsule", 94, 0, -4.5f, -3.5f, -6, 9, 7, 7);
        PartDefinition crown = pivot(head, "horn", 0, -3.5f, -3.5f, .42f, 0, 0);
        box(crown, "crest_horn", 24, 20, -1, -5, -1, 2, 6, 2);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            PartDefinition jaw = pivot(head, "mandible_" + i, side * 3.0f, 1.5f, -5.5f, .12f, side * -.28f, 0);
            box(jaw, "pincer", 0, 20, -1.5f, -1, -7.5f, 3, 2, 8);
            PartDefinition ant = pivot(head, "antenna_" + i, side * 2.5f, -2.5f, -5.5f, -.36f, side * -.32f, 0);
            box(ant, "feeler", 0, 32, -.5f, -.5f, -7.5f, 1, 1, 8);
            PartDefinition brow = pivot(head, "brow_" + i, side * 3.2f, -1.8f, -6.2f, 0, -side * .35f, -side * .25f);
            box(brow, "rim", 58, 32, -1.5f, -1, -1, 3, 2, 2);
            eyeSocket(brow, -1.5f, .68f, -.92f);
        }
        for (int i = 0; i < 6; i++) {
            int side = (i & 1) == 0 ? -1 : 1;
            int row = i / 2;
            PartDefinition leg = pivot(thorax, "leg_" + i, side * 4.0f, 1.2f, -3.2f + row * 3.2f,
                0, side * (.35f - row * .38f), side * -.38f);
            box(leg, "thigh", 20, 32, side < 0 ? -6 : 0, -1, -1, 6, 2, 2);
            PartDefinition shin = pivot(leg, "shin", side * 5.8f, 0, 0, 0, 0, side * 1.32f);
            box(shin, "tibia", 38, 32, side < 0 ? -7 : 0, -.8f, -.9f, 7, 2, 2);
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(ThousandTonAntEntity beast, float limbSwing, float amount, float age) {
        float strike = Mth.sin(attackTime * Mth.PI);
        for (int i = 0; i < 6; i++) {
            int side = (i & 1) == 0 ? -1 : 1;
            float phase = limbSwing * 1.4f + ((i & 1) + i / 2) * Mth.PI;
            legs[i].yRot += side * Mth.cos(phase) * amount * .38f;
            legs[i].zRot -= side * Math.max(0, Mth.sin(phase)) * amount * .36f;
            shins[i].zRot -= side * Mth.sin(phase + .6f) * amount * .25f;
        }
        abdomen.xRot = .18f + Mth.sin(age * .14f) * .08f + strike * .22f;
        mandibles[0].yRot = .28f - strike * .48f - .08f * Mth.sin(age * .24f);
        mandibles[1].yRot = -.28f + strike * .48f + .08f * Mth.sin(age * .24f);
        antennae[0].xRot = -.36f + Mth.sin(age * .22f) * .12f;
        antennae[1].xRot = -.36f + Mth.cos(age * .22f) * .12f;
    }
}
