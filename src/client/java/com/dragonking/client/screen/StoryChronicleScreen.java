package com.dragonking.client.screen;

import com.dragonking.client.ClientSoulState;
import com.dragonking.client.DragonKingClientMod;
import com.dragonking.network.ModNetworking.StorySync;
import com.dragonking.story.StoryChapter;
import com.dragonking.world.DouluoGeography.Landmark;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

public final class StoryChronicleScreen extends Screen {
    private static final int BACK = 0xee0e1018;
    private static final int GOLD = 0xffffcd79;
    private static final int BRASS = 0xff9e703b;
    private static final int VISIBLE_CHAPTERS = 5;

    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int chapterScroll;
    private int selectedChapter = -1;
    private boolean guideTab;
    private int guideScroll;
    private Landmark hoveredMapLandmark;
    private long confirmFreshUntilMs;
    private final List<ButtonLandmark> landmarkButtons = new ArrayList<>();

    private record ButtonLandmark(Button button, Landmark landmark) {}

    public StoryChronicleScreen() {
        super(Component.translatable("screen.dragonking.chronicle.title"));
    }

    @Override
    protected void init() {
        panelW = Math.min(476, width - 16);
        panelH = Math.min(288, height - 16);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        StorySync story = ClientSoulState.story();
        if (selectedChapter < 1) {
            selectedChapter = story.active() ? story.chapter().number : 1;
            chapterScroll = Mth.clamp(selectedChapter - 2, 0, Math.max(0, StoryChapter.values().length - VISIBLE_CHAPTERS));
        }
        layoutWidgets();
    }

    private void layoutWidgets() {
        clearWidgets();
        landmarkButtons.clear();
        StorySync story = ClientSoulState.story();
        int leftColW = panelW / 2 - 14;
        int rightX = left + panelW / 2 + 6;
        int rightColW = panelW / 2 - 18;

        boolean confirmingFresh = System.currentTimeMillis() < confirmFreshUntilMs;
        Component freshLabel = confirmingFresh
            ? Component.translatable("screen.dragonking.chronicle.confirm_fresh").withStyle(ChatFormatting.RED)
            : Component.translatable("screen.dragonking.chronicle.start_fresh");
        addRenderableWidget(Button.builder(freshLabel, b -> {
            long now = System.currentTimeMillis();
            if (now < confirmFreshUntilMs) {
                confirmFreshUntilMs = 0L;
                ClientSoulState.startStory(true);
                onClose();
            } else {
                confirmFreshUntilMs = now + 5000L;
                layoutWidgets();
            }
        }).bounds(left + 12, top + 60, leftColW, 16).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.dragonking.chronicle.start_keep"), b -> {
            ClientSoulState.startStory(false);
            onClose();
        }).bounds(left + 12, top + 78, leftColW, 16).build());

        int tabW = (leftColW - 4) / 2;
        Button chaptersBtn = Button.builder(Component.translatable("screen.dragonking.chronicle.tab_chapters"), b -> {
            guideTab = false;
            layoutWidgets();
        }).bounds(left + 12, top + 98, tabW, 15).build();
        chaptersBtn.active = guideTab;
        addRenderableWidget(chaptersBtn);

        Button guideBtn = Button.builder(Component.translatable("screen.dragonking.chronicle.tab_guide"), b -> {
            guideTab = true;
            guideScroll = 0;
            layoutWidgets();
        }).bounds(left + 16 + tabW, top + 98, leftColW - 4 - tabW, 15).build();
        guideBtn.active = !guideTab;
        addRenderableWidget(guideBtn);

        if (!guideTab) {
            addRenderableWidget(Button.builder(Component.literal("▲"), b -> {
                chapterScroll = Math.max(0, chapterScroll - 2);
                layoutWidgets();
            }).bounds(left + 12 + leftColW - 42, top + 116, 19, 13).build());

            addRenderableWidget(Button.builder(Component.literal("▼"), b -> {
                chapterScroll = Math.min(Math.max(0, StoryChapter.values().length - VISIBLE_CHAPTERS), chapterScroll + 2);
                layoutWidgets();
            }).bounds(left + 12 + leftColW - 20, top + 116, 19, 13).build());
        } else {
            addRenderableWidget(Button.builder(Component.literal("▲"), b -> {
                guideScroll = Math.max(0, guideScroll - 1);
                layoutWidgets();
            }).bounds(left + 12 + leftColW - 42, top + 116, 19, 13).build());

            addRenderableWidget(Button.builder(Component.literal("▼"), b -> {
                guideScroll = Math.min(2, guideScroll + 1);
                layoutWidgets();
            }).bounds(left + 12 + leftColW - 20, top + 116, 19, 13).build());
        }

        Landmark[] lms = Landmark.values();
        int mapBottom = top + 114;
        int btnW = (rightColW - 4) / 2;
        boolean creative = minecraft != null && minecraft.player != null && minecraft.player.isCreative();
        for (int i = 0; i < lms.length; i++) {
            Landmark lm = lms[i];
            int col = i % 2;
            int row = i / 2;
            int bx = rightX + col * (btnW + 4);
            int by = mapBottom + row * 16;
            boolean unlocked = creative || story.isLandmarkUnlocked(lm) || ClientSoulState.resources().training();
            Button btn = Button.builder(Component.translatable(lm.translationKey()), b -> {
                ClientSoulState.travelToLandmark(lm);
                onClose();
            }).bounds(bx, by, btnW, 14).build();
            btn.active = unlocked;
            addRenderableWidget(btn);
            landmarkButtons.add(new ButtonLandmark(btn, lm));
        }

        addRenderableWidget(Button.builder(Component.literal("×"), b -> onClose())
            .bounds(left + panelW - 22, top + 6, 16, 16).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        graphics.fill(left, top, left + panelW, top + panelH, BACK);
        graphics.renderOutline(left, top, panelW, panelH, BRASS);
        graphics.drawString(font, title, left + 12, top + 9, GOLD, true);

        StorySync story = ClientSoulState.story();
        StoryChapter current = story.chapter();
        int leftColW = panelW / 2 - 14;
        int rightX = left + panelW / 2 + 6;
        int rightColW = panelW / 2 - 18;

        graphics.fill(left + 12, top + 24, left + 12 + leftColW, top + 57, 0xdd181a2a);
        graphics.renderOutline(left + 12, top + 24, leftColW, 33, 0xff3b3752);
        Component ageHeader = story.active()
            ? Component.translatable("screen.dragonking.chronicle.age_chapter", current.ageYears, current.number,
                Component.translatable(current.titleKey()))
            : Component.translatable("screen.dragonking.chronicle.not_started");
        SoulCombatHudOverlay.drawFittedLabel(graphics, ageHeader, left + 17, top + 28, leftColW - 10, GOLD, false);
        SoulCombatHudOverlay.drawFittedLabel(graphics, SoulCombatHudOverlay.formatStoryObjective(story),
            left + 17, top + 41, leftColW - 10, 0xff9ee8cb, false);

        if (!guideTab) {
            renderChapterList(graphics, story, current, leftColW, mouseX, mouseY);
        } else {
            renderGuideCards(graphics, leftColW);
        }

        if (story.militaryRank() > 0) {
            int badgeX = left + 18 + font.width(title);
            SoulCombatHudOverlay.drawFittedLabel(graphics, Component.translatable("story.dragonking.military.hud",
                Component.translatable("story.dragonking.military." + story.militaryRank()), story.militaryMerit()),
                badgeX, top + 9, Math.max(40, left + 12 + leftColW - badgeX), 0xffff9e82, false);
        }

        int mapX = rightX;
        int mapY = top + 24;
        int mapW = rightColW;
        int mapH = 86;
        Landmark targetLandmark = story.active()
            ? story.targetNpc().landmarkForChapter(current.number)
            : Landmark.AOLAI_CITY;
        hoveredMapLandmark = drawContinentMap(graphics, story, targetLandmark, mapX, mapY, mapW, mapH, mouseX, mouseY);

        super.render(graphics, mouseX, mouseY, partial);

        Landmark tooltipTarget = hoveredMapLandmark;
        if (tooltipTarget == null) {
            for (ButtonLandmark entry : landmarkButtons) {
                if (entry.button().isMouseOver(mouseX, mouseY)) {
                    tooltipTarget = entry.landmark();
                    break;
                }
            }
        }
        if (tooltipTarget != null) {
            renderLandmarkTooltip(graphics, story, targetLandmark, tooltipTarget, mouseX, mouseY);
        }
    }

    private void renderChapterList(GuiGraphics graphics, StorySync story, StoryChapter current, int leftColW, int mouseX, int mouseY) {
        graphics.drawString(font, Component.translatable("screen.dragonking.chronicle.timeline"), left + 12, top + 118, 0xffd2cde2, false);
        StoryChapter[] chapters = StoryChapter.values();
        int listY = top + 131;
        int visible = Math.min(VISIBLE_CHAPTERS, chapters.length - chapterScroll);
        for (int i = 0; i < visible; i++) {
            StoryChapter ch = chapters[chapterScroll + i];
            int rowY = listY + i * 22;
            boolean done = story.active() && current.number > ch.number;
            boolean active = story.active() && current == ch;
            boolean inspected = selectedChapter == ch.number;
            boolean hover = mouseX >= left + 12 && mouseX <= left + 12 + leftColW && mouseY >= rowY && mouseY <= rowY + 20;
            int bg = active ? 0xee242740 : (inspected ? 0xdd1d2034 : 0xbb141624);
            int border = inspected ? 0xff70d9aa : (active ? GOLD : (hover ? 0xff9d96b8 : (done ? 0xff4fa876 : 0xff2b2a3b)));
            graphics.fill(left + 12, rowY, left + 12 + leftColW, rowY + 20, bg);
            graphics.renderOutline(left + 12, rowY, leftColW, 20, border);
            String badge = done ? "✓" : (active ? "▶" : "·");
            int badgeCol = done ? 0xff76e3a2 : (active ? GOLD : 0xff7e7a94);
            graphics.drawString(font, badge, left + 17, rowY + 2, badgeCol, false);
            SoulCombatHudOverlay.drawFittedLabel(graphics,
                Component.translatable("screen.dragonking.chronicle.row", ch.ageYears, Component.translatable(ch.titleKey())),
                left + 28, rowY + 2, leftColW - 32, active ? GOLD : 0xffe4e0ed, false);
            SoulCombatHudOverlay.drawFittedLabel(graphics, Component.translatable(ch.summaryKey()),
                left + 28, rowY + 11, leftColW - 32, 0xff9d99b4, false);
        }

        StoryChapter inspectedChapter = StoryChapter.byNumber(selectedChapter);
        int detailY = top + 244;
        int detailH = Math.max(28, top + panelH - 8 - detailY);
        graphics.fill(left + 12, detailY, left + 12 + leftColW, detailY + detailH, 0xdd131522);
        graphics.renderOutline(left + 12, detailY, leftColW, detailH, 0xff4c4666);
        SoulCombatHudOverlay.drawFittedLabel(graphics,
            Component.translatable("screen.dragonking.chronicle.detail_label", inspectedChapter.number,
                Component.translatable(inspectedChapter.titleKey())),
            left + 16, detailY + 3, leftColW - 8, GOLD, false);
        List<FormattedCharSequence> lines = font.split(Component.translatable(inspectedChapter.summaryKey()), leftColW - 10);
        int ly = detailY + 13;
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            graphics.drawString(font, lines.get(i), left + 16, ly, 0xffd7d4e6, false);
            ly += 10;
        }
    }

    private void renderGuideCards(GuiGraphics graphics, int leftColW) {
        graphics.drawString(font, Component.translatable("screen.dragonking.chronicle.guide_header"), left + 12, top + 118, GOLD, false);
        List<GuideSection> sections = List.of(
            new GuideSection(
                Component.translatable("screen.dragonking.chronicle.guide.keys_title"),
                Component.translatable("screen.dragonking.chronicle.guide.keys_1",
                    DragonKingClientMod.chronicleKey().getTranslatedKeyMessage(),
                    DragonKingClientMod.panelKey().getTranslatedKeyMessage(),
                    DragonKingClientMod.meditateKey().getTranslatedKeyMessage(),
                    DragonKingClientMod.cycleSkillKey().getTranslatedKeyMessage()),
                Component.translatable("screen.dragonking.chronicle.guide.keys_2",
                    DragonKingClientMod.hotbarKey(0).getTranslatedKeyMessage(),
                    DragonKingClientMod.selectedSkillKey().getTranslatedKeyMessage(),
                    DragonKingClientMod.tangArtKey().getTranslatedKeyMessage(),
                    DragonKingClientMod.toggleArmorKey().getTranslatedKeyMessage(),
                    DragonKingClientMod.summonSpiritKey().getTranslatedKeyMessage()),
                0xff6cd9b4),
            new GuideSection(
                Component.translatable("screen.dragonking.chronicle.guide.cult_title"),
                Component.translatable("screen.dragonking.chronicle.guide.cult_1",
                    DragonKingClientMod.panelKey().getTranslatedKeyMessage()),
                Component.translatable("screen.dragonking.chronicle.guide.cult_2"),
                0xff72c6ff),
            new GuideSection(
                Component.translatable("screen.dragonking.chronicle.guide.forge_title"),
                Component.translatable("screen.dragonking.chronicle.guide.forge_1"),
                Component.translatable("screen.dragonking.chronicle.guide.forge_2"),
                0xffffbe6b),
            new GuideSection(
                Component.translatable("screen.dragonking.chronicle.guide.nav_title"),
                Component.translatable("screen.dragonking.chronicle.guide.nav_1"),
                Component.translatable("screen.dragonking.chronicle.guide.nav_2",
                    DragonKingClientMod.chronicleKey().getTranslatedKeyMessage()),
                0xffe0a6ff)
        );
        int cardTop = top + 131;
        int visibleCount = 2;
        int cardH = (top + panelH - 10 - cardTop - 4) / visibleCount;
        int start = Mth.clamp(guideScroll, 0, Math.max(0, sections.size() - visibleCount));
        for (int i = 0; i < visibleCount && start + i < sections.size(); i++) {
            GuideSection sec = sections.get(start + i);
            int cy = cardTop + i * (cardH + 4);
            graphics.fill(left + 12, cy, left + 12 + leftColW, cy + cardH, 0xdd141625);
            graphics.renderOutline(left + 12, cy, leftColW, cardH, 0xff3b3752);
            graphics.fill(left + 12, cy, left + 14, cy + cardH, sec.accent());
            SoulCombatHudOverlay.drawFittedLabel(graphics, sec.title(), left + 18, cy + 4, leftColW - 10, sec.accent(), false);
            int ly = cy + 15;
            for (Component body : new Component[]{sec.line1(), sec.line2()}) {
                for (FormattedCharSequence wrapped : font.split(body, leftColW - 12)) {
                    if (ly + 9 > cy + cardH - 3) break;
                    graphics.drawString(font, wrapped, left + 18, ly, 0xffdcd8ea, false);
                    ly += 10;
                }
            }
        }
    }

    private record GuideSection(Component title, Component line1, Component line2, int accent) {}

    private Landmark drawContinentMap(GuiGraphics graphics, StorySync story, Landmark targetLandmark,
                                      int mx, int my, int mw, int mh, int mouseX, int mouseY) {
        graphics.fill(mx, my, mx + mw, my + mh, 0xff192c25);
        graphics.renderOutline(mx, my, mw, mh, BRASS);

        int northEnd = mapZ(my, mh, -155);
        graphics.fill(mx + 1, my + 1, mx + mw - 1, northEnd, 0xffa8c5d6);
        int ax = mapX(mx, mw, Landmark.ABYSSAL_RIFT.centerX);
        int az = mapZ(my, mh, Landmark.ABYSSAL_RIFT.centerZ);
        graphics.fill(ax - 12, az - 8, ax + 12, az + 8, 0xff3b1c4a);

        int coastX = mapX(mx, mw, 96);
        graphics.fill(coastX, my + 1, mx + mw - 1, my + mh - 1, 0xff1e5684);
        int westSeaX = mapX(mx, mw, -385);
        graphics.fill(mx + 1, northEnd, westSeaX, my + mh - 1, 0xff19496e);
        int dvx = mapX(mx, mw, Landmark.DEVIL_ISLAND.centerX);
        int dvz = mapZ(my, mh, Landmark.DEVIL_ISLAND.centerZ);
        graphics.fill(dvx - 5, dvz - 5, dvx + 5, dvz + 5, 0xff2f4a3c);
        int xax = mapX(mx, mw, Landmark.XINGLUO_ARENA.centerX);
        int xaz = mapZ(my, mh, Landmark.XINGLUO_ARENA.centerZ);
        graphics.fill(xax - 6, xaz - 5, xax + 6, xaz + 5, 0xff5a4673);
        graphics.fill(dvx, dvz, dvx + 1, xaz + 1, 0x99d9c496);

        int sx = mapX(mx, mw, Landmark.SEA_GOD_LAKE.centerX);
        int sz = mapZ(my, mh, Landmark.SEA_GOD_LAKE.centerZ);
        graphics.fill(sx - 9, sz - 7, sx + 9, sz + 7, 0xff379ec4);
        graphics.fill(sx - 3, sz - 2, sx + 3, sz + 2, 0xffebd159);

        int sdx = mapX(mx, mw, Landmark.STAR_DOU_FOREST.centerX);
        int sdz = mapZ(my, mh, Landmark.STAR_DOU_FOREST.centerZ);
        graphics.fill(sdx - 9, sdz - 7, sdx + 9, sdz + 7, 0xff16472c);
        graphics.fill(sdx - 3, sdz - 2, sdx + 3, sdz + 2, 0xff34d9a6);

        int ifx = mapX(mx, mw, Landmark.ICE_FIRE_WELL.centerX);
        int ifz = mapZ(my, mh, Landmark.ICE_FIRE_WELL.centerZ);
        graphics.fill(ifx - 5, ifz - 4, ifx, ifz + 4, 0xffe84f32);
        graphics.fill(ifx, ifz - 4, ifx + 5, ifz + 4, 0xff52d8ff);

        int dvx2 = mapX(mx, mw, Landmark.DRAGON_VALLEY.centerX);
        int dvz2 = mapZ(my, mh, Landmark.DRAGON_VALLEY.centerZ);
        graphics.fill(dvx2 - 4, dvz2 - 3, dvx2 + 4, dvz2 + 3, 0xffd49635);

        int ax0 = mapX(mx, mw, 0);
        int az0 = mapZ(my, mh, 0);
        int dz0 = mapZ(my, mh, 260);
        int shx = mapX(mx, mw, -274);
        int bzx = mapX(mx, mw, -320);
        int bzz = mapZ(my, mh, -290);
        int mdx = mapX(mx, mw, Landmark.MING_DU_PAGODA.centerX);
        int mdz = mapZ(my, mh, Landmark.MING_DU_PAGODA.centerZ);
        graphics.fill(ax0, az0, ax0 + 1, dz0, 0x99d9c496);
        graphics.fill(shx, az0, ax0, az0 + 1, 0x99d9c496);
        graphics.fill(bzx, bzz, bzx + 1, az0, 0x99d9c496);
        graphics.fill(sdx, az0, sdx + 1, sdz, 0x998ad99e);
        graphics.fill(mdx, dz0, ax0, dz0 + 1, 0x99d9c496);
        graphics.fill(mdx, dz0, mdx + 1, mdz + 1, 0x99d9c496);
        graphics.fill(ifx, ifz, dvx2 + 1, ifz + 1, 0x99d9c496);
        graphics.fill(dvx2, dvz2, dvx2 + 1, ifz + 1, 0x99d9c496);

        var player = Minecraft.getInstance().player;
        int tx = mapX(mx, mw, targetLandmark.centerX);
        int tz = mapZ(my, mh, targetLandmark.centerZ);
        if (player != null && story.inDouluo()) {
            int px = Mth.clamp(mapX(mx, mw, player.getX()), mx + 3, mx + mw - 4);
            int pz = Mth.clamp(mapZ(my, mh, player.getZ()), my + 3, my + mh - 4);
            for (int step = 1; step < 12; step++) {
                if (step % 2 == 0) continue;
                int rx = Mth.lerpInt(step / 12f, px, tx);
                int rz = Mth.lerpInt(step / 12f, pz, tz);
                graphics.fill(rx, rz, rx + 1, rz + 1, 0xaaffdb66);
            }
        }

        Landmark hovered = null;
        double bestDist = Double.MAX_VALUE;
        boolean trainingOrCreative = (player != null && player.isCreative()) || ClientSoulState.resources().training();
        for (Landmark lm : Landmark.values()) {
            int lx = mapX(mx, mw, lm.centerX);
            int lz = mapZ(my, mh, lm.centerZ);
            boolean unlocked = trainingOrCreative || story.isLandmarkUnlocked(lm);
            boolean isTarget = lm == targetLandmark;
            int color = isTarget ? 0xffffe66d : (unlocked ? 0xff7be3a9 : 0xff797585);
            int r = isTarget ? 2 : 1;
            graphics.fill(lx - r, lz - r, lx + r + 1, lz + r + 1, color);
            if (isTarget && (System.currentTimeMillis() / 320L) % 2L == 0L) {
                graphics.renderOutline(lx - 4, lz - 4, 9, 9, 0xffffd769);
            }
            double dist = Math.hypot(mouseX - lx, mouseY - lz);
            if (dist <= 4.5 && dist < bestDist) {
                bestDist = dist;
                hovered = lm;
            }
        }

        if (player != null && story.inDouluo()) {
            int px = Mth.clamp(mapX(mx, mw, player.getX()), mx + 3, mx + mw - 4);
            int pz = Mth.clamp(mapZ(my, mh, player.getZ()), my + 3, my + mh - 4);
            graphics.fill(px - 2, pz - 2, px + 3, pz + 3, 0xffffffff);
            graphics.fill(px - 1, pz - 1, px + 2, pz + 2, 0xff3df5b5);
        }

        graphics.drawString(font, Component.translatable("screen.dragonking.chronicle.map_label"), mx + 4, my + 3, 0xfff5ead4, true);
        return hovered;
    }

    private void renderLandmarkTooltip(GuiGraphics graphics, StorySync story, Landmark targetLandmark, Landmark lm,
                                       int mouseX, int mouseY) {
        boolean unlocked = (minecraft != null && minecraft.player != null && minecraft.player.isCreative())
            || story.isLandmarkUnlocked(lm) || ClientSoulState.resources().training();
        List<Component> tip = new ArrayList<>();
        tip.add(Component.translatable(lm.translationKey()).withStyle(ChatFormatting.GOLD));
        tip.add(Component.translatable("screen.dragonking.chronicle.tooltip_coords", lm.centerX, lm.centerZ)
            .withStyle(ChatFormatting.GRAY));
        if (lm == targetLandmark && story.active()) {
            tip.add(Component.translatable("screen.dragonking.chronicle.tooltip_target",
                Component.translatable(story.targetNpc().nameKey())).withStyle(ChatFormatting.AQUA));
        }
        tip.add(unlocked
            ? Component.translatable("screen.dragonking.chronicle.tooltip_unlocked").withStyle(ChatFormatting.GREEN)
            : Component.translatable("screen.dragonking.chronicle.tooltip_locked", lm.unlockChapter).withStyle(ChatFormatting.RED));
        graphics.renderComponentTooltip(font, tip, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (hoveredMapLandmark != null) {
                boolean unlocked = (minecraft != null && minecraft.player != null && minecraft.player.isCreative())
                    || ClientSoulState.story().isLandmarkUnlocked(hoveredMapLandmark)
                    || ClientSoulState.resources().training();
                if (unlocked) {
                    ClientSoulState.travelToLandmark(hoveredMapLandmark);
                    onClose();
                    return true;
                }
            }
            if (!guideTab) {
                int leftColW = panelW / 2 - 14;
                int listY = top + 131;
                StoryChapter[] chapters = StoryChapter.values();
                int visible = Math.min(VISIBLE_CHAPTERS, chapters.length - chapterScroll);
                for (int i = 0; i < visible; i++) {
                    int rowY = listY + i * 22;
                    if (mouseX >= left + 12 && mouseX <= left + 12 + leftColW && mouseY >= rowY && mouseY <= rowY + 20) {
                        selectedChapter = chapters[chapterScroll + i].number;
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static int mapX(int mx, int mw, double wx) {
        double t = Mth.clamp((wx + 520.0) / 680.0, 0.0, 1.0);
        return mx + 4 + (int) Math.round(t * (mw - 8));
    }

    private static int mapZ(int my, int mh, double wz) {
        double t = Mth.clamp((wz + 425.0) / 765.0, 0.0, 1.0);
        return my + 4 + (int) Math.round(t * (mh - 8));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (guideTab) {
            int next = Mth.clamp(guideScroll + (delta > 0 ? -1 : 1), 0, 2);
            if (next != guideScroll) {
                guideScroll = next;
                return true;
            }
        } else {
            int next = Mth.clamp(chapterScroll + (delta > 0 ? -1 : 1), 0, Math.max(0, StoryChapter.values().length - VISIBLE_CHAPTERS));
            if (next != chapterScroll) {
                chapterScroll = next;
                layoutWidgets();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
