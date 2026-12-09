package com.dragonking.client.render;

import com.dragonking.DragonKingMod;
import com.dragonking.client.model.DarkGoldConstructModel;
import com.dragonking.entity.DarkGoldConstructEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class DarkGoldConstructRenderer extends MobRenderer<DarkGoldConstructEntity, DarkGoldConstructModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(DragonKingMod.id("dark_gold_construct"), "main");
    private static final ResourceLocation TEXTURE = DragonKingMod.id("textures/entity/dark_gold_construct.png");

    public DarkGoldConstructRenderer(EntityRendererProvider.Context context) {
        super(context, new DarkGoldConstructModel(context.bakeLayer(LAYER)), .58f);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, DarkGoldConstructEntity entity,
                               float limb, float speed, float partial, float age, float yaw, float pitch) {
                if (entity.isInvisible()) return;
                var effects = ManifestationRenderer.entityEffects();
                getParentModel().renderArmor(pose, effects, age, .52f + .09f * Mth.sin(age * .067f));
                ManifestationRenderer.finishEntityEffects(effects);
            }
        });
    }

    @Override
    protected void scale(DarkGoldConstructEntity entity, PoseStack pose, float partial) { pose.scale(1.10f, 1.10f, 1.10f); }

    @Override
    public ResourceLocation getTextureLocation(DarkGoldConstructEntity entity) { return TEXTURE; }
}
