package com.dragonking;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
    public static final SoundEvent RING_IGNITE = sound("ring_ignite");
    public static final SoundEvent BLUE_SILVER_SURGE = sound("blue_silver_surge");
    public static final SoundEvent THUNDER_DOMAIN = sound("thunder_domain");
    public static final SoundEvent GOLDEN_DRAGON_ROAR = sound("golden_dragon_roar");
    public static final SoundEvent SOUL_ABSORPTION_COMPLETE = sound("soul_absorption_complete");
    public static final SoundEvent SPIRIT_FORGE_STRIKE = sound("spirit_forge_strike");
    public static final SoundEvent SPIRIT_FORGE_SWEET = sound("spirit_forge_sweet");

    private ModSounds() {}

    public static void register() {
        register(RING_IGNITE);
        register(BLUE_SILVER_SURGE);
        register(THUNDER_DOMAIN);
        register(GOLDEN_DRAGON_ROAR);
        register(SOUL_ABSORPTION_COMPLETE);
        register(SPIRIT_FORGE_STRIKE);
        register(SPIRIT_FORGE_SWEET);
    }

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(DragonKingMod.id(name));
    }

    private static void register(SoundEvent event) {
        Registry.register(BuiltInRegistries.SOUND_EVENT, event.getLocation(), event);
    }
}
