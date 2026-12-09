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
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.List;

/** Shared item class for canonical Douluo III polearms wielded by Yun Ming and Gu Yuena. */
public final class CanonSpearItem extends SwordItem {
    public enum Kind {
        SILVER_DRAGON("silver_dragon_spear", 11, -2.1f, ChatFormatting.LIGHT_PURPLE),
        QINGTIAN("qingtian_spear", 13, -2.2f, ChatFormatting.GOLD);

        public final String id;
        public final int bonusDamage;
        public final float attackSpeed;
        public final ChatFormatting color;

        Kind(String id, int bonusDamage, float attackSpeed, ChatFormatting color) {
            this.id = id;
            this.bonusDamage = bonusDamage;
            this.attackSpeed = attackSpeed;
            this.color = color;
        }
    }

    private final Kind kind;

    public CanonSpearItem(Kind kind) {
        super(new SpearTier(), kind.bonusDamage, kind.attackSpeed, new Properties().durability(3200).fireResistant());
        this.kind = kind;
    }

    public Kind kind() { return kind; }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer player) {
            SoulStateManager.onCanonSpearHit(player, target, kind);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || player.isPassenger() || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (!SoulStateManager.castCanonSpear(serverPlayer, hand, stack, kind)) {
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.dragonking." + kind.id + ".guide").withStyle(kind.color));
    }

    private record SpearTier() implements Tier {
        @Override public int getUses() { return 3200; }
        @Override public float getSpeed() { return 9.5f; }
        @Override public float getAttackDamageBonus() { return 0; }
        @Override public int getLevel() { return 4; }
        @Override public int getEnchantmentValue() { return 18; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(ModItems.SPIRIT_FORGED_STAR_MITHRIL); }
    }
}
