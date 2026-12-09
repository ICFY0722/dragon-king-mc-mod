package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.TitanApeModel;
import com.dragonking.entity.beast.TitanApeEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class TitanApeRenderer extends SpiritBeastRenderer<TitanApeEntity, TitanApeModel> {
    public static final ModelLayerLocation LAYER = layer("titan_ape");

    public TitanApeRenderer(EntityRendererProvider.Context context) {
        super(context, new TitanApeModel(context.bakeLayer(LAYER)), "titan_ape", 1.05f, 1.15);
        addEmissiveMask("titan_ape_eyes");
    }
}
