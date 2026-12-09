package com.dragonking.mixin;

import com.dragonking.ModEffects;
import com.dragonking.combat.SoulStateManager;
import com.dragonking.entity.TargetHealth;
import com.dragonking.network.ModNetworking;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityControlMixin implements ModEffects.VisualState {
    @Unique
    private static final EntityDataAccessor<Byte> dragonking$effectFlags =
        SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BYTE);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void dragonking$defineEffects(CallbackInfo ci) {
        ((LivingEntity) (Object) this).getEntityData().define(dragonking$effectFlags, (byte) 0);
    }

    @Inject(method = "tickEffects", at = @At("TAIL"))
    private void dragonking$syncEffects(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide) return;
        byte flags = 0;
        if (entity.hasEffect(ModEffects.ENTANGLED)) flags |= ModEffects.VISUAL_ENTANGLED;
        if (entity.hasEffect(ModEffects.PARALYSIS)) flags |= ModEffects.VISUAL_PARALYSIS;
        if (entity.hasEffect(ModEffects.DRAGON_REND)) flags |= ModEffects.VISUAL_REND;
        entity.getEntityData().set(dragonking$effectFlags, flags);
    }

    @Override
    public int dragonking$effectVisuals() {
        return ((LivingEntity) (Object) this).getEntityData().get(dragonking$effectFlags);
    }

    @Inject(method = "hurt", at = @At("RETURN"))
    private void dragonking$inspectCombatTarget(DamageSource source, float amount, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ()) return;
        LivingEntity victim = (LivingEntity) (Object) this;
        if (victim.level().isClientSide) return;
        if (source.getEntity() instanceof ServerPlayer player && TargetHealth.isInspectable(victim)) {
            ModNetworking.sendInspectTarget(player, victim);
        }
        if (victim instanceof ServerPlayer player && source.getEntity() instanceof LivingEntity attacker
            && TargetHealth.isInspectable(attacker)) {
            ModNetworking.sendInspectTarget(player, attacker);
        }
    }

    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void dragonking$guardAgainstPoison(MobEffectInstance effect, CallbackInfoReturnable<Boolean> result) {
        if (effect.getEffect() == MobEffects.POISON && (Object) this instanceof ServerPlayer player
            && SoulStateManager.state(player).jadeHandActive()) result.setReturnValue(false);
    }

    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void dragonking$preventJump(CallbackInfo ci) {
        if (ModEffects.restrained((LivingEntity) (Object) this)) ci.cancel();
    }
}
