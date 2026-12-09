package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.EvilOrcaKingModel;
import com.dragonking.entity.beast.EvilOrcaKingEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class EvilOrcaKingRenderer extends SpiritBeastRenderer<EvilOrcaKingEntity, EvilOrcaKingModel> {
    public static final ModelLayerLocation LAYER = layer("evil_orca_king");

    public EvilOrcaKingRenderer(EntityRendererProvider.Context context) {
        super(context, new EvilOrcaKingModel(context.bakeLayer(LAYER)), "evil_orca_king", .92f, 1.55);
        addEmissiveMask("evil_orca_king_glow");
    }
}
