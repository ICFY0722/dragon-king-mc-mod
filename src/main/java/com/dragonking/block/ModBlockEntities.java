package com.dragonking.block;

import com.dragonking.DragonKingMod;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
    public static final BlockEntityType<SpiritForgeBlockEntity> SPIRIT_FORGE = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, DragonKingMod.id("spirit_forge"),
        FabricBlockEntityTypeBuilder.create(SpiritForgeBlockEntity::new, ModBlocks.SPIRIT_FORGE).build());

    private ModBlockEntities() {}

    public static void register() {}
}
