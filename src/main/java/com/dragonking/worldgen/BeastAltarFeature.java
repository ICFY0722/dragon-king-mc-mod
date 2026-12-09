package com.dragonking.worldgen;

import com.dragonking.entity.ModEntities;
import com.dragonking.entity.beast.SpiritBeastEntity;
import com.dragonking.item.ModItems;
import com.dragonking.item.SpiritTrialTotemItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;

public final class BeastAltarFeature extends ShrineFeature {
    public BeastAltarFeature() {
        super(4, 7, 3, 11);
    }

    @Override
    protected Block foundation() {
        return Blocks.POLISHED_BLACKSTONE_BRICKS;
    }

    @Override
    protected Block floor(int x, int z, RandomSource random) {
        if (Math.abs(x) <= 1 && Math.abs(z) <= 1) return Blocks.CRYING_OBSIDIAN;
        return switch (random.nextInt(7)) {
            case 0 -> Blocks.CRYING_OBSIDIAN;
            case 1, 2 -> Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS;
            default -> Blocks.POLISHED_BLACKSTONE_BRICKS;
        };
    }

    @Override
    protected void build(WorldGenLevel level, BlockPos base, RandomSource random) {
        for (int x = -3; x <= 3; x += 6) {
            for (int z = -4; z <= 4; z += 8) {
                int height = (x < 0) == (z < 0) ? 2 : 3;
                setBlock(level, base.offset(x, 1, z), Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                for (int y = 2; y < height; y++) {
                    setBlock(level, base.offset(x, y, z), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                }
                setBlock(level, base.offset(x, height, z), Blocks.GILDED_BLACKSTONE.defaultBlockState());
                setBlock(level, base.offset(x - Integer.signum(x), height, z),
                    Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING, x < 0 ? Direction.WEST : Direction.EAST));
                setBlock(level, base.offset(x, height, z - Integer.signum(z)),
                    Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING, z < 0 ? Direction.NORTH : Direction.SOUTH));
                setBlock(level, base.offset(x, height + 1, z), Blocks.SOUL_LANTERN.defaultBlockState());
                setBlock(level, base.offset(x, 1, z - Integer.signum(z)), Blocks.MOSS_CARPET.defaultBlockState());
            }
        }
        setBlock(level, base.offset(0, 1, -1), Blocks.OBSIDIAN.defaultBlockState());
        setBlock(level, base.above(), Blocks.CRYING_OBSIDIAN.defaultBlockState());
        // The raised slab keeps full-size guardians clear of the altar and chest.
        setBlock(level, base.offset(1, 1, 0), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        fillChest(level, base.offset(0, 1, 3),
            new ItemStack(ModItems.RAW_DEEP_SILVER, 3 + random.nextInt(4)),
            new ItemStack(ModItems.RAW_STAR_MITHRIL, 2 + random.nextInt(3)),
            new ItemStack(ModItems.BEAST_SOUL_CRYSTAL, 4 + random.nextInt(4)),
            new ItemStack(ModItems.SOUL_ELIXIR, 1 + random.nextInt(2)),
            SpiritTrialTotemItem.createWithTier(2 + random.nextInt(2)),
            random.nextBoolean() ? new ItemStack(ModItems.IRON_FORGING_HAMMER) : ItemStack.EMPTY);
        spawnGuardian(level, base.offset(1, 2, 0), random);
    }

    private static void spawnGuardian(WorldGenLevel level, BlockPos position, RandomSource random) {
        EntityType<? extends SpiritBeastEntity> type = switch (random.nextInt(3)) {
            case 0 -> ModEntities.DARK_GOLD_BEAR;
            case 1 -> ModEntities.EARTH_KING_SCORPION;
            default -> ModEntities.FROST_RHINO;
        };
        SpiritBeastEntity guardian = type.create(level.getLevel());
        if (guardian == null) return;
        double x = position.getX() + .5;
        double z = position.getZ() + .5;
        float yaw = random.nextFloat() * 360f;
        guardian.moveTo(x, position.getY(), z, yaw, 0);
        guardian.finalizeSpawn(level, level.getCurrentDifficultyAt(position), MobSpawnType.STRUCTURE, null, null);
        guardian.configureAge(random.nextIntBetweenInclusive(4_000, 25_000), true);
        guardian.moveTo(x, position.getY(), z, yaw, 0);
        guardian.setPersistenceRequired();
        level.addFreshEntity(guardian);
    }
}
