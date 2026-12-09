package com.dragonking;

import com.dragonking.block.ModBlockEntities;
import com.dragonking.block.ModBlocks;
import com.dragonking.combat.SoulStateManager;
import com.dragonking.menu.ModMenus;
import com.dragonking.item.ModForgingRecipes;
import com.dragonking.worldgen.ModWorldgen;
import com.dragonking.entity.ModEntities;
import com.dragonking.entity.ModSpawns;
import com.dragonking.network.ModNetworking;
import com.dragonking.item.ModItems;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;

public final class DragonKingMod implements ModInitializer {
    public static final String ID = "dragonking";

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ID, path);
    }

    @Override
    public void onInitialize() {
        ModEffects.register();
        ModSounds.register();
        ModEntities.register();
        ModSpawns.register();
        ModBlocks.register();
        ModBlockEntities.register();
        ModItems.register();
        ModMenus.register();
        ModForgingRecipes.register();
        ModWorldgen.register();
        ModNetworking.register();
        SoulStateManager.register();
        DragonKingCommands.register();
    }
}
