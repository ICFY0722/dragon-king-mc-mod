package com.dragonking.item;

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

public final class DouluoMechaCoreItem extends Item {
    private final int tier;

    public DouluoMechaCoreItem(int tier) {
        super(new Properties().stacksTo(1).fireResistant());
        this.tier = tier;
    }

    public int tier() { return tier; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || player.isPassenger()) return InteractionResultHolder.pass(stack);
        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
        if (player instanceof ServerPlayer serverPlayer) {
            if (!SoulStateManager.useMechaCore(serverPlayer, tier, player.isShiftKeyDown())) {
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.dragonking.mecha.tier." + tier).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.dragonking.mecha.usage").withStyle(ChatFormatting.GRAY));
    }
}
