package com.dragonking.item;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

public final class BattleArmorHelper {
    public enum ForgeTrait {
        NONE("none", 0, 0, 0, 0),
        SOUL_SHARPNESS("soul_sharpness", 4, 0, 0, 0),
        LIVING_GUARD("living_guard", 0, 3, 0, 0),
        DRAGON_RESONANCE("dragon_resonance", 0, 0, 4, 0),
        THUNDER_SPIRIT("thunder_spirit", 0, 0, 0, 4);

        public final String id;
        public final int skillPct;
        public final int guardPct;
        public final int regenPct;
        public final int cdPct;

        ForgeTrait(String id, int skillPct, int guardPct, int regenPct, int cdPct) {
            this.id = id;
            this.skillPct = skillPct;
            this.guardPct = guardPct;
            this.regenPct = regenPct;
            this.cdPct = cdPct;
        }

        public String key() { return "forge.dragonking.trait." + id; }

        public static ForgeTrait byId(String id) {
            for (ForgeTrait t : values()) if (t.id.equalsIgnoreCase(id)) return t;
            return NONE;
        }
    }

    public static final int MAX_WORD_NAME_LENGTH = 12;
    public static final int MAX_WORD_NAME_UTF16_LENGTH = MAX_WORD_NAME_LENGTH * 2;
    private static final String WORD_NAME_TAG = "DragonKingWordName";
    private static final String FORGE_TRAIT_TAG = "DragonKingForgeTrait";
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private BattleArmorHelper() {}

    public static int equippedSetWord(Player player) {
        int word = 4;
        for (EquipmentSlot slot : SLOTS) {
            word = Math.min(word, slotWord(player, slot));
            if (word == 0) break;
        }
        return word;
    }

    public static int chestWord(Player player) { return slotWord(player, EquipmentSlot.CHEST); }

    public static int slotWord(Player player, EquipmentSlot slot) {
        return player.getItemBySlot(slot).getItem() instanceof BattleArmorItem armor && armor.getEquipmentSlot() == slot
            ? armor.word() : 0;
    }

    public static int skillBonus(int word) {
        return switch (word) {
            case 1 -> 10;
            case 2 -> 20;
            case 3 -> 35;
            case 4 -> 55;
            default -> 0;
        };
    }

    public static int requiredRank(int word) {
        return switch (word) {
            case 1 -> 20;
            case 2 -> 40;
            case 3 -> 60;
            case 4 -> 80;
            default -> 0;
        };
    }

    public static int maxBearableWord(int rank) {
        if (rank >= 80) return 4;
        if (rank >= 60) return 3;
        if (rank >= 40) return 2;
        return rank >= 20 ? 1 : 0;
    }

    public static MutableComponent setName(int word) {
        return Component.translatable("progression.dragonking.armor." + word);
    }

    public static MutableComponent setName(int word, String customName) {
        return word > 0 && !customName.isEmpty()
            ? Component.translatable("progression.dragonking.armor.engraved." + word, customName)
            : setName(word);
    }

    public static String sanitizeWordName(String name) {
        StringBuilder clean = new StringBuilder();
        name.codePoints().filter(codePoint -> !Character.isISOControl(codePoint) && codePoint != 0xA7
            && Character.getType(codePoint) != Character.SURROGATE).forEach(clean::appendCodePoint);
        String trimmed = clean.toString().strip();
        int length = trimmed.codePointCount(0, trimmed.length());
        return length <= MAX_WORD_NAME_LENGTH ? trimmed
            : trimmed.substring(0, trimmed.offsetByCodePoints(0, MAX_WORD_NAME_LENGTH)).stripTrailing();
    }

    public static String customWordName(ItemStack stack) {
        var tag = stack.getTag();
        return stack.getItem() instanceof BattleArmorItem && tag != null
            ? sanitizeWordName(tag.getString(WORD_NAME_TAG)) : "";
    }

    public static void setCustomWordName(ItemStack stack, String name) {
        if (!(stack.getItem() instanceof BattleArmorItem)) return;
        String clean = sanitizeWordName(name);
        if (clean.isEmpty()) stack.removeTagKey(WORD_NAME_TAG);
        else stack.getOrCreateTag().putString(WORD_NAME_TAG, clean);
    }

    public static String equippedCustomWordName(Player player) {
        if (chestWord(player) == 0) return "";
        String chestName = customWordName(player.getItemBySlot(EquipmentSlot.CHEST));
        if (!chestName.isEmpty() || equippedSetWord(player) == 0) return chestName;
        for (EquipmentSlot slot : SLOTS) {
            String name = customWordName(player.getItemBySlot(slot));
            if (!name.isEmpty()) return name;
        }
        return "";
    }

    public static Component badge(int word) {
        return Component.translatable("progression.dragonking.armor.badge." + word, skillBonus(word));
    }

    public static ForgeTrait forgeTrait(ItemStack stack) {
        if (stack.isEmpty() || stack.getTag() == null) return ForgeTrait.NONE;
        if (!(stack.getItem() instanceof BattleArmorItem) && !stack.is(ModItems.HEAVEN_FORGED_DRAGON_GOLD)
            && !stack.is(ModItems.LIVING_SOUL_ALLOY)) {
            return ForgeTrait.NONE;
        }
        return ForgeTrait.byId(stack.getTag().getString(FORGE_TRAIT_TAG));
    }

    public static ForgeTrait rollRandomTrait(RandomSource random) {
        ForgeTrait[] pool = {ForgeTrait.SOUL_SHARPNESS, ForgeTrait.LIVING_GUARD, ForgeTrait.DRAGON_RESONANCE, ForgeTrait.THUNDER_SPIRIT};
        return pool[random.nextInt(pool.length)];
    }

    public static void setForgeTrait(ItemStack stack, ForgeTrait trait) {
        if (stack.isEmpty() || trait == null || trait == ForgeTrait.NONE) return;
        stack.getOrCreateTag().putString(FORGE_TRAIT_TAG, trait.id);
    }

    public static void ensureLivingTrait(ItemStack stack, int word, RandomSource random) {
        if (!(stack.getItem() instanceof BattleArmorItem) || word < 3) return;
        if (forgeTrait(stack) != ForgeTrait.NONE) return;
        if (word == 3 && random.nextFloat() >= 0.55f) return;
        stack.getOrCreateTag().putString(FORGE_TRAIT_TAG, rollRandomTrait(random).id);
    }

    public static int partialPieceCount(Player player) {
        int count = 0;
        for (EquipmentSlot slot : SLOTS) if (slotWord(player, slot) > 0) count++;
        return count;
    }

    private static int traitSum(Player player, java.util.function.ToIntFunction<ForgeTrait> stat) {
        if (player == null) return 0;
        int total = 0;
        for (EquipmentSlot slot : SLOTS) total += stat.applyAsInt(forgeTrait(player.getItemBySlot(slot)));
        return total;
    }

    public static int traitSkillBonus(Player player) { return traitSum(player, t -> t.skillPct); }

    public static int traitGuardBonus(Player player) { return traitSum(player, t -> t.guardPct); }

    public static int traitRegenBonus(Player player) { return traitSum(player, t -> t.regenPct); }

    public static int traitCooldownBonus(Player player) { return traitSum(player, t -> t.cdPct); }
}
