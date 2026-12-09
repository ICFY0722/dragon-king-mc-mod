package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.AzureBullPythonModel;
import com.dragonking.client.render.BeastAuraRenderer;
import com.dragonking.entity.beast.AzureBullPythonEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class AzureBullPythonRenderer extends SpiritBeastRenderer<AzureBullPythonEntity, AzureBullPythonModel> {
    public static final ModelLayerLocation LAYER = layer("azure_bull_python");

    public AzureBullPythonRenderer(EntityRendererProvider.Context context) {
        super(context, new AzureBullPythonModel(context.bakeLayer(LAYER)), "azure_bull_python", .94f, 3.30);
        addEmissiveMask("azure_bull_python_glow");
        addModelEffect(BeastAuraRenderer::renderAzure);
    }
}
