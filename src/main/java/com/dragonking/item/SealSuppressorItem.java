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

public final class SealSuppressorItem extends Item {
    private final int whaleGlueAgeBonus;
    private final int stabilizerCharges;
    private final int spiritBonus;
    private final int xpBonus;
    private final boolean clearDebuffs;
    private final String guideKey;

    public SealSuppressorItem(int whaleGlueAgeBonus, int stabilizerCharges, int spiritBonus, int xpBonus,
                              boolean clearDebuffs, String guideKey) {
        super(new Properties().stacksTo(16));
        this.whaleGlueAgeBonus = whaleGlueAgeBonus;
        this.stabilizerCharges = stabilizerCharges;
        this.spiritBonus = spiritBonus;
        this.xpBonus = xpBonus;
        this.clearDebuffs = clearDebuffs;
        this.guideKey = guideKey;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
        if (player instanceof ServerPlayer serverPlayer) {
            if (!SoulStateManager.consumeSealSuppressor(serverPlayer, whaleGlueAgeBonus, stabilizerCharges,
                spiritBonus, xpBonus, clearDebuffs)) {
                return InteractionResultHolder.fail(stack);
            }
            if (!player.isCreative()) stack.shrink(1);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(guideKey).withStyle(ChatFormatting.AQUA));
    }
}
