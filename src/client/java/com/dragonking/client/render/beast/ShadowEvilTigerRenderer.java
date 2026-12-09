package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.ShadowEvilTigerModel;
import com.dragonking.client.render.BeastAuraRenderer;
import com.dragonking.entity.beast.ShadowEvilTigerEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class ShadowEvilTigerRenderer extends SpiritBeastRenderer<ShadowEvilTigerEntity, ShadowEvilTigerModel> {
    public static final ModelLayerLocation LAYER = layer("shadow_evil_tiger");

    public ShadowEvilTigerRenderer(EntityRendererProvider.Context context) {
        super(context, new ShadowEvilTigerModel(context.bakeLayer(LAYER)), "shadow_evil_tiger", .82f, 2.05);
        addEmissiveMask("shadow_evil_tiger_glow");
        addModelEffect(BeastAuraRenderer::renderTiger);
    }
}
