package com.dragonking.client.render.beast;

import com.dragonking.client.model.beast.DemonEyeTreeModel;
import com.dragonking.entity.beast.DemonEyeTreeEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class DemonEyeTreeRenderer extends SpiritBeastRenderer<DemonEyeTreeEntity, DemonEyeTreeModel> {
    public static final ModelLayerLocation LAYER = layer("demon_eye_tree");

    public DemonEyeTreeRenderer(EntityRendererProvider.Context context) {
        super(context, new DemonEyeTreeModel(context.bakeLayer(LAYER)), "demon_eye_tree", .88f, 1.4);
        addEmissiveMask("demon_eye_tree_glow");
    }
}
