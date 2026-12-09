package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.GoldenCrocodileModel;
import com.dragonking.entity.beast.GoldenCrocodileEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class GoldenCrocodileRenderer extends SpiritBeastRenderer<GoldenCrocodileEntity, GoldenCrocodileModel> {
    public static final ModelLayerLocation LAYER = layer("golden_crocodile");

    public GoldenCrocodileRenderer(EntityRendererProvider.Context context) {
        super(context, new GoldenCrocodileModel(context.bakeLayer(LAYER)), "golden_crocodile", .78f, 1.35);
        addEmissiveMask("golden_crocodile_glow");
    }
}
