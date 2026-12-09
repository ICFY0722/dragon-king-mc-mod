package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.EmeraldFalconModel;
import com.dragonking.entity.beast.EmeraldFalconEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class EmeraldFalconRenderer extends SpiritBeastRenderer<EmeraldFalconEntity, EmeraldFalconModel> {
    public static final ModelLayerLocation LAYER = layer("emerald_falcon");

    public EmeraldFalconRenderer(EntityRendererProvider.Context context) {
        super(context, new EmeraldFalconModel(context.bakeLayer(LAYER)), "emerald_falcon", .40f, 1.12);
        addEmissiveMask("emerald_falcon_eyes");
    }
}
