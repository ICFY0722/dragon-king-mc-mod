package com.dragonking.block;

import com.dragonking.item.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public final class SpiritForgeRecipeLogic {
    public record Recipe(Item metal, Item catalyst, int catalystCount, Item result, int word, int requiredRank) {
        private Recipe(Item metal, Item catalyst, int catalystCount, Item result, int word) {
            this(metal, catalyst, catalystCount, result, word, requiredRankForWord(word));
        }

        public int strikes() { return 3 + word; }
        public int xp() { return xpForWord(word); }
    }

    private static final List<Recipe> RECIPES = List.of(
        new Recipe(ModItems.DEEP_SILVER_INGOT, ModItems.BEAST_SOUL_CRYSTAL, 1, ModItems.THOUSAND_FORGED_DEEP_SILVER, 1),
        new Recipe(ModItems.STAR_MITHRIL_INGOT, ModItems.BEAST_SOUL_CRYSTAL, 1, ModItems.SPIRIT_FORGED_STAR_MITHRIL, 2),
        new Recipe(ModItems.FINE_GOLD, ModItems.BEAST_SOUL_CRYSTAL, 1, ModItems.SPIRIT_FORGED_STAR_MITHRIL, 2),
        // Fusion Forging (融锻): Dual rare metals fused into a single Living Soul Alloy ingot
        new Recipe(ModItems.THOUSAND_FORGED_DEEP_SILVER, ModItems.STAR_MITHRIL_INGOT, 1, ModItems.LIVING_SOUL_ALLOY, 3),
        new Recipe(ModItems.SPIRIT_FORGED_STAR_MITHRIL, ModItems.ASTRAL_TITANIUM_INGOT, 1, ModItems.LIVING_SOUL_ALLOY, 3),
        new Recipe(ModItems.FINE_GOLD, ModItems.METEOR_IRON, 1, ModItems.LIVING_SOUL_ALLOY, 3),
        new Recipe(ModItems.ASTRAL_TITANIUM_INGOT, ModItems.DRAGON_SEAL_CRYSTAL, 1, ModItems.SOUL_FORGED_TITANIUM, 3),
        new Recipe(ModItems.METEOR_IRON, ModItems.DRAGON_SEAL_CRYSTAL, 1, ModItems.SOUL_FORGED_TITANIUM, 3),
        new Recipe(ModItems.ASTRAL_TITANIUM_INGOT, ModItems.BEAST_SOUL_CRYSTAL, 2, ModItems.SOUL_FORGED_TITANIUM, 3),
        new Recipe(ModItems.SOUL_FORGED_TITANIUM, ModItems.FINE_GOLD, 1, ModItems.LIVING_SOUL_ALLOY, 3),
        new Recipe(ModItems.LIVING_SOUL_ALLOY, ModItems.LIFE_GOLD, 1, ModItems.HEAVEN_FORGED_DRAGON_GOLD, 4),
        new Recipe(ModItems.LIVING_SOUL_ALLOY, ModItems.DRAGON_SEAL_CRYSTAL, 1, ModItems.HEAVEN_FORGED_DRAGON_GOLD, 4),
        new Recipe(ModItems.LIVING_SOUL_ALLOY, ModItems.SPIRIT_RING_CORE, 1, ModItems.HEAVEN_FORGED_DRAGON_GOLD, 4)
    );

    private SpiritForgeRecipeLogic() {}

    public static int requiredRankForWord(int word) {
        return switch (word) {
            case 1 -> 1;
            case 2 -> 3;
            case 3 -> 5;
            case 4 -> 8;
            default -> 0;
        };
    }

    public static int xpForWord(int word) {
        return switch (word) {
            case 1 -> 30;
            case 2 -> 55;
            case 3 -> 90;
            case 4 -> 150;
            default -> 0;
        };
    }

    public static boolean isMetal(ItemStack stack) {
        return stack.is(ModItems.DEEP_SILVER_INGOT) || stack.is(ModItems.THOUSAND_FORGED_DEEP_SILVER)
            || stack.is(ModItems.STAR_MITHRIL_INGOT) || stack.is(ModItems.SPIRIT_FORGED_STAR_MITHRIL)
            || stack.is(ModItems.LIVING_SOUL_ALLOY) || stack.is(ModItems.ASTRAL_TITANIUM_INGOT)
            || stack.is(ModItems.FINE_GOLD) || stack.is(ModItems.METEOR_IRON)
            || stack.is(ModItems.SOUL_FORGED_TITANIUM);
    }

    public static boolean isCatalyst(ItemStack stack) {
        return stack.is(ModItems.BEAST_SOUL_CRYSTAL) || stack.is(ModItems.DRAGON_SEAL_CRYSTAL)
            || stack.is(ModItems.SPIRIT_RING_CORE) || stack.is(ModItems.STAR_MITHRIL_INGOT)
            || stack.is(ModItems.ASTRAL_TITANIUM_INGOT) || stack.is(ModItems.METEOR_IRON)
            || stack.is(ModItems.FINE_GOLD) || stack.is(ModItems.LIFE_GOLD) || stack.is(Items.GOLD_INGOT) || stack.is(Items.AMETHYST_SHARD);
    }

    static Recipe find(ItemStack metal, ItemStack catalyst) {
        for (Recipe recipe : RECIPES) {
            if (metal.is(recipe.metal()) && catalyst.is(recipe.catalyst()) && catalyst.getCount() >= recipe.catalystCount()) {
                return recipe;
            }
        }
        return null;
    }
}
