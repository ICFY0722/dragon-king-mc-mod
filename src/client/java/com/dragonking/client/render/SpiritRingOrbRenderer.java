package com.dragonking.client.render;

import com.dragonking.client.ClientSoulState;
import com.dragonking.entity.SpiritRingOrbEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

public final class SpiritRingOrbRenderer extends EntityRenderer<SpiritRingOrbEntity> {
    public SpiritRingOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(SpiritRingOrbEntity entity, Frustum frustum, double x, double y, double z) {
        return entity.shouldRender(x, y, z) && frustum.isVisible(entity.getBoundingBox().inflate(.75, 1, .75));
    }

    @Override
    public void render(SpiritRingOrbEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var ring = entity.ring();
        float time = entity.tickCount + partial;
        Vec3 center = new Vec3(0, entity.hoverHeight(partial), 0);
        float alpha = .82f + .13f * (float) Math.sin(time * .17);
        var effects = ManifestationRenderer.entityEffects();
        SoulRingRenderer.orbHalo(pose, effects, center, ring.tier(), time, alpha);
        VfxGeometry.astralCrystal(pose, effects, center.add(0, -.20, 0), center.add(0, .22, 0),
            .14, 6, ring.tier().highlightColor, alpha, true);
        ManifestationRenderer.finishEntityEffects(effects);

        if (entityRenderDispatcher.distanceToSqr(entity) <= 18 * 18) {
            Component title = ClientSoulState.orbTitle(ring);
            Component status = ClientSoulState.orbStatus(ring, entity.absorbingBy() >= 0);
            pose.pushPose();
            pose.translate(0, .27, 0);
            renderNameTag(entity, title, pose, buffers, 0x00f000f0);
            pose.popPose();
            renderNameTag(entity, status, pose, buffers, 0x00f000f0);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritRingOrbEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
