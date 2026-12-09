package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.CrimsonWyrmEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class CrimsonWyrmModel extends BeastModel<CrimsonWyrmEntity> {
    private final ModelPart torso;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] wings = new ModelPart[2];
    private final ModelPart[] wingTips = new ModelPart[2];
    private final ModelPart[] limbs = new ModelPart[4];
    private final ModelPart[] tail = new ModelPart[3];

    public CrimsonWyrmModel(ModelPart root) {
        super(root);
        torso = root.getChild("torso");
        neck = torso.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < 2; i++) {
            wings[i] = torso.getChild("wing_" + i);
            wingTips[i] = wings[i].getChild("outer");
            limbs[i] = torso.getChild("arm_" + i);
            limbs[i + 2] = root.getChild("leg_" + i);
        }
        tail[0] = root.getChild("tail");
        tail[1] = tail[0].getChild("mid");
        tail[2] = tail[1].getChild("tip");
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition torso = pivot(root, "torso", 0, 3, 0, .37f, 0, 0);
        box(torso, "chest", 0, 0, -6, -11, -5, 12, 15, 10);
        box(torso, "hips", 84, 19, -5.5f, 2, -4, 11, 9, 10);
        for (int i = 0; i < 4; i++) {
            box(torso, "furnace_rib_" + i, 40, 128, -5 + i * .35f, -7 + i * 3.15f, -6.1f, 10 - i, 2, 2);
        }
        for (int i = 0; i < 5; i++) {
            PartDefinition spine = pivot(torso, "dorsal_" + i, 0, -9 + i * 2.2f, 4.2f, -.82f, 0, 0);
            box(spine, "blade", 72, 128, -1, -7 + i * .65f, -1.5f, 2, 8, 3);
        }
        PartDefinition neck = pivot(torso, "neck", 0, -9, -3.5f, .68f, 0, 0);
        box(neck, "throat", 34, 36, -3.5f, -7, -4, 7, 8, 8);
        PartDefinition head = pivot(neck, "head", 0, -6.4f, -2.8f, -.92f, 0, 0);
        box(head, "skull", 84, 0, -5.7f, -5.2f, -6.3f, 11, 8, 11);
        box(head, "muzzle", 64, 38, -3.8f, -1.2f, -14.4f, 8, 5, 9);
        PartDefinition jaw = pivot(head, "jaw", 0, 3.2f, -4.8f);
        box(jaw, "ember_mandible", 0, 41, -3.5f, 0, -9, 7, 3, 9);
        palate(jaw, -3, 0, -8.8f, 6, 8);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            PartDefinition horn = pivot(head, "horn_" + i, side * 4.2f, -3.7f, .6f, -.69f, side * .12f, side * .42f);
            box(horn, "horn_base", 86, 128, -1.5f, -11, -1.7f, 3, 12, 4);
            PartDefinition sweep = pivot(horn, "sweep", 0, -9.8f, .15f, -.56f, 0, -side * .29f);
            box(sweep, "horn_facet", 102, 128, -1.05f, -6.9f, -1.2f, 2, 8, 3);
            PartDefinition point = pivot(sweep, "point", 0, -6.4f, .15f, -.4f, 0, -side * .36f);
            box(point, "horn_tip", 114, 128, -.5f, -4.5f, -.6f, 1, 5, 2);
            PartDefinition brow = pivot(head, "brow_" + i, side * 3.55f, -2.95f, -6.25f, -.23f, -side * .34f, -side * .37f);
            box(brow, "brow_armor", 96, 64, -2.4f, -2, -1.5f, 5, 3, 4);
            eyeSocket(brow, -1.5f, 1.15f, -1.44f);
            curvedFang(head, "fang_" + i, side, 2.8f, 2.9f, -12.9f, 4, false);
            toothRow(jaw, side, 2.75f, 0, -8.5f, 1.55f, 5);
            wing(torso, i, side);
            PartDefinition arm = pivot(torso, "arm_" + i, side * 5.5f, -5.3f, -2, -.4f, 0, side * -.26f);
            box(arm, "bicep", 98, 53, -2, 0, -2, 4, 7, 4);
            PartDefinition forearm = pivot(arm, "forearm", 0, 6.3f, -.3f, -.65f, 0, 0);
            box(forearm, "palm", 0, 63, -2, 0, -2.5f, 4, 4, 5);
            for (int claw = -1; claw <= 1; claw++) box(forearm, "talon_" + claw, 92, 69,
                claw * 1.25f - .5f, 3, -2.5f, 1, 3, 1);
            PartDefinition leg = pivot(root, "leg_" + i, side * 4.4f, 9, 2.2f, -.55f, 0, side * -.10f);
            box(leg, "thigh", 32, 52, -2.5f, -1, -3, 5, 10, 6);
            PartDefinition hock = pivot(leg, "hock", 0, 7.5f, 0, .90f, 0, 0);
            box(hock, "shank", 80, 52, -2, 0, -2.5f, 4, 7, 5);
            PartDefinition foot = pivot(hock, "foot", 0, 5.5f, 0, -.35f, 0, 0);
            box(foot, "toes", 0, 53, -2.5f, 0, -5.5f, 5, 3, 7);
        }
        PartDefinition tail = pivot(root, "tail", 0, 9, 5.5f, -.32f, 0, 0);
        box(tail, "base", 0, 25, -3.5f, -3, 0, 7, 6, 10);
        serrateTail(tail, 0);
        PartDefinition mid = pivot(tail, "mid", 0, 0, 9, .13f, 0, 0);
        box(mid, "scales", 98, 38, -2.5f, -2.5f, 0, 5, 5, 10);
        serrateTail(mid, 1);
        PartDefinition tip = pivot(mid, "tip", 0, 0, 9, .16f, 0, 0);
        box(tip, "end", 54, 52, -1.5f, -1.5f, 0, 3, 3, 10);
        serrateTail(tip, 2);
        return LayerDefinition.create(mesh, 128, 192);
    }

    private static void serrateTail(PartDefinition segment, int taper) {
        for (int i = 0; i < 2; i++) {
            PartDefinition barb = pivot(segment, "barb_" + i, 0, -2 + taper * .4f, 2 + i * 4, -.54f, 0, 0);
            box(barb, "spike", 72, 128, -1, -6 + taper, -1.5f, 2, 7, 3);
        }
    }

    private static void wing(PartDefinition torso, int index, int side) {
        boolean mirror = side < 0;
        float start = mirror ? -23 : 0;
        PartDefinition wing = pivot(torso, "wing_" + index, side * 5.1f, -8, 3.5f, .14f, side * -.21f, side * -.48f);
        box(wing, "inner_membrane", 0, 161, start, 0, .2f, 23, 23, 1, mirror);
        box(wing, "spar", 70, 145, start, -1.4f, -1, 23, 3, 3, mirror);
        PartDefinition outside = pivot(wing, "outer", side * 22.1f, 0, 0, 0, side * -.3f, side * .34f);
        box(outside, "outer_membrane", 49, 161, start, 0, .2f, 23, 19, 1, mirror);
        box(outside, "spar", 70, 145, start, -.8f, -.85f, 23, 2, 3, mirror);
        for (int i = 0; i < 3; i++) {
            PartDefinition finger = pivot(wing, "finger_" + i, side * (7 + i * 7.1f), 0, -.1f,
                .04f, 0, side * (.72f - i * .29f));
            box(finger, "bone", 40, 143, -.65f, 0, -.8f, 1, 17 + i, 1);
        }
        for (int i = 0; i < 3; i++) {
            PartDefinition hook = pivot(outside, "hook_" + i, side * (9 + i * 6.2f), -.2f, -.15f, .45f, 0, side * (.72f + .16f * i));
            box(hook, "wing_claw", 24, 53, -1, -5, -1.2f, 2, 6, 2);
        }
    }

    public void translateToHead(PoseStack pose) {
        torso.translateAndRotate(pose);
        neck.translateAndRotate(pose);
        head.translateAndRotate(pose);
    }

    public void translateToWingTip(PoseStack pose, int wing) {
        torso.translateAndRotate(pose);
        wings[wing].translateAndRotate(pose);
        wingTips[wing].translateAndRotate(pose);
        pose.translate((wing * 2 - 1) * 22.1 / 16, 0, 0);
    }

    @Override protected ModelPart head() { return head; }

    @Override
    protected void animate(CrimsonWyrmEntity beast, float limbSwing, float amount, float age) {
        walk(limbs, limbSwing * .56f, amount * .59f);
        torso.xRot += Mth.sin(limbSwing * 1.12f) * amount * .07f;
        neck.xRot += attackTime * .18f;
        snarl(jaw, age, .28f);
        float phase = age * .15f + beast.variant() * .22f;
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            wings[i].zRot += side * Mth.sin(phase) * (.24f + .16f * amount);
            wings[i].yRot += side * Mth.sin(phase + .6f) * .14f;
            wingTips[i].zRot += side * Mth.sin(phase - .65f) * .32f;
            wingTips[i].yRot += side * Mth.sin(phase - .65f) * .16f;
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(phase * .72f - i * .64f + limbSwing * .21f) * (.14f + .22f * amount);
            tail[i].xRot += Mth.cos(phase * .66f - i * .58f) * .08f;
        }
    }
}
