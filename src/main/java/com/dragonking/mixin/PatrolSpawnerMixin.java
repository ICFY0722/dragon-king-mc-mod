package com.dragonking.mixin;

import com.dragonking.world.DouluoGeography;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.PatrolSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PatrolSpawner.class)
public abstract class PatrolSpawnerMixin {
    @Inject(method = "spawnPatrolMember", at = @At("HEAD"), cancellable = true)
    private void dragonking$protectUrbanAreas(ServerLevel level, BlockPos pos, RandomSource random, boolean leader,
            CallbackInfoReturnable<Boolean> callback) {
        if (DouluoGeography.isNaturalUrbanSpawnBlocked(level, MobSpawnType.PATROL, pos)) {
            callback.setReturnValue(false);
        }
    }
}
