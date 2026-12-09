package com.dragonking.client.render;

import com.dragonking.client.ClientSoulState;
import com.dragonking.client.model.GoldenDragonClawModel;
import com.dragonking.combat.CastPhase;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.phys.Vec3;

public final class DragonClawFeatureRenderer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final GoldenDragonClawModel CLAW = new GoldenDragonClawModel();
    private static final Vec3 HAND_VIEW_FORWARD = new Vec3(0, 0, -1);

    public DragonClawFeatureRenderer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float swing,
                       float swingAmount, float partial, float age, float yaw, float pitch) {
        if (!player.isInvisible() && !player.isSpectator()) {
            renderClaw(pose, buffers, light, player, getParentModel().rightArm, partial, false);
        }
    }

    public static void renderRightArm(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                                      ModelPart rightArm, float partial) {
        renderClaw(pose, buffers, light, player, rightArm, partial, true);
    }

    private static void renderClaw(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                                   ModelPart rightArm, float partial, boolean firstPerson) {
        if (!ClientSoulState.claw(player) || player.isInvisible() || player.isSpectator()) return;
        var effects = ManifestationRenderer.entityEffects();
        var sightline = firstPerson ? VfxGeometry.protectSightline(new PoseStack(), Vec3.ZERO, HAND_VIEW_FORWARD) : null;
        pose.pushPose();
        try {
            rightArm.translateAndRotate(pose);
            float castAge = ClientSoulState.age(player, partial);
            boolean casting = castAge < CastPhase.END;
            boolean capturePaused = (firstPerson || !casting) && VfxBloomPipeline.pauseCapture();
            try {
                CLAW.render(pose, buffers, effects, light, player.tickCount + partial, castAge, firstPerson);
            } finally {
                if (firstPerson || !casting) VfxBloomPipeline.restoreCapture(capturePaused);
            }
            ManifestationRenderer.finishEntityEffects(effects);
        } finally {
            pose.popPose();
            if (firstPerson) VfxGeometry.restoreSightline(sightline);
        }
    }
}
