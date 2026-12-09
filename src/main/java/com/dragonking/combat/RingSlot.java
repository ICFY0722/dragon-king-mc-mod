package com.dragonking.combat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.Arrays;

public record RingSlot(RingAgeTier tier, int years, String beastKey, boolean thunderAffinity) {
    public static final int COUNT = 9;
    public static final int MAX_BEAST_KEY_LENGTH = 256;
    public static final RingSlot EMPTY = new RingSlot(RingAgeTier.NONE, 0, "", false);

    public RingSlot {
        if (years <= 0) {
            tier = RingAgeTier.NONE;
            years = 0;
            beastKey = "";
            thunderAffinity = false;
        } else {
            if (tier == null || tier == RingAgeTier.NONE) tier = RingAgeTier.fromYears(years);
            if (beastKey == null) beastKey = "";
            if (beastKey.length() > MAX_BEAST_KEY_LENGTH) beastKey = beastKey.substring(0, MAX_BEAST_KEY_LENGTH);
        }
    }

    public boolean occupied() { return tier != RingAgeTier.NONE; }

    public Component originName() {
        return Component.translatable(beastKey.isEmpty() ? "progression.dragonking.origin_unknown" : beastKey);
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Years", years);
        tag.putString("Tier", tier.id);
        tag.putString("BeastKey", beastKey);
        tag.putBoolean("Thunder", thunderAffinity);
        return tag;
    }

    public static RingSlot read(CompoundTag tag) {
        return new RingSlot(RingAgeTier.byNameOrDefault(tag.getString("Tier")), tag.getInt("Years"),
            tag.getString("BeastKey"), tag.getBoolean("Thunder"));
    }

    public static RingSlot[] emptySlots() {
        RingSlot[] slots = new RingSlot[COUNT];
        Arrays.fill(slots, EMPTY);
        return slots;
    }

    public static int countOccupied(RingSlot[] slots) {
        int count = 0;
        for (RingSlot slot : slots) if (slot != null && slot.occupied()) count++;
        return count;
    }
}
