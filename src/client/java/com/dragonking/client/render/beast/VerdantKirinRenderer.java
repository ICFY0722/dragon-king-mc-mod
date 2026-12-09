package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.VerdantKirinModel;
import com.dragonking.entity.beast.VerdantKirinEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class VerdantKirinRenderer extends SpiritBeastRenderer<VerdantKirinEntity, VerdantKirinModel> {
    public static final ModelLayerLocation LAYER = layer("verdant_kirin");

    public VerdantKirinRenderer(EntityRendererProvider.Context context) {
        super(context, new VerdantKirinModel(context.bakeLayer(LAYER)), "verdant_kirin", .69f, 1.40);
        addEmissiveMask("verdant_kirin_glow");
    }
}
