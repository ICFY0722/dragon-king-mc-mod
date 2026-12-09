package com.dragonking.client.render;

import com.dragonking.DragonKingMod;
import com.dragonking.client.model.AbyssalFiendModel;
import com.dragonking.entity.AbyssalFiendEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class AbyssalFiendRenderer extends MobRenderer<AbyssalFiendEntity, AbyssalFiendModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(DragonKingMod.id("abyssal_fiend"), "main");
    private static final ResourceLocation TEXTURE = DragonKingMod.id("textures/entity/abyssal_fiend.png");

    public AbyssalFiendRenderer(EntityRendererProvider.Context context) {
        super(context, new AbyssalFiendModel(context.bakeLayer(LAYER)), .67f);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, AbyssalFiendEntity entity,
                               float limb, float speed, float partial, float age, float yaw, float pitch) {
                if (entity.isInvisible()) return;
                var effects = ManifestationRenderer.entityEffects();
                var glow = VfxGeometry.hot(effects);
                float pulse = .72f + .22f * Mth.sin(age * .105f);
                pose.pushPose();
                getParentModel().moveToChest(pose);
                Vec3 center = new Vec3(0, .285, -.263);
                VfxGeometry.softOrb(pose, glow, center, new Vec3(0, 0, -1), .25, 0x942aff, pulse * .54f);
                VfxGeometry.astralCrystal(pose, effects, center.add(0, -.145, -.035), center.add(0, .16, -.035),
                    .131, 4, 0xa34fff, pulse, true);
                VfxGeometry.diamond(pose, glow, center.add(0, 0, -.155), .095, .144, 0xe9afff, pulse);
                pose.popPose();
                ManifestationRenderer.finishEntityEffects(effects);
            }
        });
    }

    @Override
    protected void scale(AbyssalFiendEntity entity, PoseStack pose, float partial) { pose.scale(1.12f, 1.12f, 1.12f); }

    @Override
    public ResourceLocation getTextureLocation(AbyssalFiendEntity entity) { return TEXTURE; }
}
