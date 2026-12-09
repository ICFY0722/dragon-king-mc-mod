package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.EmeraldSwanModel;
import com.dragonking.entity.beast.EmeraldSwanEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class EmeraldSwanRenderer extends SpiritBeastRenderer<EmeraldSwanEntity, EmeraldSwanModel> {
    public static final ModelLayerLocation LAYER = layer("emerald_swan");

    public EmeraldSwanRenderer(EntityRendererProvider.Context context) {
        super(context, new EmeraldSwanModel(context.bakeLayer(LAYER)), "emerald_swan", .56f, 1.25);
        addEmissiveMask("emerald_swan_glow");
    }
}
