package com.dragonking.item;

import com.dragonking.combat.SoulBoneType;
import com.dragonking.combat.SoulStateManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public final class SoulBoneItem extends Item {
    private final SoulBoneType type;

    public SoulBoneItem(SoulBoneType type) {
        super(new Properties().stacksTo(1));
        this.type = type;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator()) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer serverPlayer) {
            if (SoulStateManager.state(serverPlayer).bone(type.slot) == type) {
                player.displayClientMessage(Component.translatable("soul_bone.dragonking.already_fused",
                    Component.translatable(type.key)), true);
                return InteractionResultHolder.fail(stack);
            }
            if (!player.getAbilities().instabuild) stack.shrink(1);
            SoulStateManager.fuseBone(serverPlayer, type);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("soul_bone.dragonking.fuse_tooltip", Component.translatable(type.slot.key()))
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(type.bonusKey()).withStyle(ChatFormatting.GOLD));
    }
}
