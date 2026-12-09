package com.dragonking.mixin;

import com.dragonking.combat.SoulStateManager;
import com.dragonking.combat.SoulBoneSlot;
import com.dragonking.combat.SoulBoneType;
import com.dragonking.item.BattleArmorHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class BattleArmorDamageMixin {
    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"), cancellable = true)
    private void dragonking$reduceDamage(DamageSource source, float damage, CallbackInfoReturnable<Float> result) {
        if (!((Object) this instanceof Player player) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        float factor = 1f;
        if (player instanceof ServerPlayer serverPlayer) {
            var state = SoulStateManager.state(serverPlayer);
            if (state.dragonGodTicks() > 0) factor *= .80f;
            if (state.mechaTier() > 0) factor *= 1f - 0.10f * state.mechaTier();
            if (state.resonantSetWord(serverPlayer) == 4) factor *= .88f;
            if (state.jadeHandActive()) factor *= .85f;
            if (state.ghostDodgeTicks() > 0) factor *= .50f;
            boolean tyrantGuard = SoulStateManager.tyrantGuard(serverPlayer, source);
            if (tyrantGuard) factor *= .5f;
            if (SoulStateManager.waterfallDeflects(serverPlayer, source)) factor *= .15f;
            if (state.bone(SoulBoneSlot.TORSO) == SoulBoneType.FROST_TORSO) factor *= .90f;
            else if (state.bone(SoulBoneSlot.TORSO) == SoulBoneType.MOUNTAIN_DRAGON_TORSO) factor *= .82f;
            int guardPct = state.vaultTraitGuardBonus(serverPlayer);
            if (guardPct > 0) factor *= Math.max(.75f, 1f - guardPct / 100f);
            if (source.is(DamageTypeTags.IS_FALL) && state.bone(SoulBoneSlot.RIGHT_LEG) == SoulBoneType.SHADOW_RIGHT_LEG) factor *= .50f;
            if (result.getReturnValueF() > 0) {
                SoulStateManager.onMitigatedHit(serverPlayer, source, tyrantGuard ? result.getReturnValueF() * factor : 0);
            }
        } else if (BattleArmorHelper.equippedSetWord(player) == 4) factor *= .88f;
        if (factor != 1f) result.setReturnValue(result.getReturnValueF() * factor);
    }
}
