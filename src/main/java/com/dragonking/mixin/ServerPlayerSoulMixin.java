package com.dragonking.mixin;

import com.dragonking.combat.PlayerSoulState;
import com.dragonking.combat.SoulStateManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerSoulMixin implements SoulStateManager.Holder {
    @Unique
    private final PlayerSoulState dragonking$soul = new PlayerSoulState();

    @Unique
    private float dragonking$healthBeforeHit;

    @Inject(method = "hurt", at = @At("HEAD"))
    private void dragonking$recordHealth(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        dragonking$healthBeforeHit = player.getHealth() + player.getAbsorptionAmount();
    }

    @Inject(method = "hurt", at = @At("RETURN"))
    private void dragonking$interruptAfterHit(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!dragonking$soul.meditating() || !cir.getReturnValue()) return;
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (dragonking$healthBeforeHit - player.getHealth() - player.getAbsorptionAmount() > 2) {
            SoulStateManager.interruptMeditation(player);
        }
    }

    @Override
    public PlayerSoulState dragonking$soulState() {
        return dragonking$soul;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void dragonking$save(CompoundTag root, CallbackInfo ci) {
        CompoundTag soul = new CompoundTag();
        dragonking$soul.write(soul);
        root.put("DragonKingSoul", soul);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void dragonking$load(CompoundTag root, CallbackInfo ci) {
        dragonking$soul.read(root.getCompound("DragonKingSoul"));
    }
}
