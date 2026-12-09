package com.dragonking.client.mixin;

import com.dragonking.client.DragonKingClientMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(KeyMapping.class)
public abstract class KeyMappingInputMixin {
    @Shadow @Final private static Map<InputConstants.Key, KeyMapping> MAP;
    @Shadow private int clickCount;

    @Inject(method = "click", at = @At("TAIL"))
    private static void dragonking$deliverSharedClicks(InputConstants.Key key, CallbackInfo ci) {
        KeyMapping vanillaRecipient = MAP.get(key);
        for (KeyMapping binding : DragonKingClientMod.sharedBindings()) {
            if (binding != vanillaRecipient && KeyBindingHelper.getBoundKeyOf(binding).equals(key)) {
                ((KeyMappingInputMixin) (Object) binding).clickCount++;
            }
        }
    }

    @Inject(method = "set", at = @At("TAIL"))
    private static void dragonking$deliverSharedKeyState(InputConstants.Key key, boolean down, CallbackInfo ci) {
        KeyMapping vanillaRecipient = MAP.get(key);
        for (KeyMapping binding : DragonKingClientMod.sharedBindings()) {
            if (binding != vanillaRecipient && KeyBindingHelper.getBoundKeyOf(binding).equals(key)) {
                binding.setDown(down);
            }
        }
    }
}
