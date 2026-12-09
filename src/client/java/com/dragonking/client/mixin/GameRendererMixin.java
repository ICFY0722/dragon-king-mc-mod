package com.dragonking.client.mixin;

import com.dragonking.client.ClientSoulState;
import com.dragonking.client.render.CastAtmosphere;
import com.dragonking.client.render.SoulRingRenderer;
import com.dragonking.combat.CastPhase;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "getDarkenWorldAmount(F)F", at = @At("RETURN"), cancellable = true)
    private void dragonking$castWorldShade(float partial, CallbackInfoReturnable<Float> cir) {
        Minecraft client = Minecraft.getInstance();
        Camera camera = client.gameRenderer.getMainCamera();
        if (client.level == null || camera.getEntity() == null || camera.getFluidInCamera() != FogType.NONE) return;
        float castDarken = CastAtmosphere.sample(client.level, camera.getPosition(), partial).darken();
        if (castDarken > cir.getReturnValueF()) cir.setReturnValue(castDarken);
    }

    @Inject(method = "getFov(Lnet/minecraft/client/Camera;FZ)D", at = @At("RETURN"), cancellable = true)
    private void dragonking$clawFov(Camera camera, float partial, boolean useSettings, CallbackInfoReturnable<Double> cir) {
        Minecraft client = Minecraft.getInstance();
        var player = client.player;
        if (!useSettings || player == null || camera.getEntity() != player || player.isSpectator()
            || player.isScoping() || client.screen != null) return;
        var cast = ClientSoulState.localCast();
        if (cast == null || !cast.skillId().equals("dg-1")) return;
        float age = ClientSoulState.age(player, partial);
        float charge = SoulRingRenderer.window(age, CastPhase.MANIFESTATION.tick,
            CastPhase.RELEASE.tick - 4, CastPhase.RELEASE.tick - 1, CastPhase.RELEASE.tick + 2);
        float dash = SoulRingRenderer.window(age, CastPhase.RELEASE.tick,
            CastPhase.RELEASE.tick + 4, CastPhase.IMPACT.tick - 3, CastPhase.IMPACT.tick + 2);
        float landing = SoulRingRenderer.window(age, CastPhase.IMPACT.tick,
            CastPhase.IMPACT.tick + 1, CastPhase.IMPACT.tick + 3, CastPhase.IMPACT.tick + 9);
        double pulse = (.064 * charge - .087 * dash + .028 * landing) * client.options.fovEffectScale().get();
        if (pulse != 0) cir.setReturnValue(cir.getReturnValue() * (1 + pulse));
    }
}
