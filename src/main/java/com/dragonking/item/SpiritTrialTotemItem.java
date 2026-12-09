package com.dragonking.item;

import com.dragonking.combat.AscensionPlatformManager;
import com.dragonking.entity.ModEntities;
import com.dragonking.entity.beast.SpiritBeastEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Arrays;
import java.util.Comparator;

public final class SpiritTrialTotemItem extends Item {
    private static final String TIER_TAG = "TrialTier";
    private static final Trial[] TRIALS = Trial.values();

    public SpiritTrialTotemItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createWithTier(int tier) {
        ItemStack stack = new ItemStack(ModItems.SPIRIT_TRIAL_TOTEM);
        stack.getOrCreateTag().putInt(TIER_TAG, Mth.clamp(tier - 1, 0, TRIALS.length - 1));
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.success(stack);
        Trial trial = trial(stack);
        if (player.isShiftKeyDown()) {
            Trial next = TRIALS[(trial.ordinal() + 1) % TRIALS.length];
            stack.getOrCreateTag().putInt(TIER_TAG, next.ordinal());
            player.displayClientMessage(Component.translatable("trial.dragonking.selected", next.label()), true);
            return InteractionResultHolder.consume(stack);
        }
        if (!AscensionPlatformManager.start(serverPlayer, trial.ordinal())) {
            return InteractionResultHolder.fail(stack);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        player.getCooldowns().addCooldown(this, 20);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(trial(stack).label().withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("trial.dragonking.tooltip.cycle").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("trial.dragonking.tooltip.summon").withStyle(ChatFormatting.GRAY));
    }

    private static Trial trial(ItemStack stack) {
        var tag = stack.getTag();
        return TRIALS[tag == null ? 0 : Mth.clamp(tag.getInt(TIER_TAG), 0, TRIALS.length - 1)];
    }

    public record Encounter(EntityType<? extends SpiritBeastEntity> species, int minYears, int maxYears) {
        Encounter(EntityType<? extends SpiritBeastEntity> species, int years) {
            this(species, years, years);
        }

        public int rollYears(ServerLevel level) {
            return minYears == maxYears ? minYears : level.random.nextIntBetweenInclusive(minYears, maxYears);
        }
    }

    public enum Trial {
        DECADE("decade", new Encounter(ModEntities.NETHER_WOLF, 30), new Encounter(ModEntities.BLOOD_BAT, 80)),
        CENTURY("century", new Encounter(ModEntities.NETHER_WOLF, 420), new Encounter(ModEntities.MANDALA_SERPENT, 650),
            new Encounter(ModEntities.MAN_FACED_SPIDER, 520), new Encounter(ModEntities.EMERALD_FALCON, 360)),
        MILLENNIUM("millennium", new Encounter(ModEntities.FROST_RHINO, 3500),
            new Encounter(ModEntities.MANDALA_SERPENT, 3800), new Encounter(ModEntities.DARK_GOLD_BEAR, 5200),
            new Encounter(ModEntities.EMERALD_FALCON, 2_400), new Encounter(ModEntities.ICE_JADE_SCORPION, 6_000),
            new Encounter(ModEntities.EARTH_KING_SCORPION, 4_500), new Encounter(ModEntities.VERDANT_KIRIN, 7_000)),
        TEN_MILLENNIA("ten_millennia", new Encounter(ModEntities.THUNDER_VINE, 25_000),
            new Encounter(ModEntities.DARK_GOLD_BEAR, 35_000), new Encounter(ModEntities.DEMON_WHITE_SHARK, 48_000),
            new Encounter(ModEntities.EARTH_KING_SCORPION, 28_000), new Encounter(ModEntities.VERDANT_KIRIN, 42_000),
            new Encounter(ModEntities.TITAN_APE, 56_000), new Encounter(ModEntities.AZURE_BULL_PYTHON, 72_000)),
        FIERCE_BEAST("fierce_beast", new Encounter(ModEntities.CRIMSON_WYRM, 120_000),
            new Encounter(ModEntities.CRIMSON_WYRM, 215_000), new Encounter(ModEntities.ICE_JADE_SCORPION, 100_000),
            new Encounter(ModEntities.TITAN_APE, 175_000), new Encounter(ModEntities.AZURE_BULL_PYTHON, 245_000),
            new Encounter(ModEntities.SHADOW_EVIL_TIGER, 220_000, 350_000)),
        RIOT_PLATFORM("riot_platform", new Encounter(ModEntities.THUNDER_VINE, 60_000),
            new Encounter(ModEntities.DARK_GOLD_BEAR, 95_000), new Encounter(ModEntities.CRIMSON_WYRM, 160_000),
            new Encounter(ModEntities.TITAN_APE, 220_000), new Encounter(ModEntities.SHADOW_EVIL_TIGER, 300_000, 480_000));

        private final String id;
        private final List<Encounter> encounters;

        Trial(String id, Encounter... encounters) {
            this.id = id;
            this.encounters = Arrays.stream(encounters).sorted(Comparator.comparingInt(Encounter::maxYears)).toList();
        }

        public List<Encounter> encounters() { return encounters; }

        public MutableComponent label() {
            return Component.translatable("trial.dragonking.tier." + id);
        }
    }
}
