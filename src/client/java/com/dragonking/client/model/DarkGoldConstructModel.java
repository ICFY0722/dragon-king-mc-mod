package com.dragonking.client.model;

import com.dragonking.client.render.VfxGeometry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.dragonking.entity.DarkGoldConstructEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleFunction;
import java.util.function.DoubleUnaryOperator;

public final class DarkGoldConstructModel extends HierarchicalModel<DarkGoldConstructEntity> {
    private static final Vec3 FRONT = new Vec3(0, 0, -1);
    private static final int OBSIDIAN = 0x28212b;
    private static final int BRONZE = 0x63432c;
    private static final int GOLD = 0xcb9444;
    private static final int PALE_GOLD = 0xeec47a;
    private final ModelPart root;
    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart left;
    private final ModelPart right;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public DarkGoldConstructModel(ModelPart root) {
        this.root = root;
        this.torso = root.getChild("torso");
        this.head = torso.getChild("head");
        this.left = torso.getChild("leftArm");
        this.right = torso.getChild("rightArm");
        this.leftLeg = root.getChild("leftLeg");
        this.rightLeg = root.getChild("rightLeg");
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition base = mesh.getRoot();
        PartDefinition torso = base.addOrReplaceChild("torso", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-6.0f, -7.7f, -3.75f, 12, 12, 7.5f)
            .texOffs(31, 0).addBox(-4.78f, 4.1f, -3.22f, 9.56f, 3.15f, 6.44f)
            .texOffs(17, 49).addBox(-1, -4.4f, -4.05f, 2, 6.75f, .9f)
            .texOffs(27, 49).addBox(-3.89f, -2.3f, -3.70f, 7.78f, 1.1f, 1.15f), PartPose.offset(0, 4, 0));
        torso.addOrReplaceChild("core", CubeListBuilder.create().texOffs(0, 49)
            .addBox(-1.5f, -1.5f, -.47f, 3, 3, 1),
            PartPose.offsetAndRotation(0, -1.55f, -4.60f, 0, 0, Mth.PI / 4));
        torso.addOrReplaceChild("head", CubeListBuilder.create()
            .texOffs(0, 19).addBox(-4.15f, -7.5f, -3.6f, 8.3f, 7.5f, 7.2f)
            .texOffs(39, 43).addBox(-3.58f, -4.38f, -4.03f, 7.16f, 1.24f, .73f)
            .texOffs(32, 44).addBox(-.50f, -8.13f, -3.98f, 1.0f, 5.97f, .89f)
            .texOffs(35, 20).addBox(-3.63f, -1.98f, -3.87f, 7.26f, 2.1f, 1.1f),
            PartPose.offset(0, -7.6f, 0));
        arm(torso, "leftArm", 7.25f, false);
        arm(torso, "rightArm", -7.25f, true);
        leg(base, "leftLeg", 3.1f);
        leg(base, "rightLeg", -3.1f);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void arm(PartDefinition torso, String name, float x, boolean flip) {
        PartDefinition arm = torso.addOrReplaceChild(name, CubeListBuilder.create().mirror(flip)
            .texOffs(39, 12).addBox(-3, -2.1f, -3.25f, 6, 5.9f, 6.5f)
            .texOffs(33, 31).addBox(-2.45f, 3.25f, -2.36f, 4.9f, 4.25f, 4.72f)
            .texOffs(39, 22).addBox(-2.72f, 6.9f, -2.64f, 5.44f, 7.5f, 5.28f)
            .texOffs(34, 48).addBox(-2.81f, 10.15f, -2.9f, 5.62f, 1.25f, 5.8f),
            PartPose.offsetAndRotation(x, -4.9f, 0, 0, 0, -.12f * Math.signum(x)));
        arm.addOrReplaceChild("shoulderPlate", CubeListBuilder.create().texOffs(42, 47)
            .addBox(-2.08f, -.45f, -2.27f, 4.16f, .94f, 4.54f),
            PartPose.offsetAndRotation(Math.signum(x) * .5f, -2.45f, 0, 0, 0, -.29f * Math.signum(x)));
    }

    private static void leg(PartDefinition root, String name, float x) {
        PartDefinition thigh = root.addOrReplaceChild(name, CubeListBuilder.create()
            .texOffs(0, 33).addBox(-2.57f, -.27f, -2.48f, 5.14f, 5.67f, 4.96f),
            PartPose.offset(x, 11.1f, 0));
        thigh.addOrReplaceChild("shin", CubeListBuilder.create()
            .texOffs(0, 39).addBox(-2.46f, -.65f, -2.60f, 4.92f, 5.46f, 5.2f)
            .texOffs(23, 32).addBox(-2.88f, 4.10f, -3.39f, 5.76f, 3.79f, 6.17f)
            .texOffs(5, 51).addBox(-2.32f, -1.02f, -2.91f, 4.64f, 1.7f, 1.02f),
            PartPose.offset(0, 5, 0));
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(DarkGoldConstructEntity construct, float swing, float amount, float age, float yaw, float pitch) {
        float recoil = construct.hurtTime <= 0 ? 0 : Mth.sin((10 - construct.hurtTime) * .34f) * construct.hurtTime * .040f;
        torso.xRot = -recoil;
        torso.zRot = Mth.sin(age * .063f) * .022f + recoil * .31f;
        head.yRot = yaw * Mth.DEG_TO_RAD * .33f;
        head.xRot = pitch * Mth.DEG_TO_RAD * .36f + recoil * .53f;
        left.xRot = recoil * 1.25f + Mth.sin(age * .055f) * .035f;
        right.xRot = recoil * .95f - Mth.sin(age * .055f) * .035f;
        leftLeg.xRot = -recoil * .48f;
        rightLeg.xRot = -recoil * .30f;
        leftLeg.getChild("shin").xRot = recoil * .63f;
        rightLeg.getChild("shin").xRot = recoil * .46f;
    }

    public void renderArmor(PoseStack pose, MultiBufferSource effects, float time, float alpha) {
        pose.pushPose();
        root.translateAndRotate(pose);
        greaves(pose, effects, leftLeg, 1);
        greaves(pose, effects, rightLeg, -1);
        torso.translateAndRotate(pose);
        for (int sign : new int[]{-1, 1}) {
            for (int row = 0; row < 4; row++) {
                double y = -6.66 + 1.67 * row;
                double width = 5.87 - .34 * row;
                Vec3 root = point(sign * .37, y + 1.09, -3.88);
                Vec3 crest = point(sign * width * .51, y - .19, -4.65 + .17 * row);
                Vec3 tip = point(sign * width, y - .99, -3.21);
                curvedArmor(pose, effects, VfxGeometry.spline(root, crest, tip), FRONT,
                    .091 - .007 * row, row % 2 == 0 ? BRONZE : OBSIDIAN);
            }
            plate(pose, effects, point(sign * .42, 4.24, -3.79), point(sign * 4.33, 5.47, -3.32),
                FRONT, .91, .68, OBSIDIAN, GOLD);
            plate(pose, effects, point(sign * 2.76, 5.37, -3.34), point(sign * 4.67, 9.81, -3.08),
                new Vec3(sign * .10, 0, -1), 1.12, .84, BRONZE, GOLD);
            pauldron(pose, effects, sign == 1 ? left : right, sign);
        }
        plate(pose, effects, point(0, 4.14, -3.88), point(0, 7.46, -3.58), FRONT, .95, .91, BRONZE, PALE_GOLD);

        pose.pushPose();
        head.translateAndRotate(pose);
        visor(pose, effects);
        pose.popPose();

        torso.getChild("core").translateAndRotate(pose);
        VfxGeometry.diamond(pose, VfxGeometry.hot(effects), new Vec3(0, 0, -.039), .058, .079, PALE_GOLD, alpha);
        pose.translate(0, 0, -.066);
        pose.mulPose(Axis.ZP.rotationDegrees(time * 2.8f));
        pose.mulPose(Axis.XP.rotationDegrees(83 + 7 * Mth.sin(time * .051f)));
        VfxGeometry.runeBandRing(pose, effects, Vec3.ZERO, 44, .088, .120, .010, 3, PALE_GOLD, alpha * .69f, true);
        pose.popPose();
    }

    private static void pauldron(PoseStack pose, MultiBufferSource effects, ModelPart arm, int sign) {
        pose.pushPose();
        arm.translateAndRotate(pose);
        Vec3 outward = new Vec3(sign * .40, -.14, -1);
        for (int plume = 0; plume < 4; plume++) {
            double y = .62 + plume * .96;
            Vec3 root = point(-sign * 2.44, y - .39, -3.17 + plume * .14);
            Vec3 shoulder = point(sign * (.77 + .26 * plume), y - 3.90, -3.49 + plume * .48);
            Vec3 lip = point(sign * (3.64 - .27 * plume), y - 3.61, -3.11 + plume * .41);
            Vec3 tip = point(sign * (5.31 - .42 * plume), y - 2.96, -1.94 + plume * .56);
            curvedArmor(pose, effects, VfxGeometry.spline(root, shoulder, lip, tip), outward,
                .101 - .011 * plume, plume % 2 == 0 ? BRONZE : OBSIDIAN);
        }
        plate(pose, effects, point(0, 12.91, -2.79), point(sign * 1.74, 7.11, -2.72),
            FRONT, 1.74, .61, OBSIDIAN, GOLD);
        pose.popPose();
    }

    private static void curvedArmor(PoseStack pose, MultiBufferSource effects, DoubleFunction<Vec3> ridge,
                                    Vec3 outward, double span, int color) {
        DoubleUnaryOperator width = f -> span * (.11 + .89 * Math.pow(Math.sin(Math.PI * f), .68));
        VfxGeometry.astralLoft(pose, effects, 11, 10, ridge, width, .36, color, 1, false);
        VfxGeometry.flowRibbon(pose, effects, 11,
            f -> ridge.apply(f).add(outward.normalize().scale(.43 * width.applyAsDouble(f))),
            outward, f -> .11 * width.applyAsDouble(f), f -> Math.sin(Math.PI * f),
            2.1f, PALE_GOLD, .52f, true);
    }

    private static void greaves(PoseStack pose, MultiBufferSource effects, ModelPart leg, int sign) {
        pose.pushPose();
        leg.translateAndRotate(pose);
        leg.getChild("shin").translateAndRotate(pose);
        plate(pose, effects, point(0, 1.61, -2.99), point(sign * .16, -2.21, -2.56),
            FRONT, 1.96, 1.16, BRONZE, PALE_GOLD);
        plate(pose, effects, point(0, 1.49, -2.68), point(sign * .18, 5.88, -3.27),
            FRONT, 1.68, .76, OBSIDIAN, GOLD);
        plate(pose, effects, point(0, 6.15, -3.44), point(sign * .45, 7.29, -3.76),
            FRONT, 1.31, .39, BRONZE, GOLD);
        pose.popPose();
    }

    private static void visor(PoseStack pose, MultiBufferSource effects) {
        plate(pose, effects, point(0, -3.07, -4.24), point(0, -9.78, -2.55),
            new Vec3(0, -.60, -1), 1.19, 1.18, BRONZE, PALE_GOLD);
        for (int sign : new int[]{-1, 1}) {
            plate(pose, effects, point(sign * .46, -4.56, -4.16), point(sign * 4.48, -6.13, -3.12),
                FRONT, .82, .63, BRONZE, GOLD);
            plate(pose, effects, point(sign * 3.80, -3.33, -3.55), point(sign * 1.15, -.57, -4.09),
                FRONT, 1.03, .72, OBSIDIAN, GOLD);
        }
    }

    private static Vec3 point(double x, double y, double z) {
        return new Vec3(x / 16, y / 16, z / 16);
    }

    private static void plate(PoseStack pose, MultiBufferSource effects, Vec3 start, Vec3 tip, Vec3 outward,
                              double width, double relief, int color, int rim) {
        VfxGeometry.armorPlate(pose, effects, start, tip, outward, width / 16, relief / 16, color, rim, 1);
        Vec3 offset = outward.normalize().scale(.008);
        VfxGeometry.astralArmorPlate(pose, effects, start.add(offset), tip.add(offset), outward,
            width / 17, relief / 16, color, rim, .23f, true);
    }
}
