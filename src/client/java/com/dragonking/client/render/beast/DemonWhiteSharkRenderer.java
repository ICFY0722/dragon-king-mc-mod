package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.DemonWhiteSharkModel;
import com.dragonking.entity.beast.DemonWhiteSharkEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class DemonWhiteSharkRenderer extends SpiritBeastRenderer<DemonWhiteSharkEntity, DemonWhiteSharkModel> {
    public static final ModelLayerLocation LAYER = layer("demon_white_shark");

    public DemonWhiteSharkRenderer(EntityRendererProvider.Context context) {
        super(context, new DemonWhiteSharkModel(context.bakeLayer(LAYER)), "demon_white_shark", .62f, 1.65);
        addEmissiveMask("demon_white_shark_eyes");
    }
}
