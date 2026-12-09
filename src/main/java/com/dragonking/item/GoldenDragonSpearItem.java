package com.dragonking.item;

import com.dragonking.ModSounds;
import com.dragonking.combat.SoulStateManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.List;

public final class GoldenDragonSpearItem extends SwordItem {
    private static final int DURABILITY = 3000;
    private static final String DEVOUR_TAG = "SpearDevour";
    public static final int MAX_DEVOUR = 100;

    public GoldenDragonSpearItem() {
        super(new SpearTier(), 12, -2.2f, new Properties().durability(DURABILITY).fireResistant());
    }

    public static int devour(ItemStack stack) {
        var tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(MAX_DEVOUR, tag.getInt(DEVOUR_TAG)));
    }

    public static void addDevour(ItemStack stack, int delta) {
        int next = Math.max(0, Math.min(MAX_DEVOUR, devour(stack) + delta));
        stack.getOrCreateTag().putInt(DEVOUR_TAG, next);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && player.getOffhandItem().is(ModItems.EVIL_SOUL_CORE)) {
            return InteractionResultHolder.pass(stack);
        }
        if (player.isSpectator() || player.isPassenger() || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer && SoulStateManager.channelSpearDevour(serverPlayer, hand, stack)) {
                return InteractionResultHolder.consume(stack);
            }
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (!SoulStateManager.thrustSpear(serverPlayer, hand, stack)) return InteractionResultHolder.fail(stack);
            level.playSound(null, player.blockPosition(), ModSounds.GOLDEN_DRAGON_ROAR, SoundSource.PLAYERS, .85f, 1.18f);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.dragonking.spear.devour", devour(stack), MAX_DEVOUR).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.dragonking.spear.thrust").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.dragonking.spear.melee").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.dragonking.spear.synergy").withStyle(ChatFormatting.YELLOW));
    }

    private record SpearTier() implements Tier {
        @Override public int getUses() { return DURABILITY; }
        @Override public float getSpeed() { return 9; }
        @Override public float getAttackDamageBonus() { return 0; }
        @Override public int getLevel() { return 4; }
        @Override public int getEnchantmentValue() { return 16; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(ModItems.HEAVEN_FORGED_DRAGON_GOLD); }
    }
}
