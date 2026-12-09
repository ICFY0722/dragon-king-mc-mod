package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.EarthKingScorpionModel;
import com.dragonking.entity.beast.EarthKingScorpionEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class EarthKingScorpionRenderer extends SpiritBeastRenderer<EarthKingScorpionEntity, EarthKingScorpionModel> {
    public static final ModelLayerLocation LAYER = layer("earth_king_scorpion");

    public EarthKingScorpionRenderer(EntityRendererProvider.Context context) {
        super(context, new EarthKingScorpionModel(context.bakeLayer(LAYER)), "earth_king_scorpion", .72f, 1.35);
        addEmissiveMask("earth_king_scorpion_glow");
    }
}
