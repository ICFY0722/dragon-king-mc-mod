package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.NetherWolfModel;
import com.dragonking.entity.beast.NetherWolfEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class NetherWolfRenderer extends SpiritBeastRenderer<NetherWolfEntity, NetherWolfModel> {
    public static final ModelLayerLocation LAYER = layer("nether_wolf");

    public NetherWolfRenderer(EntityRendererProvider.Context context) {
        super(context, new NetherWolfModel(context.bakeLayer(LAYER)), "nether_wolf", .52f, .85);
        addEmissiveMask("nether_wolf_eyes");
    }
}
