package com.dragonking.entity.beast;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BeastSummoning {
    private static final int[] VERTICAL_OFFSETS = {0, 1, -1, 2, -2, 3, -3, -4};
    private static final int[] FLYING_OFFSETS = {1, 2, 3, 0, -1, -2, -3, -4};
    private static final int[] RAISED_OFFSETS = {1, 2, 3};

    private BeastSummoning() {}

    public static SpiritBeastEntity summon(ServerLevel level, EntityType<? extends SpiritBeastEntity> type,
                                          Vec3 origin, float yaw, double distance, int years) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return null;
        Vec3 ahead = origin.add(Vec3.directionFromRotation(0, yaw).scale(distance));
        BlockPos column = BlockPos.containing(ahead);
        SpiritBeastEntity beast = type.create(level);
        if (beast == null) return null;
        int[] offsets = beast.isFlyingBeast() ? FLYING_OFFSETS : VERTICAL_OFFSETS;
        boolean initialized = false;
        // Try water for aquatic beasts, then supported landings, then a short drop above the original floor.
        for (int pass = beast.acceptsWaterPlacement() ? 2 : 1; pass >= 0; pass--) {
            for (int offset : pass == 0 ? RAISED_OFFSETS : offsets) {
                BlockPos feet = column.offset(0, offset, 0);
                if (level.isOutsideBuildHeight(feet) || !level.getChunkSource().hasChunk(feet.getX() >> 4, feet.getZ() >> 4)
                    || !level.getWorldBorder().isWithinBounds(feet)) continue;
                if (pass == 0 ? !hasSupport(level, beast, column, 0, false)
                    : !hasSupport(level, beast, feet, offset, pass == 2)) continue;
                Vec3 position = new Vec3(ahead.x, feet.getY(), ahead.z);
                float scale = years > 0 ? SpiritBeastEntity.scaleAtAge(years) : beast.ageScale();
                if (!fits(level, beast, type.getDimensions().scale(scale).makeBoundingBox(position))) continue;
                beast.moveTo(position.x, position.y, position.z, yaw + 180, 0);
                if (!initialized) {
                    beast.finalizeSpawn(level, level.getCurrentDifficultyAt(feet), MobSpawnType.TRIGGERED, null, null);
                    if (years > 0) beast.configureAge(years, true);
                    initialized = true;
                    // Growing can move a mob. Recenter the full-size summon at the checked site.
                    beast.moveTo(position.x, position.y, position.z, yaw + 180, 0);
                }
                if (fits(level, beast, beast.getBoundingBox())) return level.addFreshEntity(beast) ? beast : null;
            }
        }
        return null;
    }

    private static boolean hasSupport(ServerLevel level, SpiritBeastEntity beast, BlockPos feet, int offset,
                                      boolean waterPass) {
        if (waterPass) return level.getFluidState(feet).is(FluidTags.WATER);
        if (beast.isFlyingBeast() && offset > 0) return true;
        BlockPos floor = feet.below();
        var state = level.getBlockState(floor);
        if (beast.acceptsWaterPlacement()) {
            return level.getFluidState(feet).isEmpty() && state.isFaceSturdy(level, floor, Direction.UP);
        }
        return state.isValidSpawn(level, floor, beast.getType());
    }

    static boolean fits(ServerLevel level, SpiritBeastEntity beast, AABB bounds) {
        int minChunkX = SectionPos.blockToSectionCoord(bounds.minX);
        int maxChunkX = SectionPos.blockToSectionCoord(Math.nextDown(bounds.maxX));
        int minChunkZ = SectionPos.blockToSectionCoord(bounds.minZ);
        int maxChunkZ = SectionPos.blockToSectionCoord(Math.nextDown(bounds.maxZ));
        for (int x = minChunkX; x <= maxChunkX; x++) {
            for (int z = minChunkZ; z <= maxChunkZ; z++) {
                if (!level.getChunkSource().hasChunk(x, z)) return false;
            }
        }
        return bounds.minY >= level.getMinBuildHeight() && bounds.maxY <= level.getMaxBuildHeight()
            && level.getWorldBorder().isWithinBounds(bounds)
            && level.noCollision(beast, bounds)
            && (beast.acceptsWaterPlacement() ? SpiritBeastEntity.hasOnlyWaterOrAir(level, bounds) : !level.containsAnyLiquid(bounds))
            && level.getEntitiesOfClass(LivingEntity.class, bounds, entity -> entity != beast && entity.isAlive()).isEmpty();
    }
}
