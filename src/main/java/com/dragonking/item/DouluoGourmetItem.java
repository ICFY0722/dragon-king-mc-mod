package com.dragonking.item;

import com.dragonking.combat.SoulStateManager;
import com.dragonking.story.TangWulinStoryManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public final class DouluoGourmetItem extends Item {
    private final float soulRestore;
    private final float bloodlineRestore;
    private final int spiritRestore;
    private final String guideKey;

    public DouluoGourmetItem(int nutrition, float saturation, float soulRestore, float bloodlineRestore, int spiritRestore,
                             String guideKey) {
        super(new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(nutrition).saturationMod(saturation).alwaysEat().build()));
        this.soulRestore = soulRestore;
        this.bloodlineRestore = bloodlineRestore;
        this.spiritRestore = spiritRestore;
        this.guideKey = guideKey;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof ServerPlayer serverPlayer) {
            SoulStateManager.restoreFromFood(serverPlayer, soulRestore, bloodlineRestore, spiritRestore);
            TangWulinStoryManager.onFoodConsumed(serverPlayer);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(guideKey).withStyle(ChatFormatting.GOLD));
    }
}
