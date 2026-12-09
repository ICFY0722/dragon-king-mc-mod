package com.dragonking.client.mixin;

import com.dragonking.client.render.VfxRenderState;
import com.mojang.blaze3d.shaders.BlendMode;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ShaderInstance.class)
public abstract class ShaderInstanceMixin {
    @Redirect(method = "apply()V",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/shaders/BlendMode;apply()V"))
    private void dragonking$keepVfxLayerBlend(BlendMode blend) {
        if (!VfxRenderState.usesLayerBlend()) blend.apply();
    }
}
