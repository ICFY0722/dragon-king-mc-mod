package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.DreamIcewormEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class DreamIcewormModel extends BeastModel<DreamIcewormEntity> {
    private final ModelPart head;
    private final ModelPart[] segs = new ModelPart[6];

    public DreamIcewormModel(ModelPart root) {
        super(root, RenderType::entityTranslucent);
        segs[0] = root.getChild("seg_0");
        head = segs[0].getChild("head");
        for (int i = 1; i < segs.length; i++) segs[i] = segs[i - 1].getChild("seg_" + i);
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition s0 = pivot(root, "seg_0", 0, 19.5f, -12);
        box(s0, "collar", 42, 0, -5, -4.5f, -3, 10, 9, 8);
        box(s0, "gold_ring", 72, 20, -6, -5, -1, 12, 10, 2);
        PartDefinition head = pivot(s0, "head", 0, .4f, -3.5f);
        box(head, "face", 0, 0, -4, -3.5f, -6, 8, 7, 7);
        PartDefinition horn = pivot(head, "crown_horn", 0, -3.5f, -4.5f, .38f, 0, 0);
        box(horn, "horn", 32, 0, -1, -4.5f, -1, 2, 5, 2);
        for (int side : new int[]{-1, 1}) {
            PartDefinition brow = pivot(head, "brow_" + side, side * 2.8f, -1.5f, -6.2f, 0, -side * .28f, 0);
            box(brow, "rim", 102, 20, -1.5f, -1, -1, 3, 2, 2);
            eyeSocket(brow, -1.5f, .62f, -.92f);
        }
        PartDefinition cur = s0;
        for (int i = 1; i < 6; i++) {
            cur = pivot(cur, "seg_" + i, 0, 0, 6.8f);
            if (i <= 3) {
                box(cur, "body", 0, 20, -5.5f, -5, -1, 11, 10, 8);
                box(cur, "gold_ring", 72, 20, -6, -5.2f, 2, 12, 10, 2);
            } else {
                box(cur, "tail", 40, 20, -4, -3.5f, -1, 8, 7, 7);
            }
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(DreamIcewormEntity beast, float limbSwing, float amount, float age) {
        float phase = age * .20f + limbSwing * .95f + beast.variant();
        for (int i = 0; i < segs.length; i++) {
            segs[i].yRot = Mth.sin(phase - i * .72f) * (.14f + .26f * amount);
            segs[i].y = (i == 0 ? 19.5f : 0f) - Math.max(0f, Mth.cos(phase - i * .85f)) * (.55f + 1.15f * amount);
        }
    }
}
