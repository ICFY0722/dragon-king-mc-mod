package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.CrestedPhoenixSerpentModel;
import com.dragonking.entity.beast.CrestedPhoenixSerpentEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class CrestedPhoenixSerpentRenderer extends SpiritBeastRenderer<CrestedPhoenixSerpentEntity, CrestedPhoenixSerpentModel> {
    public static final ModelLayerLocation LAYER = layer("crested_phoenix_serpent");

    public CrestedPhoenixSerpentRenderer(EntityRendererProvider.Context context) {
        super(context, new CrestedPhoenixSerpentModel(context.bakeLayer(LAYER)), "crested_phoenix_serpent", .46f, 1.5);
        addEmissiveMask("crested_phoenix_serpent_glow");
    }
}
