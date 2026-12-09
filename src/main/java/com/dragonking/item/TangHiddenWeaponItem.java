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

public final class TangHiddenWeaponItem extends Item {
    public enum WeaponKind {
        ZHUGE_CROSSBOW("zhuge_crossbow", 14, 18, 180),
        RAIN_OF_PEAR_BLOSSOMS("rain_of_pear_blossoms", 24, 30, 120),
        BUDDHA_LOTUS("buddha_fury_tang_lotus", 45, 50, 1);

        public final String id;
        public final float soulCost;
        public final int cooldownTicks;
        public final int maxDurability;

        WeaponKind(String id, float soulCost, int cooldownTicks, int maxDurability) {
            this.id = id;
            this.soulCost = soulCost;
            this.cooldownTicks = cooldownTicks;
            this.maxDurability = maxDurability;
        }
    }

    private final WeaponKind kind;

    public TangHiddenWeaponItem(WeaponKind kind) {
        super((kind.maxDurability <= 1 ? new Properties().stacksTo(16) : new Properties().durability(kind.maxDurability)).fireResistant());
        this.kind = kind;
    }

    public WeaponKind kind() { return kind; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
        if (player instanceof ServerPlayer serverPlayer) {
            if (!SoulStateManager.fireTangHiddenWeapon(serverPlayer, kind, hand, stack)) {
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.dragonking." + kind.id + ".guide").withStyle(ChatFormatting.GOLD));
    }
}
