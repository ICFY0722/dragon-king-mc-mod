package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.CrestedPhoenixSerpentEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class CrestedPhoenixSerpentModel extends BeastModel<CrestedPhoenixSerpentEntity> {
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] segments = new ModelPart[6];
    private final ModelPart[] plumes = new ModelPart[3];

    public CrestedPhoenixSerpentModel(ModelPart root) {
        super(root);
        neck = root.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        segments[0] = root.getChild("segment_0");
        for (int i = 1; i < segments.length; i++) segments[i] = segments[i - 1].getChild("segment_" + i);
        for (int i = 0; i < plumes.length; i++) plumes[i] = segments[5].getChild("plume_" + i);
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition neck = pivot(root, "neck", 0, 19.5f, -3, -.28f, 0, 0);
        box(neck, "throat", 0, 0, -2.5f, -9.5f, -2.5f, 5, 11, 5);
        PartDefinition head = pivot(neck, "head", 0, -9, -1.2f, .24f, 0, 0);
        box(head, "skull", 22, 0, -4, -3.5f, -5.2f, 8, 5, 7);
        box(head, "snout", 22, 13, -3, -.8f, -10.2f, 6, 3, 6);
        PartDefinition combA = pivot(head, "comb_front", 0, -3.2f, -6.5f, .32f, 0, 0);
        box(combA, "comb", 54, 0, -1, -5.5f, -1, 2, 6, 4);
        PartDefinition combB = pivot(head, "comb_rear", 0, -3.5f, -2.2f, -.25f, 0, 0);
        box(combB, "comb", 54, 11, -1, -6.8f, -1, 2, 7, 4);
        PartDefinition jaw = pivot(head, "jaw", 0, 2.1f, -.8f);
        box(jaw, "mandible", 90, 0, -3, 0, -8, 6, 2, 8);
        palate(jaw, -2.5f, 0, -7.6f, 5, 7);
        for (int side : new int[]{-1, 1}) {
            PartDefinition hood = pivot(neck, "hood_" + side, side * 2.2f, -7.8f, .3f, .12f, side * -.28f, side * .35f);
            box(hood, "flap", 68, 0, side < 0 ? -8 : 0, -3.5f, -1, 8, 11, 2, side < 0);
            PartDefinition brow = pivot(head, "brow_" + side, side * 2.95f, -2.0f, -5.2f, -.14f, -side * .42f, -side * .30f);
            box(brow, "armor", 90, 12, -1.8f, -1, -1.2f, 4, 2, 3);
            eyeSocket(brow, -1.5f, .72f, -1.12f);
            curvedFang(head, "fang_" + side, side, 2.1f, 1.4f, -9.2f, 4, false);
            toothRow(jaw, side, 2.0f, 0, -7.3f, 1.4f, 4);
        }
        PartDefinition seg = pivot(root, "segment_0", 0, 21.5f, -3);
        box(seg, "body", 0, 24, -3.5f, -2.5f, -1.5f, 7, 5, 7);
        for (int i = 1; i < 6; i++) {
            seg = pivot(seg, "segment_" + i, 0, i == 3 ? .4f : 0, 5.2f, 0, i % 2 == 0 ? .32f : -.35f, 0);
            if (i <= 2) box(seg, "scales", 30, 24, -3, -2, -1.2f, 6, 4, 7);
            else if (i <= 4) box(seg, "scales", 58, 24, -2, -1.5f, -1.2f, 4, 3, 7);
            else box(seg, "scales", 82, 24, -1, -1, -1.2f, 2, 2, 7);
        }
        for (int i = 0; i < 3; i++) {
            int offset = i - 1;
            PartDefinition plume = pivot(seg, "plume_" + i, offset * 1.4f, -.6f, 5.5f, .24f + Math.abs(offset) * .12f,
                offset * .42f, offset * .18f);
            box(plume, "feather", 0, 40, -1.5f, -.5f, 0, 3, 1, 10);
            box(plume, "vane", 28, 40, -1, -.9f, 5, 2, 1, 6);
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(CrestedPhoenixSerpentEntity beast, float limbSwing, float amount, float age) {
        float phase = limbSwing * .95f + age * .10f + beast.variant();
        for (int i = 0; i < segments.length; i++) {
            segments[i].yRot += Mth.sin(phase - i * .68f) * (.22f + .44f * amount);
        }
        neck.yRot += .20f * Mth.sin(phase + .5f);
        neck.xRot += .08f * Mth.sin(age * .14f);
        for (int i = 0; i < plumes.length; i++) {
            plumes[i].xRot += .18f * Mth.sin(age * .25f + i);
            plumes[i].yRot += (i - 1) * .15f + .16f * Mth.cos(phase + i);
        }
        snarl(jaw, age, .18f);
    }
}
