package com.dragonking.client.mixin;

import com.dragonking.client.render.BattleArmorFeatureRenderer;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(InventoryScreen.class)
public abstract class InventoryArmorPreviewMixin {
    @Redirect(method = "renderEntityInInventory", at = @At(value = "INVOKE", remap = false,
        target = "Lcom/mojang/blaze3d/systems/RenderSystem;runAsFancy(Ljava/lang/Runnable;)V"))
    private static void dragonking$armorPreview(Runnable render) {
        BattleArmorFeatureRenderer.drawPreview(() -> RenderSystem.runAsFancy(render));
    }
}
