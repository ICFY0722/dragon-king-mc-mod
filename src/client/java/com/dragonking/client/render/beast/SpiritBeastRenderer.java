package com.dragonking.client.render.beast;

import com.dragonking.DragonKingMod;
import com.dragonking.client.model.beast.BeastModel;
import com.dragonking.client.render.BeastAuraRenderer;
import com.dragonking.entity.beast.SpiritBeastEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public abstract class SpiritBeastRenderer<T extends SpiritBeastEntity, M extends BeastModel<T>> extends MobRenderer<T, M> {
    private final ResourceLocation texture;
    private final float baseShadow;
    private final double overhang;

    protected SpiritBeastRenderer(EntityRendererProvider.Context context, M model, String species, float shadow, double overhang) {
        super(context, model, shadow);
        texture = DragonKingMod.id("textures/entity/" + species + ".png");
        baseShadow = shadow;
        this.overhang = overhang;
    }

    protected static ModelLayerLocation layer(String species) {
        return new ModelLayerLocation(DragonKingMod.id(species), "main");
    }

    protected final void addEmissiveMask(String name) {
        RenderType emissive = RenderType.eyes(DragonKingMod.id("textures/entity/" + name + ".png"));
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, T beast, float limb,
                               float speed, float partial, float age, float yaw, float pitch) {
                if (beast.isInvisible()) return;
                float glint = BeastAuraRenderer.eyeGlint(beast, partial);
                getParentModel().renderToBuffer(pose, buffers.getBuffer(emissive),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glint, glint, glint, 1);
            }
        });
    }

    @FunctionalInterface
    protected interface ModelEffect<T, M> {
        void render(M model, T beast, PoseStack pose, float partial);
    }

    protected final void addModelEffect(ModelEffect<T, M> effect) {
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, T beast, float limb,
                               float speed, float partial, float age, float yaw, float pitch) {
                if (!beast.isInvisible()) effect.render(getParentModel(), beast, pose, partial);
            }
        });
    }

    @Override
    public boolean shouldRender(T beast, Frustum frustum, double x, double y, double z) {
        if (super.shouldRender(beast, frustum, x, y, z)) return true;
        double extra = overhang * beast.ageScale();
        if (beast.ringTier().minYears >= 100) extra = Math.max(extra, beast.getBbWidth());
        return beast.shouldRender(x, y, z) && frustum.isVisible(beast.getBoundingBox().inflate(extra));
    }

    @Override
    public void render(T beast, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = baseShadow * beast.ageScale();
        super.render(beast, yaw, partial, pose, buffers, light);
        BeastAuraRenderer.render(beast, pose, partial);
    }

    @Override
    protected void scale(T beast, PoseStack pose, float partial) {
        float ageScale = beast.ageScale();
        pose.scale(ageScale, ageScale, ageScale);
    }

    @Override
    public ResourceLocation getTextureLocation(T beast) { return texture; }
}
