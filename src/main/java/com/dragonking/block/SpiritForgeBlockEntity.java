package com.dragonking.block;

import com.dragonking.ModSounds;
import com.dragonking.combat.PlayerSoulState;
import com.dragonking.combat.SoulStateManager;
import com.dragonking.combat.SpiritRealm;
import com.dragonking.forge.BlacksmithRank;
import com.dragonking.item.BattleArmorHelper;
import com.dragonking.item.BattleArmorItem;
import com.dragonking.item.ForgingHammerItem;
import com.dragonking.menu.SpiritForgeMenu;
import com.dragonking.network.ModNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import static com.dragonking.menu.SpiritForgeMenu.CATALYST;
import static com.dragonking.menu.SpiritForgeMenu.HAMMER;
import static com.dragonking.menu.SpiritForgeMenu.METAL;
import static com.dragonking.menu.SpiritForgeMenu.OUTPUT;

public final class SpiritForgeBlockEntity extends BlockEntity implements Container, MenuProvider {
    private static final int CURSOR_PERIOD = 64;
    private final NonNullList<ItemStack> items = NonNullList.withSize(SpiritForgeMenu.SLOT_COUNT, ItemStack.EMPTY);
    private SpiritForgeRecipeLogic.Recipe recipe;
    private int progress;
    private int windCombo;
    private boolean resonant;
    private int viewers;
    private int cursorTicks;
    private int cursor;
    private long nextStrike;

    public SpiritForgeBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.SPIRIT_FORGE, pos, state); }

    public static void tick(Level level, BlockPos pos, BlockState state, SpiritForgeBlockEntity forge) {
        if (forge.viewers == 0) return;
        forge.cursor = Math.round(50 - 50 * Mth.cos(forge.cursorTicks++ * Mth.TWO_PI / CURSOR_PERIOD));
        forge.cursorTicks %= CURSOR_PERIOD;
    }

    private int sweetRadius(PlayerSoulState soul, BlacksmithRank rank) {
        int base = getItem(HAMMER).getItem() instanceof ForgingHammerItem hammer && hammer.forgePower() > 1 ? 14 : 10;
        return base + rank.sweetBonus() + SpiritRealm.ofPower(soul.spiritPower()).forgeSweetBonus();
    }

    public boolean strike(ServerPlayer player) {
        if (!player.isAlive() || !stillValid(player) || level.getGameTime() < nextStrike) return false;
        updateRecipe();
        ItemStack hammerStack = getItem(HAMMER);
        if (recipe == null || !(hammerStack.getItem() instanceof ForgingHammerItem hammer)) return false;

        var soul = SoulStateManager.state(player);
        BlacksmithRank rank = soul.blacksmithRank();
        int playerRankLevel = rank.ordinal() + 1;
        if (playerRankLevel < recipe.requiredRank()) {
            player.displayClientMessage(Component.translatable("forge.dragonking.rank_required",
                Component.translatable(BlacksmithRank.byLevel(recipe.requiredRank()).key()),
                Component.translatable(rank.key())), true);
            return false;
        }
        boolean heavenTribulation = recipe.word() == 4;
        if (heavenTribulation && !soul.trainingMode() && !player.isCreative()
            && (soul.rank() < 90 || soul.spiritPower() < SpiritRealm.LING_YU.minPower())) {
            player.displayClientMessage(Component.translatable("forge.dragonking.heaven_realm_required"), true);
            return false;
        }
        boolean sweet = Math.abs(cursor - 50) <= sweetRadius(soul, rank);
        int nextCombo = sweet ? Math.min(81, windCombo + 1) : 0;
        int comboBoost = nextCombo >= 6 ? 2 : (nextCombo >= 3 ? 1 : 0);
        int next = progress + hammer.forgePower() * (sweet ? 2 : 1) + comboBoost;
        boolean finishing = next >= recipe.strikes();
        boolean bonusEligible = resonant || sweet;
        ItemStack output = getItem(OUTPUT);
        boolean grantsTrait = recipe.word() == 4 || recipe.result() == com.dragonking.item.ModItems.LIVING_SOUL_ALLOY;
        boolean lifeGoldMatch = recipe.catalyst() == com.dragonking.item.ModItems.LIFE_GOLD
            && BattleArmorHelper.forgeTrait(output) == BattleArmorHelper.ForgeTrait.LIVING_GUARD;
        if (!output.isEmpty() && (!output.is(recipe.result())
            || (grantsTrait && !lifeGoldMatch)
            || output.getCount() > output.getMaxStackSize() - (finishing && bonusEligible ? 2 : 1))) {
            player.displayClientMessage(Component.translatable("forge.dragonking.output_blocked"), true);
            return false;
        }
        if (!SoulStateManager.spendForgePower(player)) {
            player.displayClientMessage(Component.translatable("forge.dragonking.low_power", 8 - rank.soulCostReduction()), true);
            return false;
        }

        windCombo = nextCombo;
        nextStrike = level.getGameTime() + 4;
        float pitch = .75f + .64f * Math.min(next, recipe.strikes()) / recipe.strikes();
        player.serverLevel().sendParticles(sweet ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CRIT,
            worldPosition.getX() + .5, worldPosition.getY() + .9, worldPosition.getZ() + .5,
            sweet ? 20 : 9, .33, .12, .28, .075);

        if (sweet && windCombo > 0 && windCombo % 6 == 0) {
            player.serverLevel().sendParticles(ParticleTypes.END_ROD,
                worldPosition.getX() + .5, worldPosition.getY() + 1.0, worldPosition.getZ() + .5,
                18, .4, .25, .4, .06);
            SoulStateManager.awardForgeComboXp(player, 20);
            player.displayClientMessage(Component.translatable("forge.dragonking.wind_hammer_combo", windCombo), true);
        }
        hammerStack.hurtAndBreak(1, player, ignored -> {});
        if (finishing) {
            if (heavenTribulation && !surviveTribulation(player, playerRankLevel, soul.trainingMode())) {
                setChanged();
                player.displayClientMessage(Component.translatable("forge.dragonking.tribulation_failed"), false);
                return false;
            }
            boolean usedLifeGold = recipe.catalyst() == com.dragonking.item.ModItems.LIFE_GOLD;
            int bonusPercent = (hammer.forgePower() > 1 ? 25 : 15) + rank.bonusIngotPercent() + Math.min(20, windCombo * 2) + (usedLifeGold ? 20 : 0);
            int amount = bonusEligible && level.random.nextFloat() < bonusPercent / 100f ? 2 : 1;
            getItem(METAL).shrink(1);
            getItem(CATALYST).shrink(recipe.catalystCount());
            ItemStack produced = new ItemStack(recipe.result(), amount);
            BattleArmorHelper.ForgeTrait awakened = BattleArmorHelper.ForgeTrait.NONE;
            if (heavenTribulation || produced.is(com.dragonking.item.ModItems.LIVING_SOUL_ALLOY)) {
                awakened = usedLifeGold ? BattleArmorHelper.ForgeTrait.LIVING_GUARD : BattleArmorHelper.rollRandomTrait(level.random);
                BattleArmorHelper.setForgeTrait(produced, awakened);
                if (heavenTribulation) soul.setLastForgedTrait(awakened);
            }
            if (usedLifeGold) {
                player.heal(8.0f);
                player.displayClientMessage(Component.translatable("forge.dragonking.life_gold_awakened"), false);
            }
            if (output.isEmpty()) items.set(OUTPUT, produced);
            else if (ItemStack.isSameItemSameTags(output, produced)) output.grow(amount);
            else if (!player.getInventory().add(produced)) player.drop(produced, false);
            int xp = recipe.xp() + (heavenTribulation ? 80 : 0) + Math.min(40, windCombo * 3);
            progress = 0;
            windCombo = 0;
            resonant = false;
            SoulStateManager.completeForge(player, xp, recipe.word());
            if (heavenTribulation) {
                player.displayClientMessage(Component.translatable("forge.dragonking.heaven_named",
                    Component.translatable(awakened.key())), false);
            }
        } else {
            progress = next;
            resonant = bonusEligible;
        }
        BlacksmithRank earned = soul.blacksmithRank();
        boolean promoted = earned != rank;
        if (promoted) player.displayClientMessage(Component.translatable("forge.dragonking.blacksmith.promoted",
            Component.translatable(earned.key())), true);
        level.playSound(null, worldPosition, sweet || promoted ? ModSounds.SPIRIT_FORGE_SWEET : ModSounds.SPIRIT_FORGE_STRIKE,
            SoundSource.BLOCKS, sweet || promoted ? .86f : .72f, promoted ? 1.45f : pitch);
        setChanged();
        return true;
    }

    private boolean surviveTribulation(ServerPlayer player, int rank, boolean training) {
        var serverLevel = player.serverLevel();
        Vec3 center = Vec3.atBottomCenterOf(worldPosition.above());
        var bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
        if (bolt != null) {
            bolt.moveTo(center.x, center.y, center.z);
            bolt.setVisualOnly(true);
            serverLevel.addFreshEntity(bolt);
        }
        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 36, .55, .5, .55, .18);
        serverLevel.sendParticles(new DustParticleOptions(new Vector3f(1f, .72f, .24f), 1.2f),
            center.x, center.y, center.z, 24, .55, .5, .55, 0);
        serverLevel.sendParticles(new DustParticleOptions(new Vector3f(.66f, .35f, 1f), 1.2f),
            center.x, center.y, center.z, 24, .55, .5, .55, 0);
        serverLevel.playSound(null, worldPosition, ModSounds.THUNDER_DOMAIN, SoundSource.BLOCKS, .9f, 1.1f);
        serverLevel.playSound(null, worldPosition, ModSounds.GOLDEN_DRAGON_ROAR, SoundSource.BLOCKS, .75f, 1f);
        if (!player.isCreative() && !training) {
            float tribulation = rank >= 8 ? 3.5f : 5.5f;
            player.hurt(player.damageSources().lightningBolt(), tribulation);
        }
        return player.isAlive();
    }

    public boolean engrave(ServerPlayer player, String name) {
        boolean found = false;
        for (ItemStack stack : player.getArmorSlots()) found |= engraveStack(stack, name);
        var soul = SoulStateManager.state(player);
        boolean vaultArmor = false;
        for (EquipmentSlot slot : EquipmentSlot.values()) vaultArmor |= engraveStack(soul.vaultArmor(slot), name);
        boolean forgeArmor = engraveStack(getItem(METAL), name) | engraveStack(getItem(OUTPUT), name);
        if (!found && !forgeArmor && !vaultArmor) {
            player.displayClientMessage(Component.translatable("forge.dragonking.engrave.no_armor"), true);
            return false;
        }
        if (forgeArmor) setChanged();
        if (found) player.getInventory().setChanged();
        player.serverLevel().playSound(null, worldPosition, ModSounds.SPIRIT_FORGE_SWEET, SoundSource.BLOCKS, .8f, 1.15f);
        ModNetworking.sendState(player);
        player.displayClientMessage(Component.translatable("forge.dragonking.engrave.success", name), true);
        return true;
    }

    private static boolean engraveStack(ItemStack stack, String name) {
        if (stack.getItem() instanceof BattleArmorItem) {
            BattleArmorHelper.setCustomWordName(stack, name);
            return true;
        }
        if (stack.is(com.dragonking.item.ModItems.HEAVEN_FORGED_DRAGON_GOLD)
            || stack.is(com.dragonking.item.ModItems.LIVING_SOUL_ALLOY)) {
            String clean = BattleArmorHelper.sanitizeWordName(name);
            if (!clean.isEmpty()) stack.setHoverName(Component.literal(clean));
            return !clean.isEmpty();
        }
        return false;
    }

    private void updateRecipe() {
        var next = SpiritForgeRecipeLogic.find(getItem(METAL), getItem(CATALYST));
        if (recipe != next) {
            recipe = next;
            progress = 0;
            windCombo = 0;
            resonant = false;
        }
    }

    @Override
    public void setChanged() {
        updateRecipe();
        super.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("ForgeProgress", progress);
        tag.putInt("WindCombo", windCombo);
        tag.putBoolean("ForgeResonance", resonant);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
        updateRecipe();
        if (recipe != null) {
            progress = Mth.clamp(tag.getInt("ForgeProgress"), 0, recipe.strikes() - 1);
            windCombo = Mth.clamp(tag.getInt("WindCombo"), 0, 81);
            resonant = progress > 0 && tag.getBoolean("ForgeResonance");
        }
    }

    @Override public Component getDisplayName() { return Component.translatable("block.dragonking.spirit_forge"); }

    @Override
    public SpiritForgeMenu createMenu(int id, Inventory inventory, Player player) {
        PlayerSoulState soul = player instanceof ServerPlayer serverPlayer ? SoulStateManager.state(serverPlayer) : new PlayerSoulState();
        ContainerData data = new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> progress;
                    case 1 -> recipe == null ? 0 : recipe.strikes();
                    case 2 -> cursor;
                    case 3 -> 50 - sweetRadius(soul, soul.blacksmithRank());
                    case 4 -> 50 + sweetRadius(soul, soul.blacksmithRank());
                    case 5 -> recipe == null ? 0 : recipe.word();
                    case 6 -> windCombo;
                    default -> 0;
                };
            }

            @Override public void set(int index, int value) {}
            @Override public int getCount() { return SpiritForgeMenu.DATA_COUNT; }
        };
        return new SpiritForgeMenu(id, inventory, this, data);
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, count);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack removed = ContainerHelper.takeItem(items, slot);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return SpiritForgeMenu.accepts(slot, stack); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void startOpen(Player player) { if (viewers++ == 0) cursor = cursorTicks = 0; }
    @Override public void stopOpen(Player player) { viewers = Math.max(0, viewers - 1); }
    @Override public void clearContent() { items.clear(); setChanged(); }
}
