package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.ThousandTonAntModel;
import com.dragonking.entity.beast.ThousandTonAntEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class ThousandTonAntRenderer extends SpiritBeastRenderer<ThousandTonAntEntity, ThousandTonAntModel> {
    public static final ModelLayerLocation LAYER = layer("thousand_ton_ant");

    public ThousandTonAntRenderer(EntityRendererProvider.Context context) {
        super(context, new ThousandTonAntModel(context.bakeLayer(LAYER)), "thousand_ton_ant", .68f, 1.1);
        addEmissiveMask("thousand_ton_ant_glow");
    }
}
