package com.dragonking.client.model.beast;

import com.dragonking.entity.beast.SpiritBeastEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.function.Function;

public abstract class BeastModel<T extends SpiritBeastEntity> extends HierarchicalModel<T> {
    private final ModelPart root;

    protected BeastModel(ModelPart root) { this(root, RenderType::entityCutoutNoCull); }

    protected BeastModel(ModelPart root, Function<ResourceLocation, RenderType> renderType) {
        super(renderType);
        this.root = root;
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public final void setupAnim(T beast, float limbSwing, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        animate(beast, limbSwing, amount, age);
        if (head() != null) {
            head().yRot += Mth.clamp(yaw, -60, 60) * Mth.DEG_TO_RAD;
            head().xRot += Mth.clamp(pitch, -35, 35) * Mth.DEG_TO_RAD;
        }
    }

    protected abstract ModelPart head();
    protected abstract void animate(T beast, float limbSwing, float amount, float age);

    protected static void walk(ModelPart[] legs, float phase, float amplitude) {
        float stride = Mth.cos(phase) * amplitude;
        legs[0].xRot += stride;
        legs[1].xRot -= stride;
        legs[2].xRot -= stride;
        legs[3].xRot += stride;
    }

    protected final void snarl(ModelPart jaw, float age, float rest) {
        jaw.xRot += rest + .08f * Mth.sin(age * .21f) + .65f * attackTime;
    }

    // The lower atlas strip is shared by the predator models' eyes and mouth parts.
    protected static LayerDefinition predatorLayer(MeshDefinition mesh) {
        return LayerDefinition.create(mesh, 128, 176);
    }

    protected static void eyeSocket(PartDefinition brow, float x, float y, float z) {
        box(brow, "eye_socket", 0, 128, x, y - .38f, z - .2f, 3, 2, 1);
    }

    protected static void curvedFang(PartDefinition parent, String name, int side, float x, float y, float z,
                                     int length, boolean lower) {
        int direction = lower ? -1 : 1;
        PartDefinition root = pivot(parent, name, side * x, y, z, -.18f * direction, 0, -side * .14f * direction);
        box(root, "root", 16, 128, -1, lower ? -length : 0, -1, 2, length, 2);
        PartDefinition tip = pivot(root, "curve", 0, direction * (length - .4f), 0,
            -.35f * direction, 0, -side * .24f * direction);
        box(tip, "tip", 24, 128, -.5f, lower ? -3 : 0, -.5f, 1, 3, 1);
    }

    protected static void toothRow(PartDefinition jaw, int side, float x, float y, float z, float spacing, int count) {
        for (int i = 0; i < count; i++) {
            PartDefinition tooth = pivot(jaw, "tooth_" + side + "_" + i,
                side * x, y, z + i * spacing, -.18f - i % 2 * .19f, 0, side * .15f);
            int length = 1 + i % 2;
            box(tooth, "point", 30, 128, -.5f, -length, -.5f, 1, length, 1);
        }
    }

    protected static void palate(PartDefinition jaw, float x, float y, float z, int width, int depth) {
        box(jaw, "palate", 0, 139, x, y - .65f, z, width, 1, depth);
    }

    protected static PartDefinition pivot(PartDefinition parent, String name, float x, float y, float z) {
        return pivot(parent, name, x, y, z, 0, 0, 0);
    }

    protected static PartDefinition pivot(PartDefinition parent, String name, float x, float y, float z,
                                          float pitch, float yaw, float roll) {
        return parent.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offsetAndRotation(x, y, z, pitch, yaw, roll));
    }

    protected static void box(PartDefinition parent, String name, int u, int v, float x, float y, float z,
                              int width, int height, int depth) {
        box(parent, name, u, v, x, y, z, width, height, depth, false);
    }

    protected static void box(PartDefinition parent, String name, int u, int v, float x, float y, float z,
                              int width, int height, int depth, boolean mirror) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).mirror(mirror).addBox(x, y, z, width, height, depth),
            PartPose.ZERO);
    }
}
