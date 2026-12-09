package com.dragonking;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class ModEffects {
    public static final int VISUAL_ENTANGLED = 1;
    public static final int VISUAL_PARALYSIS = 2;
    public static final int VISUAL_REND = 4;

    public interface VisualState {
        int dragonking$effectVisuals();
    }

    public static int visualFlags(LivingEntity entity) {
        return ((VisualState) entity).dragonking$effectVisuals();
    }

    public static final MobEffect ENTANGLED = new Effect(0x40b9f6)
        .addAttributeModifier(Attributes.MOVEMENT_SPEED, "346b10a3-ce7b-471e-bdf9-2c616815c461", -1, AttributeModifier.Operation.MULTIPLY_TOTAL);
    public static final MobEffect PARALYSIS = new Effect(0x91d9ff)
        .addAttributeModifier(Attributes.MOVEMENT_SPEED, "a4bbaa07-64f0-49db-aee4-b88f075a428c", -1, AttributeModifier.Operation.MULTIPLY_TOTAL)
        .addAttributeModifier(Attributes.ATTACK_SPEED, "edc844cc-91e1-44c5-a178-f65463a3f916", -.8, AttributeModifier.Operation.MULTIPLY_TOTAL);
    public static final MobEffect DRAGON_REND = new Effect(0xdc87ff)
        .addAttributeModifier(Attributes.ARMOR, "948805dd-efb6-42ed-9f00-22829abfccb1", -.35, AttributeModifier.Operation.MULTIPLY_TOTAL)
        .addAttributeModifier(Attributes.ARMOR_TOUGHNESS, "31c2267f-72db-4d57-982f-93c57531d513", -.35, AttributeModifier.Operation.MULTIPLY_TOTAL);

    public static boolean restrained(LivingEntity entity) {
        return entity.hasEffect(ENTANGLED) || entity.hasEffect(PARALYSIS);
    }

    public static void register() {
        Registry.register(BuiltInRegistries.MOB_EFFECT, DragonKingMod.id("entangled"), ENTANGLED);
        Registry.register(BuiltInRegistries.MOB_EFFECT, DragonKingMod.id("paralysis"), PARALYSIS);
        Registry.register(BuiltInRegistries.MOB_EFFECT, DragonKingMod.id("dragon_rend"), DRAGON_REND);
    }

    private static final class Effect extends MobEffect {
        private Effect(int color) {
            super(MobEffectCategory.HARMFUL, color);
        }
    }
}
