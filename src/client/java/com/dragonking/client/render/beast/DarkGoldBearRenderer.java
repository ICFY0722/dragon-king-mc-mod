package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.DarkGoldBearModel;
import com.dragonking.client.render.BeastAuraRenderer;
import com.dragonking.entity.beast.DarkGoldBearEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class DarkGoldBearRenderer extends SpiritBeastRenderer<DarkGoldBearEntity, DarkGoldBearModel> {
    public static final ModelLayerLocation LAYER = layer("dark_gold_bear");

    public DarkGoldBearRenderer(EntityRendererProvider.Context context) {
        super(context, new DarkGoldBearModel(context.bakeLayer(LAYER)), "dark_gold_bear", .85f, 1.4);
        addEmissiveMask("dark_gold_bear_glow");
        addModelEffect(BeastAuraRenderer::renderBearClaws);
    }
}
