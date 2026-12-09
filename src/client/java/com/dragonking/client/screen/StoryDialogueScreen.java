package com.dragonking.client.screen;

import com.dragonking.client.ClientSoulState;
import com.dragonking.entity.StoryNpcEntity;
import com.dragonking.story.TangWulinStoryManager.DialogueChoice;
import com.dragonking.story.TangWulinStoryManager.DialoguePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

public final class StoryDialogueScreen extends Screen {
    private static final int BACKDROP = 0xee10111a;
    private static final int BORDER = 0xff9e703b;
    private static final int BORDER_INNER = 0xff362d3f;

    private final DialoguePayload payload;
    private int cardLeft;
    private int cardTop;
    private int cardWidth;
    private int cardHeight;
    private long openedAtMs;
    private boolean revealAll;

    public StoryDialogueScreen(DialoguePayload payload) {
        super(Component.translatable(payload.speaker().nameKey()));
        this.payload = payload;
    }

    @Override
    protected void init() {
        openedAtMs = System.currentTimeMillis();
        cardWidth = Math.min(440, width - 36);
        cardHeight = Math.min(205, height - 30);
        cardLeft = (width - cardWidth) / 2;
        cardTop = Math.max(18, height - cardHeight - 24);

        List<DialogueChoice> choices = payload.choices();
        int count = choices.size();
        int btnY = cardTop + cardHeight - 28;
        int availW = cardWidth - 28;
        int gap = 6;
        int btnW = count > 1 ? (availW - gap * (count - 1)) / count : availW;
        for (int i = 0; i < count; i++) {
            DialogueChoice choice = choices.get(i);
            int bx = cardLeft + 14 + i * (btnW + gap);
            addRenderableWidget(Button.builder(choice.label(), button -> {
                ClientSoulState.sendStoryChoice(payload.npcEntityId(), choice.actionId());
                onClose();
            }).bounds(bx, btnY, btnW, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        int accent = 0xff000000 | payload.speaker().accentColor;
        graphics.fill(cardLeft, cardTop, cardLeft + cardWidth, cardTop + cardHeight, BACKDROP);
        graphics.renderOutline(cardLeft, cardTop, cardWidth, cardHeight, BORDER);
        graphics.renderOutline(cardLeft + 2, cardTop + 2, cardWidth - 4, cardHeight - 4, BORDER_INNER);
        graphics.fill(cardLeft + 1, cardTop + 1, cardLeft + cardWidth - 1, cardTop + 3, accent);

        int textLeft = cardLeft + 16;
        if (minecraft != null && minecraft.level != null && payload.npcEntityId() >= 0
            && minecraft.level.getEntity(payload.npcEntityId()) instanceof LivingEntity living) {
            int px = cardLeft + 46;
            int py = cardTop + 106;
            graphics.fill(cardLeft + 14, cardTop + 14, cardLeft + 78, cardTop + 114, 0xaa171928);
            graphics.renderOutline(cardLeft + 14, cardTop + 14, 64, 100, BORDER_INNER);
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, px, py, 34, px - mouseX, py - 45 - mouseY, living);
            textLeft = cardLeft + 90;
        }

        Component speakerName = Component.translatable(payload.speaker().nameKey());
        Component speakerTitle = Component.translatable(payload.speaker().titleKey());
        graphics.drawString(font, speakerName, textLeft, cardTop + 16, payload.speaker().accentColor, true);
        int nameW = font.width(speakerName);
        if (textLeft + nameW + 10 < cardLeft + cardWidth - 16) {
            graphics.drawString(font, speakerTitle, textLeft + nameW + 10, cardTop + 16, 0xffa8a4bf, false);
        }
        graphics.fill(textLeft, cardTop + 29, cardLeft + cardWidth - 16, cardTop + 30, 0x889e703b);

        int maxLineW = cardLeft + cardWidth - 16 - textLeft;
        int charBudget = revealAll ? Integer.MAX_VALUE : (int) Math.max(8, (System.currentTimeMillis() - openedAtMs) / 22L);
        List<FormattedCharSequence> wrapped = new ArrayList<>();
        for (Component line : payload.lines()) {
            String full = line.getString();
            if (charBudget <= 0) break;
            String shown = charBudget >= full.length() ? full : full.substring(0, charBudget);
            charBudget -= full.length();
            wrapped.addAll(font.split(Component.literal(shown), maxLineW));
        }
        int lineY = cardTop + 37;
        for (FormattedCharSequence line : wrapped) {
            if (lineY > cardTop + cardHeight - 40) break;
            graphics.drawString(font, line, textLeft, lineY, 0xffece8dc, false);
            lineY += 12;
        }

        super.render(graphics, mouseX, mouseY, partial);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!revealAll && mouseY < cardTop + cardHeight - 32) {
            revealAll = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 32 && !revealAll) {
            revealAll = true;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
