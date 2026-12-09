package com.dragonking.client.mixin;

import com.dragonking.DragonKingMod;
import com.dragonking.item.BattleArmorItem;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HumanoidArmorLayer.class)
public abstract class BattleArmorTextureMixin {
    @Inject(method = "getArmorLocation", at = @At("HEAD"), cancellable = true)
    private void dragonking$armorTexture(ArmorItem item, boolean inner, String overlay,
                                        CallbackInfoReturnable<ResourceLocation> result) {
        if (item instanceof BattleArmorItem armor) {
            result.setReturnValue(DragonKingMod.id("textures/models/armor/word" + armor.word() + "_layer_" + (inner ? 2 : 1) + ".png"));
        }
    }
}
