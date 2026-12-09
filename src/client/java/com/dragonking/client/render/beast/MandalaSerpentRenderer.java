package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.MandalaSerpentModel;
import com.dragonking.entity.beast.MandalaSerpentEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class MandalaSerpentRenderer extends SpiritBeastRenderer<MandalaSerpentEntity, MandalaSerpentModel> {
    public static final ModelLayerLocation LAYER = layer("mandala_serpent");

    public MandalaSerpentRenderer(EntityRendererProvider.Context context) {
        super(context, new MandalaSerpentModel(context.bakeLayer(LAYER)), "mandala_serpent", .43f, 1.65);
        addEmissiveMask("mandala_serpent_glow");
    }
}
