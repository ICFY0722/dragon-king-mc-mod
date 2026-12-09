package com.dragonking.client.mixin;

import com.dragonking.client.render.CastAtmosphere;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @Shadow private static float fogRed;
    @Shadow private static float fogGreen;
    @Shadow private static float fogBlue;

    @Inject(method = "setupColor(Lnet/minecraft/client/Camera;FLnet/minecraft/client/multiplayer/ClientLevel;IF)V", at = @At("TAIL"))
    private static void dragonking$castFogColor(Camera camera, float partial, ClientLevel level, int distance,
                                                 float darkenWorld, CallbackInfo ci) {
        if (!dragonking$canTint(camera)) return;
        var cast = CastAtmosphere.sample(level, camera.getPosition(), partial);
        if (cast.strength() <= 0) return;
        float weight = .38f * cast.strength();
        fogRed = Mth.lerp(weight, fogRed, (float) cast.color().x);
        fogGreen = Mth.lerp(weight, fogGreen, (float) cast.color().y);
        fogBlue = Mth.lerp(weight, fogBlue, (float) cast.color().z);
        RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0);
    }

    @Inject(method = "setupFog(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/FogRenderer$FogMode;FZF)V", at = @At("TAIL"))
    private static void dragonking$castFogDistance(Camera camera, FogRenderer.FogMode mode, float distance,
                                                    boolean thick, float partial, CallbackInfo ci) {
        if (mode != FogRenderer.FogMode.FOG_TERRAIN || thick || !dragonking$canTint(camera)) return;
        var cast = CastAtmosphere.sample(Minecraft.getInstance().level, camera.getPosition(), partial);
        float end = RenderSystem.getShaderFogEnd();
        if (cast.strength() <= 0 || end <= cast.fogEnd()) return;
        float start = RenderSystem.getShaderFogStart();
        RenderSystem.setShaderFogStart(Mth.lerp(cast.strength(), start, Math.min(start, 28f)));
        RenderSystem.setShaderFogEnd(Mth.lerp(cast.strength(), end, cast.fogEnd()));
    }

    @Unique
    private static boolean dragonking$canTint(Camera camera) {
        return camera.getFluidInCamera() == FogType.NONE
            && (!(camera.getEntity() instanceof LivingEntity living)
                || !living.hasEffect(MobEffects.BLINDNESS) && !living.hasEffect(MobEffects.DARKNESS));
    }
}
