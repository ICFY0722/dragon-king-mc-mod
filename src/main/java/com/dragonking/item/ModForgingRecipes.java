package com.dragonking.item;

import com.dragonking.DragonKingMod;
import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

public final class ModForgingRecipes {
    private static final RecipeSerializer<ShapelessRecipe> REFINEMENT = Registry.register(
        BuiltInRegistries.RECIPE_SERIALIZER, DragonKingMod.id("hammer_refinement"), new ShapelessRecipe.Serializer() {
            @Override
            public ShapelessRecipe fromJson(ResourceLocation id, JsonObject json) {
                return new Refinement(super.fromJson(id, json));
            }

            @Override
            public ShapelessRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
                return new Refinement(super.fromNetwork(id, buffer));
            }
        });

    private static final RecipeSerializer<ShapedRecipe> UPGRADE = Registry.register(
        BuiltInRegistries.RECIPE_SERIALIZER, DragonKingMod.id("battle_armor_upgrade"), new ShapedRecipe.Serializer() {
            @Override
            public ShapedRecipe fromJson(ResourceLocation id, JsonObject json) {
                return new Upgrade(super.fromJson(id, json));
            }

            @Override
            public ShapedRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
                return new Upgrade(super.fromNetwork(id, buffer));
            }
        });

    private ModForgingRecipes() {}

    public static void register() {}

    private static final class Refinement extends ShapelessRecipe {
        Refinement(ShapelessRecipe recipe) {
            super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getResultItem(RegistryAccess.EMPTY),
                recipe.getIngredients());
        }

        @Override public RecipeSerializer<?> getSerializer() { return REFINEMENT; }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingContainer grid) {
            var remaining = super.getRemainingItems(grid);
            for (int i = 0; i < grid.getContainerSize(); i++) {
                ItemStack stack = grid.getItem(i);
                if (stack.getItem() instanceof ForgingHammerItem && stack.getDamageValue() + 1 < stack.getMaxDamage()) {
                    ItemStack worn = stack.copy();
                    worn.setDamageValue(worn.getDamageValue() + 1);
                    remaining.set(i, worn);
                }
            }
            return remaining;
        }
    }

    private static final class Upgrade extends ShapedRecipe {
        Upgrade(ShapedRecipe recipe) {
            super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getWidth(), recipe.getHeight(),
                recipe.getIngredients(), recipe.getResultItem(RegistryAccess.EMPTY), recipe.showNotification());
        }

        @Override public RecipeSerializer<?> getSerializer() { return UPGRADE; }

        @Override
        public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
            ItemStack upgraded = super.assemble(grid, registries);
            for (ItemStack stack : grid.getItems()) {
                if (!(stack.getItem() instanceof BattleArmorItem)) continue;
                if (stack.hasTag()) upgraded.setTag(stack.getTag().copy());
                return upgraded;
            }
            return upgraded;
        }
    }
}
