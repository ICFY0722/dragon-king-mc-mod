package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.MandalaSerpentEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class MandalaSerpentModel extends BeastModel<MandalaSerpentEntity> {
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] segments = new ModelPart[6];

    public MandalaSerpentModel(ModelPart root) {
        super(root);
        neck = root.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        segments[0] = root.getChild("segment_0");
        for (int i = 1; i < segments.length; i++) segments[i] = segments[i - 1].getChild("segment_" + i);
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition neck = pivot(root, "neck", 0, 19.8f, -3, -.31f, 0, 0);
        box(neck, "throat", 32, 0, -2.5f, -10, -2.8f, 5, 12, 5);
        PartDefinition head = pivot(neck, "head", 0, -9, -1.3f, .23f, 0, 0);
        box(head, "skull", 0, 0, -4.6f, -3.5f, -5.2f, 9, 5, 7);
        PartDefinition snout = pivot(head, "snout", 0, -.4f, -4.9f, .27f, 0, 0);
        box(snout, "viper_muzzle", 0, 12, -3.4f, -1, -5.8f, 7, 3, 6);
        PartDefinition jaw = pivot(head, "jaw", 0, 2.65f, -.6f);
        box(jaw, "mandible", 80, 0, -3.1f, 0, -9.25f, 6, 2, 9);
        palate(jaw, -2.5f, 0, -9.1f, 5, 8);
        for (int side : new int[]{-1, 1}) {
            PartDefinition hood = pivot(neck, "hood_" + side, 2.15f * side, -8.4f, .4f, .14f, side * -.24f, side * .32f);
            box(hood, "ocellus_panel", 40, 128, side < 0 ? -9 : 0, -3.5f, -1.2f, 9, 12, 2, side < 0);
            for (int i = 0; i < 4; i++) {
                PartDefinition rib = pivot(hood, "hood_spike_" + i, side * (6.8f - i * .55f), -1.75f + i * 2.8f, -.35f,
                    -.27f, side * .24f, side * (.86f + i * .35f));
                box(rib, "hood_blade", 68, 128, -1, -7 + i * .55f, -1, 2, 8, 2);
                PartDefinition barb = pivot(rib, "barb", 0, -5 + i * .5f, 0, -.48f, 0, side * -.39f);
                box(barb, "point", 78, 128, -.5f, -4, -.6f, 1, 5, 1);
            }
            PartDefinition brow = pivot(head, "brow_" + side, side * 3.15f, -2.12f, -5.4f, -.16f, -side * .44f, -side * .34f);
            box(brow, "brow_armor", 26, 17, -1.9f, -1, -1.2f, 4, 2, 3);
            eyeSocket(brow, -1.5f, .72f, -1.18f);
            curvedFang(head, "fang_" + side, side, 2.3f, 1.6f, -9.9f, 5, false);
            toothRow(jaw, side, 2.18f, 0, -8.1f, 1.5f, 4);
        }
        PartDefinition segment = pivot(root, "segment_0", 0, 21.5f, -3);
        box(segment, "diamond_scales", 52, 0, -3.5f, -2.5f, -1.5f, 7, 5, 7);
        box(segment, "dorsal_rune", 88, 128, -1, -3.3f, -.6f, 2, 1, 5);
        for (int i = 1; i < 6; i++) {
            segment = pivot(segment, "segment_" + i, 0, i == 3 ? .5f : 0, 5.3f, 0, i % 2 == 0 ? .38f : -.45f, 0);
            if (i <= 2) box(segment, "diamond_scales", 80, 11, -3, -2, -1.4f, 6, 4, 7);
            else if (i <= 4) box(segment, "diamond_scales", 106, 11, -2, -1.5f, -1.4f, 4, 3, 7);
            else box(segment, "diamond_scales", 110, 0, -1, -1, -1.4f, 2, 2, 7);
            if (i < 5) box(segment, "dorsal_rune", 88, 128, -1, i <= 2 ? -2.8f : -2.3f, -.6f, 2, 1, 5);
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(MandalaSerpentEntity beast, float limbSwing, float amount, float age) {
        float phase = limbSwing * .85f + age * .08f + beast.variant();
        for (int i = 0; i < segments.length; i++) {
            segments[i].yRot += Mth.sin(phase - i * .7f) * (.23f + .46f * amount);
        }
        neck.yRot += .23f * Mth.sin(phase + .5f);
        neck.xRot += .07f * Mth.sin(age * .12f);
        snarl(jaw, age, .22f);
        if (!beast.onGround()) jaw.xRot += .22f;
    }
}
