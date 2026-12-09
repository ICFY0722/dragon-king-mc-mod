package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.DemonWhiteSharkEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class DemonWhiteSharkModel extends BeastModel<DemonWhiteSharkEntity> {
    private final ModelPart body;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart fluke;
    private final ModelPart[] fins = new ModelPart[2];

    public DemonWhiteSharkModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        jaw = body.getChild("jaw");
        tail = body.getChild("tail_0");
        fluke = tail.getChild("tail_1");
        for (int i = 0; i < fins.length; i++) fins[i] = body.getChild("pectoral_" + i);
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 15.5f, 0);
        box(body, "trunk", 0, 0, -5, -5, -9, 10, 9, 18);
        box(body, "shoulder", 94, 0, -4, -4.35f, -12.7f, 8, 6, 9);
        box(body, "snout", 58, 0, -4, -3.25f, -17.35f, 8, 5, 8);
        PartDefinition jaw = pivot(body, "jaw", 0, 1.55f, -7.5f);
        box(jaw, "mandible", 58, 16, -4, -.1f, -8, 8, 3, 8);
        box(jaw, "chin", 0, 73, -3, .15f, -9.2f, 6, 2, 2);
        palate(jaw, -3.5f, -.1f, -8.25f, 7, 8);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            PartDefinition brow = pivot(body, "brow_" + i, side * 4.03f, -2.77f, -14.25f, -.08f, -side * 1.18f, -side * .25f);
            box(brow, "guard", 100, 108, -1.65f, -1, -1, 3, 2, 2);
            eyeSocket(brow, -1.5f, .78f, -.91f);
            curvedFang(body, "fang_" + i, side, 3.1f, 1.35f, -15.7f, 3, false);
            toothRow(jaw, side, 3.25f, -.1f, -7.8f, 1.16f, 5);
            for (int j = 0; j < 4; j++) {
                float taper = j * .14f;
                PartDefinition tooth = pivot(body, "upper_tooth_" + i + "_" + j,
                    side * (3.3f - taper), 1.15f + j % 2 * .13f, -10.8f - j * 1.16f, -.24f, 0, side * .18f);
                box(tooth, "tip", 24, 128, -.5f, 0, -.5f, 1, 2 + j % 2, 1);
            }
            PartDefinition fin = pivot(body, "pectoral_" + i, side * 4.5f, 1.3f, -4.0f,
                0, -side * .36f, side * .31f);
            box(fin, "span", 34, 30, side < 0 ? -9 : 0, -.6f, -.3f, 9, 2, 7, side < 0);
            PartDefinition tip = pivot(fin, "tip", side * 7.8f, .12f, 2.1f, 0, -side * .26f, 0);
            box(tip, "edge", 69, 30, side < 0 ? -5 : 0, -.38f, 0, 5, 1, 4, side < 0);
        }
        PartDefinition dorsal = pivot(body, "dorsal", 0, -4.05f, -.2f, -.43f, 0, 0);
        box(dorsal, "fin", 0, 30, -1.1f, -8.5f, -1.7f, 2, 9, 7);
        box(dorsal, "peak", 20, 30, -.6f, -11.15f, .1f, 1, 4, 4);
        PartDefinition tail = pivot(body, "tail_0", 0, -.2f, 8.2f);
        box(tail, "peduncle", 0, 52, -3.5f, -3.1f, -.65f, 7, 6, 10);
        PartDefinition pelvic = pivot(tail, "pelvic", 0, 2.4f, 2.3f, -.42f, 0, 0);
        box(pelvic, "fin", 90, 30, -.85f, 0, -.15f, 2, 4, 5);
        PartDefinition fluke = pivot(tail, "tail_1", 0, -.1f, 8.4f);
        box(fluke, "caudal_root", 36, 52, -2, -2.1f, -.65f, 4, 4, 8);
        PartDefinition upper = pivot(fluke, "upper_lobe", 0, -.8f, 5.25f, -.43f, 0, 0);
        box(upper, "blade", 64, 52, -.9f, -7.6f, -1.3f, 2, 8, 5);
        box(upper, "peak", 80, 52, -.52f, -10.1f, .35f, 1, 3, 3);
        PartDefinition lower = pivot(fluke, "lower_lobe", 0, .65f, 5.15f, .49f, 0, 0);
        box(lower, "blade", 91, 52, -.8f, -.1f, -1.25f, 2, 6, 4);
        box(lower, "peak", 106, 52, -.45f, 5.35f, .45f, 1, 3, 2);
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return null; }

    @Override
    protected void animate(DemonWhiteSharkEntity beast, float limbSwing, float amount, float age) {
        boolean swimming = beast.isInWater();
        float cycle = age * (swimming ? .52f : .33f) + limbSwing * .14f;
        float strike = Mth.sin(attackTime * Mth.PI);
        float sweep = .23f + amount * .26f;
        body.xRot += swimming ? Mth.clamp(beast.getXRot(), -38, 38) * Mth.DEG_TO_RAD : -.11f;
        body.yRot += Mth.sin(cycle + .5f) * .10f;
        body.zRot += swimming ? Mth.sin(cycle) * .09f : Mth.sin(cycle) * .26f;
        tail.yRot += Mth.sin(cycle - .6f) * sweep + strike * .39f;
        fluke.yRot += Mth.sin(cycle - 1.35f) * (sweep + .16f) + strike * .47f;
        snarl(jaw, age, .25f);
        for (int i = 0; i < fins.length; i++) {
            fins[i].zRot += (i == 0 ? -1 : 1) * (Mth.cos(cycle - .65f) * .12f - strike * .15f);
        }
    }
}
