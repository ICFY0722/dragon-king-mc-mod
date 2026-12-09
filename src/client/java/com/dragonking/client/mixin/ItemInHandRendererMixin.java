package com.dragonking.client.mixin;

import com.dragonking.client.ClientSoulState;
import com.dragonking.client.render.GoldenDragonSpearRenderer;
import com.dragonking.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
    private void dragonking$renderSpear(LivingEntity holder, ItemStack item, ItemDisplayContext context, boolean left,
                                      PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!item.is(ModItems.GOLDEN_DRAGON_SPEAR)) return;
        boolean firstPerson = context.firstPerson();
        if (firstPerson || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
            GoldenDragonSpearRenderer.render(pose, buffers, firstPerson, left);
            ci.cancel();
        }
    }

    @Invoker("renderPlayerArm")
    protected abstract void dragonking$renderPlayerArm(PoseStack pose, MultiBufferSource buffer, int light,
                                                      float equip, float swing, HumanoidArm arm);

    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void dragonking$heldRightClaw(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
                                         float swing, ItemStack item, float equip, PoseStack pose,
                                         MultiBufferSource buffers, int light, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (player != client.player || !client.options.getCameraType().isFirstPerson()) return;
        HumanoidArm anatomicalArm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        if (anatomicalArm == HumanoidArm.RIGHT && ClientSoulState.claw(player) && !player.isInvisible()
            && !player.isScoping() && (!item.isEmpty() || hand == InteractionHand.OFF_HAND) && !item.is(Items.FILLED_MAP)) {
            pose.pushPose();
            dragonking$renderPlayerArm(pose, buffers, light, equip, swing, HumanoidArm.RIGHT);
            pose.popPose();
            // PlayerRenderer's right-hand hook also renders the talon core and bloom on this arm.
        }
    }
}
