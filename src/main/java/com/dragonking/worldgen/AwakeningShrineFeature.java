package com.dragonking.worldgen;

import com.dragonking.block.ModBlocks;
import com.dragonking.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;

public final class AwakeningShrineFeature extends ShrineFeature {
    public AwakeningShrineFeature() {
        super(3, 4, 2, 5);
    }

    @Override
    protected Block foundation() {
        return Blocks.POLISHED_DEEPSLATE;
    }

    @Override
    protected Block floor(int x, int z, RandomSource random) {
        int outer = Math.max(Math.abs(x), Math.abs(z));
        int diagonal = Math.abs(x) + Math.abs(z);
        if (outer <= 2 && diagonal >= 2 && diagonal <= 3) return Blocks.GOLD_BLOCK;
        return outer >= 2 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES;
    }

    @Override
    protected void build(WorldGenLevel level, BlockPos base, RandomSource random) {
        for (int x = -2; x <= 2; x += 4) {
            Direction facing = x < 0 ? Direction.EAST : Direction.WEST;
            for (int z = -2; z <= 2; z += 4) {
                BlockPos cap = base.offset(x, 3, z);
                for (int y = 1; y <= 3; y++) {
                    setBlock(level, base.offset(x, y, z), Blocks.QUARTZ_PILLAR.defaultBlockState());
                }
                setBlock(level, cap.relative(facing), Blocks.AMETHYST_CLUSTER.defaultBlockState()
                    .setValue(AmethystClusterBlock.FACING, facing));
                setBlock(level, cap.above(), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
                setBlock(level, cap.above(2), Blocks.LANTERN.defaultBlockState());
            }
        }
        for (int z : new int[]{-2, 2}) {
            for (int x = -1; x <= 1; x++) {
                setBlock(level, base.offset(x, 4, z), Blocks.QUARTZ_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, z < 0 ? Direction.SOUTH : Direction.NORTH));
            }
            setBlock(level, base.offset(0, 5, z), Blocks.CUT_COPPER_SLAB.defaultBlockState());
        }
        setBlock(level, base.above(), ModBlocks.SPIRIT_FORGE.defaultBlockState());

        fillChest(level, base.offset(0, 1, 2),
            new ItemStack(Items.AMETHYST_SHARD, 2 + random.nextInt(3)),
            new ItemStack(ModItems.RAW_DEEP_SILVER, 2 + random.nextInt(3)),
            new ItemStack(ModItems.SOUL_ELIXIR));
    }
}
