package com.dragonking.world;

import com.dragonking.block.ModBlocks;
import com.dragonking.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class DouluoLandmarkPlacer {
    private DouluoLandmarkPlacer() {}

    public static void stampChunkDuringGen(WorldGenLevel level, ChunkPos chunk) {
        int cMinX = chunk.getMinBlockX();
        int cMaxX = chunk.getMaxBlockX();
        int cMinZ = chunk.getMinBlockZ();
        int cMaxZ = chunk.getMaxBlockZ();

        // Paved roads & piers
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -4, 4, 52, 206)) stampNorthSouthRoad(level, chunk, 0, 52, 205, 68);
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -242, -52, -4, 4)) stampEastWestRoad(level, chunk, -240, -52, 0);
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -324, -316, -260, -45)) stampSlopedNorthRoad(level, chunk);
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -159, -151, 2, 92)) stampNorthSouthRoad(level, chunk, -155, 2, 92, 70);
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -184, -50, 256, 264)) stampEastWestRoad(level, chunk, -180, -52, 260);
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -322, -186, -149, -141)) stampEastWestRoad(level, chunk, -320, -188, -145);
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -119, 37, -149, -141)) stampEastWestRoad(level, chunk, -117, 35, -145);
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, 31, 39, -227, -145)) stampNorthSouthRoad(level, chunk, 35, -225, -145, 71);
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -432, -356, -4, 4)) stampSeaBridge(level, chunk, -428, -358, 0, 70);
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -469, -461, 36, 98)) stampNorthSouthSeaBridge(level, chunk, -465, 38, 96, 70);
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, 74, 114, -4, 4)) stampPier(level, chunk, 74, 112, 0, 68);
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, 74, 114, 256, 264)) stampPier(level, chunk, 74, 112, 260, 68);

        // City 1: Aolai City
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -64, 64, -64, 64)) stampAolaiCity(level, chunk);
        // City 2: Donghai City
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -72, 72, 190, 330)) stampDonghaiCity(level, chunk);
        // City 3: Shrek City, Sea God Lake, Tang Sect Hall
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -402, -230, -64, 96)) stampShrekAndSeaGodLake(level, chunk);
        // Landmark: Star Dou Forest & Lake of Life
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -205, -105, 82, 178)) stampStarDouLake(level, chunk);
        // Landmark: Sunset Forest Ice-Fire Yin-Yang Well
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -198, -112, -188, -102)) stampIceFireWell(level, chunk);
        // Landmark: Xingluo Devil Island
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -508, -422, -44, 44)) stampDevilIsland(level, chunk);
        // Landmark: Xingluo Five Gods Colosseum
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -514, -416, 92, 188)) stampXingLuoArena(level, chunk);
        // Landmark: Mingdu Spirit Pagoda HQ
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -268, -172, 212, 308)) stampMingDuPagoda(level, chunk);
        // Landmark: Dragon Valley (龙谷真龙坟冢)
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -12, 82, -312, -218)) stampDragonValley(level, chunk);
        // City 4: Blood God Fortress & Abyssal Rift
        if (overlaps(cMinX, cMaxX, cMinZ, cMaxZ, -372, -268, -424, -248)) stampNorthernFrontline(level, chunk);
    }

    private static void placeWallSign(WorldGenLevel level, ChunkPos chunk, int x, int y, int z,
                                      Direction facing, DyeColor ink, String title, String subtitle) {
        if ((x >> 4) != chunk.x || (z >> 4) != chunk.z) return;
        BlockPos pos = new BlockPos(x, y, z);
        level.setBlock(pos, Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing), 2);
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            writeSignText(sign, ink, title, subtitle);
        }
    }

    static void writeSignText(SignBlockEntity sign, DyeColor ink, String title, String subtitle) {
        SignText text = new SignText()
            .setColor(ink)
            .setHasGlowingText(true)
            .setMessage(1, Component.literal(title))
            .setMessage(2, Component.literal(subtitle));
        if (sign.hasLevel()) {
            sign.setText(text, true);
            return;
        }

        // ProtoChunk signs have no Level for the update sent by setText.
        SignText.DIRECT_CODEC.encodeStart(NbtOps.INSTANCE, text).result().ifPresent(frontText -> {
            CompoundTag tag = sign.saveWithoutMetadata();
            tag.put("front_text", frontText);
            sign.load(tag);
        });
    }

    private static void placeBed(WorldGenLevel level, ChunkPos chunk, int headX, int y, int headZ, Direction dir, Block bedBlock) {
        BlockPos foot = new BlockPos(headX, y, headZ).relative(dir.getOpposite());
        set(level, chunk, foot.getX(), y, foot.getZ(),
            bedBlock.defaultBlockState().setValue(BedBlock.FACING, dir).setValue(BedBlock.PART, BedPart.FOOT));
        set(level, chunk, headX, y, headZ,
            bedBlock.defaultBlockState().setValue(BedBlock.FACING, dir).setValue(BedBlock.PART, BedPart.HEAD));
    }

    private static boolean overlaps(int cMinX, int cMaxX, int cMinZ, int cMaxZ, int minX, int maxX, int minZ, int maxZ) {
        return cMaxX >= minX && cMinX <= maxX && cMaxZ >= minZ && cMinZ <= maxZ;
    }

    private static void set(WorldGenLevel level, ChunkPos chunk, int x, int y, int z, BlockState state) {
        if ((x >> 4) != chunk.x || (z >> 4) != chunk.z) return;
        if (y < level.getMinBuildHeight() + 1 || y >= level.getMaxBuildHeight() - 1) return;
        level.setBlock(new BlockPos(x, y, z), state, 2);
    }

    private static void setChest(WorldGenLevel level, ChunkPos chunk, int x, int y, int z, ItemStack... items) {
        if ((x >> 4) != chunk.x || (z >> 4) != chunk.z) return;
        BlockPos pos = new BlockPos(x, y, z);
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 2);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            for (int i = 0; i < items.length && i < chest.getContainerSize(); i++) {
                chest.setItem(i, items[i]);
            }
        }
    }

    private static void fill(WorldGenLevel level, ChunkPos chunk, int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        fill(level, chunk, x1, y1, z1, x2, y2, z2, block.defaultBlockState());
    }

    private static void fill(WorldGenLevel level, ChunkPos chunk, int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
        int minX = Math.max(Math.min(x1, x2), chunk.getMinBlockX());
        int maxX = Math.min(Math.max(x1, x2), chunk.getMaxBlockX());
        int minZ = Math.max(Math.min(z1, z2), chunk.getMinBlockZ());
        int maxZ = Math.min(Math.max(z1, z2), chunk.getMaxBlockZ());
        if (minX > maxX || minZ > maxZ) return;
        int minY = Math.max(Math.min(y1, y2), level.getMinBuildHeight() + 1);
        int maxY = Math.min(Math.max(y1, y2), level.getMaxBuildHeight() - 2);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    cursor.set(x, y, z);
                    level.setBlock(cursor, state, 2);
                }
            }
        }
    }

    private static void hollowRoom(WorldGenLevel level, ChunkPos chunk, int x1, int yFloor, int z1, int x2, int yRoof, int z2,
                                   Block floor, Block wall, Block trim) {
        fill(level, chunk, x1, yFloor, z1, x2, yFloor, z2, floor);
        fill(level, chunk, x1, yFloor + 1, z1, x2, yRoof - 1, z2, Blocks.AIR);
        for (int x = x1; x <= x2; x++) {
            for (int y = yFloor + 1; y <= yRoof; y++) {
                boolean edge = x == x1 || x == x2;
                set(level, chunk, x, y, z1, (edge || y == yRoof ? trim : wall).defaultBlockState());
                set(level, chunk, x, y, z2, (edge || y == yRoof ? trim : wall).defaultBlockState());
            }
        }
        for (int z = z1; z <= z2; z++) {
            for (int y = yFloor + 1; y <= yRoof; y++) {
                boolean edge = z == z1 || z == z2;
                set(level, chunk, x1, y, z, (edge || y == yRoof ? trim : wall).defaultBlockState());
                set(level, chunk, x2, y, z, (edge || y == yRoof ? trim : wall).defaultBlockState());
            }
        }
        fill(level, chunk, x1, yRoof, z1, x2, yRoof, z2, trim);
    }

    private static BlockState stairs(Block block, Direction facing) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    private static void hangingLantern(WorldGenLevel level, ChunkPos chunk, int x, int y, int z, Block lantern) {
        set(level, chunk, x, y, z, lantern.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static void cornerColumns(WorldGenLevel level, ChunkPos chunk, int x1, int x2, int z1, int z2,
                                      int bottom, int top, Block block) {
        for (int x : new int[]{x1, x2}) {
            for (int z : new int[]{z1, z2}) {
                fill(level, chunk, x, bottom, z, x, top, z, block);
            }
        }
    }

    private static void window(WorldGenLevel level, ChunkPos chunk, int x, int y, int z, Direction along,
                               int width, int height, Block glass, Block mullion) {
        BlockState pane = connectedBars(glass, along.getAxis());
        for (int i = 0; i < width; i++) {
            int wx = x + i * along.getStepX();
            int wz = z + i * along.getStepZ();
            fill(level, chunk, wx, y, wz, wx, y + height - 1, wz, i % 3 == 2 ? mullion.defaultBlockState() : pane);
        }
    }

    private static BlockState connectedBars(Block block, Direction.Axis axis) {
        return block.defaultBlockState()
            .setValue(BlockStateProperties.EAST, axis == Direction.Axis.X)
            .setValue(BlockStateProperties.WEST, axis == Direction.Axis.X)
            .setValue(BlockStateProperties.NORTH, axis == Direction.Axis.Z)
            .setValue(BlockStateProperties.SOUTH, axis == Direction.Axis.Z);
    }

    private static void gableRoof(WorldGenLevel level, ChunkPos chunk, int x1, int x2, int z1, int z2, int eave,
                                  Direction.Axis ridgeAxis, Block tile, Block gable, BlockState ridge) {
        boolean alongX = ridgeAxis == Direction.Axis.X;
        int slopeMin = alongX ? z1 : x1;
        int slopeMax = alongX ? z2 : x2;
        Direction uphill = alongX ? Direction.SOUTH : Direction.EAST;
        for (int low = slopeMin, high = slopeMax; low <= high; low++, high--) {
            int y = eave + low - slopeMin;
            BlockState lowerTile = low == high ? ridge : stairs(tile, uphill);
            BlockState upperTile = low == high ? ridge : stairs(tile, uphill.getOpposite());
            if (alongX) {
                fill(level, chunk, x1, y, low, x2, y, low, lowerTile);
                fill(level, chunk, x1, y, high, x2, y, high, upperTile);
                for (int end : new int[]{x1 + 1, x2 - 1}) {
                    fill(level, chunk, end, y - 1, low, end, y - 1, high, gable);
                }
            } else {
                fill(level, chunk, low, y, z1, low, y, z2, lowerTile);
                fill(level, chunk, high, y, z1, high, y, z2, upperTile);
                for (int end : new int[]{z1 + 1, z2 - 1}) {
                    fill(level, chunk, low, y - 1, end, high, y - 1, end, gable);
                }
            }
        }
    }

    private static void flaredEaves(WorldGenLevel level, ChunkPos chunk, int x1, int x2, int z1, int z2, int y,
                                    Block tile, Block fascia, Block finial) {
        fill(level, chunk, x1, y, z1, x2, y, z1, fascia);
        fill(level, chunk, x1, y, z2, x2, y, z2, fascia);
        fill(level, chunk, x1, y, z1, x1, y, z2, fascia);
        fill(level, chunk, x2, y, z1, x2, y, z2, fascia);
        fill(level, chunk, x1, y + 1, z1 - 1, x2, y + 1, z1 - 1, stairs(tile, Direction.SOUTH));
        fill(level, chunk, x1, y + 1, z2 + 1, x2, y + 1, z2 + 1, stairs(tile, Direction.NORTH));
        fill(level, chunk, x1 - 1, y + 1, z1, x1 - 1, y + 1, z2, stairs(tile, Direction.EAST));
        fill(level, chunk, x2 + 1, y + 1, z1, x2 + 1, y + 1, z2, stairs(tile, Direction.WEST));
        fill(level, chunk, x1 + 1, y + 2, z1, x2 - 1, y + 2, z1, stairs(tile, Direction.SOUTH));
        fill(level, chunk, x1 + 1, y + 2, z2, x2 - 1, y + 2, z2, stairs(tile, Direction.NORTH));
        fill(level, chunk, x1, y + 2, z1 + 1, x1, y + 2, z2 - 1, stairs(tile, Direction.EAST));
        fill(level, chunk, x2, y + 2, z1 + 1, x2, y + 2, z2 - 1, stairs(tile, Direction.WEST));
        cornerColumns(level, chunk, x1 - 1, x2 + 1, z1 - 1, z2 + 1, y + 1, y + 2, finial);
        cornerColumns(level, chunk, x1 - 1, x2 + 1, z1 - 1, z2 + 1, y + 3, y + 3, Blocks.LIGHTNING_ROD);
    }

    private static void stairFlight(WorldGenLevel level, ChunkPos chunk, int x, int y, int z, int rise,
                                    Direction uphill, Block stair, Block support) {
        for (int step = 0; step < rise; step++) {
            int sx = x + step * uphill.getStepX();
            int sz = z + step * uphill.getStepZ();
            int tread = y + step + 1;
            fill(level, chunk, sx, y, sz, sx, tread - 1, sz, support);
            set(level, chunk, sx, tread, sz, stairs(stair, uphill));
            fill(level, chunk, sx, tread + 1, sz, sx, tread + 3, sz, Blocks.AIR);
        }
    }

    private static void stampLampPost(WorldGenLevel level, ChunkPos chunk, int x, int y, int z, boolean soul) {
        set(level, chunk, x, y + 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
        set(level, chunk, x, y + 2, z, Blocks.SPRUCE_FENCE.defaultBlockState());
        set(level, chunk, x, y + 3, z, Blocks.SPRUCE_FENCE.defaultBlockState());
        set(level, chunk, x, y + 4, z, (soul ? Blocks.SOUL_LANTERN : Blocks.LANTERN).defaultBlockState());
    }

    private static void stampNorthSouthRoad(WorldGenLevel level, ChunkPos chunk, int cx, int z1, int z2, int y) {
        for (int z = z1; z <= z2; z++) {
            for (int dx = -2; dx <= 2; dx++) {
                Block block = Math.abs(dx) == 2 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE;
                set(level, chunk, cx + dx, y, z, block.defaultBlockState());
                fill(level, chunk, cx + dx, y + 1, z, cx + dx, y + 5, z, Blocks.AIR);
            }
            if (Math.floorMod(z, 14) == 0) {
                stampLampPost(level, chunk, cx - 3, y, z, false);
                stampLampPost(level, chunk, cx + 3, y, z, false);
            }
        }
    }

    private static void stampEastWestRoad(WorldGenLevel level, ChunkPos chunk, int x1, int x2, int cz) {
        for (int x = x1; x <= x2; x++) {
            int y = DouluoGeography.surfaceHeight(x, cz);
            for (int dz = -2; dz <= 2; dz++) {
                Block block = Math.abs(dz) == 2 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE;
                set(level, chunk, x, y, cz + dz, block.defaultBlockState());
                fill(level, chunk, x, y + 1, cz + dz, x, y + 5, cz + dz, Blocks.AIR);
            }
            if (Math.floorMod(x, 14) == 0) {
                stampLampPost(level, chunk, x, y, cz - 3, false);
                stampLampPost(level, chunk, x, y, cz + 3, false);
            }
        }
    }

    private static void stampSlopedNorthRoad(WorldGenLevel level, ChunkPos chunk) {
        for (int z = -258; z <= -46; z++) {
            int y = DouluoGeography.surfaceHeight(-320, z);
            for (int dx = -2; dx <= 2; dx++) {
                Block block = z < -170
                    ? (Math.abs(dx) == 2 ? Blocks.DEEPSLATE_BRICKS : Blocks.POLISHED_DEEPSLATE)
                    : (Math.abs(dx) == 2 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE);
                set(level, chunk, -320 + dx, y, z, block.defaultBlockState());
                fill(level, chunk, -320 + dx, y + 1, z, -320 + dx, y + 5, z, Blocks.AIR);
            }
            if (Math.floorMod(z, 16) == 0) {
                stampLampPost(level, chunk, -323, y, z, z < -180);
                stampLampPost(level, chunk, -317, y, z, z < -180);
            }
        }
    }

    private static void stampPier(WorldGenLevel level, ChunkPos chunk, int x1, int x2, int cz, int deckY) {
        for (int x = x1; x <= x2; x++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(level, chunk, x, deckY, cz + dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                fill(level, chunk, x, deckY + 1, cz + dz, x, deckY + 4, cz + dz, Blocks.AIR);
                if (Math.abs(dz) == 2) {
                    set(level, chunk, x, deckY + 1, cz + dz, Blocks.OAK_FENCE.defaultBlockState());
                }
            }
            if (Math.floorMod(x, 8) == 0) {
                for (int py = 46; py < deckY; py++) {
                    set(level, chunk, x, py, cz - 2, Blocks.DARK_OAK_LOG.defaultBlockState());
                    set(level, chunk, x, py, cz + 2, Blocks.DARK_OAK_LOG.defaultBlockState());
                }
                set(level, chunk, x, deckY + 2, cz - 2, Blocks.LANTERN.defaultBlockState());
                set(level, chunk, x, deckY + 2, cz + 2, Blocks.LANTERN.defaultBlockState());
            }
        }
    }

    private static void stampAolaiCity(WorldGenLevel level, ChunkPos chunk) {
        int y = 68;
        // Central stone cobblestone avenues & plaza
        fill(level, chunk, -52, y, -3, 52, y, 3, Blocks.COBBLESTONE);
        fill(level, chunk, -3, y, -52, 3, y, 52, Blocks.COBBLESTONE);
        fill(level, chunk, -10, y, -10, 10, y, 10, Blocks.SMOOTH_STONE);
        fill(level, chunk, -4, y, -4, 4, y, 4, Blocks.POLISHED_GRANITE);
        // Central town emblem beacon
        set(level, chunk, 0, y + 1, 0, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        set(level, chunk, 0, y + 2, 0, Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, chunk, 0, y + 3, 0, Blocks.SEA_LANTERN.defaultBlockState());
        stampLampPost(level, chunk, -8, y, -8, false);
        stampLampPost(level, chunk, 8, y, -8, false);
        stampLampPost(level, chunk, -8, y, 8, false);
        stampLampPost(level, chunk, 8, y, 8, false);

        // Path branches to Tang House (-14, -14), Red Mountain Academy (+28, -20), Mang Tian Smithy (-22, +22)
        fill(level, chunk, -16, y, -10, -10, y, -3, Blocks.COBBLESTONE);
        fill(level, chunk, 10, y, -20, 16, y, -3, Blocks.SMOOTH_STONE);
        fill(level, chunk, -20, y, 3, -14, y, 16, Blocks.COBBLESTONE);

        // 1. Tang Family Home (-22..-8, y..y+8, -22..-8)
        hollowRoom(level, chunk, -22, y, -22, -8, y + 5, -8, Blocks.SPRUCE_PLANKS, Blocks.OAK_PLANKS, Blocks.SPRUCE_LOG);
        hollowRoom(level, chunk, -22, y + 5, -22, -8, y + 9, -8, Blocks.OAK_PLANKS, Blocks.WHITE_TERRACOTTA, Blocks.DARK_OAK_LOG);
        cornerColumns(level, chunk, -22, -8, -22, -8, y + 1, y + 5, Blocks.OAK_LOG);
        cornerColumns(level, chunk, -22, -8, -22, -8, y + 6, y + 9, Blocks.DARK_OAK_LOG);
        gableRoof(level, chunk, -23, -7, -23, -7, y + 10, Direction.Axis.Z,
            Blocks.DARK_OAK_STAIRS, Blocks.WHITE_TERRACOTTA,
            Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        fill(level, chunk, -20, y + 5, -8, -10, y + 5, -6, Blocks.DARK_OAK_PLANKS);
        fill(level, chunk, -20, y + 5, -5, -10, y + 5, -5, stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
        cornerColumns(level, chunk, -20, -10, -8, -6, y + 1, y + 4, Blocks.OAK_LOG);
        for (int x : new int[]{-19, -18, -17, -13, -12, -11}) {
            set(level, chunk, x, y, -7, Blocks.ROOTED_DIRT.defaultBlockState());
            set(level, chunk, x, y + 1, -7, (x % 2 == 0 ? Blocks.POPPY : Blocks.DANDELION).defaultBlockState());
        }
        fill(level, chunk, -16, y + 1, -13, -14, y + 1, -9, Blocks.ORANGE_CARPET);
        // A recessed hearth vents through the east slope without crossing the upstairs beds.
        fill(level, chunk, -10, y + 1, -18, -9, y + 15, -16, Blocks.BRICKS);
        set(level, chunk, -10, y + 1, -17, Blocks.CAMPFIRE.defaultBlockState());
        fill(level, chunk, -10, y + 2, -17, -10, y + 15, -17, Blocks.AIR);
        set(level, chunk, -10, y + 2, -17, Blocks.IRON_BARS.defaultBlockState());
        fill(level, chunk, -11, y + 16, -18, -9, y + 16, -16, Blocks.BRICK_SLAB);

        // Doorway & windows facing south toward plaza
        fill(level, chunk, -16, y + 1, -8, -14, y + 3, -8, Blocks.AIR);
        fill(level, chunk, -20, y + 2, -8, -18, y + 3, -8, Blocks.GLASS_PANE);
        fill(level, chunk, -12, y + 2, -8, -10, y + 3, -8, Blocks.GLASS_PANE);
        // Dining table, lanterns, and Langyue's hearty food chest
        set(level, chunk, -15, y + 1, -15, Blocks.OAK_FENCE.defaultBlockState());
        set(level, chunk, -15, y + 2, -15, Blocks.OAK_PRESSURE_PLATE.defaultBlockState());
        set(level, chunk, -15, y + 4, -15, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        setChest(level, chunk, -20, y + 1, -18,
            new ItemStack(Items.BREAD, 10),
            new ItemStack(Items.COOKED_BEEF, 8),
            new ItemStack(ModItems.SOUL_BEAST_ROAST, 2),
            new ItemStack(ModItems.STORY_CHRONICLE, 1));
        // The stairwell opens through the upstairs floor and ends level with the landing.
        fill(level, chunk, -21, y + 5, -15, -21, y + 7, -11, Blocks.AIR);
        stairFlight(level, chunk, -21, y, -11, 5, Direction.NORTH, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_PLANKS);
        placeBed(level, chunk, -19, y + 6, -21, Direction.NORTH, Blocks.RED_BED);
        placeBed(level, chunk, -16, y + 6, -21, Direction.NORTH, Blocks.LIGHT_BLUE_BED);
        placeBed(level, chunk, -10, y + 6, -21, Direction.NORTH, Blocks.WHITE_BED);
        placeWallSign(level, chunk, -15, y + 4, -7, Direction.SOUTH, DyeColor.YELLOW, "傲来城 · 唐家", "唐孜然  琅玥");

        // 2. Red Mountain Academy & Martial Soul Awakening Hall (+14..+42, y..y+10, -34..-6)
        fill(level, chunk, 12, y, -36, 44, y, -4, Blocks.SMOOTH_QUARTZ);
        hollowRoom(level, chunk, 16, y, -32, 42, y + 8, -8, Blocks.QUARTZ_BLOCK, Blocks.WHITE_CONCRETE, Blocks.BLUE_TERRACOTTA);
        gableRoof(level, chunk, 15, 43, -33, -7, y + 9, Direction.Axis.X,
            Blocks.QUARTZ_STAIRS, Blocks.BLUE_TERRACOTTA, Blocks.BLUE_TERRACOTTA.defaultBlockState());
        fill(level, chunk, 19, y + 11, -31, 39, y + 11, -9, Blocks.BLUE_TERRACOTTA);
        fill(level, chunk, 23, y + 14, -28, 35, y + 14, -12, Blocks.BLUE_TERRACOTTA);
        set(level, chunk, 29, y + 23, -20, Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, chunk, 29, y + 24, -20, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, chunk, 29, y + 25, -20, Blocks.LIGHTNING_ROD.defaultBlockState());

        fill(level, chunk, 16, y + 1, -22, 16, y + 4, -18, Blocks.AIR);
        for (int z : new int[]{-26, -23, -17, -14}) {
            set(level, chunk, 14, y + 1, z, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            fill(level, chunk, 14, y + 2, z, 14, y + 5, z, Blocks.QUARTZ_PILLAR);
        }
        fill(level, chunk, 14, y + 6, -27, 16, y + 6, -13, Blocks.SMOOTH_QUARTZ);
        fill(level, chunk, 13, y + 6, -27, 13, y + 6, -13, stairs(Blocks.QUARTZ_STAIRS, Direction.EAST));
        placeWallSign(level, chunk, 15, y + 5, -20, Direction.WEST, DyeColor.LIGHT_BLUE, "红山学院", "武魂觉醒殿");

        for (int z : new int[]{-32, -8}) {
            window(level, chunk, 20, y + 2, z, Direction.EAST, 8, 5, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Blocks.QUARTZ_PILLAR);
            window(level, chunk, 31, y + 2, z, Direction.EAST, 8, 5, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Blocks.QUARTZ_PILLAR);
        }
        window(level, chunk, 42, y + 2, -28, Direction.SOUTH, 17, 5, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Blocks.QUARTZ_PILLAR);
        for (int x : new int[]{19, 39}) {
            for (int z : new int[]{-29, -11}) {
                set(level, chunk, x, y + 1, z, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
                set(level, chunk, x, y + 2, z, Blocks.SEA_LANTERN.defaultBlockState());
                set(level, chunk, x, y + 3, z, Blocks.AMETHYST_CLUSTER.defaultBlockState());
                hangingLantern(level, chunk, x, y + 7, z, Blocks.LANTERN);
            }
        }
        fill(level, chunk, 38, y + 1, -30, 40, y + 3, -30, Blocks.BOOKSHELF);
        fill(level, chunk, 17, y + 1, -21, 27, y + 1, -19, Blocks.BLUE_CARPET);
        fill(level, chunk, 16, y + 1, -20, 27, y + 1, -20, Blocks.RED_CARPET);
        set(level, chunk, 30, y + 1, -25, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        // Martial Soul Awakening Altar inside hall (+30, y+1, -20)
        fill(level, chunk, 27, y + 1, -23, 33, y + 1, -17, Blocks.LAPIS_BLOCK);
        fill(level, chunk, 28, y + 2, -22, 32, y + 2, -18, Blocks.CHISELED_QUARTZ_BLOCK);
        set(level, chunk, 30, y + 2, -20, Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, chunk, 28, y + 3, -22, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, chunk, 32, y + 3, -22, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, chunk, 28, y + 3, -18, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, chunk, 32, y + 3, -18, Blocks.SEA_LANTERN.defaultBlockState());

        // 3. Mang Tian's Smithy (-34..-12, y..y+7, +14..+32)
        hollowRoom(level, chunk, -34, y, 14, -12, y + 6, 32, Blocks.DEEPSLATE_TILES, Blocks.STONE_BRICKS, Blocks.DEEPSLATE_BRICKS);
        fill(level, chunk, -12, y + 1, 18, -12, y + 3, 21, Blocks.AIR);
        fill(level, chunk, -24, y + 2, 14, -20, y + 3, 14, connectedBars(Blocks.IRON_BARS, Direction.Axis.X));
        // Spirit Forge workstation + anvils + chimney + starter hammer chest
        set(level, chunk, -22, y + 1, 22, ModBlocks.SPIRIT_FORGE.defaultBlockState());
        set(level, chunk, -26, y + 1, 22, Blocks.ANVIL.defaultBlockState());
        gableRoof(level, chunk, -35, -11, 13, 33, y + 7, Direction.Axis.X,
            Blocks.DEEPSLATE_TILE_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        fill(level, chunk, -11, y, 15, -8, y, 24, Blocks.DEEPSLATE_TILES);
        cornerColumns(level, chunk, -12, -8, 15, 24, y + 1, y + 4, Blocks.POLISHED_BLACKSTONE_BRICKS);
        fill(level, chunk, -12, y + 5, 15, -9, y + 5, 24, Blocks.DEEPSLATE_TILES);
        fill(level, chunk, -8, y + 5, 15, -8, y + 5, 24, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.WEST));

        for (int x = -32; x <= -28; x++) {
            for (int z = 19; z <= 23; z++) {
                boolean rim = x == -32 || x == -28 || z == 19 || z == 23;
                set(level, chunk, x, y - 1, z, Blocks.MAGMA_BLOCK.defaultBlockState());
                set(level, chunk, x, y, z, (rim ? Blocks.BLACKSTONE : Blocks.LAVA).defaultBlockState());
                if (rim) set(level, chunk, x, y + 1, z, Blocks.GLASS.defaultBlockState());
            }
        }
        set(level, chunk, -28, y + 1, 25, Blocks.WATER_CAULDRON.defaultBlockState());
        set(level, chunk, -26, y + 1, 25, Blocks.GRINDSTONE.defaultBlockState());
        set(level, chunk, -29, y + 1, 27, Blocks.BLAST_FURNACE.defaultBlockState());
        fill(level, chunk, -31, y + 4, 26, -28, y + 4, 28, Blocks.POLISHED_BLACKSTONE_BRICKS);
        fill(level, chunk, -30, y + 5, 27, -29, y + 16, 28, Blocks.BRICKS);
        fill(level, chunk, -31, y + 17, 26, -28, y + 17, 29, Blocks.BRICK_SLAB);
        set(level, chunk, -30, y + 17, 27, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        for (int x : new int[]{-30, -24, -17}) {
            hangingLantern(level, chunk, x, y + 5, 24, Blocks.LANTERN);
        }
        placeWallSign(level, chunk, -11, y + 4, 19, Direction.EAST, DyeColor.ORANGE, "邙天铁匠铺", "百锻锻造学徒");
        setChest(level, chunk, -26, y + 1, 17,
            new ItemStack(ModItems.IRON_FORGING_HAMMER, 1),
            new ItemStack(ModItems.RAW_DEEP_SILVER, 6),
            new ItemStack(ModItems.DOULUO_COIN, 6),
            new ItemStack(Items.COAL, 12));
    }

    private static void stampDonghaiCity(WorldGenLevel level, ChunkPos chunk) {
        int y = 68;
        fill(level, chunk, -54, y, 228, 54, y, 316, Blocks.SMOOTH_STONE);
        fill(level, chunk, -10, y, 250, 10, y, 270, Blocks.POLISHED_DIORITE);
        fill(level, chunk, -3, y, 257, 3, y, 263, Blocks.PRISMARINE_BRICKS);
        set(level, chunk, 0, y + 1, 260, Blocks.SEA_LANTERN.defaultBlockState());

        // 1. Donghai Academy Main Building (-52..-32, y..y+10, 236..278)
        hollowRoom(level, chunk, -52, y, 236, -32, y + 9, 278, Blocks.POLISHED_DIORITE, Blocks.WHITE_CONCRETE, Blocks.CYAN_TERRACOTTA);
        gableRoof(level, chunk, -53, -31, 235, 279, y + 10, Direction.Axis.Z,
            Blocks.DARK_PRISMARINE_STAIRS, Blocks.CYAN_TERRACOTTA, Blocks.PRISMARINE_BRICKS.defaultBlockState());
        flaredEaves(level, chunk, -52, -32, 236, 278, y + 8,
            Blocks.DARK_PRISMARINE_STAIRS, Blocks.CYAN_TERRACOTTA, Blocks.PRISMARINE_BRICKS);
        fill(level, chunk, -32, y + 1, 254, -32, y + 4, 258, Blocks.AIR);
        fill(level, chunk, -31, y + 5, 250, -28, y + 5, 262, Blocks.PRISMARINE_BRICKS);
        fill(level, chunk, -27, y + 5, 250, -27, y + 5, 262, stairs(Blocks.DARK_PRISMARINE_STAIRS, Direction.WEST));
        for (int z : new int[]{251, 253, 259, 261}) {
            fill(level, chunk, -28, y + 1, z, -28, y + 4, z, Blocks.QUARTZ_PILLAR);
        }
        placeWallSign(level, chunk, -31, y + 6, 256, Direction.EAST, DyeColor.CYAN, "东海学院", "零班演武场");
        for (int z : new int[]{239, 247, 260, 269}) {
            window(level, chunk, -52, y + 2, z, Direction.SOUTH, 6, 6, Blocks.CYAN_STAINED_GLASS_PANE, Blocks.QUARTZ_PILLAR);
            window(level, chunk, -32, y + 2, z, Direction.SOUTH, 5, 6, Blocks.CYAN_STAINED_GLASS_PANE, Blocks.QUARTZ_PILLAR);
            fill(level, chunk, -46, y + 1, z + 1, -40, y + 1, z + 1, stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH));
            hangingLantern(level, chunk, -42, y + 8, z + 2, Blocks.LANTERN);
        }
        fill(level, chunk, -50, y + 1, 240, -48, y + 4, 244, Blocks.BOOKSHELF);
        set(level, chunk, -42, y + 1, 253, Blocks.LECTERN.defaultBlockState());
        set(level, chunk, -42, y + 1, 266, Blocks.LECTERN.defaultBlockState());

        // Zero Class Arena Courtyard (-28..-8, y..y+4, 240..274)
        fill(level, chunk, -28, y, 240, -8, y, 274, Blocks.SMOOTH_QUARTZ);
        fill(level, chunk, -24, y, 244, -12, y, 270, Blocks.LIGHT_BLUE_CONCRETE);
        for (int z = 240; z <= 274; z += 6) {
            stampLampPost(level, chunk, -29, y, z, false);
            stampLampPost(level, chunk, -7, y, z, false);
        }

        arenaGardenBorder(level, chunk, y);

        // Donghai Spirit Pagoda
        fill(level, chunk, 18, y, 234, 46, y, 262, Blocks.POLISHED_DIORITE);
        pagodaTier(level, chunk, 32, y, 248, 12, 8, Blocks.PURPLE_TERRACOTTA);
        pagodaTier(level, chunk, 32, y + 8, 248, 9, 8, Blocks.MAGENTA_TERRACOTTA);
        pagodaTier(level, chunk, 32, y + 16, 248, 6, 7, Blocks.PURPLE_TERRACOTTA);
        fill(level, chunk, 20, y + 1, 246, 20, y + 4, 250, Blocks.AIR);
        fill(level, chunk, 20, y + 5, 246, 20, y + 5, 250, Blocks.CHISELED_QUARTZ_BLOCK);
        placeWallSign(level, chunk, 19, y + 5, 248, Direction.WEST, DyeColor.PURPLE, "东海传灵塔", "升灵台接引");

        pagodaStairs(level, chunk, 32, y, 248, 2);
        fill(level, chunk, 30, y + 24, 246, 34, y + 25, 250, Blocks.PURPLE_TERRACOTTA);
        pagodaCrown(level, chunk, 32, y + 26, 248);
        setChest(level, chunk, 39, y + 1, 248,
            new ItemStack(ModItems.SOUL_ELIXIR, 2),
            new ItemStack(ModItems.DOULUO_COIN, 3));

        // 3. Donghai Blacksmith Association (-44..-12, y..y+8, 286..312)
        hollowRoom(level, chunk, -44, y, 286, -12, y + 7, 312, Blocks.DEEPSLATE_TILES, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.COPPER_BLOCK);
        fill(level, chunk, -30, y + 1, 286, -26, y + 4, 286, Blocks.AIR);
        placeWallSign(level, chunk, -28, y + 7, 285, Direction.NORTH, DyeColor.YELLOW, "东海锻造协会", "慕辰会长");
        set(level, chunk, -36, y + 1, 300, ModBlocks.SPIRIT_FORGE.defaultBlockState());
        set(level, chunk, -20, y + 1, 300, ModBlocks.SPIRIT_FORGE.defaultBlockState());
        set(level, chunk, -28, y + 1, 304, Blocks.ANVIL.defaultBlockState());
        gableRoof(level, chunk, -45, -11, 285, 313, y + 8, Direction.Axis.X,
            Blocks.DEEPSLATE_TILE_STAIRS, Blocks.WAXED_CUT_COPPER, Blocks.WAXED_CUT_COPPER.defaultBlockState());
        fill(level, chunk, -45, y + 8, 285, -11, y + 8, 285, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, Direction.SOUTH));
        fill(level, chunk, -45, y + 8, 313, -11, y + 8, 313, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, Direction.NORTH));
        for (int x : new int[]{-41, -32, -23}) {
            window(level, chunk, x, y + 5, 286, Direction.EAST, 7, 2, Blocks.ORANGE_STAINED_GLASS_PANE, Blocks.WAXED_CUT_COPPER);
            window(level, chunk, x, y + 5, 312, Direction.EAST, 7, 2, Blocks.ORANGE_STAINED_GLASS_PANE, Blocks.WAXED_CUT_COPPER);
        }
        for (int x : new int[]{-36, -20}) {
            set(level, chunk, x, y + 1, 298, Blocks.GRINDSTONE.defaultBlockState());
            set(level, chunk, x, y + 1, 302, Blocks.WATER_CAULDRON.defaultBlockState());
            hangingLantern(level, chunk, x, y + 6, 299, Blocks.LANTERN);
            hangingLantern(level, chunk, x, y + 6, 304, Blocks.LANTERN);
        }
        setChest(level, chunk, -16, y + 1, 307,
            new ItemStack(ModItems.DEEP_SILVER_INGOT, 4),
            new ItemStack(ModItems.STAR_MITHRIL_INGOT, 2));
    }

    private static void arenaGardenBorder(WorldGenLevel level, ChunkPos chunk, int y) {
        for (int x : new int[]{-28, -8}) {
            fill(level, chunk, x, y + 1, 240, x, y + 1, 251, Blocks.STONE_BRICK_WALL);
            fill(level, chunk, x, y + 1, 261, x, y + 1, 274, Blocks.STONE_BRICK_WALL);
            for (int z : new int[]{243, 248, 265, 270}) {
                int bedX = x == -28 ? -27 : -9;
                set(level, chunk, bedX, y, z, Blocks.ROOTED_DIRT.defaultBlockState());
                set(level, chunk, bedX, y + 1, z, Blocks.BLUE_ORCHID.defaultBlockState());
            }
        }
        for (int z : new int[]{240, 274}) {
            fill(level, chunk, -28, y + 1, z, -21, y + 1, z, Blocks.STONE_BRICK_WALL);
            fill(level, chunk, -15, y + 1, z, -8, y + 1, z, Blocks.STONE_BRICK_WALL);
        }
    }

    private static void pagodaTier(WorldGenLevel level, ChunkPos chunk, int cx, int y, int cz,
                                   int radius, int height, Block wall) {
        int x1 = cx - radius, x2 = cx + radius;
        int z1 = cz - radius, z2 = cz + radius;
        hollowRoom(level, chunk, x1, y, z1, x2, y + height, z2,
            Blocks.SMOOTH_QUARTZ, wall, Blocks.CHISELED_QUARTZ_BLOCK);
        cornerColumns(level, chunk, x1, x2, z1, z2, y + 1, y + height - 1, Blocks.QUARTZ_PILLAR);
        for (int z : new int[]{z1, z2}) {
            window(level, chunk, x1 + 2, y + 2, z, Direction.EAST,
                radius * 2 - 3, 4, Blocks.MAGENTA_STAINED_GLASS_PANE, Blocks.QUARTZ_PILLAR);
        }
        for (int x : new int[]{x1, x2}) {
            window(level, chunk, x, y + 2, z1 + 2, Direction.SOUTH,
                radius * 2 - 3, 4, Blocks.PURPLE_STAINED_GLASS_PANE, Blocks.QUARTZ_PILLAR);
        }
        flaredEaves(level, chunk, x1, x2, z1, z2, y + height,
            Blocks.QUARTZ_STAIRS, Blocks.PURPLE_TERRACOTTA, Blocks.GOLD_BLOCK);
        for (int x : new int[]{x1 + 2, x2 - 2}) {
            for (int z : new int[]{z1 + 2, z2 - 2}) {
                set(level, chunk, x, y + height, z, Blocks.SEA_LANTERN.defaultBlockState());
                hangingLantern(level, chunk, x, y + height - 1, z, Blocks.LANTERN);
            }
        }
        for (int x : new int[]{cx - 2, cx + 2}) {
            set(level, chunk, x, y, cz, Blocks.SEA_LANTERN.defaultBlockState());
        }
    }

    private static void pagodaStairs(WorldGenLevel level, ChunkPos chunk, int cx, int y, int cz, int flights) {
        // The U-shaped landings share each floor with the next flight. Cut the stairwells after all tiers are built.
        for (int flight = 0; flight < flights; flight++) {
            boolean eastbound = flight % 2 == 0;
            int z = cz + (eastbound ? 3 : -3);
            stairFlight(level, chunk, eastbound ? cx - 4 : cx + 3, y + flight * 8, z, 8,
                eastbound ? Direction.EAST : Direction.WEST, Blocks.QUARTZ_STAIRS, Blocks.SMOOTH_QUARTZ);
        }
    }

    private static void pagodaCrown(WorldGenLevel level, ChunkPos chunk, int x, int y, int z) {
        fill(level, chunk, x - 2, y, z - 2, x + 2, y, z + 2, Blocks.CHISELED_QUARTZ_BLOCK);
        fill(level, chunk, x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, Blocks.AMETHYST_BLOCK);
        set(level, chunk, x, y + 2, z, Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, chunk, x, y + 3, z, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, chunk, x, y + 4, z, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    private static void stampShrekAndSeaGodLake(WorldGenLevel level, ChunkPos chunk) {
        int y = 70;
        // Shrek Outer Courtyard & Monumental Gate (-288..-244, y..y+15, -24..+24)
        fill(level, chunk, -288, y, -24, -244, y, 24, Blocks.STONE_BRICKS);
        fill(level, chunk, -282, y, -18, -250, y, 18, Blocks.MOSSY_STONE_BRICKS);
        // Monumental Emerald-Gold Shrek Arch Gate at x = -246..-243
        fill(level, chunk, -246, y + 1, -8, -243, y + 12, -5, Blocks.DARK_PRISMARINE);
        fill(level, chunk, -246, y + 1, 5, -243, y + 12, 8, Blocks.DARK_PRISMARINE);
        fill(level, chunk, -246, y + 10, -8, -243, y + 13, 8, Blocks.EMERALD_BLOCK);
        fill(level, chunk, -246, y + 14, -6, -243, y + 14, 6, Blocks.GOLD_BLOCK);
        placeWallSign(level, chunk, -242, y + 11, 0, Direction.EAST, DyeColor.LIME, "史莱克学院", "海神湖校区");
        stampLampPost(level, chunk, -252, y, -12, false);
        stampLampPost(level, chunk, -252, y, 12, false);

        for (int z : new int[]{-20, 16}) {
            for (int x = -284; x <= -252; x += 8) {
                cornerColumns(level, chunk, x, x, z, z + 4, y + 1, y + 5, Blocks.PRISMARINE_BRICKS);
                set(level, chunk, x, y + 5, z, Blocks.GOLD_BLOCK.defaultBlockState());
                set(level, chunk, x, y + 5, z + 4, Blocks.GOLD_BLOCK.defaultBlockState());
                hangingLantern(level, chunk, x, y + 5, z + 2, Blocks.LANTERN);
            }
            fill(level, chunk, -285, y, z, -251, y, z + 4, Blocks.SMOOTH_QUARTZ);
            fill(level, chunk, -285, y + 6, z, -251, y + 6, z + 4, Blocks.DARK_PRISMARINE);
            gableRoof(level, chunk, -286, -250, z - 1, z + 5, y + 7, Direction.Axis.X,
                Blocks.DARK_PRISMARINE_STAIRS, Blocks.GREEN_TERRACOTTA, Blocks.EMERALD_BLOCK.defaultBlockState());
        }
        stampShrekLotusCourt(level, chunk, y);

        // Sea God Lake Causeway (-332..-285, 69..72, -3..+3)
        fill(level, chunk, -332, 70, -2, -285, 70, 2, Blocks.QUARTZ_BRICKS);
        // Sea God Date Floating Lotus Walkway (海神缘 · 凌波莲台, x=-328..-288, z=-15)
        for (int x = -328; x <= -288; x += 4) {
            set(level, chunk, x, 69, -15, Blocks.SEA_LANTERN.defaultBlockState());
            set(level, chunk, x, 70, -15, Blocks.LILY_PAD.defaultBlockState());
            if (Math.floorMod(x, 8) == 0) {
                set(level, chunk, x, 70, -14, Blocks.LILY_PAD.defaultBlockState());
                set(level, chunk, x, 70, -16, Blocks.LILY_PAD.defaultBlockState());
            }
        }
        fill(level, chunk, -312, 70, -18, -308, 70, -12, Blocks.PINK_TERRACOTTA);
        set(level, chunk, -310, 70, -15, Blocks.GOLD_BLOCK.defaultBlockState());
        placeWallSign(level, chunk, -308, 71, -15, Direction.EAST, DyeColor.PINK, "海神缘 · 凌波台", "金银莲叶之约");
        for (int x = -326; x <= -288; x++) {
            set(level, chunk, x, 71, -3, Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            set(level, chunk, x, 71, 3, Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            if (Math.floorMod(x, 8) == 0) {
                set(level, chunk, x, 72, -3, Blocks.SEA_LANTERN.defaultBlockState());
                set(level, chunk, x, 72, 3, Blocks.SEA_LANTERN.defaultBlockState());
            }
        }

        // Sea God Lake Central Island (-360..-328, -16..+16) with Sea God Pavilion & Golden Ancient Tree
        int iy = 71;
        hollowRoom(level, chunk, -342, iy, -9, -329, iy + 7, 9,
            Blocks.QUARTZ_BRICKS, Blocks.DARK_OAK_PLANKS, Blocks.RED_TERRACOTTA);
        fill(level, chunk, -328, iy, -3, -327, iy, 3, Blocks.SMOOTH_QUARTZ);
        cornerColumns(level, chunk, -342, -329, -9, 9, iy + 1, iy + 6, Blocks.QUARTZ_PILLAR);
        for (int z : new int[]{-9, 9}) {
            window(level, chunk, -340, iy + 2, z, Direction.EAST, 10, 4, Blocks.RED_STAINED_GLASS_PANE, Blocks.QUARTZ_PILLAR);
        }
        for (int x : new int[]{-342, -329}) {
            fill(level, chunk, x, iy + 1, -2, x, iy + 4, 2, Blocks.AIR);
            window(level, chunk, x, iy + 2, -7, Direction.SOUTH, 4, 4, Blocks.YELLOW_STAINED_GLASS_PANE, Blocks.QUARTZ_PILLAR);
            window(level, chunk, x, iy + 2, 4, Direction.SOUTH, 4, 4, Blocks.YELLOW_STAINED_GLASS_PANE, Blocks.QUARTZ_PILLAR);
        }
        placeWallSign(level, chunk, -328, iy + 5, 0, Direction.EAST, DyeColor.YELLOW, "海神湖 · 海神阁", "黄金古树");
        flaredEaves(level, chunk, -342, -329, -9, 9, iy + 7,
            Blocks.DARK_OAK_STAIRS, Blocks.RED_TERRACOTTA, Blocks.GOLD_BLOCK);
        fill(level, chunk, -340, iy + 8, -7, -331, iy + 10, 7, Blocks.STRIPPED_DARK_OAK_WOOD);
        flaredEaves(level, chunk, -340, -331, -7, 7, iy + 10,
            Blocks.QUARTZ_STAIRS, Blocks.RED_TERRACOTTA, Blocks.GOLD_BLOCK);
        gableRoof(level, chunk, -339, -332, -6, 6, iy + 12, Direction.Axis.Z,
            Blocks.DARK_OAK_STAIRS, Blocks.RED_TERRACOTTA, Blocks.GOLD_BLOCK.defaultBlockState());
        for (int x : new int[]{-339, -335, -331}) {
            for (int z : new int[]{-4, 4}) {
                set(level, chunk, x, iy + 7, z, Blocks.SEA_LANTERN.defaultBlockState());
            }
        }
        for (int x : new int[]{-339, -337, -334, -331}) {
            set(level, chunk, x, iy + 1, -3, stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
            set(level, chunk, x, iy + 1, 2, stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH));
        }
        fill(level, chunk, -339, iy + 1, 0, -332, iy + 1, 0, Blocks.RED_CARPET);
        set(level, chunk, -340, iy, 0, Blocks.GOLD_BLOCK.defaultBlockState());

        // Monumental Golden Ancient Tree (-352, iy, 0)
        int tx = -352;
        int tz = 0;
        for (int dy = 0; dy <= 22; dy++) {
            int trunkR = dy < 4 ? 3 : (dy < 14 ? 2 : 1);
            for (int dx = -trunkR; dx <= trunkR; dx++) {
                for (int dz = -trunkR; dz <= trunkR; dz++) {
                    if (dx * dx + dz * dz <= trunkR * trunkR + 1) {
                        set(level, chunk, tx + dx, iy + dy, tz + dz,
                            (dy % 5 == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.DARK_OAK_WOOD).defaultBlockState());
                    }
                }
            }
        }
        // Golden glowing canopy
        for (int dy = 14; dy <= 28; dy++) {
            int rad = dy < 20 ? 11 : (dy < 25 ? 8 : 4);
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    double d = dx * dx + dz * dz + (dy - 21) * (dy - 21) * 1.4;
                    if (d <= rad * rad) {
                        Block b = (Math.floorMod(dx * 7 + dz * 13 + dy, 11) == 0)
                            ? Blocks.GLOWSTONE
                            : (Math.floorMod(dx + dz, 3) == 0 ? Blocks.YELLOW_TERRACOTTA : Blocks.CHERRY_LEAVES);
                        set(level, chunk, tx + dx, iy + dy, tz + dz, b.defaultBlockState());
                    }
                }
            }
        }

        for (Direction root : Direction.Plane.HORIZONTAL) {
            for (int step = 3; step <= 8; step++) {
                int x = tx + root.getStepX() * step;
                int z = tz + root.getStepZ() * step;
                set(level, chunk, x, iy, z, Blocks.ROOTED_DIRT.defaultBlockState());
                set(level, chunk, x, iy + 1, z, Blocks.DARK_OAK_LOG.defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, root.getAxis()));
                if (step <= 5) set(level, chunk, x, iy + 2, z, stairs(Blocks.DARK_OAK_STAIRS, root.getOpposite()));
            }
        }
        for (int dx : new int[]{-5, 5}) {
            for (int dz : new int[]{-5, 5}) {
                fill(level, chunk, tx + dx, iy + 10, tz + dz, tx + dx, iy + 16, tz + dz, Blocks.CHAIN);
                hangingLantern(level, chunk, tx + dx, iy + 9, tz + dz, Blocks.LANTERN);
            }
        }

        // Tang Sect Hall (-336..-304, y..y+9, 54..84)
        hollowRoom(level, chunk, -336, y, 54, -304, y + 8, 84, Blocks.DEEPSLATE_TILES, Blocks.DARK_PRISMARINE, Blocks.BLUE_TERRACOTTA);
        fill(level, chunk, -322, y + 1, 54, -318, y + 4, 54, Blocks.AIR);
        flaredEaves(level, chunk, -336, -304, 54, 84, y + 8,
            Blocks.DARK_PRISMARINE_STAIRS, Blocks.BLUE_TERRACOTTA, Blocks.LAPIS_BLOCK);
        fill(level, chunk, -333, y + 9, 57, -307, y + 11, 81, Blocks.CYAN_TERRACOTTA);
        flaredEaves(level, chunk, -333, -307, 57, 81, y + 11,
            Blocks.DARK_PRISMARINE_STAIRS, Blocks.PRISMARINE_BRICKS, Blocks.LAPIS_BLOCK);
        gableRoof(level, chunk, -332, -308, 58, 80, y + 13, Direction.Axis.X,
            Blocks.DARK_PRISMARINE_STAIRS, Blocks.CYAN_TERRACOTTA, Blocks.PRISMARINE_BRICKS.defaultBlockState());
        fill(level, chunk, -325, y, 51, -315, y, 53, Blocks.QUARTZ_BRICKS);
        for (int x : new int[]{-324, -316}) {
            set(level, chunk, x, y + 1, 52, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            fill(level, chunk, x, y + 2, 52, x, y + 5, 52, Blocks.LAPIS_BLOCK);
            set(level, chunk, x, y + 6, 52, Blocks.SEA_LANTERN.defaultBlockState());
        }
        fill(level, chunk, -325, y + 7, 52, -315, y + 7, 54, Blocks.PRISMARINE_BRICKS);
        for (int x : new int[]{-336, -304}) {
            window(level, chunk, x, y + 2, 58, Direction.SOUTH, 23, 5, Blocks.BLUE_STAINED_GLASS_PANE, Blocks.PRISMARINE_BRICKS);
        }
        for (int z : new int[]{60, 69, 77}) {
            hangingLantern(level, chunk, -328, y + 7, z, Blocks.SOUL_LANTERN);
            hangingLantern(level, chunk, -312, y + 7, z, Blocks.SOUL_LANTERN);
        }
        fill(level, chunk, -320, y + 1, 54, -320, y + 1, 71, Blocks.BLUE_CARPET);
        placeWallSign(level, chunk, -323, y + 3, 53, Direction.NORTH, DyeColor.LIGHT_BLUE, "唐门总殿", "绝学与魂导器");
        fill(level, chunk, -334, y + 1, 78, -332, y + 4, 82, Blocks.BOOKSHELF);
        set(level, chunk, -320, y + 1, 72, Blocks.LECTERN.defaultBlockState());
        set(level, chunk, -328, y + 1, 74, ModBlocks.SPIRIT_FORGE.defaultBlockState());
        setChest(level, chunk, -312, y + 1, 74,
            new ItemStack(Items.BOOK, 2),
            new ItemStack(ModItems.SOUL_ELIXIR, 1),
            new ItemStack(ModItems.SPIRIT_FRUIT_FEAST, 2));
    }

    private static void stampShrekLotusCourt(WorldGenLevel level, ChunkPos chunk, int y) {
        for (int cx : new int[]{-284, -253}) {
            for (int z : new int[]{-22, 22}) {
                fill(level, chunk, cx - 1, y + 1, z - 1, cx + 1, y + 1, z + 1, Blocks.CHISELED_STONE_BRICKS);
                fill(level, chunk, cx, y + 2, z, cx, y + 7, z, Blocks.PRISMARINE_BRICKS);
                set(level, chunk, cx, y + 8, z, Blocks.GOLD_BLOCK.defaultBlockState());
                set(level, chunk, cx, y + 9, z, Blocks.SEA_LANTERN.defaultBlockState());
                set(level, chunk, cx, y + 10, z, Blocks.EMERALD_BLOCK.defaultBlockState());
            }
        }
        for (int centerZ : new int[]{-7, 7}) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    int distance = Math.abs(dx) + Math.abs(dz);
                    if (distance > 4) continue;
                    int x = -280 + dx;
                    int z = centerZ + dz;
                    if (distance == 4) {
                        set(level, chunk, x, y, z, (dx == 0 || dz == 0 ? Blocks.GOLD_BLOCK : Blocks.EMERALD_BLOCK).defaultBlockState());
                        continue;
                    }
                    set(level, chunk, x, y - 2, z, Blocks.PRISMARINE_BRICKS.defaultBlockState());
                    set(level, chunk, x, y - 1, z, Blocks.WATER.defaultBlockState());
                    set(level, chunk, x, y, z, (distance <= 1 ? Blocks.LILY_PAD : Blocks.AIR).defaultBlockState());
                }
            }
            set(level, chunk, -280, y - 2, centerZ, Blocks.SEA_LANTERN.defaultBlockState());
        }
    }

    private static void stampStarDouLake(WorldGenLevel level, ChunkPos chunk) {
        int cx = -155;
        int cz = 128;
        int y = 70;
        // East entry causeway from shoreline to central Life Oasis
        fill(level, chunk, -150, y, cz - 2, -122, y, cz + 2, Blocks.MOSSY_STONE_BRICKS);
        fill(level, chunk, -135, y, cz - 4, -135, y + 2, cz - 4, Blocks.CHISELED_STONE_BRICKS);
        placeWallSign(level, chunk, -135, y + 2, cz - 3, Direction.SOUTH, DyeColor.GREEN, "星斗大森林", "生命之湖核心");
        stampLampPost(level, chunk, -134, y, cz - 3, true);
        stampLampPost(level, chunk, -134, y, cz + 3, true);

        // Central Lake of Life Island Sanctuary (-160..-150, 123..133)
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (dx * dx + dz * dz <= 25) {
                    set(level, chunk, cx + dx, y, cz + dz,
                        (Math.abs(dx) + Math.abs(dz) <= 3 ? Blocks.EMERALD_BLOCK : Blocks.MOSS_BLOCK).defaultBlockState());
                }
            }
        }
        // The open shrine frames the offering pedestal and the east causeway.
        for (int x : new int[]{cx - 3, cx + 3}) {
            for (int z : new int[]{cz - 3, cz + 3}) {
                set(level, chunk, x, y + 1, z, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                fill(level, chunk, x, y + 2, z, x, y + 5, z, Blocks.PRISMARINE_BRICKS);
                set(level, chunk, x, y + 6, z, Blocks.EMERALD_BLOCK.defaultBlockState());
            }
        }
        fill(level, chunk, cx - 3, y + 6, cz - 3, cx + 3, y + 6, cz + 3, Blocks.PRISMARINE_BRICKS);
        flaredEaves(level, chunk, cx - 3, cx + 3, cz - 3, cz + 3, y + 6,
            Blocks.DARK_PRISMARINE_STAIRS, Blocks.PRISMARINE_BRICKS, Blocks.EMERALD_BLOCK);
        fill(level, chunk, cx - 2, y + 8, cz - 2, cx + 2, y + 8, cz + 2, Blocks.PRISMARINE);
        set(level, chunk, cx, y + 9, cz, Blocks.EMERALD_BLOCK.defaultBlockState());
        for (int z : new int[]{cz - 2, cz + 2}) {
            set(level, chunk, cx, y + 6, z, Blocks.SEA_LANTERN.defaultBlockState());
            set(level, chunk, cx - 2, y + 5, z, Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, true));
            hangingLantern(level, chunk, cx + 2, y + 5, z, Blocks.LANTERN);
        }
        set(level, chunk, cx, y + 1, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, chunk, cx, y + 2, cz, Blocks.SEA_LANTERN.defaultBlockState());
        setChest(level, chunk, cx, y + 1, cz + 3,
            new ItemStack(ModItems.BEAST_SOUL_CRYSTAL, 2),
            new ItemStack(ModItems.SPIRIT_FRUIT_FEAST, 2));
    }

    private static void stampNorthernFrontline(WorldGenLevel level, ChunkPos chunk) {
        int fy = 84;
        // Blood God Fortress (-352..-288, fy..fy+11, -320..-260)
        fill(level, chunk, -352, fy, -320, -288, fy, -260, Blocks.POLISHED_DEEPSLATE);
        hollowRoom(level, chunk, -346, fy, -312, -294, fy + 8, -274, Blocks.DEEPSLATE_BRICKS, Blocks.STONE_BRICKS, Blocks.IRON_BLOCK);
        for (int z : new int[]{-274, -312}) {
            stampFortressGate(level, chunk, fy, z);
            for (int x = -346; x <= -294; x += 3) {
                if (Math.abs(x + 320) > 6) {
                    set(level, chunk, x, fy + 9, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
                }
            }
        }
        for (int x : new int[]{-346, -294}) {
            for (int z = -309; z <= -277; z += 3) {
                set(level, chunk, x, fy + 9, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            }
        }
        placeWallSign(level, chunk, -320, fy + 8, -273, Direction.SOUTH, DyeColor.RED, "血神军团要塞", "极北深渊防线");

        for (int x : new int[]{-348, -292}) {
            hollowRoom(level, chunk, x - 4, fy, -320, x + 4, fy + 13, -312,
                Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES, Blocks.RED_NETHER_BRICKS);
            fill(level, chunk, x - 1, fy + 1, -312, x + 1, fy + 3, -312, Blocks.AIR);
            cornerColumns(level, chunk, x - 4, x + 4, -320, -312, fy + 14, fy + 15, Blocks.DEEPSLATE_BRICK_WALL);
            fill(level, chunk, x - 2, fy + 14, -318, x + 2, fy + 14, -314, Blocks.CHISELED_DEEPSLATE);
            fill(level, chunk, x - 1, fy + 15, -317, x + 1, fy + 16, -315, Blocks.POLISHED_BLACKSTONE);
            set(level, chunk, x, fy + 17, -316, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        }
        for (int x : new int[]{-337, -327, -313, -303}) {
            for (int z = -304; z <= -280; z += 8) {
                hangingLantern(level, chunk, x, fy + 7, z, Blocks.SOUL_LANTERN);
            }
        }
        fill(level, chunk, -334, fy + 1, -289, -331, fy + 1, -285, Blocks.DARK_OAK_PLANKS);
        fill(level, chunk, -333, fy + 2, -288, -332, fy + 2, -286, Blocks.RED_CARPET);
        for (int x : new int[]{-335, -330}) {
            set(level, chunk, x, fy + 1, -289, Blocks.RED_BANNER.defaultBlockState().setValue(BannerBlock.ROTATION, 8));
        }
        stairFlight(level, chunk, -344, fy, -302, 8, Direction.SOUTH, Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.DEEPSLATE_BRICKS);
        set(level, chunk, -320, fy + 1, -296, ModBlocks.SPIRIT_FORGE.defaultBlockState());
        setChest(level, chunk, -312, fy + 1, -296,
            new ItemStack(ModItems.ABYSSAL_CRYSTAL, 3),
            new ItemStack(ModItems.SOUL_ELIXIR, 4));

        // Abyssal Rift Altar & Obsidian Spires around (-320, 75, -372)
        int ay = 75;
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 12.0) {
                    set(level, chunk, -320 + dx, ay, -372 + dz,
                        (d <= 4.0 ? Blocks.AMETHYST_BLOCK : (d <= 8.0 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN)).defaultBlockState());
                    fill(level, chunk, -320 + dx, ay + 1, -372 + dz, -320 + dx, ay + 14, -372 + dz, Blocks.AIR);
                }
            }
        }
        // Four Obsidian Abyssal Spires
        int[][] spires = {{-10, -10}, {10, -10}, {-10, 10}, {10, 10}};
        for (int[] spire : spires) {
            fill(level, chunk, -320 + spire[0] - 1, ay + 1, -372 + spire[1] - 1,
                -320 + spire[0] + 1, ay + 9, -372 + spire[1] + 1, Blocks.OBSIDIAN);
            set(level, chunk, -320 + spire[0], ay + 10, -372 + spire[1], Blocks.PURPLE_STAINED_GLASS.defaultBlockState());
            set(level, chunk, -320 + spire[0], ay + 11, -372 + spire[1], Blocks.AMETHYST_CLUSTER.defaultBlockState());
        }
        // Central Silver Dragon Awakening Pedestal
        set(level, chunk, -320, ay + 1, -372, Blocks.CRYING_OBSIDIAN.defaultBlockState());
        set(level, chunk, -320, ay + 2, -372, Blocks.SEA_LANTERN.defaultBlockState());
    }

    private static void stampFortressGate(WorldGenLevel level, ChunkPos chunk, int y, int z) {
        fill(level, chunk, -327, y + 1, z - 1, -313, y + 9, z + 1, Blocks.DEEPSLATE_BRICKS);
        BlockState portcullis = connectedBars(Blocks.IRON_BARS, Direction.Axis.X);
        for (int x = -324; x <= -316; x++) {
            int height = 7 - Math.abs(x + 320) / 2;
            fill(level, chunk, x, y + 1, z - 1, x, y + height - 2, z + 1, Blocks.AIR);
            fill(level, chunk, x, y + height - 1, z, x, y + height, z, portcullis);
            set(level, chunk, x, y + height + 1, z, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        }
        for (int x : new int[]{-326, -314}) {
            for (int side : new int[]{-1, 1}) {
                fill(level, chunk, x, y + 1, z + side * 2, x, y + 8, z + side * 2, Blocks.POLISHED_DEEPSLATE);
                set(level, chunk, x, y + 9, z + side * 2, Blocks.SOUL_LANTERN.defaultBlockState());
            }
        }
    }

    private static void stampSeaBridge(WorldGenLevel level, ChunkPos chunk, int x1, int x2, int cz, int deckY) {
        for (int x = x1; x <= x2; x++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(level, chunk, x, deckY, cz + dz, Blocks.STONE_BRICKS.defaultBlockState());
                fill(level, chunk, x, deckY + 1, cz + dz, x, deckY + 4, cz + dz, Blocks.AIR);
                if (Math.abs(dz) == 2) set(level, chunk, x, deckY + 1, cz + dz, Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
            if (Math.floorMod(x, 10) == 0) {
                for (int py = 54; py < deckY; py++) {
                    set(level, chunk, x, py, cz - 2, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    set(level, chunk, x, py, cz + 2, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
                set(level, chunk, x, deckY + 2, cz - 2, Blocks.SEA_LANTERN.defaultBlockState());
                set(level, chunk, x, deckY + 2, cz + 2, Blocks.SEA_LANTERN.defaultBlockState());
            }
        }
    }

    private static void stampIceFireWell(WorldGenLevel level, ChunkPos chunk) {
        int cx = -155;
        int cz = -145;
        int y = 70;
        fill(level, chunk, cx - 26, y, cz - 26, cx + 26, y, cz + 26, Blocks.GRASS_BLOCK);
        // Twin Yin-Yang Spring Pools (-155, -145, radius 15)
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 16.0) continue;
                if (d > 14.5) {
                    Block rim = dx < 0 ? Blocks.MAGMA_BLOCK : Blocks.BLUE_ICE;
                    set(level, chunk, cx + dx, y, cz + dz, rim.defaultBlockState());
                    continue;
                }
                if (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) {
                    set(level, chunk, cx + dx, y, cz + dz, Blocks.SMOOTH_QUARTZ.defaultBlockState());
                    fill(level, chunk, cx + dx, y + 1, cz + dz, cx + dx, y + 5, cz + dz, Blocks.AIR);
                    continue;
                }
                boolean yang = dx < 0;
                set(level, chunk, cx + dx, y, cz + dz, Blocks.AIR.defaultBlockState());
                for (int py = 66; py <= 69; py++) {
                    BlockState fillState = (py == 66)
                        ? (yang ? Blocks.RED_TERRACOTTA : Blocks.PACKED_ICE).defaultBlockState()
                        : (yang ? Blocks.LAVA : Blocks.WATER).defaultBlockState();
                    set(level, chunk, cx + dx, py, cz + dz, fillState);
                }
            }
        }
        // Central Immortal Herb Pedestal & Chest
        set(level, chunk, cx, y + 1, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, chunk, cx, y + 2, cz, Blocks.SEA_LANTERN.defaultBlockState());
        fill(level, chunk, cx + 16, y, cz - 5, cx + 16, y + 2, cz - 5, Blocks.CHISELED_QUARTZ_BLOCK);
        placeWallSign(level, chunk, cx + 17, y + 2, cz - 5, Direction.EAST, DyeColor.CYAN, "落日森林", "冰火两仪眼");
        setChest(level, chunk, cx + 1, y + 1, cz + 1,
            new ItemStack(ModItems.BEAST_SOUL_CRYSTAL),
            new ItemStack(ModItems.SOUL_ELIXIR),
            new ItemStack(Items.BONE_MEAL, 3));
        // Keep the octagonal curb outside the spring basins and leave four causeway gaps.
        for (int dx = -17; dx <= 17; dx++) {
            for (int dz = -17; dz <= 17; dz++) {
                int diagonal = Math.abs(dx) + Math.abs(dz);
                boolean onRim = diagonal == 23 || (diagonal < 23 && Math.max(Math.abs(dx), Math.abs(dz)) == 17);
                if (!onRim || Math.min(Math.abs(dx), Math.abs(dz)) <= 3) continue;
                set(level, chunk, cx + dx, y, cz + dz, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
                set(level, chunk, cx + dx, y + 1, cz + dz,
                    (dx < 0 ? Blocks.RED_NETHER_BRICK_WALL : Blocks.PRISMARINE_WALL).defaultBlockState());
            }
        }
        for (int dx : new int[]{-15, 15}) {
            for (int dz : new int[]{-15, 15}) {
                stampHerbGazebo(level, chunk, cx + dx, y, cz + dz, dx > 0);
            }
        }
        stampLampPost(level, chunk, cx - 19, y, cz + 3, false);
        stampLampPost(level, chunk, cx + 19, y, cz - 4, true);
    }

    private static void stampHerbGazebo(WorldGenLevel level, ChunkPos chunk, int x, int y, int z, boolean frost) {
        fill(level, chunk, x - 2, y, z - 2, x + 2, y, z + 2, Blocks.QUARTZ_BRICKS);
        cornerColumns(level, chunk, x - 2, x + 2, z - 2, z + 2, y + 1, y + 4, Blocks.QUARTZ_PILLAR);
        fill(level, chunk, x - 2, y + 4, z - 2, x + 2, y + 4, z + 2, Blocks.SMOOTH_QUARTZ);
        gableRoof(level, chunk, x - 3, x + 3, z - 3, z + 3, y + 5, Direction.Axis.X,
            Blocks.QUARTZ_STAIRS, Blocks.SMOOTH_QUARTZ, (frost ? Blocks.BLUE_ICE : Blocks.MAGMA_BLOCK).defaultBlockState());
        hangingLantern(level, chunk, x, y + 3, z, frost ? Blocks.SOUL_LANTERN : Blocks.LANTERN);
        set(level, chunk, x, y + 1, z, (frost ? Blocks.BLUE_ICE : Blocks.CHISELED_QUARTZ_BLOCK).defaultBlockState());
        set(level, chunk, x, y + 2, z, (frost ? Blocks.AMETHYST_CLUSTER : Blocks.POTTED_RED_TULIP).defaultBlockState());
    }

    private static void stampDevilIsland(WorldGenLevel level, ChunkPos chunk) {
        int cx = -465;
        int cz = 0;
        int y = 69;
        fill(level, chunk, cx - 28, y, cz - 28, cx + 28, y, cz + 28, Blocks.BLACKSTONE);
        fill(level, chunk, cx - 18, y, cz - 18, cx + 18, y, cz + 18, Blocks.POLISHED_DEEPSLATE);
        hollowRoom(level, chunk, cx - 22, y, cz - 14, cx - 8, y + 7, cz + 14,
            Blocks.DEEPSLATE_TILES, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.IRON_BLOCK);
        gableRoof(level, chunk, cx - 23, cx - 7, cz - 15, cz + 15, y + 8, Direction.Axis.Z,
            Blocks.DEEPSLATE_TILE_STAIRS, Blocks.CHISELED_DEEPSLATE, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        for (int z : new int[]{-10, 10}) {
            hangingLantern(level, chunk, cx - 16, y + 6, cz + z, Blocks.SOUL_LANTERN);
        }
        fill(level, chunk, cx - 8, y + 1, cz - 2, cx - 8, y + 4, cz + 2, Blocks.AIR);
        placeWallSign(level, chunk, cx - 7, y + 5, cz, Direction.EAST, DyeColor.ORANGE, "魔鬼群岛", "史莱克军训");
        // Training Sparring Arena & Body Forging Anvils
        fill(level, chunk, cx + 2, y, cz - 10, cx + 18, y, cz + 10, Blocks.SMOOTH_BASALT);
        for (int z : new int[]{-10, 10}) {
            fill(level, chunk, cx + 2, y, cz + z, cx + 18, y, cz + z, Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        for (int x : new int[]{2, 18}) {
            fill(level, chunk, cx + x, y, cz - 10, cx + x, y, cz + 10, Blocks.POLISHED_BLACKSTONE_BRICKS);
            for (int z : new int[]{-10, 10}) {
                set(level, chunk, cx + x, y, cz + z, Blocks.GILDED_BLACKSTONE.defaultBlockState());
                fill(level, chunk, cx + x, y + 1, cz + z, cx + x, y + 3, cz + z, Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
                set(level, chunk, cx + x, y + 4, cz + z, Blocks.LIGHTNING_ROD.defaultBlockState());
            }
        }
        set(level, chunk, cx - 14, y + 1, cz - 8, Blocks.ANVIL.defaultBlockState());
        set(level, chunk, cx - 14, y + 1, cz + 8, ModBlocks.SPIRIT_FORGE.defaultBlockState());
        set(level, chunk, cx + 10, y + 1, cz - 11, Blocks.CAMPFIRE.defaultBlockState());
        set(level, chunk, cx + 10, y + 1, cz + 11, Blocks.CAMPFIRE.defaultBlockState());
        setChest(level, chunk, cx - 18, y + 1, cz,
            new ItemStack(Items.DRIED_KELP, 8),
            new ItemStack(ModItems.SOUL_BEAST_ROAST, 2),
            new ItemStack(ModItems.SOUL_ELIXIR));
    }

    private static void stampMingDuPagoda(WorldGenLevel level, ChunkPos chunk) {
        int cx = -220;
        int cz = 260;
        int y = 69;
        fill(level, chunk, cx - 34, y, cz - 34, cx + 34, y, cz + 34, Blocks.POLISHED_DIORITE);
        pagodaTier(level, chunk, cx, y, cz, 16, 8, Blocks.WHITE_TERRACOTTA);
        pagodaTier(level, chunk, cx, y + 8, cz, 13, 8, Blocks.PURPLE_TERRACOTTA);
        pagodaTier(level, chunk, cx, y + 16, cz, 9, 8, Blocks.MAGENTA_TERRACOTTA);
        pagodaTier(level, chunk, cx, y + 24, cz, 5, 7, Blocks.PURPLE_TERRACOTTA);
        fill(level, chunk, cx + 16, y + 1, cz - 3, cx + 16, y + 4, cz + 3, Blocks.AIR);
        placeWallSign(level, chunk, cx + 17, y + 3, cz - 4, Direction.EAST, DyeColor.YELLOW, "明都传灵塔", "塔主 · 千古东风");
        pagodaStairs(level, chunk, cx, y, cz, 3);
        fill(level, chunk, cx - 2, y + 32, cz - 2, cx + 2, y + 32, cz + 2, Blocks.PURPLE_TERRACOTTA);
        pagodaCrown(level, chunk, cx, y + 33, cz);

        // The four crystal columns leave the central reception aisle open.
        for (int dx : new int[]{-6, 6}) {
            for (int dz : new int[]{-5, 5}) {
                set(level, chunk, cx + dx, y + 1, cz + dz, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
                fill(level, chunk, cx + dx, y + 2, cz + dz, cx + dx, y + 6, cz + dz, Blocks.AMETHYST_BLOCK);
                set(level, chunk, cx + dx, y + 7, cz + dz, Blocks.SEA_LANTERN.defaultBlockState());
            }
        }
        fill(level, chunk, cx - 2, y, cz - 1, cx + 2, y, cz + 1, Blocks.POLISHED_DIORITE);
        set(level, chunk, cx, y, cz, Blocks.SEA_LANTERN.defaultBlockState());
        setChest(level, chunk, cx - 12, y + 1, cz,
            new ItemStack(ModItems.BEAST_SOUL_CRYSTAL, 3),
            new ItemStack(ModItems.SOUL_ELIXIR, 2),
            new ItemStack(ModItems.DOULUO_COIN, 4));
    }

    private static void stampDragonValley(WorldGenLevel level, ChunkPos chunk) {
        int cx = 35;
        int cz = -265;
        int y = 72;
        fill(level, chunk, cx - 28, y, cz - 28, cx + 28, y, cz + 28, Blocks.GILDED_BLACKSTONE);
        fill(level, chunk, cx - 18, y, cz - 18, cx + 18, y, cz + 18, Blocks.SMOOTH_BASALT);
        // Each rib bends toward the ridge and meets the next through the dorsal spine.
        for (int r = -18; r <= 12; r += 6) {
            int height = 10 + (18 - Math.abs(r)) / 6;
            int previousSpan = 10;
            for (int h = 1; h <= height; h++) {
                int span = (int) Math.round(Math.sqrt(1.0 - Math.pow((double) h / height, 2)) * 10);
                fill(level, chunk, cx - previousSpan, y + h, cz + r, cx - span, y + h, cz + r, Blocks.BONE_BLOCK);
                fill(level, chunk, cx + span, y + h, cz + r, cx + previousSpan, y + h, cz + r, Blocks.BONE_BLOCK);
                previousSpan = span;
            }
            if (r < 12) {
                int nextHeight = 10 + (18 - Math.abs(r + 6)) / 6;
                for (int step = 0; step <= 6; step++) {
                    int ridgeY = y + height + (int) Math.round((nextHeight - height) * step / 6.0);
                    fill(level, chunk, cx, ridgeY, cz + r + step, cx, ridgeY + 1, cz + r + step, Blocks.BONE_BLOCK);
                }
            }
        }
        for (int dx : new int[]{-7, 7}) {
            for (int dz : new int[]{-10, 10}) {
                set(level, chunk, cx + dx, y + 1, cz + dz, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
                set(level, chunk, cx + dx, y + 2, cz + dz, Blocks.GOLD_BLOCK.defaultBlockState());
                set(level, chunk, cx + dx, y + 3, cz + dz, Blocks.AMETHYST_CLUSTER.defaultBlockState());
                set(level, chunk, cx + dx, y + 1, cz + dz + 2, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
                set(level, chunk, cx + dx, y + 2, cz + dz + 2, Blocks.SOUL_CAMPFIRE.defaultBlockState());
            }
        }
        // Central Mountain Dragon Tomb Altar
        fill(level, chunk, cx - 4, y + 1, cz - 4, cx + 4, y + 1, cz + 4, Blocks.GOLD_BLOCK);
        set(level, chunk, cx, y + 2, cz, Blocks.SEA_LANTERN.defaultBlockState());
        fill(level, chunk, cx, y + 2, cz + 4, cx, y + 3, cz + 4, Blocks.CHISELED_DEEPSLATE);
        placeWallSign(level, chunk, cx, y + 3, cz + 5, Direction.SOUTH, DyeColor.YELLOW, "星罗界域 · 龙谷", "真龙坟冢 · 山龙王");
        setChest(level, chunk, cx + 2, y + 2, cz,
            new ItemStack(ModItems.FINE_GOLD, 2),
            new ItemStack(ModItems.SOUL_ELIXIR, 2));
    }

    private static void stampNorthSouthSeaBridge(WorldGenLevel level, ChunkPos chunk, int cx, int z1, int z2, int deckY) {
        for (int z = z1; z <= z2; z++) {
            for (int dx = -2; dx <= 2; dx++) {
                set(level, chunk, cx + dx, deckY, z, Blocks.STONE_BRICKS.defaultBlockState());
                fill(level, chunk, cx + dx, deckY + 1, z, cx + dx, deckY + 4, z, Blocks.AIR);
                if (Math.abs(dx) == 2) set(level, chunk, cx + dx, deckY + 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
            if (Math.floorMod(z, 10) == 0) {
                for (int py = 54; py < deckY; py++) {
                    set(level, chunk, cx - 2, py, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    set(level, chunk, cx + 2, py, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
                set(level, chunk, cx - 2, deckY + 2, z, Blocks.SEA_LANTERN.defaultBlockState());
                set(level, chunk, cx + 2, deckY + 2, z, Blocks.SEA_LANTERN.defaultBlockState());
            }
        }
    }

    private static void stampXingLuoArena(WorldGenLevel level, ChunkPos chunk) {
        int cx = -465;
        int cz = 140;
        int y = 70;
        for (int dx = -34; dx <= 34; dx++) {
            for (int dz = -34; dz <= 34; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 34.0) continue;
                if (d >= 26.0) {
                    int h = d >= 31.0 ? 8 : (d >= 28.5 ? 5 : 2);
                    fill(level, chunk, cx + dx, y, cz + dz, cx + dx, y + h, cz + dz,
                        d >= 31.0 ? Blocks.QUARTZ_BRICKS : Blocks.PURPLE_TERRACOTTA);
                    double angle = Math.atan2(dz, dx);
                    double distanceToArchCenter = Math.abs(Math.IEEEremainder(angle, Math.PI / 8)) * d;
                    if (distanceToArchCenter < 2.6) {
                        int opening = distanceToArchCenter < 1.3 ? 5 : 3;
                        fill(level, chunk, cx + dx, y + 1, cz + dz, cx + dx, y + opening, cz + dz, Blocks.AIR);
                        if (h == 8) {
                            set(level, chunk, cx + dx, y + opening + 1, cz + dz, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
                        }
                    } else if (h == 8 && Math.floorMod(dx + dz, 6) == 0) {
                        set(level, chunk, cx + dx, y + 9, cz + dz, Blocks.SEA_LANTERN.defaultBlockState());
                    }
                } else {
                    set(level, chunk, cx + dx, y, cz + dz,
                        (Math.hypot(dx, dz) <= 6.0 ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_QUARTZ).defaultBlockState());
                }
            }
        }
        fill(level, chunk, cx - 3, y + 1, cz - 34, cx + 3, y + 5, cz - 26, Blocks.AIR);
        placeWallSign(level, chunk, cx + 3, y + 6, cz - 34, Direction.NORTH, DyeColor.YELLOW, "星罗大竞技场", "五神之决 · 龙跃");
        for (int angle = 0; angle < 16; angle++) {
            int x = cx + (int) Math.round(24 * Math.cos(angle * Math.PI / 8));
            int z = cz + (int) Math.round(24 * Math.sin(angle * Math.PI / 8));
            if (angle >= 7 && angle <= 9) continue;
            set(level, chunk, x, y + 1, z, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            set(level, chunk, x, y + 2, z, Blocks.COPPER_BLOCK.defaultBlockState());
            set(level, chunk, x, y + 3, z, Blocks.CAMPFIRE.defaultBlockState());
        }

        stampXingLuoRoyalBox(level, chunk, cx - 23, y, cz + 10);

        setChest(level, chunk, cx + 12, y + 1, cz,
            new ItemStack(ModItems.SOUL_ELIXIR, 2),
            new ItemStack(ModItems.SOUL_BEAST_ROAST, 4),
            new ItemStack(ModItems.DOULUO_COIN, 10));
    }

    private static void stampXingLuoRoyalBox(WorldGenLevel level, ChunkPos chunk, int x, int y, int z) {
        fill(level, chunk, x, y + 1, z - 6, x + 8, y + 2, z + 6, Blocks.PURPLE_TERRACOTTA);
        fill(level, chunk, x + 9, y + 1, z - 2, x + 9, y + 1, z + 2, stairs(Blocks.QUARTZ_STAIRS, Direction.WEST));
        fill(level, chunk, x + 8, y + 2, z - 2, x + 8, y + 2, z + 2, stairs(Blocks.QUARTZ_STAIRS, Direction.WEST));
        fill(level, chunk, x + 2, y + 3, z - 4, x + 6, y + 3, z + 4, Blocks.PURPLE_CARPET);
        fill(level, chunk, x + 1, y + 3, z - 4, x + 1, y + 3, z + 4, stairs(Blocks.DARK_OAK_STAIRS, Direction.WEST));
        cornerColumns(level, chunk, x, x + 8, z - 6, z + 6, y + 3, y + 7, Blocks.QUARTZ_PILLAR);
        fill(level, chunk, x, y + 8, z - 6, x + 8, y + 8, z + 6, Blocks.PURPLE_TERRACOTTA);
        flaredEaves(level, chunk, x, x + 8, z - 6, z + 6, y + 8,
            Blocks.QUARTZ_STAIRS, Blocks.PURPLE_TERRACOTTA, Blocks.GOLD_BLOCK);
        hangingLantern(level, chunk, x + 4, y + 7, z, Blocks.LANTERN);
    }
}
