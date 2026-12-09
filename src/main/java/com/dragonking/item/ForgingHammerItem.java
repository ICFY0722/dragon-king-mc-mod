package com.dragonking.item;

import com.dragonking.combat.SoulStateManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.List;

public final class ForgingHammerItem extends SwordItem {
    private final int forgePower;

    public ForgingHammerItem(int durability, int damage, float speed, int forgePower) {
        super(new HammerTier(durability, forgePower), damage, speed, new Properties());
        this.forgePower = forgePower;
    }

    public int forgePower() { return forgePower; }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer player) SoulStateManager.onHammerStrike(player, target, forgePower);
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isAlive() || player.isSpectator() || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer serverPlayer && !SoulStateManager.chaosHammerSmash(serverPlayer, hand, stack, forgePower)) {
            return InteractionResultHolder.fail(stack);
        }
        // The server sends the swing after accepting the smash.
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.dragonking.forge.power", forgePower).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.dragonking.forge.chaos_hammer").withStyle(ChatFormatting.GRAY));
        if (forgePower > 1) {
            tooltip.add(Component.translatable("tooltip.dragonking.forge.heaven").withStyle(ChatFormatting.AQUA));
        }
    }

    private record HammerTier(int durability, int power) implements Tier {
        @Override public int getUses() { return durability; }
        @Override public float getSpeed() { return Tiers.IRON.getSpeed(); }
        @Override public float getAttackDamageBonus() { return .5f; }
        @Override public int getLevel() { return power == 1 ? 2 : 4; }
        @Override public int getEnchantmentValue() { return power == 1 ? 14 : 22; }
        @Override public Ingredient getRepairIngredient() {
            return power == 1 ? Tiers.IRON.getRepairIngredient() : Ingredient.of(ModItems.HEAVEN_FORGED_DRAGON_GOLD);
        }
    }
}
