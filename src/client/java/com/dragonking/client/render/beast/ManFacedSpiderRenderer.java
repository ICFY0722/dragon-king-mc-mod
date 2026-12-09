package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.ManFacedSpiderModel;
import com.dragonking.entity.beast.ManFacedSpiderEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class ManFacedSpiderRenderer extends SpiritBeastRenderer<ManFacedSpiderEntity, ManFacedSpiderModel> {
    public static final ModelLayerLocation LAYER = layer("man_faced_spider");

    public ManFacedSpiderRenderer(EntityRendererProvider.Context context) {
        super(context, new ManFacedSpiderModel(context.bakeLayer(LAYER)), "man_faced_spider", .54f, .85);
        addEmissiveMask("man_faced_spider_eyes");
    }
}
