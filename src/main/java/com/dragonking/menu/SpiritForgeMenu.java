package com.dragonking.menu;

import com.dragonking.block.SpiritForgeBlockEntity;
import com.dragonking.block.SpiritForgeRecipeLogic;
import com.dragonking.item.BattleArmorItem;
import com.dragonking.item.ForgingHammerItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class SpiritForgeMenu extends AbstractContainerMenu {
    public static final int STRIKE = 0;
    public static final int DATA_COUNT = 7;
    public static final int METAL = 0, CATALYST = 1, HAMMER = 2, OUTPUT = 3, SLOT_COUNT = 4;

    private final Container forge;
    private final ContainerData data;

    public SpiritForgeMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SLOT_COUNT), new SimpleContainerData(DATA_COUNT));
    }

    public SpiritForgeMenu(int id, Inventory inventory, Container forge, ContainerData data) {
        super(ModMenus.SPIRIT_FORGE, id);
        checkContainerSize(forge, SLOT_COUNT);
        checkContainerDataCount(data, DATA_COUNT);
        this.forge = forge;
        this.data = data;
        forge.startOpen(inventory.player);

        addSlot(new ForgeSlot(forge, METAL, 20));
        addSlot(new ForgeSlot(forge, CATALYST, 65));
        addSlot(new ForgeSlot(forge, HAMMER, 110));
        addSlot(new ForgeSlot(forge, OUTPUT, 180));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + col + row * 9, 29 + col * 18, 126 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 29 + col * 18, 184));
        addDataSlots(data);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        return button == STRIKE && player instanceof ServerPlayer serverPlayer
            && !player.isSpectator() && stillValid(player) && forge instanceof SpiritForgeBlockEntity station
            && station.strike(serverPlayer);
    }

    @Override public boolean stillValid(Player player) { return forge.stillValid(player); }

    public void engrave(ServerPlayer player, String name) {
        if (player.isAlive() && !player.isSpectator() && stillValid(player)
            && forge instanceof SpiritForgeBlockEntity station && station.engrave(player, name)) {
            broadcastChanges();
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        forge.stopOpen(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int hotbar = SLOT_COUNT + 27;
        int end = hotbar + 9;
        if (index < SLOT_COUNT) {
            if (!moveItemStackTo(stack, SLOT_COUNT, end, index == OUTPUT)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, METAL, OUTPUT, false)) {
            if (!moveItemStackTo(stack, index < hotbar ? hotbar : SLOT_COUNT, index < hotbar ? end : hotbar, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    public int progress() { return data.get(0); }
    public int maxProgress() { return data.get(1); }
    public int cursor() { return data.get(2); }
    public int sweetStart() { return data.get(3); }
    public int sweetEnd() { return data.get(4); }
    public int word() { return data.get(5); }
    public int windCombo() { return data.get(6); }

    private static final class ForgeSlot extends Slot {
        private ForgeSlot(Container forge, int index, int x) { super(forge, index, x, 41); }
        @Override public boolean mayPlace(ItemStack stack) { return accepts(getContainerSlot(), stack); }
    }

    public static boolean accepts(int slot, ItemStack stack) {
        return switch (slot) {
            case METAL -> SpiritForgeRecipeLogic.isMetal(stack) || stack.getItem() instanceof BattleArmorItem;
            case CATALYST -> SpiritForgeRecipeLogic.isCatalyst(stack);
            case HAMMER -> stack.getItem() instanceof ForgingHammerItem;
            default -> false;
        };
    }
}
