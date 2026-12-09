package com.dragonking.client.model;

import com.dragonking.entity.AbyssalFiendEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class AbyssalFiendModel extends HierarchicalModel<AbyssalFiendEntity> {
    private final ModelPart root;
    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public AbyssalFiendModel(ModelPart root) {
        this.root = root;
        torso = root.getChild("torso");
        head = torso.getChild("head");
        leftArm = torso.getChild("leftArm");
        rightArm = torso.getChild("rightArm");
        leftLeg = root.getChild("leftLeg");
        rightLeg = root.getChild("rightLeg");
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition torso = root.addOrReplaceChild("torso", CubeListBuilder.create()
            .texOffs(0, 17).addBox(-6, 0, -4, 12, 11, 8), PartPose.offset(0, 1, 0));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-4.5f, -7.5f, -4, 9, 8, 8), PartPose.offset(0, -.3f, 0));
        for (int sign : new int[] {-1, 1}) {
            String side = sign == 1 ? "left" : "right";
            head.addOrReplaceChild(side + "Horn", CubeListBuilder.create().texOffs(42, 0).addBox(-1.5f, -8, -1.5f, 3, 8, 3),
                PartPose.offsetAndRotation(sign * 3.6f, -5.6f, .35f, -.24f, 0, sign * .46f));
            head.addOrReplaceChild(side + "BrowHorn", CubeListBuilder.create().texOffs(25, 38).addBox(-1.5f, -6, -1.5f, 3, 6, 3),
                PartPose.offsetAndRotation(sign * 3.7f, -4.4f, -1.2f, .52f, 0, sign * .87f));
            PartDefinition arm = torso.addOrReplaceChild(side + "Arm", CubeListBuilder.create()
                .texOffs(40, 17).addBox(-2.5f, -1, -3, 5, 14, 6)
                .texOffs(38, 39).addBox(-3, 8, -3.5f, 6, 5, 7), PartPose.offset(sign * 7.5f, 1, 0));
            arm.addOrReplaceChild("pauldronCrystal", CubeListBuilder.create().texOffs(42, 0).addBox(-1.5f, -8, -1.5f, 3, 8, 3),
                PartPose.offsetAndRotation(sign * .8f, .6f, .45f, -.34f, 0, sign * .51f));
            root.addOrReplaceChild(side + "Leg", CubeListBuilder.create().texOffs(0, 37).addBox(-2.5f, 0, -3, 5, 13, 6),
                PartPose.offset(sign * 3.05f, 11, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() { return root; }

    public void moveToChest(PoseStack pose) {
        root.translateAndRotate(pose);
        torso.translateAndRotate(pose);
    }

    @Override
    public void setupAnim(AbyssalFiendEntity entity, float swing, float speed, float age, float yaw, float pitch) {
        float stride = Mth.cos(swing * .63f) * .96f * speed;
        torso.zRot = Mth.sin(swing * .63f) * speed * .095f;
        head.yRot = yaw * Mth.DEG_TO_RAD * .65f;
        head.xRot = pitch * Mth.DEG_TO_RAD * .56f;
        leftLeg.xRot = stride;
        rightLeg.xRot = -stride;
        leftArm.xRot = -stride * .64f - Mth.sin(attackTime * Mth.PI) * 1.25f;
        rightArm.xRot = stride * .64f - Mth.sin(attackTime * Mth.PI) * 1.25f;
    }
}
