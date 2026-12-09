package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.CrimsonWyrmModel;
import com.dragonking.client.render.BeastAuraRenderer;
import com.dragonking.entity.beast.CrimsonWyrmEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class CrimsonWyrmRenderer extends SpiritBeastRenderer<CrimsonWyrmEntity, CrimsonWyrmModel> {
    public static final ModelLayerLocation LAYER = layer("crimson_wyrm");

    public CrimsonWyrmRenderer(EntityRendererProvider.Context context) {
        super(context, new CrimsonWyrmModel(context.bakeLayer(LAYER)), "crimson_wyrm", 1.02f, 3.0);
        addEmissiveMask("crimson_wyrm_glow");
        addModelEffect(BeastAuraRenderer::renderWyrm);
    }
}
