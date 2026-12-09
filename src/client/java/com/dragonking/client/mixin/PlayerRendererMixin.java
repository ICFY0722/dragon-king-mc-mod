package com.dragonking.client.mixin;

import com.dragonking.client.render.DragonClawFeatureRenderer;
import com.dragonking.client.render.BattleArmorFeatureRenderer;
import com.dragonking.client.render.ExternalSoulBoneFeatureRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin extends LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    protected PlayerRendererMixin(EntityRendererProvider.Context context, PlayerModel<AbstractClientPlayer> model, float shadow) {
        super(context, model, shadow);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void dragonking$addFeatureLayers(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
        addLayer(new DragonClawFeatureRenderer(this));
        addLayer(new BattleArmorFeatureRenderer(this));
        addLayer(new ExternalSoulBoneFeatureRenderer(this));
    }

    @Inject(method = "renderRightHand", at = @At("TAIL"))
    private void dragonking$renderRightClaw(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, CallbackInfo ci) {
        DragonClawFeatureRenderer.renderRightArm(pose, buffers, light, player, getModel().rightArm, Minecraft.getInstance().getFrameTime());
    }
}
