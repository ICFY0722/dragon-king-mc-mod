package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.DreamIcewormModel;
import com.dragonking.entity.beast.DreamIcewormEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class DreamIcewormRenderer extends SpiritBeastRenderer<DreamIcewormEntity, DreamIcewormModel> {
    public static final ModelLayerLocation LAYER = layer("dream_iceworm");

    public DreamIcewormRenderer(EntityRendererProvider.Context context) {
        super(context, new DreamIcewormModel(context.bakeLayer(LAYER)), "dream_iceworm", .55f, 1.35);
        addEmissiveMask("dream_iceworm_glow");
    }
}
