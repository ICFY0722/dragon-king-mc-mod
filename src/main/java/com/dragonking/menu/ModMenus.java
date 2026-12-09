package com.dragonking.menu;

import com.dragonking.DragonKingMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
    public static final MenuType<SpiritForgeMenu> SPIRIT_FORGE = Registry.register(BuiltInRegistries.MENU,
        DragonKingMod.id("spirit_forge"), new MenuType<>(SpiritForgeMenu::new, FeatureFlags.VANILLA_SET));

    private ModMenus() {}

    public static void register() {}
}
