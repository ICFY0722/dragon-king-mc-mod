package com.dragonking.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public abstract class ShrineFeature extends Feature<NoneFeatureConfiguration> {
    private final int radius;
    private final int cornerLimit;
    private final int maxSlope;
    private final int clearance;

    protected ShrineFeature(int radius, int cornerLimit, int maxSlope, int clearance) {
        super(NoneFeatureConfiguration.CODEC);
        this.radius = radius;
        this.cornerLimit = cornerLimit;
        this.maxSlope = maxSlope;
        this.clearance = clearance;
    }

    @Override
    public final boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return placeOnSurface(context.level(), context.origin(), Heightmap.Types.WORLD_SURFACE_WG, context.random());
    }

    public final boolean placeForCommand(ServerLevel level, BlockPos location) {
        return placeOnSurface(level, location, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, level.getRandom());
    }

    private boolean placeOnSurface(WorldGenLevel level, BlockPos location, Heightmap.Types heightmap, RandomSource random) {
        if (!level.hasChunksAt(location.offset(-radius, 0, -radius), location.offset(radius, 0, radius))) return false;
        int[][] groundHeights = new int[2 * radius + 1][2 * radius + 1];
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        int interiorLow = Integer.MAX_VALUE;
        int interiorHigh = Integer.MIN_VALUE;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (!inFootprint(x, z)) continue;
                int y = level.getHeight(heightmap, location.getX() + x, location.getZ() + z) - 1;
                BlockPos ground = new BlockPos(location.getX() + x, y, location.getZ() + z);
                var state = level.getBlockState(ground);
                if (y < 62 || !state.getFluidState().isEmpty() || state.hasBlockEntity()
                    || !state.isFaceSturdy(level, ground, Direction.UP)) return false;
                groundHeights[x + radius][z + radius] = y;
                highest = Math.max(highest, y);
                lowest = Math.min(lowest, y);
                if (Math.abs(x) < radius && Math.abs(z) < radius) {
                    interiorLow = Math.min(interiorLow, y);
                    interiorHigh = Math.max(interiorHigh, y);
                }
            }
        }
        // Allow one extra block of relief on the outer row, where the foundation supports the edge.
        if (interiorHigh - interiorLow > maxSlope || highest - lowest > maxSlope + 1
            || level.isOutsideBuildHeight(highest + clearance)) return false;
        BlockPos base = new BlockPos(location.getX(), highest, location.getZ());
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (!inFootprint(x, z)) continue;
                int ground = groundHeights[x + radius][z + radius];
                if (!level.ensureCanWrite(base.offset(x, 0, z))) return false;
                for (int y = ground + 1; y <= highest + clearance; y++) {
                    var space = level.getBlockState(base.offset(x, y - highest, z));
                    if (!space.canBeReplaced() || space.hasBlockEntity() || !space.getFluidState().isEmpty()) return false;
                }
            }
        }

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (!inFootprint(x, z)) continue;
                int ground = groundHeights[x + radius][z + radius];
                for (int y = ground + 1; y < highest; y++) {
                    setBlock(level, base.offset(x, y - highest, z), foundation().defaultBlockState());
                }
                setBlock(level, base.offset(x, 0, z), floor(x, z, random).defaultBlockState());
            }
        }
        build(level, base, random);
        return true;
    }

    private boolean inFootprint(int x, int z) {
        return Math.abs(x) + Math.abs(z) <= cornerLimit;
    }

    protected final void fillChest(WorldGenLevel level, BlockPos position, ItemStack... loot) {
        setBlock(level, position, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(position) instanceof ChestBlockEntity chest) {
            for (int slot = 0; slot < loot.length; slot++) chest.setItem(slot, loot[slot]);
        }
    }

    protected abstract Block foundation();
    protected abstract Block floor(int x, int z, RandomSource random);
    protected abstract void build(WorldGenLevel level, BlockPos base, RandomSource random);
}
