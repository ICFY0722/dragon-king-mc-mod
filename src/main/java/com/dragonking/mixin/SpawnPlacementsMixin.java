package com.dragonking.mixin;

import com.dragonking.world.DouluoGeography;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpawnPlacements.class)
public abstract class SpawnPlacementsMixin {
    @Inject(method = "checkSpawnRules", at = @At("HEAD"), cancellable = true)
    private static void dragonking$protectUrbanAreas(EntityType<?> type, ServerLevelAccessor level,
            MobSpawnType reason, BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> callback) {
        if (type.getCategory() == MobCategory.MONSTER
            && DouluoGeography.isNaturalUrbanSpawnBlocked(level.getLevel(), reason, pos)) {
            callback.setReturnValue(false);
        }
    }
}
