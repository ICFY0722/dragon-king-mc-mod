package com.dragonking.item;

import com.dragonking.combat.RingAgeTier;
import com.dragonking.combat.RingSlot;
import com.dragonking.combat.SoulStateManager;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.Tag;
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

public final class SpiritRingCoreItem extends Item {
    private static final RingSlot DEFAULT_RING = new RingSlot(RingAgeTier.WHITE_10, 30, "progression.dragonking.origin_refined", false);

    public SpiritRingCoreItem(Properties properties) { super(properties); }

    public static ItemStack create(RingSlot ring) {
        ItemStack stack = new ItemStack(ModItems.SPIRIT_RING_CORE);
        stack.setTag(ring.write());
        return stack;
    }

    public static RingSlot ring(ItemStack stack) {
        var tag = stack.getTag();
        return tag != null && tag.contains("Years", Tag.TAG_ANY_NUMERIC) ? RingSlot.read(tag) : DEFAULT_RING;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            boolean started;
            if (player.isShiftKeyDown() && SoulStateManager.state(serverPlayer).unlockedRings() > 0) {
                started = SoulStateManager.infuseCore(serverPlayer, stack);
            } else if (player.isCreative() && player.isShiftKeyDown()) {
                started = SoulStateManager.absorbInstant(serverPlayer, ring(stack));
            } else {
                started = SoulStateManager.startAbsorption(serverPlayer, hand, stack, ring(stack));
            }
            if (!started) return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        RingSlot ring = ring(stack);
        if (!ring.occupied()) return;
        tooltip.add(Component.translatable("progression.dragonking.ring_age", Component.translatable(ring.tier().key()), ring.years())
            .withStyle(style -> style.withColor(ring.tier().highlightColor)));
        tooltip.add(Component.translatable("progression.dragonking.ring_origin", ring.originName()).withStyle(ChatFormatting.GRAY));
        if (ring.thunderAffinity()) tooltip.add(Component.translatable("progression.dragonking.thunder_affinity").withStyle(ChatFormatting.LIGHT_PURPLE));
        int safe = 0;
        while (safe < RingSlot.COUNT && ring.years() > RingAgeTier.safeAgeLimit(safe, 10, 0, 0)) safe++;
        tooltip.add(Component.translatable(safe == RingSlot.COUNT ? "progression.dragonking.safe_advanced"
            : "progression.dragonking.safe_slot", safe + 1).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("progression.dragonking.ascension.core_hint",
            Math.max(20, ring.years() / 2)).withStyle(ChatFormatting.GRAY));
    }
}
