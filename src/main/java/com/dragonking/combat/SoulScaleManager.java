package com.dragonking.combat;

import com.dragonking.combat.SoulSkillRegistry.Buff;
import com.dragonking.entity.SpiritSoulEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import virtuoel.pehkui.api.ScaleData;
import virtuoel.pehkui.api.ScaleTypes;

public final class SoulScaleManager {
    private SoulScaleManager() {}

    public static float targetPlayerScale(PlayerSoulState state) {
        float ageScale = state.storyScale();
        if (state.dragonGodTicks() > 0) return Math.max(ageScale, 1.45f);
        if (state.mechaTier() > 0) ageScale = Math.max(ageScale, 1.15f + 0.05f * state.mechaTier());
        int mask = state.buffMask();
        if (Buff.TRUE_DRAGON.active(mask)) return ageScale * 1.38f;
        if (Buff.TRUE_FORM.active(mask)) return ageScale * 1.28f;
        if (Buff.OVERLORD.active(mask)) return ageScale * 1.18f;
        if (Buff.BERSERK.active(mask)) return ageScale * 1.14f;
        if (Buff.INVINCIBLE.active(mask)) return ageScale * 1.12f;
        return ageScale;
    }

    public static void applyFixedScale(LivingEntity entity, float scale) {
        ScaleData base = ScaleTypes.BASE.getScaleData(entity);
        base.setScaleTickDelay(0);
        base.setTargetScale(scale);
        base.setScale(scale);
    }

    public static float targetSpiritScale(int unlockedRings) {
        return Mth.clamp(0.85f + 0.035f * Math.max(0, unlockedRings), 0.85f, 1.165f);
    }

    public static void syncPlayer(ServerPlayer player, PlayerSoulState state) {
        float target = (!player.isAlive() || player.isSpectator()) ? 1.0f : targetPlayerScale(state);
        ScaleData base = ScaleTypes.BASE.getScaleData(player);
        base.setScaleTickDelay(8);
        if (Math.abs(base.getTargetScale() - target) > 0.005f) base.setTargetScale(target);

        float stepTarget = target < 0.99f ? Mth.clamp(1.0f / target, 1.0f, 1.65f) : 1.0f;
        ScaleData step = ScaleTypes.STEP_HEIGHT.getScaleData(player);
        step.setScaleTickDelay(4);
        if (Math.abs(step.getTargetScale() - stepTarget) > 0.01f) step.setTargetScale(stepTarget);

        float jumpTarget = target < 0.99f ? Mth.clamp((float) (1.0 / Math.sqrt(target)), 1.0f, 1.3f) : 1.0f;
        ScaleData jump = ScaleTypes.JUMP_HEIGHT.getScaleData(player);
        jump.setScaleTickDelay(4);
        if (Math.abs(jump.getTargetScale() - jumpTarget) > 0.01f) jump.setTargetScale(jumpTarget);
    }

    public static void resetImmediate(LivingEntity entity) {
        ScaleData base = ScaleTypes.BASE.getScaleData(entity);
        base.setScaleTickDelay(0);
        base.setTargetScale(1.0f);
        base.setScale(1.0f);
        ScaleData step = ScaleTypes.STEP_HEIGHT.getScaleData(entity);
        step.setScaleTickDelay(0);
        step.setTargetScale(1.0f);
        step.setScale(1.0f);
        ScaleData jump = ScaleTypes.JUMP_HEIGHT.getScaleData(entity);
        jump.setScaleTickDelay(0);
        jump.setTargetScale(1.0f);
        jump.setScale(1.0f);
    }

    public static void syncSpirit(SpiritSoulEntity spirit, int unlockedRings) {
        syncSpirit(spirit, unlockedRings, 0);
    }

    public static void syncSpirit(SpiritSoulEntity spirit, int unlockedRings, int spiritEvolution) {
        ScaleData base = ScaleTypes.BASE.getScaleData(spirit);
        float target = Mth.clamp(targetSpiritScale(unlockedRings) + 0.08f * Math.max(0, spiritEvolution), 0.85f, 1.42f);
        base.setScaleTickDelay(6);
        if (Math.abs(base.getTargetScale() - target) > 0.005f) base.setTargetScale(target);
    }
}
