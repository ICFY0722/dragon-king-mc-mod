package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.ThunderVineModel;
import com.dragonking.entity.beast.ThunderVineEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class ThunderVineRenderer extends SpiritBeastRenderer<ThunderVineEntity, ThunderVineModel> {
    public static final ModelLayerLocation LAYER = layer("thunder_vine");

    public ThunderVineRenderer(EntityRendererProvider.Context context) {
        super(context, new ThunderVineModel(context.bakeLayer(LAYER)), "thunder_vine", .48f, .80);
        addEmissiveMask("thunder_vine_glow");
    }
}
