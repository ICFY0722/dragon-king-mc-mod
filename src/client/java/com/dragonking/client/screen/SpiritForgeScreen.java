package com.dragonking.client.screen;

import com.dragonking.block.SpiritForgeRecipeLogic;
import com.dragonking.client.ClientSoulState;
import com.dragonking.forge.BlacksmithRank;
import com.dragonking.item.BattleArmorHelper;
import com.dragonking.menu.SpiritForgeMenu;
import com.dragonking.network.ModNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public final class SpiritForgeScreen extends AbstractContainerScreen<SpiritForgeMenu> {
    private static final int ONYX = 0xff14131d;
    private static final int BRASS = 0xff785237;
    private static final int GOLD = 0xffffd282;
    private static final int PAPER = 0xffe0cdb5;
    private static final int GUIDE_WIDTH = 278;
    private static final int GUIDE_HEIGHT = 224;
    private static final String[] SLOT_GUIDES = {"metal", "catalyst", "hammer", "output"};
    private int cursor;
    private int previousCursor;
    private Button strike;
    private EditBox armorName;
    private Button engrave;
    private Button recipes;
    private boolean guideOpen;
    private boolean recipeClick;
    private int lastProgress;
    private int lastWindCombo;
    private Component feedbackText;
    private int feedbackColor;
    private int feedbackTicks;

    public SpiritForgeScreen(SpiritForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 218;
        imageHeight = 208;
    }

    @Override
    protected void init() {
        super.init();
        strike = addRenderableWidget(new ForgeButton(leftPos + 17, topPos + 90, 53, label("strike"),
            button -> {
                if (minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SpiritForgeMenu.STRIKE);
                }
            }));
        String previousName = armorName == null ? "" : armorName.getValue();
        armorName = new EditBox(font, leftPos + 78, topPos + 94, 78, 12, label("engrave.name"));
        armorName.setBordered(false);
        armorName.setTextColor(GOLD);
        armorName.setMaxLength(BattleArmorHelper.MAX_WORD_NAME_UTF16_LENGTH);
        armorName.setFilter(value -> value.codePointCount(0, value.length()) <= BattleArmorHelper.MAX_WORD_NAME_LENGTH);
        armorName.setHint(label("engrave.name"));
        armorName.setTooltip(Tooltip.create(label("engrave.hint")));
        armorName.setValue(previousName);
        addRenderableWidget(armorName);
        engrave = addRenderableWidget(new ForgeButton(leftPos + 164, topPos + 90, 37, label("engrave"),
            button -> sendEngraving()));
        recipes = addRenderableWidget(new ForgeButton(leftPos + imageWidth - 58, topPos + 5, 48, label("recipes"),
            button -> setGuideOpen(!guideOpen)));
        strike.setTooltip(Tooltip.create(label("strike.hint")));
        lastProgress = menu.progress();
        lastWindCombo = menu.windCombo();
        setGuideOpen(guideOpen);
        updateButtons();
    }

    private void setGuideOpen(boolean open) {
        guideOpen = open;
        strike.visible = engrave.visible = armorName.visible = !open;
        recipes.setMessage(label(open ? "recipes.back" : "recipes"));
        recipes.setX(open ? (width + GUIDE_WIDTH) / 2 - 58 : leftPos + imageWidth - 58);
        recipes.setY((open ? (height - GUIDE_HEIGHT) / 2 : topPos) + 5);
        if (open) {
            armorName.setFocused(false);
            setFocused(recipes);
            hoveredSlot = null;
        }
    }

    @Override
    protected void containerTick() {
        previousCursor = cursor;
        cursor = menu.cursor();
        if (feedbackTicks > 0) feedbackTicks--;
        int nextProgress = menu.progress();
        int nextCombo = menu.windCombo();
        if (nextCombo > lastWindCombo) {
            feedbackText = Component.translatable(nextCombo >= 6 ? "forge.dragonking.feedback_combo" : "forge.dragonking.feedback_sweet",
                nextCombo);
            feedbackColor = GOLD;
            feedbackTicks = 28;
        } else if (nextProgress > lastProgress && nextCombo == 0) {
            feedbackText = Component.translatable(lastWindCombo > 0 ? "forge.dragonking.feedback_break" : "forge.dragonking.feedback_hit");
            feedbackColor = lastWindCombo > 0 ? 0xffff9e82 : PAPER;
            feedbackTicks = 24;
        } else if (lastProgress > 0 && nextProgress == 0 && menu.getSlot(SpiritForgeMenu.OUTPUT).hasItem()) {
            feedbackText = Component.translatable("forge.dragonking.feedback_complete");
            feedbackColor = 0xff70e6a4;
            feedbackTicks = 36;
        }
        lastProgress = nextProgress;
        lastWindCombo = nextCombo;
        armorName.tick();
        updateButtons();
    }

    private void updateButtons() {
        strike.active = menu.maxProgress() > 0 && menu.getSlot(SpiritForgeMenu.HAMMER).hasItem();
        engrave.active = !BattleArmorHelper.sanitizeWordName(armorName.getValue()).isEmpty()
            && ClientPlayNetworking.canSend(ModNetworking.REQUEST);
    }

    private void sendEngraving() {
        String name = BattleArmorHelper.sanitizeWordName(armorName.getValue());
        if (name.isEmpty() || !ClientPlayNetworking.canSend(ModNetworking.REQUEST)) return;
        var request = PacketByteBufs.create();
        request.writeByte(ModNetworking.ENGRAVE_ARMOR);
        request.writeVarInt(menu.containerId);
        request.writeUtf(name, BattleArmorHelper.MAX_WORD_NAME_UTF16_LENGTH);
        ClientPlayNetworking.send(ModNetworking.REQUEST, request);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (guideOpen) {
            if (key == GLFW.GLFW_KEY_ESCAPE) setGuideOpen(false);
            else if (minecraft.options.keyInventory.matches(key, scanCode)) onClose();
            else recipes.keyPressed(key, scanCode, modifiers);
            return true;
        }
        if (armorName.canConsumeInput() && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) sendEngraving();
            else armorName.keyPressed(key, scanCode, modifiers);
            return true;
        }
        if (key == GLFW.GLFW_KEY_SPACE && strike.active && minecraft != null && minecraft.gameMode != null) {
            strike.playDownSound(minecraft.getSoundManager());
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SpiritForgeMenu.STRIKE);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (recipes.mouseClicked(x, y, button)) {
            recipeClick = true;
            setFocused(recipes);
            return true;
        }
        return guideOpen || super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && recipeClick) {
            recipeClick = false;
            return true;
        }
        return guideOpen || super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return guideOpen || recipeClick || super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        if (guideOpen) {
            renderRecipeGuide(graphics, mouseX, mouseY, partialTick);
            return;
        }
        updateButtons();
        super.render(graphics, mouseX, mouseY, partialTick);
        if (feedbackTicks > 0 && feedbackText != null) {
            int pillW = font.width(feedbackText) + 14;
            int px = leftPos + (imageWidth - pillW) / 2;
            int py = Math.max(4, topPos - 16);
            graphics.fill(px, py, px + pillW, py + 13, 0xee161422);
            graphics.renderOutline(px, py, pillW, 13, feedbackColor);
            graphics.drawCenteredString(font, feedbackText, leftPos + imageWidth / 2, py + 2, feedbackColor);
        }
        renderTooltip(graphics, mouseX, mouseY);
        if (hoveredSlot != null && hoveredSlot.index < SpiritForgeMenu.SLOT_COUNT && !hoveredSlot.hasItem()
            && menu.getCarried().isEmpty()) {
            graphics.renderTooltip(font, label("guide." + SLOT_GUIDES[hoveredSlot.index]), mouseX, mouseY);
        } else if (isHovering(17, 65, 184, 12, mouseX, mouseY)) {
            graphics.renderTooltip(font, label("sweet_zone"), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        renderFrame(graphics, x, y, imageWidth, imageHeight);
        graphics.hLine(x + 8, x + imageWidth - 9, y + 109, BRASS);
        graphics.fill(x + 74, y + 90, x + 160, y + 106, 0xff0a0912);
        graphics.renderOutline(x + 74, y + 90, 86, 16, armorName.isFocused() ? GOLD : BRASS);
        int[] slots = {20, 65, 110, 180};
        for (int i = 0; i < slots.length; i++) {
            socket(graphics, x + slots[i], y + 41, i == SpiritForgeMenu.OUTPUT ? 0xffb58344 : BRASS);
        }
        for (int col = 0; col < 9; col++) {
            for (int row = 0; row < 3; row++) socket(graphics, x + 29 + col * 18, y + 126 + row * 18, 0xff514342);
            socket(graphics, x + 29 + col * 18, y + 184, 0xff71563c);
        }

        int rail = x + 19;
        int span = 180;
        graphics.fill(rail - 2, y + 65, rail + span + 3, y + 77, 0xff6e523b);
        graphics.fill(rail, y + 67, rail + span + 1, y + 75, 0xff211c27);
        int start = rail + span * menu.sweetStart() / 100;
        int end = rail + span * menu.sweetEnd() / 100;
        graphics.fillGradient(start, y + 67, end + 1, y + 75, 0xffe3ac55, 0xff755136);
        if (menu.maxProgress() > 0) {
            int point = rail + Math.round(span * Mth.lerp(partialTick, previousCursor, cursor) / 100f);
            graphics.fillGradient(point - 1, y + 65, point + 2, y + 77, 0xfff6f3ff, 0xff749fb4);
            graphics.fill(point, y + 65, point + 1, y + 77, 0xfff5fdff);
        }

        int max = menu.maxProgress();
        int progress = menu.progress();
        if (max > 0) {
            for (int n = 0; n < max; n++) {
                int left = rail + n * (span + 2) / max;
                int right = rail + (n + 1) * (span + 2) / max - 2;
                graphics.fill(left, y + 79, right, y + 82, n < progress ? GOLD : 0xff493437);
            }
        }
    }

    private static void renderFrame(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x + 3, y + 4, x + width + 3, y + height + 4, 0xcc050409);
        graphics.fill(x, y, x + width, y + height, ONYX);
        graphics.renderOutline(x, y, width, height, BRASS);
        graphics.renderOutline(x + 2, y + 2, width - 4, height - 4, 0xff3e302e);
        graphics.fillGradient(x + 3, y + 3, x + width - 3, y + 22, 0xff322534, 0xff1c1824);
        graphics.hLine(x + 8, x + width - 9, y + 22, BRASS);
    }

    private void renderRecipeGuide(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int left = (width - GUIDE_WIDTH) / 2;
        int top = (height - GUIDE_HEIGHT) / 2;
        renderFrame(graphics, left, top, GUIDE_WIDTH, GUIDE_HEIGHT);
        int x = left + 12;
        graphics.drawString(font, label("recipes.title"), x, top + 9, GOLD);
        Component rank = Component.translatable(ClientSoulState.resources().blacksmithRank().key());
        graphics.drawString(font, rank, x, top + 28, GOLD);

        int y = top + 42;
        for (int word = 1; word <= 4; word++) {
            Component requiredRank = Component.translatable(BlacksmithRank.byLevel(SpiritForgeRecipeLogic.requiredRankForWord(word)).key());
            var heading = Component.translatable("forge.dragonking.recipes.rank", BattleArmorHelper.setName(word), requiredRank);
            if (word == 4) heading.append(label("recipes.tribulation"));
            for (var line : font.split(heading, GUIDE_WIDTH - 24)) {
                graphics.drawString(font, line, x, y, GOLD);
                y += 10;
            }
            for (var line : font.split(label("recipes." + word), GUIDE_WIDTH - 24)) {
                graphics.drawString(font, line, x, y, PAPER);
                y += 9;
            }
            y += 4;
        }
        recipes.render(graphics, mouseX, mouseY, partialTick);
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty()) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 232);
            graphics.renderItem(carried, mouseX - 8, mouseY - 8);
            graphics.renderItemDecorations(font, carried, mouseX - 8, mouseY - 8);
            graphics.pose().popPose();
        }
    }

    private static void socket(GuiGraphics graphics, int x, int y, int frame) {
        graphics.fill(x - 1, y - 1, x + 17, y + 17, frame);
        graphics.fillGradient(x, y, x + 16, y + 16, 0xff0a0912, 0xff211c28);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 10, 9, GOLD);
        int word = menu.word();
        Component tier = label("tier." + word);
        int tierWidth = font.width(tier);
        graphics.drawString(font, tier, imageWidth - tierWidth - 10, 115, word == 0 ? PAPER : GOLD);
        int[] centers = {28, 73, 118, 188};
        for (int i = 0; i < centers.length; i++) {
            graphics.drawCenteredString(font, label("slot." + SLOT_GUIDES[i]), centers[i], 29, PAPER);
        }
        graphics.drawCenteredString(font, "→", 153, 46, GOLD);
        if (word > 0) {
            Component strikes = menu.windCombo() >= 2
                ? Component.translatable("forge.dragonking.wind_strikes", menu.progress(), menu.maxProgress(), menu.windCombo())
                : Component.translatable("forge.dragonking.strikes", menu.progress(), menu.maxProgress());
            graphics.drawString(font, strikes, 19, 57, menu.windCombo() >= 6 ? GOLD : PAPER);
            Component xp = Component.translatable("forge.dragonking.xp", SpiritForgeRecipeLogic.xpForWord(word));
            graphics.drawString(font, xp, 199 - font.width(xp), 57, GOLD);
        }
        graphics.drawString(font, playerInventoryTitle, 29, 115, PAPER);
        BlacksmithRank rank = ClientSoulState.resources().blacksmithRank();
        Component rankHint = Component.translatable("screen.dragonking.forge_bonus_hint",
            rank.sweetBonus(), rank.bonusIngotPercent(), rank.soulCostReduction());
        SoulCombatHudOverlay.drawFittedLabel(graphics, Component.translatable(rank.key()).append(" · ").append(rankHint),
            10, imageHeight + 4, imageWidth - 20, GOLD, false);
    }

    private static Component label(String key) { return Component.translatable("forge.dragonking." + key); }

    private static final class ForgeButton extends Button {
        ForgeButton(int x, int y, int width, Component message, OnPress press) {
            super(x, y, width, 16, message, press, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY();
            boolean emphasized = active && isHoveredOrFocused();
            graphics.fillGradient(x, y, x + width, y + height, emphasized ? 0xff805535 : 0xff3d2b2e,
                emphasized ? 0xff53352c : 0xff221b25);
            graphics.renderOutline(x, y, width, height, emphasized ? GOLD : BRASS);
            renderScrollingString(graphics, Minecraft.getInstance().font, 4, active ? GOLD : 0xffbda796);
        }
    }
}
