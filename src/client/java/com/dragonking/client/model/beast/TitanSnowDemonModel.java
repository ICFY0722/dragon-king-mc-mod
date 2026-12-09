package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.TitanSnowDemonEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class TitanSnowDemonModel extends BeastModel<TitanSnowDemonEntity> {
    private final ModelPart body;
    private final ModelPart chest;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] arms = new ModelPart[2];
    private final ModelPart[] forearms = new ModelPart[2];
    private final ModelPart[] legs = new ModelPart[2];

    public TitanSnowDemonModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        chest = body.getChild("chest");
        head = chest.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < 2; i++) {
            arms[i] = chest.getChild("arm_" + i);
            forearms[i] = arms[i].getChild("forearm");
            legs[i] = body.getChild("leg_" + i);
        }
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 8, 1);
        box(body, "hips", 0, 0, -7, -3, -5, 14, 9, 11);
        PartDefinition chest = pivot(body, "chest", 0, -8, 0, .18f, 0, 0);
        box(chest, "back", 52, 0, -10, -9, -6, 20, 14, 12);
        for (int i = 0; i < 3; i++) {
            PartDefinition spike = pivot(chest, "ice_spine_" + i, 0, -7 + i * 2.5f, 4 + i * 1.5f, -.52f, 0, 0);
            box(spike, "crystal", 40, 128, -1.5f, -7, -1, 3, 8, 3);
        }
        PartDefinition head = pivot(chest, "head", 0, -7.5f, -6.5f, -.18f, 0, 0);
        box(head, "skull", 0, 22, -5, -5.5f, -5, 10, 9, 9);
        box(head, "muzzle", 40, 28, -4, -.5f, -7.8f, 8, 4, 5);
        PartDefinition jaw = pivot(head, "jaw", 0, 3.1f, -2.0f);
        box(jaw, "mandible", 40, 38, -4, 0, -5.8f, 8, 3, 6);
        palate(jaw, -3.5f, 0, -5.6f, 7, 5);
        for (int i = 0; i < 2; i++) {
            int side = i * 2 - 1;
            PartDefinition brow = pivot(head, "brow_" + i, side * 2.7f, -2.8f, -5.2f, 0, -side * .20f, -side * .24f);
            box(brow, "ice_ridge", 68, 28, -2.5f, -1.5f, -1, 5, 3, 3);
            eyeSocket(brow, -1.5f, .95f, -.95f);
            PartDefinition horn = pivot(head, "horn_" + i, side * 4.4f, -4.5f, -1.5f, -.25f, 0, side * .52f);
            box(horn, "horn_base", 86, 28, -1.5f, -7.5f, -1.5f, 3, 8, 3);
            PartDefinition tip = pivot(horn, "tip", 0, -7, 0, -.36f, 0, -side * .42f);
            box(tip, "horn_tip", 100, 28, -1, -5.5f, -1, 2, 6, 2);
            curvedFang(jaw, "tusk_" + i, side, 3.2f, .2f, -5.2f, 4, true);
            toothRow(jaw, side, 2.2f, 0, -5.4f, 1.3f, 3);

            PartDefinition crystal = pivot(chest, "shoulder_crystal_" + i, side * 9.5f, -7.5f, 0, -.42f, 0, side * .45f);
            box(crystal, "shard", 40, 128, -1.5f, -8, -1.5f, 3, 9, 3);

            PartDefinition arm = pivot(chest, "arm_" + i, side * 10.5f, -4.0f, -1, -.12f, 0, -side * .15f);
            box(arm, "upper", 0, 48, -4, -2, -4, 8, 12, 8);
            PartDefinition forearm = pivot(arm, "forearm", 0, 10.5f, 0, -.32f, 0, side * .08f);
            box(forearm, "gauntlet", 34, 48, -4.5f, -1, -4.5f, 9, 13, 9);

            PartDefinition leg = pivot(body, "leg_" + i, side * 4.8f, 3.5f, 1.5f, -.06f, 0, 0);
            box(leg, "pillar", 72, 48, -3.5f, -1, -4, 7, 11, 8);
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(TitanSnowDemonEntity beast, float limbSwing, float amount, float age) {
        float stride = Mth.cos(limbSwing * .70f) * amount;
        float strike = Mth.sin(attackTime * Mth.PI);
        float rise = Mth.sin(Math.min(1, attackTime / .58f) * Mth.HALF_PI);
        float drop = Mth.clamp((attackTime - .58f) / .24f, 0, 1);
        float overhead = rise * (1 - drop);
        chest.xRot += .14f * amount - overhead * .30f + strike * drop * .54f;
        body.y += -overhead * 1.1f + Math.abs(stride) * .50f;
        snarl(jaw, age, .22f);
        for (int i = 0; i < 2; i++) {
            int side = i * 2 - 1;
            legs[i].xRot += side * stride * .64f;
            arms[i].xRot += -side * stride * .68f - overhead * 2.25f - strike * drop * .55f;
            forearms[i].xRot -= Math.abs(stride) * .22f + overhead * .45f;
        }
    }
}
