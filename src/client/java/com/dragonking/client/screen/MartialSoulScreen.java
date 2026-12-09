package com.dragonking.client.screen;

import com.dragonking.client.render.ExternalSoulBoneFeatureRenderer;
import com.dragonking.combat.SoulBoneSlot;
import com.dragonking.combat.PlayerSoulState;
import com.dragonking.combat.SoulBoneType;
import com.dragonking.client.ClientOptions;
import com.dragonking.client.ClientSoulState;
import com.dragonking.item.BattleArmorHelper;
import com.dragonking.client.DragonKingClientMod;
import com.dragonking.client.render.DragonPhantomRenderer;
import com.dragonking.client.render.ManifestationRenderer;
import com.dragonking.client.render.SoulRingRenderer;
import com.dragonking.combat.RingAgeTier;
import com.dragonking.combat.RingSlot;
import com.dragonking.combat.SoulRealm;
import com.dragonking.client.render.VfxBloomPipeline;
import com.dragonking.client.render.VfxGeometry;
import com.dragonking.client.render.VfxShaders;
import com.dragonking.combat.SoulSkillRegistry;
import com.dragonking.combat.SoulSkillRegistry.Resource;
import com.dragonking.combat.SoulSkillRegistry.Skill;
import com.dragonking.combat.SoulSkillRegistry.System;
import com.dragonking.combat.SpiritSoulKind;
import com.dragonking.combat.SpiritRealm;
import com.dragonking.combat.TangSectArt;
import com.dragonking.network.ModNetworking.OwnerState;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.DoubleFunction;

public final class MartialSoulScreen extends Screen {
    private static final int BRASS = 0xff9e703b;
    private static final int BRASS_SHADOW = 0xff503021;
    private static final int GOLD = 0xffffcd79;
    private static final int AMBER = 0xffffbc49;
    private static final int PAPER = 0xffd8d5e7;
    private static final int MUTED = 0xffa3a0bc;
    private static final int ONYX = 0xff10111a;
    private static final int LINE = 0xff333344;
    private static final int SAPPHIRE = 0xff577dcc;
    private static final int ICE = 0xffc4edff;
    private static final int JADE = 0xff70d9aa;
    private static final int ROW = 11;
    private static final SpiritSoulKind[] SPIRITS = {
        SpiritSoulKind.JIN_YU, SpiritSoulKind.TYRANT_REX, SpiritSoulKind.QILUO_TULIP,
        SpiritSoulKind.THUNDER_VINE_SOUL, SpiritSoulKind.DEMON_WHITE_SHARK_SOUL
    };

    private enum WorkspaceTab {
        SKILLS("skills"), SOUL_GEAR("soul_gear"), CULTIVATION("cultivation");

        private final String key;

        WorkspaceTab(String id) { key = "screen.dragonking.tab." + id; }
    }

    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int bodyTop;
    private int bodyBottom;
    private int dollRight;
    private int gridRight;
    private int scroll;
    private int maxScroll;
    private boolean checklist;
    private boolean showcase;
    private WorkspaceTab activeTab = WorkspaceTab.SKILLS;
    private System system;
    private int selected;
    private SoulBoneSlot selectedBoneSlot = SoulBoneSlot.HEAD;
    private SpiritSoulKind selectedSpirit;
    private TangSectArt selectedArt;
    private PanelButton blueSilverButton;
    private PanelButton checklistButton;
    private PanelButton spiritButton;
    private PanelButton previewButton;
    private PanelButton castButton;
    private PanelButton ascendButton;
    private PanelButton unequipBoneButton;
    private PanelButton spiritToggleButton;
    private PanelButton spiritBondButton;
    private PanelButton vaultToggleButton;
    private PanelButton vaultExtractButton;
    private PanelButton condenseCoreButton;
    private PanelButton dragonGodButton;
    private PanelButton castArtButton;
    private PanelButton bindArtButton;
    private final SkillButton[] skillButtons = new SkillButton[RingSlot.COUNT];
    private final PanelButton[] bindButtons = new PanelButton[SoulSkillRegistry.HOTBAR_SIZE];
    private final BoneSlotButton[] boneButtons = new BoneSlotButton[SoulBoneSlot.COUNT];
    private final SpiritCardButton[] spiritCards = new SpiritCardButton[SPIRITS.length];
    private final TangArtCardButton[] artCards = new TangArtCardButton[TangSectArt.COUNT];
    private MultiBufferSource.BufferSource previewEffects;

    public MartialSoulScreen() {
        super(Component.translatable("screen.dragonking.title"));
        var state = ClientSoulState.resources();
        system = state.system();
        selected = state.slot();
        selectedArt = TangSectArt.byOrdinal(state.selectedTangArt());
        selectedSpirit = state.summonedSpirit() == SpiritSoulKind.NONE ? SpiritSoulKind.JIN_YU : state.summonedSpirit();
    }

    @Override
    protected void init() {
        panelWidth = Math.min(622, width - 16);
        panelHeight = Math.min(344, height - 16);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        bodyTop = top + 48;
        bodyBottom = top + panelHeight - 27;
        dollRight = left + Math.round(panelWidth * .43f);
        gridRight = dollRight + Math.round(panelWidth * .278f);

        int systemSpan = dollRight - 4 - (left + 9) - 3;
        int tab = systemSpan / 2;
        blueSilverButton = addRenderableWidget(new PanelButton(left + 9, top + 27, tab, 16, soulName(System.BLUE_SILVER),
            button -> select(System.BLUE_SILVER, selected), () -> system == System.BLUE_SILVER));
        addRenderableWidget(new PanelButton(left + 12 + tab, top + 27, systemSpan - tab, 16,
            Component.translatable("screen.dragonking.system.golden_dragon"), button -> select(System.GOLDEN_DRAGON, selected),
            () -> system == System.GOLDEN_DRAGON));
        int workspaceX = dollRight + 4;
        WorkspaceTab[] tabs = WorkspaceTab.values();
        int workspaceSpan = left + panelWidth - 9 - workspaceX - 3 * (tabs.length - 1);
        for (WorkspaceTab workspace : tabs) {
            int i = workspace.ordinal();
            int start = i * workspaceSpan / tabs.length;
            int end = (i + 1) * workspaceSpan / tabs.length;
            addRenderableWidget(new PanelButton(workspaceX + start + i * 3, top + 27, end - start, 16,
                Component.translatable(workspace.key), button -> openTab(workspace), () -> activeTab == workspace));
        }

        int footer = top + panelHeight - 22;
        int small = (panelWidth - 30) / 4;
        int toggleWidth = panelWidth - 30 - 3 * small;
        checklistButton = addRenderableWidget(new PanelButton(left + 9, footer, toggleWidth, 15, inspectorToggle(), button -> {
            checklist = !checklist;
            scroll = 0;
            button.setMessage(inspectorToggle());
            updateActions();
        }, () -> activeTab == WorkspaceTab.SKILLS && checklist));
        addRenderableWidget(new PanelButton(left + 13 + toggleWidth, footer, small, 15,
            Component.translatable(DragonKingClientMod.vfxLabel()), button -> {
                ClientOptions.toggleVfx();
                button.setMessage(Component.translatable(DragonKingClientMod.vfxLabel()));
            }, () -> ClientOptions.highVfx));
        addRenderableWidget(new PanelButton(left + 17 + toggleWidth + small, footer, small, 15,
            Component.translatable(DragonKingClientMod.shakeLabel()), button -> {
                ClientOptions.toggleShake();
                button.setMessage(Component.translatable(DragonKingClientMod.shakeLabel()));
            }, () -> ClientOptions.screenShakeEnabled));
        spiritButton = addRenderableWidget(new PanelButton(left + 21 + toggleWidth + 2 * small, footer, small, 15,
            Component.translatable("screen.dragonking.summon_spirit"), button -> ClientSoulState.cycleSpirit(),
            () -> ClientSoulState.resources().summonedSpirit() != SpiritSoulKind.NONE));

        initSkills();
        initSoulGear();
        initCultivation();
        updateActions();
    }

    private void initSkills() {
        int gridWidth = gridRight - dollRight;
        previewButton = addRenderableWidget(new PanelButton(dollRight + 4, bodyTop + 3, gridWidth - 8, 15, previewToggle(), button -> {
            showcase = !showcase;
            scroll = 0;
            button.setMessage(previewToggle());
            updateActions();
        }, () -> showcase));
        int cell = Math.min(40, Math.min((gridWidth - 12) / 3, (bodyBottom - bodyTop - 24) / 3));
        cell = Math.max(12, cell);
        int stride = cell + 3;
        int firstX = dollRight + (gridWidth - (stride * 3 - 3)) / 2;
        int gridTop = bodyTop + 20;
        int firstY = gridTop + Math.max(0, (bodyBottom - gridTop - (stride * 3 - 3)) / 2);
        for (int i = 0; i < skillButtons.length; i++) {
            skillButtons[i] = addRenderableWidget(new SkillButton(firstX + i % 3 * stride, firstY + i / 3 * stride, cell, i));
        }
        int actionX = gridRight + 7;
        int actionWidth = left + panelWidth - 12 - actionX;
        castButton = addRenderableWidget(new PanelButton(actionX, bodyBottom - 35, actionWidth, 15,
            Component.translatable("screen.dragonking.cast"), button -> {
                ClientSoulState.cast(selectedSkill());
                onClose();
            }, () -> true));
        int castWidth = (actionWidth - 3) / 2;
        ascendButton = addRenderableWidget(new PanelButton(actionX + castWidth + 3, bodyBottom - 35, actionWidth - castWidth - 3, 15,
            Component.translatable("screen.dragonking.ascend_ring"), button -> {
                ClientSoulState.ascendRing(selected);
                scroll = 0;
            }, () -> true));
        for (int i = 0; i < bindButtons.length; i++) {
            int index = i;
            int start = i * actionWidth / bindButtons.length;
            int end = (i + 1) * actionWidth / bindButtons.length;
            bindButtons[i] = addRenderableWidget(new PanelButton(actionX + start, bodyBottom - 18, end - start - 2, 15,
                DragonKingClientMod.hotbarKey(i).getTranslatedKeyMessage(), button -> ClientSoulState.equip(index, selectedSkill()),
                () -> ClientSoulState.hotbarSkill(index) == selectedSkill()));
            bindButtons[i].setTooltip(Tooltip.create(Component.translatable(
                "screen.dragonking.bind", DragonKingClientMod.hotbarKey(i).getTranslatedKeyMessage())));
        }
    }

    private void initSoulGear() {
        int gap = 3;
        int mapWidth = boneDetailX() - 7 - gearX();
        int slotWidth = (mapWidth - 2 * gap) / 3;
        int stride = slotWidth + gap;
        int x = gearX() + (mapWidth - (3 * slotWidth + 2 * gap)) / 2;
        int y = bodyTop + 16;
        int slotHeight = Math.min(23, (gearSplitY() - 3 - y - 3 * gap) / 4);
        int row = slotHeight + gap;
        addBoneSlot(SoulBoneSlot.HEAD, x + stride, y, slotWidth, slotHeight);
        addBoneSlot(SoulBoneSlot.LEFT_ARM, x, y + row, slotWidth, slotHeight);
        addBoneSlot(SoulBoneSlot.TORSO, x + stride, y + row, slotWidth, slotHeight);
        addBoneSlot(SoulBoneSlot.RIGHT_ARM, x + 2 * stride, y + row, slotWidth, slotHeight);
        addBoneSlot(SoulBoneSlot.LEFT_LEG, x + stride / 2, y + 2 * row, slotWidth, slotHeight);
        addBoneSlot(SoulBoneSlot.RIGHT_LEG, x + stride + stride / 2, y + 2 * row, slotWidth, slotHeight);
        int externalWidth = Math.round(mapWidth * .68f);
        addBoneSlot(SoulBoneSlot.EXTERNAL, gearX() + (mapWidth - externalWidth) / 2, y + 3 * row, externalWidth, slotHeight);
        unequipBoneButton = addRenderableWidget(new PanelButton(boneDetailX(), gearSplitY() - 18, gearEnd() - boneDetailX(), 15,
            Component.translatable("screen.dragonking.unequip_bone"), button -> ClientSoulState.unequipBone(selectedBoneSlot),
            () -> false));

        int cardsY = gearSplitY() + 15;
        int cardHeight = Mth.clamp(bodyBottom - cardsY - 23, 27, 32);
        int cardsWidth = gearEnd() - gearX() - gap * (spiritCards.length - 1);
        for (int i = 0; i < spiritCards.length; i++) {
            int start = cardsWidth * i / spiritCards.length;
            int end = cardsWidth * (i + 1) / spiritCards.length;
            spiritCards[i] = addRenderableWidget(new SpiritCardButton(gearX() + start + i * gap, cardsY, end - start, cardHeight, SPIRITS[i]));
        }
        int actionWidth = Math.round((gearEnd() - gearX()) * .27f);
        int bondX = gearEnd() - actionWidth;
        int toggleX = bondX - gap - actionWidth;
        spiritToggleButton = addRenderableWidget(new PanelButton(toggleX, bodyBottom - 19, actionWidth, 15,
            Component.translatable("screen.dragonking.spirit_summon"), button -> {
                var summoned = ClientSoulState.resources().summonedSpirit();
                ClientSoulState.summonSpirit(summoned == selectedSpirit ? SpiritSoulKind.NONE : selectedSpirit);
            }, () -> ClientSoulState.resources().summonedSpirit() == selectedSpirit));
        spiritBondButton = addRenderableWidget(new PanelButton(bondX, bodyBottom - 19, actionWidth, 15,
            Component.translatable("screen.dragonking.spirit_contract"), button -> {
                if (selectedSpirit.contracted(ClientSoulState.resources().spiritContractMask())) {
                    ClientSoulState.ascendSpiritBond(selectedSpirit);
                } else ClientSoulState.contractSpirit(selectedSpirit);
            }, () -> false));

        int vaultX = left + 9;
        int vaultWidth = dollRight - vaultX - 9;
        int toggleWidth = (vaultWidth - gap) / 2;
        vaultToggleButton = addRenderableWidget(new PanelButton(vaultX, bodyBottom - 18, toggleWidth, 15,
            Component.translatable("screen.dragonking.armor_manifest"), button -> ClientSoulState.toggleBattleArmor(),
            () -> ClientSoulState.resources().hasVaultArmor() && ClientSoulState.resources().battleArmorManifested()));
        vaultExtractButton = addRenderableWidget(new PanelButton(vaultX + toggleWidth + gap, bodyBottom - 18,
            vaultWidth - toggleWidth - gap, 15, Component.translatable("screen.dragonking.armor_extract"),
            button -> ClientSoulState.extractBattleArmor(), () -> false));
    }

    private void addBoneSlot(SoulBoneSlot slot, int x, int y, int width, int height) {
        boneButtons[slot.ordinal()] = addRenderableWidget(new BoneSlotButton(x, y, width, height, slot));
    }

    private void initCultivation() {
        int x = gearX(), end = gearEnd();
        int width = end - x;
        int half = (width - 4) / 2;
        condenseCoreButton = addRenderableWidget(new PanelButton(x, cultivationY(59), half, 15,
            cultivationText("condense_count", 0), button -> ClientSoulState.condenseSoulCore(), () -> false));
        dragonGodButton = addRenderableWidget(new PanelButton(x + half + 4, cultivationY(59), width - half - 4, 15,
            cultivationText("dragon_god"), button -> ClientSoulState.triggerDragonGod(),
            () -> ClientSoulState.resources().dragonGodTicks() > 0));
        for (TangSectArt art : TangSectArt.values()) {
            int i = art.ordinal();
            int cardX = i % 2 == 0 ? x : x + half + 4;
            int cardWidth = i % 2 == 0 ? half : end - cardX;
            artCards[i] = addRenderableWidget(new TangArtCardButton(cardX, cultivationY(77 + 15 * (i / 2)),
                cardWidth, 14, art));
        }
        castArtButton = addRenderableWidget(new PanelButton(x, cultivationY(134), half, 15,
            cultivationText("cast"), button -> ClientSoulState.castTangArt(selectedArt.ordinal()), () -> false));
        bindArtButton = addRenderableWidget(new PanelButton(x + half + 4, cultivationY(134), width - half - 4, 15,
            cultivationText("bind", DragonKingClientMod.tangArtKey().getTranslatedKeyMessage()), button -> {
                ClientSoulState.selectTangArt(selectedArt.ordinal());
                updateActions();
            }, () -> ClientSoulState.resources().selectedTangArt() == selectedArt.ordinal()));
    }

    private int cultivationY(int offset) {
        int extra = Math.max(0, bodyBottom - bodyTop - 149);
        return bodyTop + offset + extra * offset / 149;
    }

    private static Component cultivationText(String id, Object... args) {
        return Component.translatable("screen.dragonking.cultivation." + id, args);
    }

    private static Component soulName(System system) {
        if (system != System.BLUE_SILVER) return Component.translatable(system.key());
        OwnerState s = ClientSoulState.resources();
        int stage = PlayerSoulState.blueSilverStage(s.empressAwakened(), s.bloodlineSeals(), s.spiritContractMask(), s.soulCores(), s.silverResonance());
        return Component.translatable(switch (stage) {
            case 3 -> "system.dragonking.blue_silver_sea";
            case 2 -> system.key();
            case 1 -> "system.dragonking.blue_silver_gold";
            default -> "system.dragonking.blue_silver_grass";
        });
    }

    private int gearX() { return dollRight + 7; }
    private int gearEnd() { return left + panelWidth - 13; }
    private int gearSplitY() { return bodyTop + Math.round((bodyBottom - bodyTop) * .54f); }
    private int boneDetailX() { return gearX() + Math.round((gearEnd() - gearX()) * .55f); }

    private void openTab(WorkspaceTab tab) {
        activeTab = tab;
        updateActions();
    }

    private Skill selectedSkill() { return SoulSkillRegistry.get(system, selected); }

    private void updateActions() {
        var state = ClientSoulState.resources();
        Component blueSilverName = soulName(System.BLUE_SILVER);
        if (!blueSilverButton.getMessage().equals(blueSilverName)) blueSilverButton.setMessage(blueSilverName);
        spiritButton.setTooltipMessage(Component.translatable("screen.dragonking.active_spirit",
            Component.translatable(state.summonedSpirit().translationKey(state.spiritEvolution()))));

        boolean skills = activeTab == WorkspaceTab.SKILLS;
        boolean gear = activeTab == WorkspaceTab.SOUL_GEAR;
        boolean cultivation = activeTab == WorkspaceTab.CULTIVATION;
        checklistButton.active = skills;
        previewButton.visible = skills;
        for (SkillButton button : skillButtons) button.visible = skills;
        castButton.visible = skills && !checklist;
        ascendButton.visible = castButton.visible && system == System.BLUE_SILVER && !showcase;
        for (PanelButton button : bindButtons) button.visible = castButton.visible;
        for (BoneSlotButton button : boneButtons) button.visible = gear;
        for (SpiritCardButton button : spiritCards) button.visible = gear;
        unequipBoneButton.visible = gear;
        spiritToggleButton.visible = spiritBondButton.visible = false;
        vaultToggleButton.visible = gear;
        vaultExtractButton.visible = gear;
        for (TangArtCardButton button : artCards) button.visible = cultivation;
        condenseCoreButton.visible = dragonGodButton.visible = castArtButton.visible = bindArtButton.visible = cultivation;
        if (skills) updateSkillActions(state);
        else if (gear) updateSoulGearActions(state);
        else updateCultivationActions(state);
    }

    private void updateCultivationActions(OwnerState state) {
        condenseCoreButton.setMessage(cultivationText("condense_count", state.soulCores()));
        boolean enoughPower = state.training() || state.soul() >= PlayerSoulState.DRAGON_GOD_COST
            && state.bloodline() >= PlayerSoulState.DRAGON_GOD_COST;
        dragonGodButton.active = state.silverResonance() && state.dragonGodCooldown() == 0 && enoughPower;
        dragonGodButton.setTooltipMessage(!state.silverResonance() ? cultivationText("silver_locked")
            : state.dragonGodTicks() > 0 ? cultivationText("dragon_god_active", (state.dragonGodTicks() + 19) / 20)
            : state.dragonGodCooldown() > 0 ? cultivationText("cooldown", (state.dragonGodCooldown() + 19) / 20)
            : state.training() ? null : cultivationText("dragon_god_cost"));
        condenseCoreButton.active = SoulRealm.canCondenseCore(state.soulCores(), state.rank(), state.training(),
            state.spiritPower(), state.bloodlineSeals(), state.soul(), state.soulMax());
        condenseCoreButton.setTooltipMessage(cultivationText(switch (state.soulCores()) {
            case 0 -> "core_first";
            case 1 -> "core_second";
            case 2 -> "core_third";
            default -> "core_max";
        }));
        boolean unlocked = selectedArt.unlocked(state.rank(), state.training());
        boolean jade = selectedArt == TangSectArt.MYSTERIOUS_JADE_HAND;
        float cost = jade ? (state.jadeHandActive() ? 0 : 4f) : selectedArt.soulCost();
        castArtButton.active = unlocked && state.soul() >= cost && ClientSoulState.cooldown(selectedArt) == 0;
        castArtButton.setMessage(cultivationText(jade ? "toggle" : "cast"));
        castArtButton.setTooltipMessage(Component.translatable(selectedArt.key() + ".description"));
        bindArtButton.active = unlocked && state.selectedTangArt() != selectedArt.ordinal();
    }

    private void updateSkillActions(OwnerState state) {
        Skill skill = selectedSkill();
        boolean unlocked = ClientSoulState.canCast(skill);
        castButton.active = unlocked && ClientSoulState.cooldown(skill) == 0;
        castButton.setWidth(ascendButton.visible ? ascendButton.getX() - castButton.getX() - 3
            : left + panelWidth - 12 - castButton.getX());
        RingSlot ring = state.rings()[selected];
        ascendButton.active = ring.occupied() && ring.years() < ascensionLimit(state) && state.ascensionEnergy() >= ascensionCost(state);
        ascendButton.setTooltipMessage(ascensionTooltip(state, ring));
        for (int i = 0; i < bindButtons.length; i++) {
            PanelButton button = bindButtons[i];
            button.active = unlocked;
            button.setMessage(DragonKingClientMod.hotbarKey(i).getTranslatedKeyMessage());
        }
    }

    private void updateSoulGearActions(OwnerState state) {
        vaultToggleButton.active = vaultExtractButton.active = state.hasVaultArmor();
        vaultToggleButton.setMessage(Component.translatable(state.hasVaultArmor() && state.battleArmorManifested()
            ? "screen.dragonking.armor_recall" : "screen.dragonking.armor_manifest"));
        unequipBoneButton.active = state.bone(selectedBoneSlot) != SoulBoneType.NONE;
        boolean summoned = state.summonedSpirit() == selectedSpirit;
        boolean contracted = selectedSpirit.contracted(state.spiritContractMask());
        boolean unlocked = selectedSpirit.unlocked(state.training(), state.rings(), state.spiritContractMask());
        spiritToggleButton.visible = summoned || unlocked;
        spiritToggleButton.active = spiritToggleButton.visible;
        spiritToggleButton.setMessage(Component.translatable(summoned ? "screen.dragonking.spirit_dismiss"
            : "screen.dragonking.spirit_summon"));
        spiritBondButton.visible = contracted || canContract(selectedSpirit, state);
        if (contracted) {
            if (selectedSpirit.carriedSlots().length == 0) {
                spiritBondButton.visible = false;
                spiritBondButton.active = false;
            } else {
                int cost = SpiritSoulKind.bondAscensionCost(state.training());
                var growing = new java.util.StringJoiner(", ");
                for (int slot : selectedSpirit.carriedSlots()) {
                    RingSlot ring = state.rings()[slot];
                    if (ring.occupied() && ring.years() < Integer.MAX_VALUE) growing.add(Integer.toString(slot + 1));
                }
                spiritBondButton.active = growing.length() > 0 && state.ascensionEnergy() >= cost
                    && ClientSoulState.absorptionRemaining() == 0;
                spiritBondButton.setMessage(Component.translatable("screen.dragonking.spirit_bond"));
                Component rings = growing.length() == 0
                    ? Component.translatable("progression.dragonking.bond.no_growth")
                    : Component.translatable("screen.dragonking.spirit_bond_rings", growing.toString());
                spiritBondButton.setTooltipMessage(rings.copy().append("\n").append(Component.translatable(
                    "screen.dragonking.spirit_bond_energy", state.ascensionEnergy(), cost)));
            }
        } else {
            spiritBondButton.active = spiritBondButton.visible;
            spiritBondButton.setMessage(Component.translatable("screen.dragonking.spirit_contract"));
            boolean waived = state.training() || minecraft != null && minecraft.player != null && minecraft.player.isCreative();
            spiritBondButton.setTooltipMessage(Component.translatable(waived ? "screen.dragonking.spirit_contract_free"
                : "screen.dragonking.spirit_contract_cost", selectedSpirit.crystalCost()));
        }
        for (BoneSlotButton button : boneButtons) button.updateBone(state);
        for (SpiritCardButton button : spiritCards) button.updateSpirit(state);
    }

    private static boolean canContract(SpiritSoulKind kind, OwnerState state) {
        return kind.eligibleForManualContract(state.training(), state.rank(), state.spiritPower(), state.rings());
    }

    private static Component ringRange(SpiritSoulKind kind) {
        int[] slots = kind.carriedSlots();
        if (slots.length == 0) return Component.translatable("screen.dragonking.spirit_companion_only");
        return Component.translatable(slots.length == 1 ? "screen.dragonking.spirit_ring"
            : "screen.dragonking.spirit_ring_range", slots[0] + 1, slots[slots.length - 1] + 1);
    }

    private static Component spiritText(String type, SpiritSoulKind kind) {
        return Component.translatable("screen.dragonking.spirit." + type + "." + kind.id());
    }

    private Component previewToggle() {
        return Component.translatable(showcase ? "screen.dragonking.my_rings" : "screen.dragonking.preview_rings");
    }

    private int viewportBottom() { return boneRowTop() - (ClientSoulState.resources().battleArmorWord() > 0 ? 74 : 64); }

    private int boneRowTop() { return bodyBottom - (activeTab == WorkspaceTab.SOUL_GEAR ? 52 : 23); }

    private RingAgeTier visibleTier(int slot) {
        var state = ClientSoulState.resources();
        if (system == System.BLUE_SILVER) return state.rings()[slot].tier();
        return slot < SoulRingRenderer.bloodlineRingCount(state.bloodlineSeals()) ? RingAgeTier.BLOODLINE_GOLD : RingAgeTier.NONE;
    }

    private Component inspectorToggle() {
        return Component.translatable(checklist ? "screen.dragonking.details" : "screen.dragonking.checklist");
    }

    private void select(System next, int slot) {
        system = next;
        selected = slot;
        checklist = false;
        scroll = 0;
        ClientSoulState.select(next, slot);
        checklistButton.setMessage(inspectorToggle());
        for (SkillButton button : skillButtons) button.updateMessage();
        updateActions();
    }

    @Override
    @SuppressWarnings("deprecation") // Batch the 1.20.1 GUI fills for each decorative layer.
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        int right = left + panelWidth;
        int bottom = top + panelHeight;
        graphics.drawManaged(() -> {
            graphics.fill(left + 3, top + 4, right + 5, bottom + 6, 0xc0050509);
            graphics.fill(left, top, right, bottom, BRASS);
            graphics.fill(left + 1, top + 1, right - 1, bottom - 1, 0xff3f2c28);
            graphics.fill(left + 3, top + 3, right - 3, bottom - 3, ONYX);
            graphics.fillGradient(left + 4, top + 4, right - 4, top + 23, 0xff292334, 0xff11131b);
            graphics.hLine(left + 7, right - 8, top + 23, BRASS);
            headerCrest(graphics, width / 2, top + 5, Math.min(panelWidth / 2 - 19, font.width(title) / 2 + 27));
            frameCorners(graphics, left + 1, top + 1, right - 1, bottom - 1, 18, SAPPHIRE, ICE);

            graphics.fillGradient(left + 7, bodyTop, dollRight - 1, bodyBottom, 0xff0c1124, 0xff070810);
            if (activeTab == WorkspaceTab.SKILLS) {
                graphics.fill(dollRight + 1, bodyTop, gridRight - 1, bodyBottom, 0xff15131f);
                graphics.fill(gridRight + 1, bodyTop, right - 7, bodyBottom, 0xff171321);
                graphics.vLine(gridRight, bodyTop, bodyBottom, LINE);
            } else {
                graphics.fill(dollRight + 1, bodyTop, right - 7, bodyBottom, 0xff15131f);
                graphics.hLine(gearX(), gearEnd() - 1,
                    activeTab == WorkspaceTab.SOUL_GEAR ? gearSplitY() : cultivationY(75), BRASS);
            }
            graphics.vLine(dollRight, bodyTop, bodyBottom, LINE);
            graphics.hLine(left + 7, right - 8, bodyBottom, BRASS);
        });
        graphics.drawCenteredString(font, title, width / 2, top + 10, GOLD);
        renderDoll(graphics, mouseX, mouseY, partial);
        int viewportBottom = viewportBottom();
        if (viewportBottom - bodyTop >= 16) {
            graphics.drawManaged(() -> {
                graphics.renderOutline(left + 7, bodyTop, dollRight - left - 8, viewportBottom - bodyTop, BRASS_SHADOW);
                frameCorners(graphics, left + 7, bodyTop, dollRight - 1, viewportBottom, 12, 0xff38727c, 0xff9addca);
            });
        }
        renderDollFooter(graphics);
        if (activeTab == WorkspaceTab.SKILLS) renderInspector(graphics, right);
        else if (activeTab == WorkspaceTab.SOUL_GEAR) renderSoulGear(graphics);
        else renderCultivation(graphics);
        updateActions();
        super.render(graphics, mouseX, mouseY, partial);
    }

    private void renderCultivation(GuiGraphics graphics) {
        OwnerState state = ClientSoulState.resources();
        SpiritRealm realm = SpiritRealm.ofPower(state.spiritPower());
        SpiritRealm next = realm.next();
        int x = gearX(), end = gearEnd(), span = end - x;
        drawCultivationLabel(graphics, cultivationText(state.empressAwakened() ? "awakened" : "unawakened"), 2, span, GOLD);
        if (!state.empressAwakened()) {
            drawCultivationLabel(graphics, Component.translatable("progression.dragonking.empress_requirements"), 12, span, MUTED);
        }
        drawCultivationLabel(graphics, cultivationText("spirit", state.spiritPower(), Component.translatable(realm.key())), 23, span, ICE);
        int bar = cultivationY(33);
        float progress = next == null ? 1 : (float) (state.spiritPower() - realm.minPower()) / (next.minPower() - realm.minPower());
        graphics.fill(x, bar, end, bar + 4, 0xff322a43);
        int fill = Math.round(span * progress);
        if (fill > 0) graphics.fill(x, bar, x + fill, bar + 4, JADE);
        drawCultivationLabel(graphics, cultivationText("bonuses", realm.safeAgeBonus(), realm.forgeSweetBonus()), 38, span, MUTED);
        drawCultivationLabel(graphics, cultivationText(state.silverResonance() ? "silver_resonant" : "silver_locked"), 48, span,
            state.silverResonance() ? ICE : MUTED);
        drawCultivationLabel(graphics, Component.translatable(selectedArt.key() + ".detail"), 123, span, PAPER);
    }

    private void drawCultivationLabel(GuiGraphics graphics, Component message, int offset, int span, int color) {
        SoulCombatHudOverlay.drawFittedLabel(graphics, message, gearX(), cultivationY(offset), span, color, false);
    }

    private void renderDoll(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        assert minecraft != null;
        var player = minecraft.player;
        if (player == null) return;
        int x = (left + 7 + dollRight) / 2;
        int inset = 9;
        int viewportBottom = viewportBottom();
        drawCultivationStats(graphics, left + inset, dollRight - left - 2 * inset - 2, viewportBottom, partial);
        if (viewportBottom - bodyTop < 16) return;
        int foot = viewportBottom - Math.min(14, (viewportBottom - bodyTop) / 5);
        int sceneHeight = Math.max(1, foot - bodyTop - 6);
        int sceneWidth = dollRight - left - 13;
        int scale = Math.max(1, Math.min((int) (sceneWidth / 3.45), (int) (sceneHeight * .72 / 2.55)));
        float dragonScale = Math.max(.15f, Math.min(sceneWidth / 9.4f, sceneHeight * .90f / 12.1f));
        if (previewEffects == null) previewEffects = VfxGeometry.orderedBatches();
        float time = minecraft.level == null ? 0 : minecraft.level.getGameTime() % 72000L + partial;
        graphics.enableScissor(left + 7, bodyTop + 1, dollRight - 1, viewportBottom);
        graphics.flush();
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 112);
        float fogStart = RenderSystem.getShaderFogStart();
        float fogEnd = RenderSystem.getShaderFogEnd();
        try {
            ExternalSoulBoneFeatureRenderer.drawDoll(() -> InventoryScreen.renderEntityInInventoryFollowsMouse(
                graphics, x, foot, scale, x - mouseX, foot - scale - mouseY, player));
            RenderSystem.setShaderFogStart(100_000);
            RenderSystem.setShaderFogEnd(200_000);
            VfxShaders.setFrameTime(time / 20f);
            VfxBloomPipeline.drawWithBloom(previewEffects,
                () -> drawShowcase(pose, x, foot, scale, dragonScale, sceneWidth, sceneHeight, time));
        } finally {
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
            pose.popPose();
            graphics.disableScissor();
        }
    }

    private void renderDollFooter(GuiGraphics graphics) {
        var state = ClientSoulState.resources();
        int x = left + 9;
        int y = boneRowTop();
        int span = dollRight - x - 9;
        var meta = Component.translatable("screen.dragonking.doll_meta", state.ascensionEnergy(),
            Component.translatable(state.blacksmithRank().key()));
        SoulCombatHudOverlay.drawFittedLabel(graphics, meta, x, y, span, GOLD, false);
        SoulBoneType external = state.equippedExternalBone();
        Component resonance;
        if (external != SoulBoneType.NONE) {
            resonance = Component.translatable("soul_bone.dragonking.resonance_external", state.boneCount(), SoulBoneSlot.COUNT,
                Component.translatable("soul_bone.dragonking.badge." + external.id));
        } else if (state.summonedSpirit() != SpiritSoulKind.NONE) {
            resonance = Component.translatable("soul_bone.dragonking.resonance_external", state.boneCount(), SoulBoneSlot.COUNT,
                Component.translatable(state.summonedSpirit().translationKey(state.spiritEvolution())));
        } else {
            resonance = Component.translatable("soul_bone.dragonking.resonance", state.boneCount(), SoulBoneSlot.COUNT);
        }
        SoulCombatHudOverlay.drawFittedLabel(graphics, resonance, x, y + 11, span, external == SoulBoneType.NONE ? ICE : JADE, false);
        if (activeTab == WorkspaceTab.SOUL_GEAR) {
            var vault = Component.translatable("screen.dragonking.armor_vault", state.vaultPieceCount());
            SoulCombatHudOverlay.drawFittedLabel(graphics, vault, x, bodyBottom - 30, span,
                state.hasVaultArmor() ? GOLD : MUTED, false);
        }
    }

    private void renderSoulGear(GuiGraphics graphics) {
        var state = ClientSoulState.resources();
        int x = gearX();
        int end = gearEnd();
        int span = end - x;
        int split = gearSplitY();
        int boneHeader = bodyTop + 4;
        graphics.drawString(font, Component.translatable("screen.dragonking.bone_section"), x, boneHeader, GOLD);
        var count = Component.literal(state.boneCount() + "/" + SoulBoneSlot.COUNT);
        SoulCombatHudOverlay.drawFittedLabel(graphics, count, x, boneHeader, span,
            state.boneCount() == SoulBoneSlot.COUNT ? JADE : ICE, true);
        graphics.hLine(x, end - 1, boneHeader + 9, BRASS);
        graphics.vLine(boneDetailX() - 4, bodyTop + 16, split - 3, LINE);
        renderBoneDetails(graphics, state);

        int spiritHeader = split + 3;
        var heading = Component.translatable("screen.dragonking.spirit_section");
        graphics.drawString(font, heading, x, spiritHeader, GOLD);
        int forgeX = x + font.width(heading) + 6;
        var rank = state.blacksmithRank();
        var forgeSummary = Component.translatable("screen.dragonking.forge_summary", Component.translatable(rank.key()), state.forgedCount());
        SoulCombatHudOverlay.drawFittedLabel(graphics, forgeSummary, forgeX, spiritHeader, end - forgeX, ICE, true);

        int detailsY = spiritCards[0].getY() + spiritCards[0].getHeight() + 3;
        int actionX = spiritToggleButton.visible ? spiritToggleButton.getX()
            : spiritBondButton.visible ? spiritBondButton.getX() : end;
        int detailsWidth = actionX - x - 5;
        int perksY = bodyBottom - 10;
        var description = spiritText("desc", selectedSpirit);
        if (perksY - detailsY >= 2 * ROW) {
            drawWrappedDetail(graphics, description, x, detailsY, detailsWidth, perksY - 1, PAPER);
        } else {
            SoulCombatHudOverlay.drawFittedLabel(graphics, description, x, detailsY, detailsWidth, PAPER, false);
        }
        var perks = Component.translatable("screen.dragonking.forge_bonus_hint", rank.sweetBonus(),
            rank.bonusIngotPercent(), rank.soulCostReduction());
        SoulCombatHudOverlay.drawFittedLabel(graphics, perks, x, perksY, detailsWidth, MUTED, false);
    }

    private void renderBoneDetails(GuiGraphics graphics, OwnerState state) {
        int x = boneDetailX();
        int y = bodyTop + 16;
        int width = gearEnd() - x;
        SoulBoneType bone = state.bone(selectedBoneSlot);
        var slot = Component.translatable(selectedBoneSlot.key());
        var name = bone == SoulBoneType.NONE ? Component.translatable("soul_bone.dragonking.empty", slot)
            : Component.translatable(bone.key);
        SoulCombatHudOverlay.drawFittedLabel(graphics, slot, x, y, width, GOLD, false);
        SoulCombatHudOverlay.drawFittedLabel(graphics, name, x, y + 10, width,
            bone == SoulBoneType.NONE ? MUTED : 0xff000000 | bone.accentColor, false);
        var detail = Component.translatable(bone == SoulBoneType.NONE ? "screen.dragonking.bone_fuse_hint" : bone.bonusKey());
        drawWrappedDetail(graphics, detail, x, y + 21, width, unequipBoneButton.getY() - 1, bone == SoulBoneType.NONE ? MUTED : PAPER);
    }

    private void drawWrappedDetail(GuiGraphics graphics, Component text, int x, int y, int width, int bottom, int color) {
        var lines = font.split(text, width);
        float scale = lines.size() * 10 <= bottom - y ? 1f : .75f;
        if (scale < 1f) lines = font.split(text, (int) (width / scale));
        graphics.enableScissor(x, y, x + width, bottom);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1);
        for (int i = 0; i < lines.size() && (i + 1) * 10 * scale <= bottom - y; i++) {
            graphics.drawString(font, lines.get(i), 0, i * 10, color);
        }
        pose.popPose();
        graphics.disableScissor();
    }

    private void drawCultivationStats(GuiGraphics graphics, int x, int width, int y, float partial) {
        var state = ClientSoulState.resources();
        Component rank = Component.translatable("progression.dragonking.rank", state.rank(), Component.translatable(SoulRealm.ofRank(state.rank()).key()));
        SoulCombatHudOverlay.drawFittedLabel(graphics, rank, x, y + 1, width, GOLD, false);
        Component xp = state.xpToNext() == 0 ? Component.translatable("progression.dragonking.maximum_rank")
            : state.coreBottleneck() ? Component.translatable("progression.dragonking.panel_core_bottleneck", state.soulCores() + 1)
            : state.bottleneck() ? (state.rank() >= 99
                ? Component.translatable("progression.dragonking.panel_god_bottleneck")
                : Component.translatable("progression.dragonking.panel_bottleneck", state.unlockedRings() + 1))
            : Component.translatable("progression.dragonking.xp", state.soulXp(), state.xpToNext());
        graphics.drawString(font, font.plainSubstrByWidth(xp.getString(), width), x, y + 11, state.bottleneck() ? AMBER : ICE);
        int fill = state.xpToNext() == 0 ? width : Mth.clamp(Math.round(width * (float) state.soulXp() / state.xpToNext()), 0, width);
        graphics.fill(x, y + 20, x + width, y + 22, LINE);
        if (fill > 0) graphics.fill(x, y + 20, x + fill, y + 22, state.bottleneck() ? AMBER : ICE);

        Component seals = Component.translatable("progression.dragonking.hud_seals", state.bloodlineSeals());
        int word = state.battleArmorWord();
        int nameWord = SoulCombatHudOverlay.armorNameWord(state);
        boolean unattuned = word == 0 && nameWord > 0 && !state.training() && state.rank() < BattleArmorHelper.requiredRank(nameWord);
        Component armor = BattleArmorHelper.setName(nameWord, state.customArmorName());
        graphics.drawString(font, font.plainSubstrByWidth(seals.getString(), width), x, y + 25, GOLD);
        int armorStart = font.width(seals) + 5;
        SoulCombatHudOverlay.drawFittedLabel(graphics, armor, x + armorStart, y + 25, width - armorStart,
            unattuned ? 0xff9d99b4 : PAPER, true);
        SoulCombatHudOverlay.drawBar(graphics, x, y + 34, width, Resource.SOUL_POWER, state.soul(),
            state.soulMax(), ClientSoulState.soulFill(partial), 0x48cfff);
        SoulCombatHudOverlay.drawBar(graphics, x, y + 48, width, Resource.BLOODLINE, state.bloodline(),
            state.bloodlineMax(), ClientSoulState.bloodlineFill(partial), 0xffc965);
        if (word > 0) SoulCombatHudOverlay.drawFittedLabel(graphics, BattleArmorHelper.badge(word), x, y + 63, width, ICE, false);
        else if (unattuned) {
            SoulCombatHudOverlay.drawFittedLabel(graphics, Component.translatable("progression.dragonking.armor.unattuned",
                BattleArmorHelper.requiredRank(nameWord)), x, y + 63, width, 0xffff9e82, false);
        }
    }

    private void drawShowcase(PoseStack pose, int x, int foot, int scale,
                              float dragonScale, int sceneWidth, int sceneHeight, float time) {
        var glow = VfxGeometry.hot(previewEffects);
        Vec3 facing = new Vec3(0, 0, 1);
        double reach = Math.max(sceneWidth, sceneHeight) * .75;
        VfxGeometry.softOrb(pose, glow, new Vec3(x - sceneWidth * .10, bodyTop + sceneHeight * .57, 29),
            facing, reach, 0x0c3cb6, .27f);
        VfxGeometry.softOrb(pose, glow, new Vec3(x + sceneWidth * .20, bodyTop + sceneHeight * .24, 29),
            facing, reach * .76, 0x98532a, .15f);
        for (int i = 0; i < 19; i++) {
            double angle = i * 2.39996;
            double drift = time * .027 + i;
            Vec3 star = new Vec3(x + sceneWidth * .40 * Math.cos(angle) + 1.6 * Math.sin(drift),
                bodyTop + sceneHeight * (.075 + .90 * ((i * 7 % 19) / 19.0)), 33);
            float glowAlpha = .18f + .24f * Mth.sin((float) (drift * .71)) * Mth.sin((float) (drift * .71));
            VfxGeometry.softOrb(pose, glow, star, facing, 1.3 + i % 4 * .48,
                i % 3 == 0 ? 0xffbd63 : 0x55a2f9, glowAlpha);
        }

        pose.pushPose();
        pose.translate(x, foot, 42);
        pose.scale(scale, -scale, 1);
        pose.mulPose(Axis.XP.rotationDegrees(22));
        pose.mulPose(Axis.YP.rotationDegrees(time * .65f));
        VfxGeometry.compassHalo(pose, previewEffects);
        pose.popPose();

        pose.pushPose();
        pose.translate(x + sceneWidth * .10, bodyTop + 4 + 14.15f * dragonScale, 42);
        pose.scale(dragonScale, -dragonScale, -dragonScale);
        pose.mulPose(Axis.YP.rotationDegrees(143));
        DragonPhantomRenderer.render(pose, previewEffects, time, .96f, .27f, 0, true);
        pose.popPose();

        pose.pushPose();
        pose.translate(x, foot, 45);
        pose.scale(scale * 1.12f, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(7));
        var state = ClientSoulState.resources();
        SoulRingRenderer.renderPanel(pose, previewEffects, system, selected, time, showcase,
            state.tiers(), state.bloodlineSeals());
        if (system == System.BLUE_SILVER) {
            boolean empress = showcase || state.empressAwakened();
            boolean goldVeins = empress || state.bloodlineSeals() >= 1 || SpiritSoulKind.JIN_YU.contracted(state.spiritContractMask());
            showcaseVines(pose, time, empress, goldVeins);
            if (empress) {
                pose.pushPose();
                pose.translate(0, 2.10, .05);
                pose.scale(1.36f, 1.36f, 1.36f);
                ManifestationRenderer.crown(pose, previewEffects, Vec3.ZERO, 0, time, 1);
                pose.popPose();
            }
            pose.pushPose();
            pose.translate(-.96, .50, -.52);
            pose.scale(1.25f, 1.25f, 1.25f);
            ManifestationRenderer.jinYu(pose, previewEffects, Vec3.ZERO, new Vec3(.28, 0, .96), time, .96f);
            pose.popPose();
        }
        pose.popPose();
    }

    private void showcaseVines(PoseStack pose, float time, boolean empress, boolean goldVeins) {
        Vec3 up = new Vec3(0, 1, 0);
        for (int i = 0; i < 2; i++) {
            int bank = i == 0 ? 1 : -1;
            double phase = time * .036 + i * 1.9;
            double height = 2.33 - .28 * i;
            DoubleFunction<Vec3> vine = f -> new Vec3(bank * (.51 + .51 * Math.sin(Math.PI * f)
                + .23 * Math.sin(9 * f + phase) * f), .04 + f * height, -.20 + .56 * Math.cos(8 * f + phase));
            int ribbon = empress ? (i == 0 ? 0x3e8fff : 0xffc56a) : (goldVeins && i == 1 ? 0xd9c255 : (i == 0 ? 0x2fb360 : 0x8dffb0));
            int highlight = empress ? (i == 0 ? 0xc8f5ff : 0xffcf69) : (goldVeins ? 0xffe47a : 0x8dffb0);
            VfxGeometry.flowRibbon(pose, previewEffects, 24, vine, up,
                f -> .029 + .084 * Math.sin(Math.PI * f), f -> Math.sin(Math.PI * f),
                3.35f, ribbon, .85f, true);
            for (int leaf = 1; leaf <= 6; leaf++) {
                double f = leaf / 7.0;
                Vec3 root = vine.apply(f);
                Vec3 tip = root.add(bank * (.17 + .06 * Math.sin(phase + leaf)), .14, .075);
                VfxGeometry.astralArmorPlate(pose, previewEffects, root, tip, new Vec3(0, .4, 1),
                    .074, .039, empress ? 0x276bef : 0x2fb360, highlight, .87f, false);
            }
        }
    }

    private void renderInspector(GuiGraphics graphics, int right) {
        int x = gridRight + 8;
        int end = right - 12;
        int span = Math.max(18, end - x - 2);
        int first = bodyTop + 19;
        int last = bodyBottom - (checklist ? 6 : 40);
        List<FormattedCharSequence> lines = new ArrayList<>();
        Component heading = Component.translatable(checklist ? "screen.dragonking.checklist" : "screen.dragonking.details");
        graphics.drawString(font, font.plainSubstrByWidth(heading.getString(), span), x, bodyTop + 6, GOLD);
        graphics.hLine(x, end, bodyTop + 15, BRASS);
        if (checklist) {
            for (System entry : System.values()) {
                wrapped(lines, soulName(entry), span, GOLD);
                for (int slot = 0; slot < 9; slot++) {
                    Skill skill = SoulSkillRegistry.get(entry, slot);
                    wrapped(lines, Component.translatable(skill.key("name")).append(" · ").append(ClientSoulState.unlockLabel(skill, false)),
                        span, ClientSoulState.canCast(skill) ? PAPER : AMBER);
                }
                lines.add(FormattedCharSequence.EMPTY);
            }
        } else {
            Skill skill = selectedSkill();
            var state = ClientSoulState.resources();
            wrapped(lines, Component.translatable(skill.key("name")).withStyle(ChatFormatting.BOLD), span, GOLD);
            if (showcase) {
                wrapped(lines, Component.translatable("screen.dragonking.ring", selected + 1, Component.translatable(skill.tier().key())),
                    span, skill.tier().color);
                wrapped(lines, Component.translatable(skill.key("age")), span, MUTED);
                wrapped(lines, Component.translatable(skill.key("origin")), span, MUTED);
            }
            if (system == System.BLUE_SILVER) renderRingDetails(lines, span);
            wrapped(lines, ClientSoulState.unlockLabel(skill, false), span, ClientSoulState.canCast(skill) ? JADE : AMBER);
            wrapped(lines, Component.translatable("screen.dragonking.stats", String.format(Locale.ROOT, "%.1f", state.skillCost(skill)),
                Component.translatable(skill.resource().key()), seconds(displayCooldown(state, skill))), span, PAPER);
            int remaining = ClientSoulState.cooldown(skill);
            if (remaining > 0) wrapped(lines, Component.translatable("screen.dragonking.cooldown_remaining", seconds(remaining)), span, AMBER);
            wrapped(lines, SkillReadout.summary(skill, false), span, PAPER);
            if (skill.damage() > 0 && skill.durationTicks() > 0) {
                wrapped(lines, Component.translatable("screen.dragonking.duration", seconds(skill.durationTicks())), span, MUTED);
            } else if (skill.damage() > 0 && skill.effectTicks() > 0) {
                wrapped(lines, Component.translatable("screen.dragonking.effect_duration", seconds(skill.effectTicks())), span, MUTED);
            }
            wrapped(lines, Component.translatable(skill.key("role")), span, PAPER);
            wrapped(lines, Component.translatable(skill.key("range")), span, MUTED);
            wrapped(lines, Component.translatable(skill.key("desc")), span, PAPER);
            if (system == System.GOLDEN_DRAGON && !showcase) {
                lines.add(FormattedCharSequence.EMPTY);
                renderRingDetails(lines, span);
            }
        }
        maxScroll = Math.max(0, lines.size() * ROW - (last - first));
        scroll = Mth.clamp(scroll, 0, maxScroll);
        graphics.enableScissor(x, first, end, last);
        int lineY = first - scroll;
        for (var line : lines) {
            if (lineY + ROW >= first && lineY < last) graphics.drawString(font, line, x, lineY, PAPER);
            lineY += ROW;
        }
        graphics.disableScissor();
        if (maxScroll > 0) {
            int track = last - first;
            int thumb = Math.max(9, track * track / (track + maxScroll));
            int offset = (track - thumb) * scroll / maxScroll;
            graphics.fill(end + 1, first, end + 2, last, 0xff463243);
            graphics.fill(end + 1, first + offset, end + 2, first + offset + thumb, BRASS);
        }
    }

    private static String seconds(int ticks) { return Float.toString(ticks / 20f); }

    private void renderRingDetails(List<FormattedCharSequence> lines, int span) {
        var state = ClientSoulState.resources();
        if (system == System.GOLDEN_DRAGON) {
            RingAgeTier tier = visibleTier(selected);
            if (tier != RingAgeTier.NONE) wrapped(lines, Component.translatable(tier.key()), span, tier.highlightColor);
            return;
        }

        RingSlot ring = state.rings()[selected];
        RingAgeTier tier = ring.tier();
        if (!showcase && ring.occupied()) {
            wrapped(lines, Component.translatable("progression.dragonking.ring_age", Component.translatable(tier.key()), ring.years()),
                span, tier.highlightColor);
        }
        wrapped(lines, Component.translatable("screen.dragonking.ascension_energy", state.ascensionEnergy()), span, ICE);
        if (ring.occupied()) {
            wrapped(lines, ascensionHint(state, ring), span, MUTED);
        }
        if (showcase) return;
        if (ring.occupied()) {
            wrapped(lines, Component.translatable("progression.dragonking.ring_origin", ring.originName()), span, MUTED);
            if (ring.thunderAffinity()) wrapped(lines, Component.translatable("progression.dragonking.thunder_affinity"), span, ICE);
        } else {
            wrapped(lines, Component.translatable("progression.dragonking.ring_empty", selected + 1), span, MUTED);
            wrapped(lines, state.training()
                ? Component.translatable("screen.dragonking.safe_age_training")
                : Component.translatable("screen.dragonking.safe_age_limit", selected + 1, ascensionLimit(state)), span, JADE);
        }
        if (selected >= 2) {
            wrapped(lines, Component.translatable("progression.dragonking.passive." + (selected + 1)), span,
                tier == RingAgeTier.NONE ? MUTED : JADE);
        }
    }

    private static int ascensionCost(OwnerState state) { return state.training() ? 50 : 100; }

    private int ascensionLimit(OwnerState state) {
        return state.training() ? Integer.MAX_VALUE
            : RingAgeTier.safeAgeLimit(selected, state.rank(), state.bloodlineSeals(), state.battleArmorWord(),
                state.spiritPower(), state.whaleGlueBonus());
    }

    private Component ascensionHint(OwnerState state, RingSlot ring) {
        int limit = ascensionLimit(state);
        if (ring.years() >= limit) return Component.translatable("progression.dragonking.ascension.safe_limit", limit);
        int growth = Math.min(Math.max(100, ring.years() / 10), limit - ring.years());
        RingAgeTier result = ring.tier().afterEvolution(ring.years() + growth);
        return Component.translatable("screen.dragonking.ascend_hint", ascensionCost(state), growth, Component.translatable(result.key()));
    }

    private Component ascensionTooltip(OwnerState state, RingSlot ring) {
        if (!ring.occupied()) return Component.translatable("progression.dragonking.ascension.empty", selected + 1);
        if (ring.years() == Integer.MAX_VALUE) return Component.translatable("progression.dragonking.ascension.max_age", selected + 1);
        return Component.translatable("screen.dragonking.ascension_energy", state.ascensionEnergy()).append("\n")
            .append(ascensionHint(state, ring));
    }

    private int displayCooldown(OwnerState state, Skill skill) {
        int cd = state.skillCooldown(skill);
        if (minecraft == null || minecraft.player == null) return cd;
        int traitCd = Math.min(25, BattleArmorHelper.traitCooldownBonus(minecraft.player));
        return traitCd > 0 ? Math.max(1, Math.round(cd * (1f - traitCd / 100f))) : cd;
    }

    private void wrapped(List<FormattedCharSequence> lines, Component text, int span, int color) {
        lines.addAll(font.split(text.copy().withStyle(style -> style.withColor(color & 0xffffff)), span));
    }

    private static void headerCrest(GuiGraphics graphics, int center, int y, int reach) {
        if (reach < 12) return;
        for (int row = 0; row < 17; row++) {
            int half = reach - Math.abs(8 - row);
            int edge = row < 8 ? GOLD : BRASS;
            graphics.fill(center - half, y + row, center + half + 1, y + row + 1, edge);
            if (row > 0 && row < 16) {
                graphics.fill(center - half + 1, y + row, center + half, y + row + 1, BRASS_SHADOW);
                graphics.fill(center - half + 3, y + row, center + half - 2, y + row + 1,
                    row < 8 ? 0xff332735 : 0xff1c1926);
            }
        }
        gem(graphics, center - reach, y + 8, SAPPHIRE, ICE);
        gem(graphics, center + reach, y + 8, SAPPHIRE, ICE);
    }

    private static void frameCorners(GuiGraphics graphics, int left, int top, int right, int bottom,
                                     int length, int gemColor, int highlight) {
        length = Math.min(length, Math.min(right - left, bottom - top) / 2);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int x = sx > 0 ? left : right;
                int y = sy > 0 ? top : bottom;
                inset(graphics, x, y, sx, sy, 0, 0, length, 4, BRASS_SHADOW);
                inset(graphics, x, y, sx, sy, 0, 0, 4, length, BRASS_SHADOW);
                inset(graphics, x, y, sx, sy, 3, 1, length - 3, 1, GOLD);
                inset(graphics, x, y, sx, sy, 1, 3, 1, length - 3, BRASS);
                inset(graphics, x, y, sx, sy, 5, 3, length - 7, 1, BRASS);
                inset(graphics, x, y, sx, sy, 3, 5, 1, length - 7, BRASS);
                inset(graphics, x, y, sx, sy, 4, 4, 3, 2, BRASS);
                inset(graphics, x, y, sx, sy, 6, 5, 2, 1, GOLD);
                inset(graphics, x, y, sx, sy, 5, 6, 1, 2, GOLD);
                gem(graphics, x + sx * 3 - (sx < 0 ? 1 : 0), y + sy * 3 - (sy < 0 ? 1 : 0), gemColor, highlight);
            }
        }
    }

    private static void inset(GuiGraphics graphics, int x, int y, int sx, int sy, int u, int v,
                              int w, int h, int color) {
        int x1 = x + sx * u, x2 = x + sx * (u + w);
        int y1 = y + sy * v, y2 = y + sy * (v + h);
        graphics.fill(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2), Math.max(y1, y2), color);
    }

    private static void gem(GuiGraphics graphics, int x, int y, int color, int highlight) {
        graphics.fill(x - 1, y - 2, x + 2, y + 3, BRASS_SHADOW);
        graphics.fill(x - 2, y - 1, x + 3, y + 2, BRASS);
        graphics.fill(x - 1, y - 1, x + 2, y + 2, color);
        graphics.fill(x - 1, y - 1, x + 1, y, highlight);
        graphics.fill(x, y, x + 1, y + 1, highlight);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (activeTab == WorkspaceTab.SKILLS && delta != 0 && x >= gridRight && x <= left + panelWidth && y >= bodyTop && y <= bodyBottom) {
            scroll = Mth.clamp(scroll - (int) Math.copySign(ROW * 3, delta), 0, maxScroll);
            return true;
        }
        return super.mouseScrolled(x, y, delta);
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (DragonKingClientMod.panel.matches(key, scancode)) {
            onClose();
            return true;
        }
        if (activeTab == WorkspaceTab.SKILLS
            && (key == org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN || key == org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_UP)) {
            scroll = Mth.clamp(scroll + (key == org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN ? 55 : -55), 0, maxScroll);
            return true;
        }
        return super.keyPressed(key, scancode, modifiers);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private final class PanelButton extends Button {
        private final java.util.function.BooleanSupplier highlighted;
        private Component tooltipMessage;

        private PanelButton(int x, int y, int width, int height, Component message, OnPress press,
                            java.util.function.BooleanSupplier highlighted) {
            super(x, y, width, height, message, press, DEFAULT_NARRATION);
            this.highlighted = highlighted;
        }

        private void setTooltipMessage(Component message) {
            if (Objects.equals(tooltipMessage, message)) return;
            tooltipMessage = message;
            setTooltip(message == null ? null : Tooltip.create(message));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
            int x = getX(), y = getY();
            boolean lit = highlighted.getAsBoolean();
            panelButtonFrame(graphics, x, y, getWidth(), getHeight(), active && isHoveredOrFocused(), lit);
            int labelWidth = Math.min(font.width(getMessage()), getWidth() - 4);
            SoulCombatHudOverlay.drawFittedLabel(graphics, getMessage(), x + (getWidth() - labelWidth) / 2,
                y + (getHeight() - 8) / 2, labelWidth, !active ? MUTED : lit ? GOLD : PAPER, false);
        }
    }

    private static void panelButtonFrame(GuiGraphics graphics, int x, int y, int width, int height, boolean focused, boolean lit) {
        graphics.fill(x, y, x + width, y + height, focused ? GOLD : lit ? BRASS : LINE);
        graphics.fillGradient(x + 1, y + 1, x + width - 1, y + height - 1,
            lit ? 0xff4d3127 : 0xff262132, lit ? 0xff2e2022 : 0xff15131c);
    }

    private final class TangArtCardButton extends Button {
        private final TangSectArt art;

        private TangArtCardButton(int x, int y, int width, int height, TangSectArt art) {
            super(x, y, width, height, Component.translatable(art.key()), button -> {
                selectedArt = art;
                updateActions();
            }, DEFAULT_NARRATION);
            this.art = art;
            setTooltip(Tooltip.create(Component.translatable(art.key() + ".description")));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
            OwnerState state = ClientSoulState.resources();
            int x = getX(), y = getY(), width = getWidth();
            boolean unlocked = art.unlocked(state.rank(), state.training());
            boolean jadeActive = art == TangSectArt.MYSTERIOUS_JADE_HAND && state.jadeHandActive();
            int cooldown = ClientSoulState.cooldown(art);
            boolean lit = selectedArt == art;
            panelButtonFrame(graphics, x, y, width, getHeight(), isHoveredOrFocused(), lit);
            SoulCombatHudOverlay.drawFittedLabel(graphics, getMessage(), x + 4, y + 3, (width - 10) / 2, lit ? GOLD : PAPER, false);
            Component status = !unlocked ? cultivationText("locked") : jadeActive ? cultivationText("active")
                : cooldown > 0 ? cultivationText("cooldown", (cooldown + 19) / 20) : cultivationText("ready");
            SoulCombatHudOverlay.drawFittedLabel(graphics, cultivationText("art_status", art.requiredRank(), status),
                x + width / 2, y + 3, width / 2 - 4, unlocked && cooldown == 0 ? JADE : MUTED, true);
        }
    }

    private final class BoneSlotButton extends Button {
        private final SoulBoneSlot slot;
        private final Component label;
        private SoulBoneType bone;

        private BoneSlotButton(int x, int y, int width, int height, SoulBoneSlot slot) {
            super(x, y, width, height, Component.translatable(slot.key()), button -> {
                selectedBoneSlot = slot;
                updateActions();
            }, DEFAULT_NARRATION);
            this.slot = slot;
            label = Component.translatable(slot.key() + ".short");
        }

        private void updateBone(OwnerState state) {
            SoulBoneType equipped = state.bone(slot);
            if (bone == equipped) return;
            bone = equipped;
            Component tooltip = bone == SoulBoneType.NONE
                ? Component.translatable("soul_bone.dragonking.empty", getMessage())
                : Component.translatable(bone.key).append("\n").append(Component.translatable(bone.bonusKey()));
            setTooltip(Tooltip.create(tooltip));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean fused = bone != SoulBoneType.NONE;
            int edge = slot == selectedBoneSlot ? GOLD : fused ? 0xff000000 | bone.coreColor : LINE;
            graphics.fill(x, y, x + w, y + h, edge);
            graphics.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1,
                isHoveredOrFocused() ? 0xff413448 : 0xff252135, 0xff161420);
            int space = w - (fused ? 9 : 0);
            int labelWidth = Math.min(font.width(label), space - 4);
            SoulCombatHudOverlay.drawFittedLabel(graphics, label, x + (space - labelWidth) / 2, y + (h - 8) / 2,
                labelWidth, fused || slot == selectedBoneSlot ? PAPER : MUTED, false);
            if (fused) gem(graphics, x + w - 5, y + h / 2, 0xff000000 | bone.coreColor, 0xff000000 | bone.accentColor);
        }
    }

    private final class SpiritCardButton extends Button {
        private final SpiritSoulKind kind;
        private final Component label;
        private final Component range;
        private Component status;
        private boolean summoned;
        private boolean contracted;
        private boolean eligible;

        private SpiritCardButton(int x, int y, int width, int height, SpiritSoulKind kind) {
            super(x, y, width, height, Component.translatable(kind.translationKey()), button -> {
                selectedSpirit = kind;
                updateActions();
            }, DEFAULT_NARRATION);
            this.kind = kind;
            label = spiritText("short", kind);
            range = ringRange(kind);
        }

        private void updateSpirit(OwnerState state) {
            boolean nowSummoned = state.summonedSpirit() == kind;
            boolean nowContracted = kind.contracted(state.spiritContractMask());
            boolean nowEligible = canContract(kind, state);
            if (status != null && summoned == nowSummoned && contracted == nowContracted && eligible == nowEligible) return;
            summoned = nowSummoned;
            contracted = nowContracted;
            eligible = nowEligible;
            status = Component.translatable(contracted ? "screen.dragonking.spirit_contracted"
                : eligible ? "screen.dragonking.spirit_eligible" : "screen.dragonking.spirit_unavailable");
            var tooltip = getMessage().copy().append("\n").append(status).append(" · ").append(range);
            if (!contracted && !eligible) tooltip.append("\n").append(spiritText("contract_req", kind));
            setTooltip(Tooltip.create(tooltip.append("\n").append(spiritText("desc", kind))));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            int edge = kind == selectedSpirit ? GOLD : summoned ? JADE : contracted || eligible ? BRASS : LINE;
            graphics.fill(x, y, x + w, y + h, edge);
            graphics.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1,
                isHoveredOrFocused() ? 0xff453648 : 0xff2a2439, 0xff171522);
            int labelColor = kind == selectedSpirit ? GOLD : PAPER;
            int statusColor = contracted ? JADE : eligible ? ICE : MUTED;
            int labelY = y + (h - 25) / 2;
            drawCardLabel(graphics, label, x, labelY, w, labelColor);
            drawCardLabel(graphics, status, x, labelY + 8, w, statusColor);
            drawCardLabel(graphics, range, x, labelY + 16, w, MUTED);
        }

        private void drawCardLabel(GuiGraphics graphics, Component text, int x, int y, int w, int color) {
            int labelWidth = Math.min(font.width(text), w - 4);
            SoulCombatHudOverlay.drawFittedLabel(graphics, text, x + (w - labelWidth) / 2, y, labelWidth, color, false);
        }
    }

    private final class SkillButton extends Button {
        private final int slot;
        private boolean unlocked;
        private Component tooltipSummary;

        private SkillButton(int x, int y, int size, int slot) {
            super(x, y, size, size, Component.empty(), button -> select(system, slot), DEFAULT_NARRATION);
            this.slot = slot;
            updateMessage();
        }

        private void updateMessage() {
            Skill skill = SoulSkillRegistry.get(system, slot);
            var label = Component.translatable(skill.key("name"));
            unlocked = ClientSoulState.canCast(skill);
            label.append(" · ").append(ClientSoulState.unlockLabel(skill, false));
            setMessage(label);
            tooltipSummary = null;
            updateTooltip(skill);
        }

        private void updateTooltip(Skill skill) {
            Component summary = SkillReadout.summary(skill, false);
            if (summary.equals(tooltipSummary)) return;
            tooltipSummary = summary;
            setTooltip(Tooltip.create(getMessage().copy().append("\n").append(summary)));
        }

        @Override
        @SuppressWarnings("deprecation")
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
            Skill skill = SoulSkillRegistry.get(system, slot);
            if (unlocked != ClientSoulState.canCast(skill)) updateMessage();
            else if (isHoveredOrFocused()) updateTooltip(skill);
            int x = getX(), y = getY(), d = getWidth();
            RingAgeTier tier = visibleTier(slot);
            int edge = tier == RingAgeTier.NONE ? LINE : 0xff000000 | tier.highlightColor;
            if (showcase) edge = 0xff000000 | skill.tier().color;
            int ringEdge = edge;
            graphics.fill(x, y, x + d, y + d, ringEdge);
            graphics.fill(x + 1, y + 1, x + d - 1, y + d - 1, ONYX);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            graphics.blit(skill.icon(), x + 2, y + 2, d - 4, d - 4, 0, 0, 32, 32, 32, 32);
            if (!unlocked) {
                graphics.fill(x + 2, y + 2, x + d - 2, y + d - 2, 0x9910131d);
                Component badge = ClientSoulState.unlockLabel(skill, true);
                int badgeWidth = Math.min(font.width(badge), d - 4);
                SoulCombatHudOverlay.drawFittedLabel(graphics, badge, x + (d - badgeWidth) / 2,
                    y + (d - 8) / 2, badgeWidth, GOLD, false);
            }
            graphics.drawManaged(() -> {
                if (isHoveredOrFocused() || slot == selected) graphics.hLine(x + 2, x + d - 3, y + 1, GOLD);
                else graphics.hLine(x + 2, x + d - 3, y + 1, ringEdge);
                graphics.vLine(x + 1, y + 1, y + d - 2, 0xff50405b);
                graphics.hLine(x + 3, x + d - 4, y + d - 2,
                    ringEdge);
                int pipX = x + d - 4, pipY = y + 3;
                gem(graphics, pipX, pipY, unlocked ? 0xff34775d : AMBER, unlocked ? JADE : 0xffffe2a4);
            });
        }
    }
}
