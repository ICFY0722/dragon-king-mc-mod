package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.ThreeHeadedMastiffModel;
import com.dragonking.entity.beast.ThreeHeadedMastiffEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class ThreeHeadedMastiffRenderer extends SpiritBeastRenderer<ThreeHeadedMastiffEntity, ThreeHeadedMastiffModel> {
    public static final ModelLayerLocation LAYER = layer("three_headed_mastiff");

    public ThreeHeadedMastiffRenderer(EntityRendererProvider.Context context) {
        super(context, new ThreeHeadedMastiffModel(context.bakeLayer(LAYER)), "three_headed_mastiff", .74f, 1.2);
        addEmissiveMask("three_headed_mastiff_glow");
    }
}
