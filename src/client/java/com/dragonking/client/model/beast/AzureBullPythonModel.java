package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.AzureBullPythonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class AzureBullPythonModel extends BeastModel<AzureBullPythonEntity> {
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] barbels = new ModelPart[2];
    private final ModelPart[] coils = new ModelPart[7];

    public AzureBullPythonModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < 2; i++) barbels[i] = head.getChild("barbel_" + i);
        coils[0] = body.getChild("coil_0");
        for (int i = 1; i < coils.length; i++) coils[i] = coils[i - 1].getChild("coil_" + i);
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = pivot(mesh.getRoot(), "body", 0, 17, -2);
        box(body, "chest", 1, 1, -8.5f, -6.2f, -7, 17, 12, 15);
        box(body, "ventral_plate", 1, 52, -6, -1.6f, -8.2f, 12, 8, 8);
        PartDefinition neck = pivot(body, "neck", 0, -2.6f, -3, .22f, 0, 0);
        box(neck, "neck", 67, 1, -6, -13, -4.5f, 12, 15, 9);
        box(neck, "throat", 91, 49, -4.5f, -13, -5.1f, 9, 14, 5);
        box(neck, "dorsal_crest", 111, 1, -1.1f, -12, 3, 2, 14, 5);
        PartDefinition head = pivot(neck, "head", 0, -13.5f, -.4f, -.22f, 0, 0);
        box(head, "dragon_skull", 67, 27, -6.5f, -5.3f, -5.5f, 13, 10, 10);
        box(head, "armored_snout", 43, 69, -5.25f, -2.5f, -11.1f, 11, 6, 8);
        box(head, "nose_plate", 27, 105, -3.75f, -.65f, -11.35f, 8, 3, 2);
        PartDefinition jaw = pivot(head, "jaw", 0, 3.15f, -2.4f);
        box(jaw, "mandible", 1, 70, -4.7f, 0, -8.5f, 9, 3, 10);
        palate(jaw, -4.1f, 0, -8.3f, 8, 9);
        for (int i = 0; i < 2; i++) {
            int side = i * 2 - 1;
            PartDefinition brow = pivot(head, "brow_" + i, side * 5.15f, -4.15f, -5.95f, -.12f, side * -.39f, -side * .32f);
            box(brow, "ridge", 27, 96, -2.2f, -2, -.55f, 5, 3, 4);
            eyeSocket(brow, -1.5f, .77f, -.73f);
            curvedFang(head, "fang_" + i, side, 3.9f, 2.85f, -10.2f, 5, false);
            toothRow(jaw, side, 3.45f, 0, -8.2f, 1.5f, 5);
            PartDefinition horn = pivot(head, "horn_" + i, side * 5.65f, -3.7f, -.8f, -.20f, -side * .23f, -side * .25f);
            box(horn, "ox_horn", 23, 114, side < 0 ? -6 : 0, -1.75f, -1.7f, 6, 4, 4);
            PartDefinition sweep = pivot(horn, "sweep", side * 5.5f, -.6f, 0, 0, -side * .21f, -side * .6f);
            box(sweep, "sweep", 47, 95, side < 0 ? -5 : 0, -1.2f, -1.2f, 5, 3, 3);
            PartDefinition point = pivot(sweep, "tip", side * 4.6f, -.5f, 0, 0, side * .37f, -side * .51f);
            box(point, "point", 115, 22, side < 0 ? -4 : 0, -.7f, -.7f, 4, 2, 2);
            PartDefinition whisker = pivot(head, "barbel_" + i, side * 4.4f, 1, -9.8f, .12f, -side * .86f, 0);
            box(whisker, "shaft", 21, 86, -.5f, -.5f, -7, 1, 1, 7);
            PartDefinition curve = pivot(whisker, "curve", 0, 0, -6.8f, -.35f, -side * .47f, 0);
            box(curve, "tip", 39, 86, -.5f, -.5f, -6, 1, 1, 6);
            PartDefinition fin = pivot(neck, "frill_" + i, side * 5.6f, -5.8f, .4f, -.38f, side * .28f, side * .5f);
            box(fin, "keel", 49, 30, side < 0 ? -6 : 0, -4.5f, -.6f, 6, 11, 2);
            box(fin, "tip", 55, 85, side * 5.3f - 1, -6.5f, -.2f, 2, 7, 1);
            box(fin, "vein", 43, 52, side * 3.5f - .5f, -3.6f, -.9f, 1, 7, 1);
            PartDefinition barb = pivot(fin, "spike", side * 5.3f, -5.5f, 0, -.45f, 0, side * .42f);
            box(barb, "bone", 40, 128, -1, -7.3f, -1, 2, 8, 2);
        }
        PartDefinition coil = body;
        for (int i = 0; i < 7; i++) {
            float yaw = switch (i) {
                case 0 -> .56f;
                case 1, 2 -> -.62f;
                case 3, 4 -> .44f;
                default -> .25f;
            };
            coil = pivot(coil, "coil_" + i, 0, i == 0 ? 2 : 0, i == 0 ? 6.5f : 7, 0, yaw, 0);
            if (i < 3) {
                box(coil, "scales", 1, 30, -6.5f, -5, -1, 13, 10, 10);
                box(coil, "ridge", 1, 102, -2, -5.5f, 0, 4, 2, 8);
            } else if (i < 6) {
                box(coil, "scales", 49, 49, -4.75f, -3.8f, -1, 10, 8, 10);
                box(coil, "ridge", 1, 114, -1.5f, -4.2f, 0, 3, 2, 7);
            } else {
                box(coil, "scales", 83, 70, -3, -2.6f, -1, 6, 5, 9);
                box(coil, "terminal_fin", 1, 86, -1, -4.2f, 5, 2, 7, 7);
            }
        }
        return predatorLayer(mesh);
    }

    @Override protected ModelPart head() { return head; }

    public void translateToHead(PoseStack pose) {
        body.translateAndRotate(pose);
        neck.translateAndRotate(pose);
        head.translateAndRotate(pose);
    }

    @Override
    protected void animate(AzureBullPythonEntity beast, float limbSwing, float amount, float age) {
        float phase = age * .12f + limbSwing * .51f;
        float breath = Mth.sin(attackTime * Mth.PI);
        neck.xRot += Mth.sin(age * .1f) * .04f + breath * .24f;
        snarl(jaw, age, .26f);
        for (int i = 0; i < barbels.length; i++) {
            barbels[i].yRot += Mth.sin(phase - i * 1.7f) * .19f;
            barbels[i].xRot += Mth.cos(phase - i * 1.3f) * .18f;
        }
        for (int i = 0; i < coils.length; i++) {
            coils[i].yRot += Mth.sin(phase - i * .83f) * (.13f + .27f * amount);
            coils[i].zRot += Mth.cos(phase - i * .72f) * .065f;
        }
    }
}
