package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.FrostRhinoModel;
import com.dragonking.entity.beast.FrostRhinoEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class FrostRhinoRenderer extends SpiritBeastRenderer<FrostRhinoEntity, FrostRhinoModel> {
    public static final ModelLayerLocation LAYER = layer("frost_rhino");

    public FrostRhinoRenderer(EntityRendererProvider.Context context) {
        super(context, new FrostRhinoModel(context.bakeLayer(LAYER)), "frost_rhino", .83f, 1.3);
        addEmissiveMask("frost_rhino_glow");
    }
}
