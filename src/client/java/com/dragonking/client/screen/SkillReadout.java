package com.dragonking.client.screen;

import com.dragonking.client.ClientSoulState;
import com.dragonking.combat.SoulSkillRegistry.Skill;
import com.dragonking.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Locale;

final class SkillReadout {
    private SkillReadout() {}

    static Component summary(Skill skill, boolean compact) {
        if (skill.damage() > 0) {
            float damage = ClientSoulState.resources().skillDamage(skill);
            var player = Minecraft.getInstance().player;
            if (player != null && player.isHolding(ModItems.GOLDEN_DRAGON_SPEAR)) {
                if (skill.id().equals("dg-6")) damage *= 1.20f;
                else if (skill.id().equals("dg-9")) damage *= 1.25f;
            }
            return Component.translatable(compact ? "screen.dragonking.damage_short" : "screen.dragonking.damage",
                String.format(Locale.ROOT, "%.1f", damage));
        }
        return Component.translatable("screen.dragonking.effect_summary." + skill.id() + (compact ? ".short" : ""),
            skill.durationTicks() / 20);
    }
}
