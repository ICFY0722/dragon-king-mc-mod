package com.dragonking.item;

import com.dragonking.combat.SoulStateManager;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public final class BattleArmorItem extends ArmorItem {
    private final int word;
    private final Multimap<Attribute, AttributeModifier> attributes;

    public BattleArmorItem(BattleArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties);
        word = material.word();
        var vanilla = super.getDefaultAttributeModifiers(type.getSlot());
        var armorModifier = vanilla.get(Attributes.ARMOR).iterator().next();
        // Vanilla only adds the material's knockback modifier for netherite.
        attributes = ImmutableMultimap.<Attribute, AttributeModifier>builder().putAll(vanilla)
            .put(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(armorModifier.getId(), "Armor knockback resistance",
                material.getKnockbackResistance(), AttributeModifier.Operation.ADDITION)).build();
    }

    public int word() { return word; }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == getEquipmentSlot() ? attributes : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        super.onCraftedBy(stack, level, player);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            var trait = SoulStateManager.state(serverPlayer).lastForgedTrait();
            if (word >= 3 && trait != BattleArmorHelper.ForgeTrait.NONE) {
                BattleArmorHelper.setForgeTrait(stack, trait);
            } else {
                BattleArmorHelper.ensureLivingTrait(stack, word, level.random);
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) return super.use(level, player, hand);
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isAlive() || player.isSpectator()) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer serverPlayer && !SoulStateManager.fuseArmorToVault(serverPlayer, hand, stack)) {
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(BattleArmorHelper.setName(word, BattleArmorHelper.customWordName(stack)).withStyle(ChatFormatting.GOLD));
        BattleArmorHelper.ForgeTrait trait = BattleArmorHelper.forgeTrait(stack);
        if (trait != BattleArmorHelper.ForgeTrait.NONE) {
            tooltip.add(Component.translatable(trait.key()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        tooltip.add(Component.translatable("tooltip.dragonking.armor.req_rank",
            BattleArmorHelper.requiredRank(word)).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.dragonking.armor.full_set").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.dragonking.armor.vault",
            Component.keybind("key.dragonking.toggle_armor")).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.dragonking.armor.bonus", word * 30, word * 25, word * 5,
            BattleArmorHelper.skillBonus(word)).withStyle(ChatFormatting.AQUA));
        if (word >= 2) {
            tooltip.add(Component.translatable("tooltip.dragonking.armor.extra." + word).withStyle(ChatFormatting.AQUA));
        }
    }
}
