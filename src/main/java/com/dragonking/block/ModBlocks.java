package com.dragonking.block;

import com.dragonking.DragonKingMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {
    public static final Block DEEP_SILVER_ORE = ore("deep_silver_ore", Blocks.IRON_ORE);
    public static final Block DEEPSLATE_DEEP_SILVER_ORE = ore("deepslate_deep_silver_ore", Blocks.DEEPSLATE_IRON_ORE);
    public static final Block STAR_MITHRIL_ORE = ore("star_mithril_ore", Blocks.IRON_ORE);
    public static final Block DEEPSLATE_STAR_MITHRIL_ORE = ore("deepslate_star_mithril_ore", Blocks.DEEPSLATE_IRON_ORE);
    public static final Block ASTRAL_TITANIUM_ORE = ore("astral_titanium_ore", Blocks.DEEPSLATE_DIAMOND_ORE);
    public static final Block SPIRIT_FORGE = register("spirit_forge",
        new SpiritForgeBlock(BlockBehaviour.Properties.copy(Blocks.ANVIL).strength(5f, 1200f)));

    private ModBlocks() {}

    private static Block ore(String name, Block base) {
        return register(name, new Block(BlockBehaviour.Properties.copy(base).requiresCorrectToolForDrops()));
    }

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, DragonKingMod.id(name), block);
    }

    public static void register() {}
}
