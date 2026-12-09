package com.dragonking.client.mixin;

import com.dragonking.client.render.CastAtmosphere;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public abstract class ClientLevelSkyMixin {
    @Inject(method = "getSkyColor(Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
    private void dragonking$castSky(Vec3 camera, float partial, CallbackInfoReturnable<Vec3> cir) {
        cir.setReturnValue(dragonking$tint(camera, partial, cir.getReturnValue(), false));
    }

    @Inject(method = "getCloudColor(F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
    private void dragonking$castClouds(float partial, CallbackInfoReturnable<Vec3> cir) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        cir.setReturnValue(dragonking$tint(camera, partial, cir.getReturnValue(), true));
    }

    @Unique
    private Vec3 dragonking$tint(Vec3 camera, float partial, Vec3 original, boolean clouds) {
        var cast = CastAtmosphere.sample((ClientLevel) (Object) this, camera, partial);
        if (cast.strength() <= 0) return original;
        Vec3 tint = clouds ? cast.color().scale(1.27).add(.009, .009, .014) : cast.color().scale(.94);
        return original.lerp(tint, cast.strength() * (clouds ? .96 : .997));
    }
}
