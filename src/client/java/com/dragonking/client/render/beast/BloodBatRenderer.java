package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.BloodBatModel;
import com.dragonking.entity.beast.BloodBatEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class BloodBatRenderer extends SpiritBeastRenderer<BloodBatEntity, BloodBatModel> {
    public static final ModelLayerLocation LAYER = layer("blood_bat");

    public BloodBatRenderer(EntityRendererProvider.Context context) {
        super(context, new BloodBatModel(context.bakeLayer(LAYER)), "blood_bat", .34f, .95);
        addEmissiveMask("blood_bat_eyes");
    }
}
