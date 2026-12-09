package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.ThunderVineEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class ThunderVineModel extends BeastModel<ThunderVineEntity> {
    private final ModelPart bloom;
    private final ModelPart[] roots = new ModelPart[4];
    private final ModelPart[] tips = new ModelPart[4];

    public ThunderVineModel(ModelPart root) {
        super(root);
        bloom = root.getChild("bloom");
        for (int i = 0; i < 4; i++) {
            roots[i] = bloom.getChild("root_" + i);
            tips[i] = roots[i].getChild("tip");
        }
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition bloom = pivot(mesh.getRoot(), "bloom", 0, 8, 0);
        PartDefinition core = pivot(bloom, "core", 0, 0, 0, 0, Mth.PI / 4, .12f);
        box(core, "heart", 0, 0, -5, -5.5f, -5, 10, 11, 10);
        box(bloom, "calyx", 42, 0, -7, -5, -7, 14, 4, 14);
        for (int i = 0; i < 4; i++) {
            PartDefinition face = pivot(bloom, "face_" + i, 0, 0, 0, 0, i * Mth.HALF_PI, 0);
            box(face, "light", 0, 23, -2.5f, -3.5f, -7.1f, 5, 7, 2);
            PartDefinition petal = pivot(face, "petal", 0, -3.5f, -4, .42f, 0, 0);
            box(petal, "blade", 100, 0, -2, -9, -2.5f, 4, 9, 5);
            PartDefinition shoot = pivot(bloom, "root_" + i, i < 2 ? -4 : 4, 1, i % 2 == 0 ? -4 : 4,
                i % 2 == 0 ? -.35f : .35f, i * Mth.HALF_PI, i < 2 ? .93f : -.93f);
            box(shoot, "stem", 30, 23, -2, 0, -2, 4, 8, 4);
            PartDefinition tip = pivot(shoot, "tip", 0, 7, 0, .44f, 0, 0);
            box(tip, "tendril", 16, 23, -1.5f, 0, -1.5f, 3, 9, 3);
            box(tip, "node", 58, 23, -1.5f, 4, -1.5f, 3, 3, 3);
            PartDefinition barb = pivot(tip, "barb", 0, 8, .4f, -.88f, 0, 0);
            box(barb, "point", 48, 23, -1, 0, -1, 2, 6, 2);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override protected ModelPart head() { return null; }

    @Override
    protected void animate(ThunderVineEntity beast, float limbSwing, float amount, float age) {
        float phase = age * .095f + beast.variant() * .6f;
        bloom.y += Mth.sin(phase) * 1.25f;
        bloom.yRot += Mth.sin(phase * .52f) * .37f;
        for (int i = 0; i < 4; i++) {
            float tendril = Mth.sin(phase + i * 1.48f + limbSwing * .32f);
            roots[i].xRot += tendril * (.22f + amount * .35f);
            roots[i].zRot += Mth.cos(phase + i) * .19f;
            tips[i].xRot += tendril * .49f + attackTime * (i % 2 == 0 ? .9f : -.3f);
        }
    }
}
