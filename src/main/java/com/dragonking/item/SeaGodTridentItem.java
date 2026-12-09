package com.dragonking.item;

import com.dragonking.ModSounds;
import com.dragonking.combat.SoulStateManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.List;

public final class SeaGodTridentItem extends SwordItem {
    private static final int DURABILITY = 4000;
    private static final String STANCE_TAG = "TridentStance";
    public static final int STANCE_COUNT = 4;

    public SeaGodTridentItem() {
        super(new TridentTier(), 15, -2.1f, new Properties().durability(DURABILITY).fireResistant());
    }

    public static int stance(ItemStack stack) {
        var tag = stack.getTag();
        return tag == null ? 0 : Math.floorMod(tag.getInt(STANCE_TAG), STANCE_COUNT);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer player) {
            SoulStateManager.onTridentHit(player, target);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || player.isPassenger()) {
            return InteractionResultHolder.pass(stack);
        }
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                int next = (stance(stack) + 1) % STANCE_COUNT;
                stack.getOrCreateTag().putInt(STANCE_TAG, next);
                player.displayClientMessage(Component.translatable("item.dragonking.sea_god_trident.stance." + next), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (!SoulStateManager.castTridentStance(serverPlayer, hand, stack, stance(stack))) return InteractionResultHolder.fail(stack);
            level.playSound(null, player.blockPosition(), ModSounds.THUNDER_DOMAIN, SoundSource.PLAYERS, .95f, 1.15f);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.dragonking.sea_god_trident.stance." + stance(stack)).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.dragonking.trident.trial_hint").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.dragonking.trident.wave").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.dragonking.trident.synergy").withStyle(ChatFormatting.GOLD));
    }

    private record TridentTier() implements Tier {
        @Override public int getUses() { return DURABILITY; }
        @Override public float getSpeed() { return 10f; }
        @Override public float getAttackDamageBonus() { return 0f; }
        @Override public int getLevel() { return 4; }
        @Override public int getEnchantmentValue() { return 20; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(ModItems.HEAVEN_FORGED_DRAGON_GOLD); }
    }
}
