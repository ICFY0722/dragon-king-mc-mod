package com.dragonking.client.model;

import com.dragonking.entity.EvilSoulMasterEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class EvilSoulMasterModel extends HierarchicalModel<EvilSoulMasterEntity> {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart mantle;

    public EvilSoulMasterModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        leftArm = root.getChild("leftArm");
        rightArm = root.getChild("rightArm");
        leftLeg = root.getChild("leftLeg");
        rightLeg = root.getChild("rightLeg");
        mantle = root.getChild("mantle");
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5f, -9, -4.5f, 9, 9, 9),
            PartPose.offset(0, .35f, 0));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 20).addBox(-4.5f, 0, -2.5f, 9, 10, 5),
            PartPose.ZERO);
        root.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(0, 36).addBox(-5, 0, -3, 10, 9, 6),
            PartPose.offset(0, 9, 0));
        root.addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(34, 35).addBox(-5.5f, 0, 0, 11, 13, 1),
            PartPose.offsetAndRotation(0, .6f, 2.7f, .14f, 0, 0));
        limb(root, "leftArm", 6.1f, 1.5f, 36, 0, false);
        limb(root, "rightArm", -6.1f, 1.5f, 36, 0, true);
        limb(root, "leftLeg", 2.45f, 12, 34, 18, false);
        limb(root, "rightLeg", -2.45f, 12, 34, 18, true);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void limb(PartDefinition root, String name, float x, float y, int u, int v, boolean mirror) {
        root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).mirror(mirror).addBox(-2, 0, -2, 4, 12, 4),
            PartPose.offset(x, y, 0));
    }

    @Override
    public ModelPart root() { return root; }

    public void moveToHead(PoseStack pose) {
        root.translateAndRotate(pose);
        head.translateAndRotate(pose);
    }

    @Override
    public void setupAnim(EvilSoulMasterEntity entity, float swing, float speed, float age, float yaw, float pitch) {
        float stride = Mth.cos(swing * .6662f) * 1.15f * speed;
        head.yRot = yaw * Mth.DEG_TO_RAD;
        head.xRot = pitch * Mth.DEG_TO_RAD;
        leftLeg.xRot = stride;
        rightLeg.xRot = -stride;
        leftArm.xRot = -stride * .7f;
        rightArm.xRot = stride * .7f - Mth.sin(attackTime * Mth.PI) * 1.4f;
        mantle.xRot = .14f + speed * .36f + Mth.sin(age * .12f) * .055f;
    }
}
