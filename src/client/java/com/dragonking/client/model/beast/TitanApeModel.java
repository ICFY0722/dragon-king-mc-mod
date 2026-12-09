package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.TitanApeEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class TitanApeModel extends BeastModel<TitanApeEntity> {
    private final ModelPart body;
    private final ModelPart chest;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] shoulders = new ModelPart[2];
    private final ModelPart[] forearms = new ModelPart[2];
    private final ModelPart[] legs = new ModelPart[2];

    public TitanApeModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        chest = body.getChild("chest");
        head = chest.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < 2; i++) {
            shoulders[i] = chest.getChild("arm_" + i);
            forearms[i] = shoulders[i].getChild("forearm");
            legs[i] = body.getChild("leg_" + i);
        }
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 7, 1);
        box(body, "hips", 1, 32, -8, -3, -5.5f, 16, 10, 12);
        PartDefinition chest = pivot(body, "chest", 0, -9, 0, .22f, 0, 0);
        box(chest, "back", 1, 1, -12, -9, -6, 24, 15, 14);
        box(chest, "ribcage", 59, 32, -10, -8, -8.2f, 20, 15, 7);
        box(chest, "sternum", 73, 98, -3, -6.7f, -9.25f, 6, 11, 2);
        for (int i = 0; i < 3; i++) {
            PartDefinition crest = pivot(chest, "crest_" + i, 0, -8 + i * 2, 2.2f + i * 2.1f, -.5f, 0, 0);
            box(crest, "dorsal_bone", 75, 85, -1, -7, -.65f, 2, 8, 3);
        }
        PartDefinition head = pivot(chest, "head", 0, -7.3f, -8, -.20f, 0, 0);
        box(head, "skull", 1, 56, -6, -5.8f, -5.3f, 12, 10, 9);
        box(head, "muzzle", 43, 113, -4.5f, -.4f, -8.2f, 9, 4, 5);
        box(head, "nose", 111, 24, -2.8f, -1, -8.4f, 5, 2, 2);
        PartDefinition jaw = pivot(head, "jaw", 0, 3.55f, -1.8f);
        box(jaw, "mandible", 81, 72, -5, 0, -6.7f, 10, 4, 7);
        palate(jaw, -4.5f, 0, -6.5f, 9, 6);
        for (int i = 0; i < 2; i++) {
            int side = i * 2 - 1;
            PartDefinition brow = pivot(head, "brow_" + i, side * 2.85f, -3, -5.6f, 0, 0, -side * .2f);
            box(brow, "ridge", 79, 24, -2.8f, -1.6f, -1.05f, 6, 3, 3);
            box(brow, "recess", 115, 30, -2, .8f, -.84f, 4, 2, 2);
            eyeSocket(brow, -1.5f, 1.05f, -.98f);
            curvedFang(jaw, "tusk_" + i, side, 4.2f, .4f, -5.8f, 4, true);
            curvedFang(head, "fang_" + i, side, 2.8f, 2.85f, -7.85f, 3, false);
            toothRow(jaw, side, 2.7f, 0, -6.2f, 1.45f, 4);
            PartDefinition barb = pivot(chest, "scapula_" + i, side * 9.2f, -8.4f, .9f, -.54f, 0, side * .39f);
            box(barb, "bone", 40, 128, -1.5f, -8, -1.5f, 3, 9, 3);
            box(barb, "point", 54, 128, -.5f, -10.5f, -.5f, 1, 4, 1);
            PartDefinition shoulder = pivot(chest, "arm_" + i, side * 11.2f, -4.5f, -1.2f, -.15f, 0, -side * .19f);
            box(shoulder, "deltoid", 79, 1, -5, -3.4f, -4.5f, 10, 11, 10);
            box(shoulder, "bicep", 39, 77, -4.3f, 3, -3.5f, 9, 11, 8);
            PartDefinition forearm = pivot(shoulder, "forearm", 0, 12.6f, 0, -.34f, 0, side * .1f);
            box(forearm, "gauntlet", 1, 77, -4.4f, -1.4f, -4.2f, 9, 12, 9);
            box(forearm, "fist", 1, 100, -5, 8.1f, -5.5f, 10, 8, 10);
            for (int knuckle = 0; knuckle < 4; knuckle++) {
                box(forearm, "knuckle_" + knuckle, 99, 24, -4.65f + knuckle * 2.45f, 13.7f, -6.1f, 2, 3, 3);
            }
            PartDefinition leg = pivot(body, "leg_" + i, side * 5.4f, 3, 2.5f, -.08f, 0, 0);
            box(leg, "thigh", 45, 56, -4, -1, -4.5f, 8, 10, 9);
            box(leg, "shin", 43, 98, -3.5f, 7, -3, 7, 6, 7);
            box(leg, "foot", 81, 56, -4, 10.5f, -6, 8, 4, 10);
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(TitanApeEntity beast, float limbSwing, float amount, float age) {
        float stride = Mth.cos(limbSwing * .72f) * amount;
        float strike = Mth.sin(attackTime * Mth.PI);
        float rise = Mth.sin(Math.min(1, attackTime / .60f) * Mth.HALF_PI);
        float drop = Mth.clamp((attackTime - .60f) / .21f, 0, 1);
        float overhead = rise * (1 - drop);
        chest.xRot += .14f * amount - overhead * .29f + strike * drop * .53f;
        body.y += -overhead * 1.3f + Math.abs(stride) * .57f;
        snarl(jaw, age, .26f);
        for (int i = 0; i < 2; i++) {
            int side = i * 2 - 1;
            legs[i].xRot += side * stride * .67f;
            shoulders[i].xRot += -side * stride * .70f - overhead * 2.35f - strike * drop * .58f;
            shoulders[i].zRot -= side * overhead * .18f;
            forearms[i].xRot -= Math.abs(stride) * .23f + overhead * .48f;
        }
    }
}
