package com.dragonking.entity;

import com.dragonking.entity.beast.SpiritBeastEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.util.Locale;

public final class TargetHealth {
    private TargetHealth() {}

    public static boolean isInspectable(Entity entity) {
        return entity instanceof SpiritBeastEntity || entity instanceof DarkGoldConstructEntity
            || entity instanceof EvilSoulMasterEntity || entity instanceof AbyssalFiendEntity
            || (entity instanceof StoryNpcEntity npc && npc.isTrialHostile());
    }

    public static boolean canDrainLife(LivingEntity target) {
        return !target.isInvertedHealAndHarm() && !(target instanceof DarkGoldConstructEntity)
            && !(target instanceof IronGolem) && !(target instanceof SnowGolem) && !(target instanceof ArmorStand);
    }

    public static Component bossBarName(Component name, float health, float maxHealth) {
        return Component.translatable("beast.dragonking.boss_bar", name, formatHp(health), formatHp(maxHealth),
            percent(health, maxHealth));
    }

    public static int percent(float health, float maxHealth) {
        return Mth.clamp(Math.round(100f * health / Math.max(1f, maxHealth)), 0, 100);
    }

    private static String formatHp(float health) {
        return health == Math.round(health) ? Integer.toString(Math.round(health))
            : String.format(Locale.ROOT, "%.1f", health);
    }
}
