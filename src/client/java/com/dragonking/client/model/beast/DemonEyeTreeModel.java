package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.DemonEyeTreeEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class DemonEyeTreeModel extends BeastModel<DemonEyeTreeEntity> {
    private final ModelPart trunk;
    private final ModelPart head;
    private final ModelPart demonEye;
    private final ModelPart[] branches = new ModelPart[2];
    private final ModelPart[] forearms = new ModelPart[2];
    private final ModelPart[] roots = new ModelPart[4];

    public DemonEyeTreeModel(ModelPart root) {
        super(root);
        trunk = root.getChild("trunk");
        head = trunk.getChild("head");
        demonEye = trunk.getChild("demon_eye");
        for (int i = 0; i < 2; i++) {
            branches[i] = trunk.getChild("branch_" + i);
            forearms[i] = branches[i].getChild("forearm");
        }
        for (int i = 0; i < 4; i++) roots[i] = root.getChild("root_leg_" + i);
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition trunk = pivot(root, "trunk", 0, 17, 0);
        box(trunk, "core_bark", 0, 0, -6, -21, -6, 12, 22, 12);
        PartDefinition head = pivot(trunk, "head", 0, -18, 0);
        box(head, "crown", 50, 0, -7, -6, -7, 14, 9, 14);
        box(head, "canopy_top", 0, 36, -6, -11, -5, 12, 6, 10);
        PartDefinition eye = pivot(trunk, "demon_eye", 0, -11, -6.2f, 0, 0, Mth.PI / 4);
        box(eye, "iris", 108, 0, -3, -3, -.8f, 6, 6, 2);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            PartDefinition brow = pivot(head, "brow_" + i, side * 3.8f, -2.5f, -7.2f, 0, -side * .26f, -side * .28f);
            box(brow, "bark_brow", 104, 36, -1.5f, -1, -1, 3, 2, 2);
            eyeSocket(brow, -1.5f, .65f, -.92f);

            PartDefinition branch = pivot(trunk, "branch_" + i, side * 6.2f, -15, -1, -.18f, 0, side * .62f);
            box(branch, "bough", 46, 36, -2, -1, -2, 4, 13, 4);
            PartDefinition forearm = pivot(branch, "forearm", 0, 11, 0, -.52f, 0, side * -.28f);
            box(forearm, "limb", 64, 36, -1.5f, 0, -1.5f, 3, 11, 3);
            box(forearm, "foliage", 0, 36, -4, 4, -3, 8, 5, 6);
        }
        for (int i = 0; i < 4; i++) {
            float angle = i * Mth.HALF_PI + Mth.PI / 4;
            PartDefinition leg = pivot(root, "root_leg_" + i, Mth.cos(angle) * 5.2f, 17, Mth.sin(angle) * 5.2f,
                0, -angle, 0);
            box(leg, "tendril_foot", 78, 36, -2, -1, -1, 4, 8, 8);
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(DemonEyeTreeEntity beast, float limbSwing, float amount, float age) {
        walk(roots, limbSwing * .62f, Math.min(amount, 1) * .64f);
        float sway = Mth.sin(age * .09f + beast.variant());
        trunk.zRot += sway * .05f;
        demonEye.zRot = Mth.PI / 4 + sway * .28f;
        float strike = Mth.sin(attackTime * Mth.PI);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            branches[i].xRot += Mth.sin(limbSwing * .7f + i * Mth.PI) * amount * .45f - strike * .95f;
            branches[i].zRot += side * (.62f + sway * .12f);
            forearms[i].xRot += -.45f + Mth.cos(age * .15f + i) * .16f - strike * .35f;
        }
    }
}
