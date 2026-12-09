package com.dragonking.item;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.Locale;
import java.util.function.Supplier;

public enum BattleArmorMaterial implements ArmorMaterial {
    WORD1(34, 18, 2f, .05f, 3, 7, 5, 3, () -> ModItems.THOUSAND_FORGED_DEEP_SILVER),
    WORD2(42, 22, 3f, .15f, 4, 8, 6, 3, () -> ModItems.SPIRIT_FORGED_STAR_MITHRIL),
    WORD3(52, 25, 4f, .25f, 4, 9, 7, 4, () -> ModItems.SOUL_FORGED_TITANIUM),
    WORD4(70, 30, 5f, .40f, 5, 10, 8, 4, () -> ModItems.HEAVEN_FORGED_DRAGON_GOLD);

    private final int durability, enchantability;
    private final float toughness, knockback;
    private final int helmet, chestplate, leggings, boots;
    private final Supplier<Item> repair;

    BattleArmorMaterial(int durability, int enchantability, float toughness, float knockback,
                        int helmet, int chestplate, int leggings, int boots, Supplier<Item> repair) {
        this.durability = durability;
        this.enchantability = enchantability;
        this.toughness = toughness;
        this.knockback = knockback;
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
        this.repair = repair;
    }

    public int word() { return ordinal() + 1; }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return durability * switch (type) {
            case HELMET -> 11;
            case CHESTPLATE -> 16;
            case LEGGINGS -> 15;
            case BOOTS -> 13;
        };
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> helmet;
            case CHESTPLATE -> chestplate;
            case LEGGINGS -> leggings;
            case BOOTS -> boots;
        };
    }

    @Override public int getEnchantmentValue() { return enchantability; }
    @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(repair.get()); }
    @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
    @Override public float getToughness() { return toughness; }
    @Override public float getKnockbackResistance() { return knockback; }
}
