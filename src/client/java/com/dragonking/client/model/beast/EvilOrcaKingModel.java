package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.EvilOrcaKingEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class EvilOrcaKingModel extends BeastModel<EvilOrcaKingEntity> {
    private final ModelPart body;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart flukes;
    private final ModelPart[] fins = new ModelPart[2];

    public EvilOrcaKingModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        jaw = body.getChild("jaw");
        tail = body.getChild("tail");
        flukes = tail.getChild("flukes");
        for (int i = 0; i < 2; i++) fins[i] = body.getChild("pectoral_" + i);
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 14.5f, 0);
        box(body, "trunk", 0, 0, -6, -5, -10, 12, 10, 20);
        box(body, "snout", 66, 0, -4.5f, -3.2f, -18, 9, 6, 9);
        PartDefinition jaw = pivot(body, "jaw", 0, 1.8f, -8.5f);
        box(jaw, "mandible", 66, 17, -4, 0, -8.5f, 8, 3, 9);
        palate(jaw, -3.5f, 0, -8.2f, 7, 8);
        PartDefinition dorsal = pivot(body, "dorsal", 0, -4.8f, -1.5f, -.36f, 0, 0);
        box(dorsal, "fin", 0, 32, -1, -10.5f, -1.5f, 2, 11, 7);
        box(dorsal, "peak", 20, 32, -1, -14.5f, .5f, 2, 5, 4);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            PartDefinition brow = pivot(body, "brow_" + i, side * 4.3f, -2.5f, -14.8f, -.08f, -side * 1.15f, -side * .24f);
            box(brow, "patch", 78, 52, -1.5f, -1, -1, 3, 2, 2);
            eyeSocket(brow, -1.5f, .76f, -.90f);
            toothRow(jaw, side, 3.2f, 0, -8.0f, 1.25f, 5);
            PartDefinition fin = pivot(body, "pectoral_" + i, side * 5.6f, 1.8f, -4.5f, 0, -side * .35f, side * .35f);
            box(fin, "paddle", 34, 32, side < 0 ? -9 : 0, -.8f, -.5f, 9, 2, 6, side < 0);
        }
        PartDefinition tail = pivot(body, "tail", 0, -.3f, 9.2f);
        box(tail, "stock", 0, 52, -3.5f, -3, -.6f, 7, 6, 10);
        PartDefinition flukes = pivot(tail, "flukes", 0, 0, 8.8f);
        box(flukes, "caudal_fan", 36, 52, -7, -1, -1, 14, 2, 6);
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return null; }

    @Override
    protected void animate(EvilOrcaKingEntity beast, float limbSwing, float amount, float age) {
        boolean swimming = beast.isInWater();
        float cycle = age * (swimming ? .48f : .30f) + limbSwing * .15f;
        float strike = Mth.sin(attackTime * Mth.PI);
        float pitch = .24f + amount * .28f;
        body.xRot = swimming ? Mth.clamp(beast.getXRot(), -36, 36) * Mth.DEG_TO_RAD : -.08f;
        // Cetacean tail pumps vertically (xRot) rather than shark horizontal sway!
        tail.xRot = Mth.sin(cycle) * pitch + strike * .35f;
        flukes.xRot = Mth.sin(cycle - .7f) * (pitch + .18f) + strike * .42f;
        snarl(jaw, age, .22f);
        for (int i = 0; i < 2; i++) {
            fins[i].zRot = (i == 0 ? -1 : 1) * (.35f + Mth.cos(cycle) * .12f - strike * .15f);
        }
    }
}
