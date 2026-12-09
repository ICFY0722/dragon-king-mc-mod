package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.TitanSnowDemonModel;
import com.dragonking.entity.beast.TitanSnowDemonEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class TitanSnowDemonRenderer extends SpiritBeastRenderer<TitanSnowDemonEntity, TitanSnowDemonModel> {
    public static final ModelLayerLocation LAYER = layer("titan_snow_demon");

    public TitanSnowDemonRenderer(EntityRendererProvider.Context context) {
        super(context, new TitanSnowDemonModel(context.bakeLayer(LAYER)), "titan_snow_demon", .95f, 1.35);
        addEmissiveMask("titan_snow_demon_glow");
    }
}
