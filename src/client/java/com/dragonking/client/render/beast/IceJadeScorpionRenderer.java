package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.IceJadeScorpionModel;
import com.dragonking.entity.beast.IceJadeScorpionEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class IceJadeScorpionRenderer extends SpiritBeastRenderer<IceJadeScorpionEntity, IceJadeScorpionModel> {
    public static final ModelLayerLocation LAYER = layer("ice_jade_scorpion");

    public IceJadeScorpionRenderer(EntityRendererProvider.Context context) {
        super(context, new IceJadeScorpionModel(context.bakeLayer(LAYER)), "ice_jade_scorpion", .56f, 1.20);
        addEmissiveMask("ice_jade_scorpion_glow");
    }
}
