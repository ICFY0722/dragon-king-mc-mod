package com.dragonking.world;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;

public final class DouluoWorldSavedState extends SavedData {
    private static final String DATA_NAME = "dragonking_douluo_world";
    private final Set<String> spawnedNpcZones = new HashSet<>();

    public static DouluoWorldSavedState get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(DouluoWorldSavedState::load, DouluoWorldSavedState::new, DATA_NAME);
    }

    public boolean isZoneNpcSpawned(String zoneKey) {
        return spawnedNpcZones.contains(zoneKey);
    }

    public void markZoneNpcSpawned(String zoneKey) {
        if (spawnedNpcZones.add(zoneKey)) {
            setDirty();
        }
    }

    private static DouluoWorldSavedState load(CompoundTag tag) {
        DouluoWorldSavedState state = new DouluoWorldSavedState();
        ListTag list = tag.getList("SpawnedNpcZones", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            state.spawnedNpcZones.add(list.getString(i));
        }
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (String key : spawnedNpcZones) {
            list.add(StringTag.valueOf(key));
        }
        tag.put("SpawnedNpcZones", list);
        return tag;
    }
}
