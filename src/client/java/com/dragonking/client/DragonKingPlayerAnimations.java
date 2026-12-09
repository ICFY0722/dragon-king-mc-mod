package com.dragonking.client;

import com.dragonking.DragonKingMod;
import com.dragonking.item.ModItems;
import com.dragonking.network.ModNetworking;
import com.dragonking.network.ModNetworking.ViewCast;
import com.dragonking.network.ModNetworking.Visual;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class DragonKingPlayerAnimations {
    private static final ResourceLocation LAYER_ID = DragonKingMod.id("animation");
    private static final ResourceLocation CULTIVATION_MEDITATE = DragonKingMod.id("cultivation_meditate");
    private static final ResourceLocation BLUE_SILVER_COMMAND = DragonKingMod.id("blue_silver_command");
    private static final ResourceLocation DRAGON_ROAR_AWAKENING = DragonKingMod.id("dragon_roar_awakening");
    private static final ResourceLocation GOLDEN_DRAGON_SMASH = DragonKingMod.id("golden_dragon_smash");
    private static final ResourceLocation GOLDEN_DRAGON_THRUST = DragonKingMod.id("golden_dragon_thrust");
    private static final ResourceLocation BATTLE_ARMOR_GLIDE = DragonKingMod.id("battle_armor_glide");

    private static final Map<Integer, PlayerTrack> tracks = new HashMap<>();
    private static ClientLevel level;

    private DragonKingPlayerAnimations() {}

    private static final class PlayerTrack {
        final AbstractClientPlayer player;
        int lastCastSeq;
        boolean wasSwinging;
        boolean dragonGodActive;
        float lastSpearCooldown;
        int actionLockTicks;
        ResourceLocation activeLoop;

        PlayerTrack(AbstractClientPlayer player) {
            this.player = player;
        }
    }

    public static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER_ID, 42, player -> new ModifierLayer<>());
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.HAMMER_SMASH, (client, handler, buf, response) -> {
            ResourceLocation dimension = buf.readResourceLocation();
            int playerId = buf.readVarInt();
            client.execute(() -> {
                if (client.level != null && dimension.equals(client.level.dimension().location())
                    && client.level.getEntity(playerId) instanceof AbstractClientPlayer player) playHammerSmash(player);
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            tracks.clear();
            level = null;
        });
    }

    private static void playHammerSmash(AbstractClientPlayer player) {
        ModifierLayer<IAnimation> layer = layer(player);
        KeyframeAnimation animation = PlayerAnimationRegistry.getAnimation(GOLDEN_DRAGON_SMASH);
        if (layer == null || animation == null) return;
        PlayerTrack track = tracks.get(player.getId());
        if (track == null || track.player != player) {
            track = new PlayerTrack(player);
            tracks.put(player.getId(), track);
        }
        play(layer, animation, 2);
        track.actionLockTicks = Math.max(8, Math.min(24, animation.endTick));
        track.activeLoop = null;
    }

    public static ResourceLocation animationForSkill(String skillId) {
        if (skillId == null) return BLUE_SILVER_COMMAND;
        return switch (skillId) {
            case "bs-7", "dg-1", "dg-5", "dg-6", "dg-7" -> DRAGON_ROAR_AWAKENING;
            case "dg-2", "dg-3", "dg-4", "dg-8", "dg-9" -> GOLDEN_DRAGON_SMASH;
            default -> BLUE_SILVER_COMMAND;
        };
    }

    public static void tick(Minecraft client) {
        if (level != client.level) {
            tracks.clear();
            level = client.level;
        }
        if (level == null) return;
        if (level.getGameTime() % 20 == 0) {
            tracks.values().removeIf(track -> track.player.isRemoved());
        }
        for (AbstractClientPlayer player : level.players()) {
            ModifierLayer<IAnimation> layer = layer(player);
            if (layer == null) continue;
            PlayerTrack track = tracks.get(player.getId());
            if (track == null || track.player != player) {
                track = new PlayerTrack(player);
                tracks.put(player.getId(), track);
            }
            tickPlayer(player, player == client.player, layer, track);
        }
    }

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> layer(AbstractClientPlayer player) {
        return (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER_ID);
    }

    private static void tickPlayer(AbstractClientPlayer player, boolean local, ModifierLayer<IAnimation> layer,
                                   PlayerTrack track) {
        float spearCooldown = local ? player.getCooldowns().getCooldownPercent(ModItems.GOLDEN_DRAGON_SPEAR, 0f) : 0f;
        ViewCast cast = ClientSoulState.visualCast(player);
        Visual visual = ClientSoulState.visual(player);
        boolean dragonGod = visual != null && visual.dragonGodTicks() > 0;
        boolean manualIgnition = dragonGod && !track.dragonGodActive && visual.dragonGodTicks() > 215 && cast == null;
        track.dragonGodActive = dragonGod;
        if (cast != null && cast.sequence() != track.lastCastSeq) {
            track.lastCastSeq = cast.sequence();
            if (cast.tick() < 12) {
                KeyframeAnimation animation = PlayerAnimationRegistry.getAnimation(animationForSkill(cast.skillId()));
                if (animation != null) {
                    play(layer, animation, 3);
                    track.actionLockTicks = Math.max(8, Math.min(24, animation.endTick));
                    track.activeLoop = null;
                }
            }
        } else if (manualIgnition) {
            KeyframeAnimation animation = PlayerAnimationRegistry.getAnimation(DRAGON_ROAR_AWAKENING);
            if (animation != null) {
                play(layer, animation, 3);
                track.actionLockTicks = Math.max(8, Math.min(24, animation.endTick));
                track.activeLoop = null;
            }
        } else {
            boolean holdingGoldenSpear = player.getMainHandItem().is(ModItems.GOLDEN_DRAGON_SPEAR)
                || player.getOffhandItem().is(ModItems.GOLDEN_DRAGON_SPEAR);
            boolean holdingSilverSpear = player.getMainHandItem().is(ModItems.SILVER_DRAGON_SPEAR)
                || player.getOffhandItem().is(ModItems.SILVER_DRAGON_SPEAR);
            boolean holdingTrident = player.getMainHandItem().is(ModItems.SEA_GOD_TRIDENT)
                || player.getOffhandItem().is(ModItems.SEA_GOD_TRIDENT);
            boolean swingStarted = player.swinging && !track.wasSwinging;
            boolean cooldownStarted = spearCooldown > track.lastSpearCooldown + 0.5f;
            if (swingStarted && (holdingGoldenSpear || holdingSilverSpear || holdingTrident
                || ClientSoulState.claw(player) || ClientSoulState.blueActive(player))) {
                int tint = holdingSilverSpear ? 0x9cf0ff
                    : holdingTrident ? 0xffcf48
                    : ClientSoulState.claw(player) || holdingGoldenSpear ? 0xffad26
                    : 0x38a6ff;
                com.dragonking.client.render.ManifestationRenderer.swingBurst(player, tint);
            }
            if (holdingGoldenSpear && (swingStarted || cooldownStarted)) {
                KeyframeAnimation animation = PlayerAnimationRegistry.getAnimation(GOLDEN_DRAGON_THRUST);
                if (animation != null) {
                    play(layer, animation, 2);
                    track.actionLockTicks = 12;
                    track.activeLoop = null;
                }
            }
        }
        track.wasSwinging = player.swinging;
        track.lastSpearCooldown = spearCooldown;

        if (track.actionLockTicks > 0) track.actionLockTicks--;
        if (track.actionLockTicks > 0 || (track.activeLoop == null && layer.isActive())) return;

        ResourceLocation wantLoop = desiredLoop(player);
        if (Objects.equals(wantLoop, track.activeLoop)) return;
        if (wantLoop == null) {
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(5, Ease.INOUTSINE), null);
        } else {
            KeyframeAnimation animation = PlayerAnimationRegistry.getAnimation(wantLoop);
            if (animation == null) return;
            play(layer, animation, 5);
        }
        track.activeLoop = wantLoop;
    }

    private static ResourceLocation desiredLoop(AbstractClientPlayer player) {
        Visual visual = ClientSoulState.visual(player);
        if (visual == null) return null;
        if ((visual.meditating() || visual.absorbingTicks() > 0) && !player.swinging) return CULTIVATION_MEDITATE;
        if (visual.battleArmorWord() >= 3 && !player.onGround() && !player.isInWater() && !player.isPassenger()
            && (player.isFallFlying() || player.getAbilities().flying || player.getDeltaMovement().y < -0.18)) {
            return BATTLE_ARMOR_GLIDE;
        }
        return null;
    }

    private static void play(ModifierLayer<IAnimation> layer, KeyframeAnimation animation, int fadeTicks) {
        KeyframeAnimationPlayer player = new KeyframeAnimationPlayer(animation)
            .setFirstPersonMode(FirstPersonMode.NONE)
            .setFirstPersonConfiguration(new FirstPersonConfiguration(false, false, false, false));
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(fadeTicks, Ease.INOUTSINE), player, true);
    }
}
