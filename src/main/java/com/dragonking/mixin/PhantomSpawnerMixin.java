package com.dragonking.mixin;

import com.dragonking.world.DouluoGeography;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(PhantomSpawner.class)
public abstract class PhantomSpawnerMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/NaturalSpawner;isValidEmptySpawnBlock(Lnet/minecraft/world/level/BlockGetter;"
            + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/world/level/material/FluidState;Lnet/minecraft/world/entity/EntityType;)Z"))
    private boolean dragonking$protectUrbanAirspace(BlockGetter level, BlockPos pos, BlockState block,
            FluidState fluid, EntityType<?> type) {
        return !(level instanceof ServerLevel serverLevel
            && DouluoGeography.isNaturalUrbanSpawnBlocked(serverLevel, MobSpawnType.NATURAL, pos))
            && NaturalSpawner.isValidEmptySpawnBlock(level, pos, block, fluid, type);
    }
}
