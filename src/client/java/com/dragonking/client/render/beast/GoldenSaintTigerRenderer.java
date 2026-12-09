package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.GoldenSaintTigerModel;
import com.dragonking.entity.beast.GoldenSaintTigerEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class GoldenSaintTigerRenderer extends SpiritBeastRenderer<GoldenSaintTigerEntity, GoldenSaintTigerModel> {
    public static final ModelLayerLocation LAYER = layer("golden_saint_tiger");

    public GoldenSaintTigerRenderer(EntityRendererProvider.Context context) {
        super(context, new GoldenSaintTigerModel(context.bakeLayer(LAYER)), "golden_saint_tiger", .68f, 1.15);
        addEmissiveMask("golden_saint_tiger_glow");
    }
}
