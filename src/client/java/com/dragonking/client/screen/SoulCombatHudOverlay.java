package com.dragonking.client.screen;

import com.dragonking.ModEffects;
import com.dragonking.client.ClientSoulState;
import com.dragonking.client.DragonKingClientMod;
import com.dragonking.client.mixin.BossHealthOverlayAccessor;
import com.dragonking.client.render.SoulRingRenderer;
import com.dragonking.client.render.VfxGeometry;
import com.dragonking.combat.CastPhase;
import com.dragonking.combat.RingAgeTier;
import com.dragonking.combat.RingSlot;
import com.dragonking.combat.SoulRealm;
import com.dragonking.combat.SpiritRealm;
import com.dragonking.combat.SoulBoneType;
import com.dragonking.combat.SoulStateManager;
import com.dragonking.entity.SpiritRingOrbEntity;
import com.dragonking.entity.TargetHealth;
import com.dragonking.entity.beast.SpiritBeastEntity;
import com.dragonking.network.ModNetworking;
import com.dragonking.network.ModNetworking.OwnerState;
import com.dragonking.item.BattleArmorHelper;
import com.dragonking.combat.SoulSkillRegistry;
import com.dragonking.combat.SoulSkillRegistry.Buff;
import com.dragonking.combat.SoulSkillRegistry.Resource;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

public final class SoulCombatHudOverlay {
    private static final int BLUE = 0x22bcf0;
    private static final int GOLD = 0xf3be51;
    private static final int INSPECTION_RANGE = 28;
    private static final int INSPECTION_LINGER = 100;
    private static ClientLevel inspectionLevel;
    private static LivingEntity aimedTarget;
    private static SpiritRingOrbEntity nearbyOrb;
    private static int lastInspectedTargetId = -1;
    private static long lastInspectedUntil;

    private SoulCombatHudOverlay() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.INSPECT_TARGET, (client, handler, buffer, response) -> {
            int id = buffer.readVarInt();
            client.execute(() -> {
                if (client.getConnection() != handler || client.level == null) return;
                checkInspectionLevel(client.level);
                lastInspectedTargetId = id;
                lastInspectedUntil = inspectionLevel.getGameTime() + INSPECTION_LINGER;
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> checkInspectionLevel(null));
    }

    public static void tick(Minecraft client) {
        checkInspectionLevel(client.level);
        aimedTarget = null;
        nearbyOrb = null;
        var player = client.player;
        if (player == null || inspectionLevel == null || player.isSpectator() || client.options.hideGui || client.screen != null) return;
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(INSPECTION_RANGE));
        Vec3 visibleEnd = inspectionLevel.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE, player)).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(player, eye, visibleEnd, new AABB(eye, visibleEnd).inflate(1),
            entity -> entity.isPickable() && !entity.isSpectator(), eye.distanceToSqr(visibleEnd));
        if (hit != null && hit.getEntity() instanceof LivingEntity target && target.isAlive()
            && TargetHealth.isInspectable(target)) {
            aimedTarget = target;
        } else if (hit != null && hit.getEntity() instanceof SpiritRingOrbEntity orb && !orb.isRemoved()) {
            nearbyOrb = orb;
        }
        if (nearbyOrb == null) {
            var closeOrbs = inspectionLevel.getEntitiesOfClass(SpiritRingOrbEntity.class, player.getBoundingBox().inflate(4.75),
                orb -> !orb.isRemoved() && orb.absorbingBy() < 0 && player.distanceToSqr(orb) <= 4.75 * 4.75);
            double best = Double.MAX_VALUE;
            for (SpiritRingOrbEntity orb : closeOrbs) {
                double distSq = player.distanceToSqr(orb);
                if (distSq < best) {
                    best = distSq;
                    nearbyOrb = orb;
                }
            }
        }
    }

    private static void checkInspectionLevel(ClientLevel current) {
        if (inspectionLevel == current) return;
        inspectionLevel = current;
        aimedTarget = null;
        nearbyOrb = null;
        lastInspectedTargetId = -1;
        lastInspectedUntil = 0;
    }

    public static void render(GuiGraphics graphics, float partial) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.options.hideGui || client.player.isSpectator() || client.screen != null) return;
        int center = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() - 77;
        var resources = ClientSoulState.resources();
        float age = ClientSoulState.age(client.player, partial);
        var cast = ClientSoulState.localCast();
        if (cast != null) {
            float release = SoulRingRenderer.window(age, CastPhase.RELEASE.tick, CastPhase.RELEASE.tick + 3,
                CastPhase.IMPACT.tick - 4, CastPhase.IMPACT.tick + 4) * .055f;
            float landing = cast.tick() < CastPhase.IMPACT.tick ? 0
                : SoulRingRenderer.window(age, CastPhase.IMPACT.tick, CastPhase.IMPACT.tick + 4,
                    CastPhase.IMPACT.tick + 5, CastPhase.RECOVERY.tick) * .14f;
            float flash = Math.min(.14f, Math.max(release, landing) * client.options.screenEffectScale().get().floatValue());
            if (flash > 0) {
                int tint = switch (cast.combat()) {
                    case ENTANGLE, SPIKES -> 0x2a86ff;
                    case THUNDER -> 0xa48dc0;
                    case CLAW -> 0xd89b32;
                };
                graphics.flush();
                VfxGeometry.peripheralFlash(graphics.pose(), graphics.bufferSource(), graphics.guiWidth(), graphics.guiHeight(),
                    tint, flash);
            }
        }
        if (resources.bloodlineBerserkTicks() > 0) {
            float berserkPulse = (.06f + .04f * Mth.sin((client.player.tickCount + partial) * .35f))
                * client.options.screenEffectScale().get().floatValue();
            if (berserkPulse > 0) {
                graphics.flush();
                VfxGeometry.peripheralFlash(graphics.pose(), graphics.bufferSource(), graphics.guiWidth(), graphics.guiHeight(),
                    0xd92626, berserkPulse);
            }
        }
        drawTargetHealth(graphics, client);
        drawStoryTracker(graphics, client);
        drawMilestoneBanner(graphics, client);
        boolean narrow = graphics.guiWidth() < 410;
        int barWidth = narrow ? 104 : 121;
        int column = narrow ? 7 : center - 193;
        int soulY = narrow ? y - 19 : y;
        int bloodX = narrow ? graphics.guiWidth() - barWidth - 7 : column;
        drawBar(graphics, column, soulY, barWidth, Resource.SOUL_POWER, resources.soul(), resources.soulMax(),
            ClientSoulState.soulFill(partial), BLUE);
        drawBar(graphics, bloodX, narrow ? soulY : y + 18, barWidth, Resource.BLOODLINE, resources.bloodline(),
            resources.bloodlineMax(), ClientSoulState.bloodlineFill(partial), GOLD);
        drawProgression(graphics, resources, column, narrow ? bloodX : center + 70, soulY - 17, narrow ? soulY - 17 : y,
            barWidth, client.player.tickCount + partial);

        int setWord = resources.battleArmorWord();
        int nameWord = armorNameWord(resources);
        if (nameWord > 0) drawArmorBadge(graphics, resources, nameWord, setWord, column, soulY - 44, barWidth);
        SoulBoneType bone = resources.equippedExternalBone();
        if (bone != SoulBoneType.NONE) {
            int badgeY = soulY - 62;
            graphics.fill(column, badgeY, column + barWidth, badgeY + 12, 0xec171321);
            graphics.fill(column, badgeY, column + 2, badgeY + 12, 0xff000000 | bone.coreColor);
            drawFittedLabel(graphics, Component.translatable("soul_bone.dragonking.badge." + bone.id),
                column + 5, badgeY + 2, barWidth - 8, 0xff000000 | bone.accentColor, false);
        }
        int statusY = bone != SoulBoneType.NONE ? soulY - 76 : (nameWord > 0 ? soulY - 58 : soulY - 40);
        if (resources.mechaTier() > 0) {
            graphics.fill(column, statusY, column + barWidth, statusY + 12, 0xec111926);
            graphics.fill(column, statusY, column + 2, statusY + 12, resources.mechaTier() >= 2 ? 0xffff4d4d : 0xff4cc7ff);
            drawFittedLabel(graphics, Component.translatable("hud.dragonking.mecha." + resources.mechaTier()),
                column + 5, statusY + 2, barWidth - 8, 0xffa8e6ff, false);
            statusY -= 14;
        }
        if (resources.bloodlineBerserkTicks() > 0) {
            graphics.fill(column, statusY, column + barWidth, statusY + 12, 0xec280c12);
            graphics.fill(column, statusY, column + 2, statusY + 12, 0xffff3636);
            drawFittedLabel(graphics, Component.translatable("hud.dragonking.berserk"),
                column + 5, statusY + 2, barWidth - 8, 0xffff8f8f, false);
        }

        drawBuffs(graphics, resources.buffMask(), center, y - (narrow ? 69 : 34));

        int x = center - 60;
        for (int i = 0; i <= SoulSkillRegistry.HOTBAR_SIZE; i++) {
            boolean selected = i == SoulSkillRegistry.HOTBAR_SIZE;
            var skill = selected ? ClientSoulState.selectedSkill() : ClientSoulState.hotbarSkill(i);
            var key = selected ? DragonKingClientMod.selectedSkillKey() : DragonKingClientMod.hotbarKey(i);
            if (selected) x += 4;
            int remaining = ClientSoulState.cooldown(skill);
            boolean active = cast != null && cast.skillId().equals(skill.id()) && age < CastPhase.END;
            graphics.fill(x, y, x + 21, y + 19, active ? 0xffffd481 : selected ? 0xff6288ac : 0xff755332);
            graphics.fill(x + 1, y + 1, x + 20, y + 18, 0xec14131d);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            graphics.blit(skill.icon(), x + 3, y + 2, 15, 15, 0, 0, 32, 32, 32, 32);
            if (remaining > 0) {
                int wipe = Math.min(15, Mth.ceil(15f * remaining / skill.cooldownTicks()));
                graphics.fill(x + 3, y + 17 - wipe, x + 18, y + 17, 0xc90a0a11);
                graphics.drawCenteredString(client.font, Integer.toString((remaining + 19) / 20), x + 10, y + 5, 0xf5e8cc);
            }
            boolean unlocked = ClientSoulState.canCast(skill);
            if (!unlocked) {
                graphics.fill(x + 1, y + 1, x + 20, y + 18, 0xc6090a12);
                Component badge = ClientSoulState.unlockLabel(skill, true);
                int badgeWidth = Math.min(17, client.font.width(badge));
                drawFittedLabel(graphics, badge, x + (21 - badgeWidth) / 2, y + 6, badgeWidth, 0xd2c4ae, false);
            }
            if (selected && unlocked) {
                boolean status = age < CastPhase.END || resources.meditating() || resources.absorbingTicks() > 0;
                int left = narrow ? 112 : 7;
                int right = graphics.guiWidth() - left;
                Component label = SkillReadout.summary(skill, true);
                int width = Math.min(Math.min(108, right - left), client.font.width(label) + 10);
                if (width > 14) {
                    int labelX = Mth.clamp(x + 21 - width, left, right - width);
                    int labelY = y - (narrow ? 33 : status ? 49 : 16);
                    graphics.fill(labelX, labelY, labelX + width, labelY + 12, 0xec14131d);
                    drawFittedLabel(graphics, label, labelX + 5, labelY + 2, width - 10, 0xffe6bf, true);
                }
            }
            graphics.drawCenteredString(client.font, key.getTranslatedKeyMessage(), x + 10, y + 21,
                active ? 0xffd983 : 0xd2c4ae);
            x += 24;
        }
        if (age < CastPhase.END) {
            CastPhase phase = CastPhase.at((int) age);
            Component label = Component.translatable(phase.key());
            int width = 17 + client.font.width(label);
            int left = center - width / 2;
            if (narrow) y -= 39;
            graphics.fill(left, y - 16, left + width, y - 3, 0xec18121c);
            graphics.fill(left, y - 4, left + (int) (width * age / CastPhase.END), y - 3, 0xffdc9a51);
            graphics.drawCenteredString(client.font, label, center, y - 14, 0xffdf9e);
        } else if (resources.meditating() || resources.absorbingTicks() > 0) {
            int percent = 100 - ClientSoulState.absorptionRemaining() * 100 / SoulStateManager.ABSORPTION_TICKS;
            Component label = resources.meditating() ? Component.translatable("progression.dragonking.meditating")
                : Component.translatable("progression.dragonking.absorbing", percent);
            int half = (client.font.width(label) + 15) / 2;
            int top = y - (narrow ? 53 : 16);
            graphics.fill(center - half, top, center + half, top + 13, 0xec18121c);
            graphics.drawCenteredString(client.font, label, center, top + 2, resources.meditating() ? 0x9ce9f7 : 0xffdf9e);
        }
    }

    private static void drawStoryTracker(GuiGraphics graphics, Minecraft client) {
        var story = ClientSoulState.story();
        var resources = ClientSoulState.resources();
        int x = 7;
        int y = 7;
        int w = Math.min(206, Math.max(150, graphics.guiWidth() / 2 - 12));
        if (!story.active()) {
            graphics.fill(x, y, x + w, y + 23, 0xd412131d);
            graphics.fill(x, y, x + 2, y + 23, 0xffd9a74e);
            drawFittedLabel(graphics, Component.translatable("story.dragonking.hud.hint",
                DragonKingClientMod.chronicleKey().getTranslatedKeyMessage()), x + 5, y + 3, w - 9, 0xfff0d9a8, false);
            drawFittedLabel(graphics, Component.translatable("story.dragonking.hud.starter_keys",
                DragonKingClientMod.panelKey().getTranslatedKeyMessage(),
                DragonKingClientMod.meditateKey().getTranslatedKeyMessage(),
                DragonKingClientMod.cycleSkillKey().getTranslatedKeyMessage(),
                DragonKingClientMod.tangArtKey().getTranslatedKeyMessage()), x + 5, y + 13, w - 9, 0xff9ee8cb, false);
            return;
        }
        boolean enlisted = story.militaryRank() > 0;
        boolean inSeaTrials = story.tridentTrial() > 0 && story.tridentTrial() < 9;
        int extraRows = (enlisted ? 9 : 0) + (inSeaTrials ? 9 : 0);
        int boxHeight = 42 + extraRows;
        graphics.fill(x, y, x + w, y + boxHeight, 0xdc12131d);
        graphics.fill(x, y, x + 2, y + boxHeight, 0xffffcd79);
        var chapter = story.chapter();
        Component title = Component.translatable("story.dragonking.hud.header",
            chapter.ageYears, chapter.number, Component.translatable(chapter.titleKey()));
        drawFittedLabel(graphics, title, x + 5, y + 3, w - 9, 0xffffcd79, false);
        Component objective = formatStoryObjective(story);
        drawFittedLabel(graphics, objective, x + 5, y + 13, w - 9, 0xffe6e1d3, false);
        Component guideLine;
        int guideColor = 0xff8ce3c2;
        if (story.inDouluo() && client.player != null) {
            double dx = story.guideX() - client.player.getX();
            double dz = story.guideZ() - client.player.getZ();
            double rawDist = Math.hypot(dx, dz);
            int dist = (int) Math.round(rawDist);
            if (dist <= 6) {
                guideColor = 0xffffe07d;
                guideLine = Component.translatable("story.dragonking.hud.arrived",
                    Component.translatable(story.targetNpc().nameKey()), dist);
            } else {
                String arrow = relativeArrow(client.player.getYRot(), dx, dz, rawDist);
                guideLine = Component.translatable("story.dragonking.hud.guide_dir", arrow,
                    Component.translatable(story.targetNpc().nameKey()), dist,
                    DragonKingClientMod.chronicleKey().getTranslatedKeyMessage());
            }
        } else {
            guideLine = Component.translatable("story.dragonking.hud.enter_hint",
                DragonKingClientMod.chronicleKey().getTranslatedKeyMessage());
        }
        drawFittedLabel(graphics, guideLine, x + 5, y + 22, w - 9, guideColor, false);
        drawFittedLabel(graphics, storyActionHint(story, resources), x + 5, y + 31, w - 9,
            resources.bottleneck() ? 0xffffbe6b : 0xffa7dcff, false);
        int extraY = y + 41;
        if (enlisted) {
            drawFittedLabel(graphics, Component.translatable("story.dragonking.military.hud",
                Component.translatable("story.dragonking.military." + story.militaryRank()), story.militaryMerit()),
                x + 5, extraY, w - 9, 0xffff9e82, false);
            extraY += 9;
        }
        if (inSeaTrials) {
            drawFittedLabel(graphics, Component.translatable("story.dragonking.trident.hud", story.tridentTrial()),
                x + 5, extraY, w - 9, 0xff5ce8ff, false);
        }
    }

    static Component formatStoryObjective(ModNetworking.StorySync story) {
        return "story.dragonking.obj.ch11_defend".equals(story.objectiveKey())
            ? Component.translatable(story.objectiveKey(), story.evilKills())
            : Component.translatable(story.objectiveKey());
    }

    private static String relativeArrow(float yRot, double dx, double dz, double dist) {
        if (dist < 1e-4) return "★";
        float yawRad = yRot * Mth.DEG_TO_RAD;
        double forwardX = -Mth.sin(yawRad);
        double forwardZ = Mth.cos(yawRad);
        double forward = (dx * forwardX + dz * forwardZ) / dist;
        double right = (-forwardZ * dx + forwardX * dz) / dist;
        double angle = Math.atan2(right, forward);
        int octant = Math.floorMod((int) Math.round(angle / (Math.PI / 4.0)), 8);
        return switch (octant) {
            case 0 -> "↑";
            case 1 -> "↗";
            case 2 -> "→";
            case 3 -> "↘";
            case 4 -> "↓";
            case 5 -> "↙";
            case 6 -> "←";
            default -> "↖";
        };
    }

    private static Component storyActionHint(ModNetworking.StorySync story, OwnerState resources) {
        if (resources.bottleneck()) {
            return Component.translatable("story.dragonking.hud.tip.bottleneck",
                DragonKingClientMod.panelKey().getTranslatedKeyMessage());
        }
        return switch (story.objectiveKey()) {
            case "story.dragonking.obj.ch1_eat" -> Component.translatable("story.dragonking.hud.tip.ch1_eat", story.mealsEaten());
            case "story.dragonking.obj.ch1_awaken" -> Component.translatable("story.dragonking.hud.tip.ch1_awaken");
            case "story.dragonking.obj.ch2_meet" -> Component.translatable("story.dragonking.hud.tip.ch2_meet");
            case "story.dragonking.obj.ch2_forge" -> Component.translatable("story.dragonking.hud.tip.ch2_forge", story.forgeDone());
            case "story.dragonking.obj.ch2_report" -> Component.translatable("story.dragonking.hud.tip.ch2_report");
            case "story.dragonking.obj.ch3_naer", "story.dragonking.obj.ch3_depart" ->
                Component.translatable("story.dragonking.hud.tip.talk_npc");
            case "story.dragonking.obj.ch4_wu" -> Component.translatable("story.dragonking.hud.tip.ch4_wu",
                DragonKingClientMod.hotbarKey(0).getTranslatedKeyMessage(),
                DragonKingClientMod.selectedSkillKey().getTranslatedKeyMessage(),
                DragonKingClientMod.meditateKey().getTranslatedKeyMessage());
            case "story.dragonking.obj.ch5_pagoda" -> Component.translatable("story.dragonking.hud.tip.ch5_pagoda");
            case "story.dragonking.obj.ch5_first_seal" -> Component.translatable("story.dragonking.hud.tip.ch5_first_seal");
            case "story.dragonking.obj.ch6_xinglan", "story.dragonking.obj.ch6_graduate" ->
                Component.translatable("story.dragonking.hud.tip.ch6_shrek",
                    DragonKingClientMod.chronicleKey().getTranslatedKeyMessage());
            case "story.dragonking.obj.ch7_muye", "story.dragonking.obj.ch7_sea_god" ->
                Component.translatable("story.dragonking.hud.tip.ch7_trial",
                    DragonKingClientMod.chronicleKey().getTranslatedKeyMessage());
            case "story.dragonking.obj.ch8_armor" -> Component.translatable("story.dragonking.hud.tip.ch8_armor");
            case "story.dragonking.obj.ch8_reunion", "story.dragonking.obj.ch8_seven" ->
                Component.translatable("story.dragonking.hud.tip.talk_npc");
            case "story.dragonking.obj.ch9_herbs" -> Component.translatable("story.dragonking.hud.tip.ch9_herbs");
            case "story.dragonking.obj.ch10_qiangu", "story.dragonking.obj.ch10_leng" ->
                Component.translatable("story.dragonking.hud.tip.ch10_mingdu");
            case "story.dragonking.obj.ch11_defend", "story.dragonking.obj.ch11_yali" ->
                Component.translatable("story.dragonking.hud.tip.ch11_battle");
            case "story.dragonking.obj.ch12_enlist" -> Component.translatable("story.dragonking.hud.tip.ch12_enlist");
            case "story.dragonking.obj.ch12_abyss" -> Component.translatable("story.dragonking.hud.tip.ch12_abyss", story.abyssKills());
            case "story.dragonking.obj.ch12_cao" -> Component.translatable("story.dragonking.hud.tip.talk_npc");
            case "story.dragonking.obj.ch13_trident" -> Component.translatable("story.dragonking.hud.tip.ch13_start");
            case "story.dragonking.obj.ch13_meditate" -> Component.translatable("story.dragonking.hud.tip.ch13_meditate",
                DragonKingClientMod.meditateKey().getTranslatedKeyMessage(), story.tridentTrial());
            case "story.dragonking.obj.ch13_duel" -> Component.translatable("story.dragonking.hud.tip.ch13_boss");
            case "story.dragonking.obj.ch13_claim" -> Component.translatable("story.dragonking.hud.tip.ch13_claim");
            case "story.dragonking.obj.ch14_scale", "story.dragonking.obj.ch14_resonance" ->
                Component.translatable("story.dragonking.hud.tip.ch14_scale");
            case "story.dragonking.obj.ch15_duel" -> Component.translatable("story.dragonking.hud.tip.ch15_duel");
            case "story.dragonking.obj.ch15_gu_yuena" -> Component.translatable("story.dragonking.hud.tip.ch15_gu_yuena");
            default -> Component.translatable("story.dragonking.hud.tip.epilogue",
                DragonKingClientMod.summonSpiritKey().getTranslatedKeyMessage(),
                DragonKingClientMod.toggleArmorKey().getTranslatedKeyMessage(),
                DragonKingClientMod.chronicleKey().getTranslatedKeyMessage());
        };
    }

    private static void drawMilestoneBanner(GuiGraphics graphics, Minecraft client) {
        var banner = ClientSoulState.banner();
        int ticks = ClientSoulState.bannerTicks();
        if (banner == null || ticks <= 0) return;
        float alpha = ticks > 82 ? (96 - ticks) / 14f : (ticks < 16 ? ticks / 16f : 1f);
        int a = Mth.clamp(Math.round(alpha * 230), 0, 230);
        if (a <= 4) return;
        int center = graphics.guiWidth() / 2;
        int top = Math.max(42, graphics.guiHeight() / 5);
        int width = Math.min(270, graphics.guiWidth() - 40);
        int left = center - width / 2;
        int bg = (Mth.clamp(Math.round(alpha * 210), 0, 210) << 24) | 0x11121d;
        int accent = (a << 24) | (banner.accentColor() & 0xffffff);
        graphics.fill(left, top, left + width, top + 34, bg);
        graphics.fill(left, top, left + width, top + 2, accent);
        graphics.fill(left, top + 32, left + width, top + 34, accent);
        drawFittedLabel(graphics, Component.translatable(banner.titleKey()), left + 10, top + 6, width - 20,
            (a << 24) | (banner.accentColor() & 0xffffff), false);
        drawFittedLabel(graphics, Component.translatable(banner.subKey()), left + 10, top + 19, width - 20,
            (a << 24) | 0xece8dc, false);
    }

    private static void drawTargetHealth(GuiGraphics graphics, Minecraft client) {
        checkInspectionLevel(client.level);
        if (inspectionLevel == null) return;
        Entity inspected = aimedTarget;
        if (inspected == null && inspectionLevel.getGameTime() < lastInspectedUntil) {
            inspected = inspectionLevel.getEntity(lastInspectedTargetId);
        }
        if (!(inspected instanceof LivingEntity target) || target.isRemoved() || !TargetHealth.isInspectable(target)) {
            if (nearbyOrb != null && !nearbyOrb.isRemoved() && ClientSoulState.resources().absorbingTicks() == 0) {
                drawOrbPrompt(graphics, client, nearbyOrb);
            }
            return;
        }

        int x = graphics.guiWidth() - 154;
        int y = targetPanelTop(graphics, client, x);
        int width = 147;
        float health = target.getHealth();
        float max = target.getMaxHealth();
        float fraction = Mth.clamp(health / Math.max(1f, max), 0f, 1f);
        SpiritBeastEntity beast = target instanceof SpiritBeastEntity spiritBeast ? spiritBeast : null;
        int accent = beast == null ? 0xf3be51 : beast.ringTier().coreColor;
        int nameColor = beast == null ? 0xffe5b7 : beast.ringTier().highlightColor;
        Component name = target.getName();
        if (beast != null && !target.hasCustomName()) {
            name = Component.translatable("beast.dragonking.target_name",
                Component.translatable(beast.ringTier().key()), beast.getType().getDescription());
        }
        graphics.fill(x, y, x + width, y + 35, 0xee13121d);
        graphics.fill(x, y, x + 2, y + 35, 0xff000000 | accent);
        drawFittedLabel(graphics, name, x + 6, y + 4, width - 12, nameColor, false);

        graphics.fill(x + 6, y + 15, x + width - 6, y + 20, 0xff342633);
        int fill = Math.round((width - 12) * fraction);
        if (fill > 0) {
            int tint = fraction <= .5f ? FastColor.ARGB32.lerp(fraction * 2, 0xffef5264, 0xfff3be51)
                : FastColor.ARGB32.lerp(fraction * 2 - 1, 0xfff3be51, 0xff4de19a);
            graphics.fill(x + 6, y + 15, x + 6 + fill, y + 20, tint);
        }

        Component hp = Component.translatable("beast.dragonking.target_hp", String.format(Locale.ROOT, "%.1f", health),
            String.format(Locale.ROOT, "%.1f", max), TargetHealth.percent(health, max));
        Component detail = targetDetail(target, beast);
        int hpWidth = width - 12;
        if (detail != null) {
            int detailWidth = Math.min(61, client.font.width(detail));
            hpWidth = Math.min(width - 16 - detailWidth, client.font.width(hp));
        }
        drawFittedLabel(graphics, hp, x + 6, y + 24, hpWidth, 0xfff0da, false);
        if (detail != null) {
            drawFittedLabel(graphics, detail, x + 10 + hpWidth, y + 24, width - 16 - hpWidth, 0xd9cbea, true);
        }
    }

    private static void drawOrbPrompt(GuiGraphics graphics, Minecraft client, SpiritRingOrbEntity orb) {
        var ring = orb.ring();
        if (!ring.occupied()) return;
        int x = graphics.guiWidth() - 154;
        int y = targetPanelTop(graphics, client, x);
        int width = 147;
        graphics.fill(x, y, x + width, y + 35, 0xee13121d);
        graphics.fill(x, y, x + 2, y + 35, 0xff000000 | ring.tier().coreColor);
        drawFittedLabel(graphics, ClientSoulState.orbTitle(ring), x + 6, y + 4, width - 12, ring.tier().highlightColor, false);
        drawFittedLabel(graphics, ClientSoulState.orbStatus(ring, orb.absorbingBy() >= 0), x + 6, y + 14, width - 12, 0xffffffff, false);
        drawFittedLabel(graphics, Component.translatable("progression.dragonking.orb_prompt"), x + 6, y + 24, width - 12, 0xffd2cde2, false);
    }

    private static int targetPanelTop(GuiGraphics graphics, Minecraft client, int x) {
        int top = 7;
        int barY = 12;
        var overlay = (BossHealthOverlayAccessor) client.gui.getBossOverlay();
        for (var bar : overlay.dragonking$bossEvents().values()) {
            int barRight = graphics.guiWidth() / 2 + Math.max(91, (client.font.width(bar.getName()) + 1) / 2);
            if (x < barRight + 5 && top < barY + 6 && top + 35 > barY - 9) top = barY + 10;
            barY += 19;
            if (barY >= graphics.guiHeight() / 3) break;
        }
        return top;
    }

    private static Component targetDetail(LivingEntity target, SpiritBeastEntity beast) {
        int flags = ModEffects.visualFlags(target);
        if (flags == 0) {
            return beast == null ? null : Component.translatable("beast.dragonking.target_age",
                String.format(Locale.ROOT, "%,d", beast.years()));
        }
        var badges = Component.empty();
        if ((flags & ModEffects.VISUAL_ENTANGLED) != 0) {
            badges.append(Component.translatable("beast.dragonking.target_entangled").withStyle(style -> style.withColor(0x71d5ff)));
        }
        if ((flags & ModEffects.VISUAL_PARALYSIS) != 0) {
            if (!badges.getSiblings().isEmpty()) badges.append(" · ");
            badges.append(Component.translatable("beast.dragonking.target_paralysis").withStyle(style -> style.withColor(0xffda82)));
        }
        if ((flags & ModEffects.VISUAL_REND) != 0) {
            if (!badges.getSiblings().isEmpty()) badges.append(" · ");
            badges.append(Component.translatable("beast.dragonking.target_rend").withStyle(style -> style.withColor(0xe3a5ff)));
        }
        return badges;
    }

    private static void drawBuffs(GuiGraphics graphics, int mask, int center, int top) {
        if (mask == 0) return;
        var font = Minecraft.getInstance().font;
        Buff[] buffs = Buff.values();
        int count = Integer.bitCount(mask);
        int maxWidth = Math.min(43, (graphics.guiWidth() - 12) / count - 3);
        int x = center - (count * (maxWidth + 3) - 3) / 2;
        for (Buff buff : buffs) {
            if (!buff.active(mask)) continue;
            Component label = Component.translatable("combat.dragonking.buff." + buff.skillId);
            int tint = buff.skillId.startsWith("bs") ? 0x96dfff : 0xffd993;
            graphics.fill(x, top, x + maxWidth, top + 12, 0xeb171724);
            graphics.fill(x, top + 11, x + maxWidth, top + 12, 0xff000000 | tint);
            int labelWidth = Math.min(maxWidth - 4, font.width(label));
            drawFittedLabel(graphics, label, x + (maxWidth - labelWidth) / 2, top + 2, labelWidth, tint, false);
            x += maxWidth + 3;
        }
    }

    private static void drawProgression(GuiGraphics graphics, OwnerState state, int x, int rightX, int y, int rightY,
                                        int width, float time) {
        Component rank = Component.translatable("progression.dragonking.rank", state.rank(), Component.translatable(SoulRealm.ofRank(state.rank()).key()));
        boolean capped = state.bottleneck() && state.soulXp() >= state.xpToNext();
        int pulseAlpha = Mth.ceil(200 + 55 * Mth.sin(time * .15f));
        int xpColor = capped ? pulseAlpha << 24 | 0xffc359 : 0xff74d0e7;
        drawFittedLabel(graphics, rank, x, y, width, 0xf7dfb0, false);
        int xpWidth = state.xpToNext() == 0 ? width : Math.round(width * (float) state.soulXp() / state.xpToNext());
        graphics.fill(x, y + 10, x + width, y + 13, 0xe62d2937);
        if (xpWidth > 0) graphics.fill(x, y + 10, x + xpWidth, y + 13, xpColor);
        Component seals = Component.translatable(capped ? "progression.dragonking.hud_capped" : "progression.dragonking.hud_seals", state.bloodlineSeals());
        drawFittedLabel(graphics, seals, rightX, rightY, width, capped ? 0xffce82 : GOLD, false);
        for (int i = 0; i < RingSlot.COUNT; i++) {
            var tier = state.rings()[i].tier();
            int pip = rightX + i * 8;
            int color = tier == RingAgeTier.NONE ? 0xff474252 : 0xff000000 | tier.highlightColor;
            graphics.renderOutline(pip, rightY + 10, 6, 5, color);
            if (tier != RingAgeTier.NONE) graphics.fill(pip + 1, rightY + 11, pip + 5, rightY + 14, 0xff000000 | tier.coreColor);
        }
        if (graphics.guiWidth() >= 410) {
            Component realm = Component.translatable(SpiritRealm.ofPower(state.spiritPower()).key());
            Component cultText = state.soulCores() >= 3
                ? Component.translatable("progression.dragonking.hud_tri_core", realm)
                : Component.translatable("progression.dragonking.hud_cultivation", realm, state.soulCores());
            drawFittedLabel(graphics, cultText,
                rightX, rightY + 18, width, state.soulCores() >= 3 ? 0xffd966 : 0x9ee8cb, false);
        }
    }

    static int armorNameWord(OwnerState state) {
        int word = state.battleArmorWord();
        var player = Minecraft.getInstance().player;
        return word == 0 && !state.customArmorName().isEmpty() && player != null ? BattleArmorHelper.chestWord(player) : word;
    }

    private static void drawArmorBadge(GuiGraphics graphics, OwnerState state, int nameWord, int setWord, int x, int y, int width) {
        boolean unattuned = setWord == 0 && !state.training() && state.rank() < BattleArmorHelper.requiredRank(nameWord);
        int bottom = y + (setWord > 0 || unattuned ? 21 : 11);
        graphics.fill(x - 2, y - 2, x + width + 2, bottom, 0xd817121b);
        graphics.fill(x - 2, y - 2, x - 1, bottom, unattuned ? 0xff9a5850 : 0xffbd884a);
        drawFittedLabel(graphics, BattleArmorHelper.setName(nameWord, state.customArmorName()),
            x + 2, y, width - 3, unattuned ? 0xff9d99b4 : GOLD, false);
        if (setWord > 0) {
            drawFittedLabel(graphics, BattleArmorHelper.badge(setWord), x + 2, y + 10, width - 3, 0xafe8ff, false);
        } else if (unattuned) {
            drawFittedLabel(graphics, Component.translatable("progression.dragonking.armor.unattuned",
                BattleArmorHelper.requiredRank(nameWord)), x + 2, y + 10, width - 3, 0xffff9e82, false);
        }
    }

    static void drawFittedLabel(GuiGraphics graphics, Component label, int x, int y, int width, int color, boolean alignRight) {
        if (width <= 0) return;
        var font = Minecraft.getInstance().font;
        int labelWidth = font.width(label);
        float scale = Math.min(1f, (float) width / Math.max(1, labelWidth));
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + (alignRight ? width - labelWidth * scale : 0), y + (1 - scale) * 4, 0);
        pose.scale(scale, scale, 1);
        graphics.drawString(font, label, 0, 0, color);
        pose.popPose();
    }

    static void drawBar(GuiGraphics graphics, int x, int y, int width, Resource kind, float amount, float maximum, float fraction, int color) {
        var font = Minecraft.getInstance().font;
        String tally = Mth.ceil(amount) + "/" + Mth.ceil(maximum);
        int labelWidth = Math.max(0, width - font.width(tally) - 3);
        graphics.drawString(font, font.plainSubstrByWidth(Component.translatable(kind.key()).getString(), labelWidth), x, y, color);
        graphics.drawString(font, tally, x + width - font.width(tally), y, 0xffe6d7);
        graphics.fill(x, y + 10, x + width, y + 15, 0xc78f7650);
        graphics.fill(x + 1, y + 11, x + width - 1, y + 14, 0xef090c14);
        int end = x + 1 + Math.round((width - 2) * Mth.clamp(fraction, 0, 1));
        if (end > x + 1) graphics.fillGradient(x + 1, y + 11, end, y + 14, 0xff000000 | color, 0xff000000 | (color & 0xf8f8f8) >> 1);
    }
}
