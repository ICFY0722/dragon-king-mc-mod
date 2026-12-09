package com.dragonking.mixin;

import com.dragonking.ModEffects;
import com.dragonking.combat.SoulBoneType;
import com.dragonking.combat.SoulStateManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerSoulBoneAttackMixin {
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void dragonking$preventParalyzedAttack(Entity target, CallbackInfo callback) {
        if (((Player) (Object) this).hasEffect(ModEffects.PARALYSIS)) callback.cancel();
    }

    @Redirect(method = "attack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean dragonking$primaryHit(Entity target, DamageSource source, float damage) {
        if ((Object) this instanceof ServerPlayer player && target instanceof LivingEntity living) {
            return SoulStateManager.hurtPrimaryAttack(player, living, source, damage);
        }
        return target.hurt(source, damage);
    }

    @Redirect(method = "attack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean dragonking$sweepHit(LivingEntity target, DamageSource source, float damage) {
        if ((Object) this instanceof ServerPlayer player) {
            if (SoulStateManager.state(player).externalBone() == SoulBoneType.DARK_GOLD_TERROR_CLAWS) damage *= 1.30f;
            return SoulStateManager.hurtWithBones(player, target, source, damage, true);
        }
        return target.hurt(source, damage);
    }
}
