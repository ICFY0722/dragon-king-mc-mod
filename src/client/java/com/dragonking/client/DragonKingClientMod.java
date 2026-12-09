package com.dragonking.client;

import com.dragonking.client.model.DarkGoldConstructModel;
import com.dragonking.client.model.AbyssalFiendModel;
import com.dragonking.client.model.EvilSoulMasterModel;
import com.dragonking.client.model.beast.CrimsonWyrmModel;
import com.dragonking.client.model.beast.DarkGoldBearModel;
import com.dragonking.client.model.beast.FrostRhinoModel;
import com.dragonking.client.model.beast.MandalaSerpentModel;
import com.dragonking.client.model.beast.NetherWolfModel;
import com.dragonking.client.model.beast.ThunderVineModel;
import com.dragonking.client.model.beast.ManFacedSpiderModel;
import com.dragonking.client.model.beast.EmeraldFalconModel;
import com.dragonking.client.model.beast.BloodBatModel;
import com.dragonking.client.model.beast.IceJadeScorpionModel;
import com.dragonking.client.model.beast.DemonWhiteSharkModel;
import com.dragonking.client.model.beast.EarthKingScorpionModel;
import com.dragonking.client.model.beast.VerdantKirinModel;
import com.dragonking.client.model.beast.TitanApeModel;
import com.dragonking.client.model.beast.AzureBullPythonModel;
import com.dragonking.client.model.beast.ShadowEvilTigerModel;
import com.dragonking.client.model.beast.CrestedPhoenixSerpentModel;
import com.dragonking.client.model.beast.ThreeHeadedMastiffModel;
import com.dragonking.client.model.beast.DemonEyeTreeModel;
import com.dragonking.client.model.beast.GoldenSaintTigerModel;
import com.dragonking.client.model.beast.TitanSnowDemonModel;
import com.dragonking.client.model.beast.ThousandTonAntModel;
import com.dragonking.client.model.beast.EmeraldSwanModel;
import com.dragonking.client.model.beast.EvilOrcaKingModel;
import com.dragonking.client.model.beast.GoldenCrocodileModel;
import com.dragonking.client.model.beast.DreamIcewormModel;
import com.dragonking.client.render.BlueSilverSpikeRenderer;
import com.dragonking.client.render.DarkGoldConstructRenderer;
import com.dragonking.client.render.AbyssalFiendRenderer;
import com.dragonking.client.render.EvilSoulMasterRenderer;
import com.dragonking.client.render.StoryNpcRenderer;
import com.dragonking.client.render.ManifestationRenderer;
import com.dragonking.client.render.SpiritRingOrbRenderer;
import com.dragonking.client.render.SpiritSoulRenderer;
import com.dragonking.client.render.VfxBloomPipeline;
import com.dragonking.client.render.VfxShaders;
import com.dragonking.client.render.beast.CrimsonWyrmRenderer;
import com.dragonking.client.render.beast.DarkGoldBearRenderer;
import com.dragonking.client.render.beast.FrostRhinoRenderer;
import com.dragonking.client.render.beast.MandalaSerpentRenderer;
import com.dragonking.client.render.beast.NetherWolfRenderer;
import com.dragonking.client.render.beast.ThunderVineRenderer;
import com.dragonking.client.render.beast.ManFacedSpiderRenderer;
import com.dragonking.client.render.beast.EmeraldFalconRenderer;
import com.dragonking.client.render.beast.BloodBatRenderer;
import com.dragonking.client.render.beast.IceJadeScorpionRenderer;
import com.dragonking.client.render.beast.DemonWhiteSharkRenderer;
import com.dragonking.client.render.beast.EarthKingScorpionRenderer;
import com.dragonking.client.render.beast.VerdantKirinRenderer;
import com.dragonking.client.render.beast.TitanApeRenderer;
import com.dragonking.client.render.beast.AzureBullPythonRenderer;
import com.dragonking.client.render.beast.ShadowEvilTigerRenderer;
import com.dragonking.client.render.beast.CrestedPhoenixSerpentRenderer;
import com.dragonking.client.render.beast.ThreeHeadedMastiffRenderer;
import com.dragonking.client.render.beast.DemonEyeTreeRenderer;
import com.dragonking.client.render.beast.GoldenSaintTigerRenderer;
import com.dragonking.client.render.beast.TitanSnowDemonRenderer;
import com.dragonking.client.render.beast.ThousandTonAntRenderer;
import com.dragonking.client.render.beast.EmeraldSwanRenderer;
import com.dragonking.client.render.beast.EvilOrcaKingRenderer;
import com.dragonking.client.render.beast.GoldenCrocodileRenderer;
import com.dragonking.client.render.beast.DreamIcewormRenderer;
import com.dragonking.client.screen.MartialSoulScreen;
import com.dragonking.client.screen.SpiritForgeScreen;
import com.dragonking.client.screen.StoryChronicleScreen;
import com.dragonking.menu.ModMenus;
import com.dragonking.client.screen.SoulCombatHudOverlay;
import com.dragonking.client.render.DamagePopupManager;
import com.dragonking.combat.SoulSkillRegistry;
import com.dragonking.entity.ModEntities;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class DragonKingClientMod implements ClientModInitializer {
    private static final KeyMapping[] HOTBAR = new KeyMapping[SoulSkillRegistry.HOTBAR_SIZE];
    public static KeyMapping panel;
    private static KeyMapping reset;
    private static KeyMapping meditate;
    private static KeyMapping toggleArmor;
    private static KeyMapping summonSpirit;
    private static KeyMapping shake;
    private static KeyMapping vfx;
    private static KeyMapping castSelected;
    private static KeyMapping cycleSkill;
    private static KeyMapping tangArt;
    private static KeyMapping chronicle;
    private static List<KeyMapping> sharedBindings = List.of();
    private static boolean creativeBindingsReady;
    private boolean armorJumpHeld;

    @Override
    public void onInitializeClient() {
        ClientOptions.load();
        ClientSoulState.register();
        DamagePopupManager.register();
        SoulCombatHudOverlay.register();
        DragonKingPlayerAnimations.register();
        CameraShakeHandler.register();
        MenuScreens.register(ModMenus.SPIRIT_FORGE, SpiritForgeScreen::new);
        EntityModelLayerRegistry.registerModelLayer(DarkGoldConstructRenderer.LAYER, DarkGoldConstructModel::layer);
        EntityRendererRegistry.register(ModEntities.DARK_GOLD_CONSTRUCT, DarkGoldConstructRenderer::new);
        EntityRendererRegistry.register(ModEntities.STORY_NPC, StoryNpcRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(EvilSoulMasterRenderer.LAYER, EvilSoulMasterModel::layer);
        EntityModelLayerRegistry.registerModelLayer(AbyssalFiendRenderer.LAYER, AbyssalFiendModel::layer);
        EntityRendererRegistry.register(ModEntities.EVIL_SOUL_MASTER, EvilSoulMasterRenderer::new);
        EntityRendererRegistry.register(ModEntities.ABYSSAL_FIEND, AbyssalFiendRenderer::new);
        EntityRendererRegistry.register(ModEntities.BLUE_SILVER_SPIKE, BlueSilverSpikeRenderer::new);
        EntityRendererRegistry.register(ModEntities.SPIRIT_RING_ORB, SpiritRingOrbRenderer::new);
        EntityRendererRegistry.register(ModEntities.SPIRIT_SOUL, SpiritSoulRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(NetherWolfRenderer.LAYER, NetherWolfModel::layer);
        EntityModelLayerRegistry.registerModelLayer(MandalaSerpentRenderer.LAYER, MandalaSerpentModel::layer);
        EntityModelLayerRegistry.registerModelLayer(FrostRhinoRenderer.LAYER, FrostRhinoModel::layer);
        EntityModelLayerRegistry.registerModelLayer(ThunderVineRenderer.LAYER, ThunderVineModel::layer);
        EntityModelLayerRegistry.registerModelLayer(DarkGoldBearRenderer.LAYER, DarkGoldBearModel::layer);
        EntityModelLayerRegistry.registerModelLayer(CrimsonWyrmRenderer.LAYER, CrimsonWyrmModel::layer);
        EntityModelLayerRegistry.registerModelLayer(ManFacedSpiderRenderer.LAYER, ManFacedSpiderModel::layer);
        EntityModelLayerRegistry.registerModelLayer(EmeraldFalconRenderer.LAYER, EmeraldFalconModel::layer);
        EntityModelLayerRegistry.registerModelLayer(BloodBatRenderer.LAYER, BloodBatModel::layer);
        EntityModelLayerRegistry.registerModelLayer(IceJadeScorpionRenderer.LAYER, IceJadeScorpionModel::layer);
        EntityModelLayerRegistry.registerModelLayer(DemonWhiteSharkRenderer.LAYER, DemonWhiteSharkModel::layer);
        EntityModelLayerRegistry.registerModelLayer(EarthKingScorpionRenderer.LAYER, EarthKingScorpionModel::layer);
        EntityModelLayerRegistry.registerModelLayer(VerdantKirinRenderer.LAYER, VerdantKirinModel::layer);
        EntityModelLayerRegistry.registerModelLayer(TitanApeRenderer.LAYER, TitanApeModel::layer);
        EntityModelLayerRegistry.registerModelLayer(AzureBullPythonRenderer.LAYER, AzureBullPythonModel::layer);
        EntityModelLayerRegistry.registerModelLayer(ShadowEvilTigerRenderer.LAYER, ShadowEvilTigerModel::layer);
        EntityModelLayerRegistry.registerModelLayer(CrestedPhoenixSerpentRenderer.LAYER, CrestedPhoenixSerpentModel::layer);
        EntityModelLayerRegistry.registerModelLayer(ThreeHeadedMastiffRenderer.LAYER, ThreeHeadedMastiffModel::layer);
        EntityModelLayerRegistry.registerModelLayer(DemonEyeTreeRenderer.LAYER, DemonEyeTreeModel::layer);
        EntityModelLayerRegistry.registerModelLayer(GoldenSaintTigerRenderer.LAYER, GoldenSaintTigerModel::layer);
        EntityModelLayerRegistry.registerModelLayer(TitanSnowDemonRenderer.LAYER, TitanSnowDemonModel::layer);
        EntityModelLayerRegistry.registerModelLayer(ThousandTonAntRenderer.LAYER, ThousandTonAntModel::layer);
        EntityModelLayerRegistry.registerModelLayer(EmeraldSwanRenderer.LAYER, EmeraldSwanModel::layer);
        EntityModelLayerRegistry.registerModelLayer(EvilOrcaKingRenderer.LAYER, EvilOrcaKingModel::layer);
        EntityModelLayerRegistry.registerModelLayer(GoldenCrocodileRenderer.LAYER, GoldenCrocodileModel::layer);
        EntityModelLayerRegistry.registerModelLayer(DreamIcewormRenderer.LAYER, DreamIcewormModel::layer);
        EntityRendererRegistry.register(ModEntities.NETHER_WOLF, NetherWolfRenderer::new);
        EntityRendererRegistry.register(ModEntities.MANDALA_SERPENT, MandalaSerpentRenderer::new);
        EntityRendererRegistry.register(ModEntities.FROST_RHINO, FrostRhinoRenderer::new);
        EntityRendererRegistry.register(ModEntities.THUNDER_VINE, ThunderVineRenderer::new);
        EntityRendererRegistry.register(ModEntities.DARK_GOLD_BEAR, DarkGoldBearRenderer::new);
        EntityRendererRegistry.register(ModEntities.CRIMSON_WYRM, CrimsonWyrmRenderer::new);
        EntityRendererRegistry.register(ModEntities.MAN_FACED_SPIDER, ManFacedSpiderRenderer::new);
        EntityRendererRegistry.register(ModEntities.EMERALD_FALCON, EmeraldFalconRenderer::new);
        EntityRendererRegistry.register(ModEntities.BLOOD_BAT, BloodBatRenderer::new);
        EntityRendererRegistry.register(ModEntities.ICE_JADE_SCORPION, IceJadeScorpionRenderer::new);
        EntityRendererRegistry.register(ModEntities.DEMON_WHITE_SHARK, DemonWhiteSharkRenderer::new);
        EntityRendererRegistry.register(ModEntities.EARTH_KING_SCORPION, EarthKingScorpionRenderer::new);
        EntityRendererRegistry.register(ModEntities.VERDANT_KIRIN, VerdantKirinRenderer::new);
        EntityRendererRegistry.register(ModEntities.TITAN_APE, TitanApeRenderer::new);
        EntityRendererRegistry.register(ModEntities.AZURE_BULL_PYTHON, AzureBullPythonRenderer::new);
        EntityRendererRegistry.register(ModEntities.SHADOW_EVIL_TIGER, ShadowEvilTigerRenderer::new);
        EntityRendererRegistry.register(ModEntities.CRESTED_PHOENIX_SERPENT, CrestedPhoenixSerpentRenderer::new);
        EntityRendererRegistry.register(ModEntities.THREE_HEADED_MASTIFF, ThreeHeadedMastiffRenderer::new);
        EntityRendererRegistry.register(ModEntities.DEMON_EYE_TREE, DemonEyeTreeRenderer::new);
        EntityRendererRegistry.register(ModEntities.GOLDEN_SAINT_TIGER, GoldenSaintTigerRenderer::new);
        EntityRendererRegistry.register(ModEntities.TITAN_SNOW_DEMON, TitanSnowDemonRenderer::new);
        EntityRendererRegistry.register(ModEntities.THOUSAND_TON_ANT, ThousandTonAntRenderer::new);
        EntityRendererRegistry.register(ModEntities.EMERALD_SWAN, EmeraldSwanRenderer::new);
        EntityRendererRegistry.register(ModEntities.EVIL_ORCA_KING, EvilOrcaKingRenderer::new);
        EntityRendererRegistry.register(ModEntities.GOLDEN_CROCODILE, GoldenCrocodileRenderer::new);
        EntityRendererRegistry.register(ModEntities.DREAM_ICEWORM, DreamIcewormRenderer::new);
        CoreShaderRegistrationCallback.EVENT.register(VfxShaders::register);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> VfxBloomPipeline.destroy());
        WorldRenderEvents.BEFORE_ENTITIES.register(ManifestationRenderer::beginEntityEffects);
        WorldRenderEvents.AFTER_ENTITIES.register(ManifestationRenderer::renderWorld);
        HudRenderCallback.EVENT.register(SoulCombatHudOverlay::render);
        // Keep the existing option keys so saved keybind customizations carry over.
        HOTBAR[0] = key("entangle", GLFW.GLFW_KEY_Z);
        HOTBAR[1] = key("spikes", GLFW.GLFW_KEY_X);
        HOTBAR[2] = key("thunder", GLFW.GLFW_KEY_C);
        HOTBAR[3] = key("claw", GLFW.GLFW_KEY_V);
        castSelected = key("cast_selected", GLFW.GLFW_KEY_R);
        cycleSkill = key("cycle_skill", GLFW.GLFW_KEY_B);
        tangArt = key("tang_art", GLFW.GLFW_KEY_N);
        panel = key("panel", GLFW.GLFW_KEY_M);
        reset = key("reset", GLFW.GLFW_KEY_G);
        meditate = key("meditate", GLFW.GLFW_KEY_J);
        toggleArmor = key("toggle_armor", GLFW.GLFW_KEY_O);
        summonSpirit = key("summon_spirit", GLFW.GLFW_KEY_Y);
        shake = key("shake", GLFW.GLFW_KEY_K);
        vfx = key("vfx", GLFW.GLFW_KEY_H);
        chronicle = key("chronicle", GLFW.GLFW_KEY_U);
        List<KeyMapping> bindings = new ArrayList<>(List.of(HOTBAR));
        bindings.addAll(List.of(panel, chronicle, reset, shake, vfx, meditate, toggleArmor, summonSpirit, castSelected, cycleSkill, tangArt));
        sharedBindings = List.copyOf(bindings);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!creativeBindingsReady) {
                List<KeyMapping> withCreative = new ArrayList<>(sharedBindings);
                withCreative.add(client.options.keySaveHotbarActivator);
                withCreative.add(client.options.keyLoadHotbarActivator);
                sharedBindings = List.copyOf(withCreative);
                creativeBindingsReady = true;
            }
            ClientSoulState.tick(client);
            DamagePopupManager.tick(client);
            SoulCombatHudOverlay.tick(client);
            DragonKingPlayerAnimations.tick(client);
            ManifestationRenderer.tick(client);
            if (client.player == null) {
                armorJumpHeld = false;
                return;
            }
            boolean jump = client.screen == null && client.options.keyJump.isDown()
                && !client.player.onGround() && ClientSoulState.resources().battleArmorWord() == 3;
            if (jump != armorJumpHeld || (jump && client.player.tickCount % 8 == 0)) {
                ClientSoulState.armorJumpInput(jump);
                armorJumpHeld = jump;
            }
            if (client.screen != null) return;
            if (panel.consumeClick()) {
                client.setScreen(new MartialSoulScreen());
                return;
            }
            if (chronicle.consumeClick()) {
                client.setScreen(new StoryChronicleScreen());
                return;
            }
            if (cycleSkill.consumeClick()) {
                client.player.displayClientMessage(Screen.hasShiftDown()
                    ? ClientSoulState.switchDualSystem() : ClientSoulState.cycleSkill(), true);
            }
            if (tangArt.consumeClick()) {
                if (Screen.hasShiftDown()) client.player.displayClientMessage(ClientSoulState.cycleTangArt(), true);
                else ClientSoulState.castTangArt(-1);
            }
            if (castSelected.consumeClick()) ClientSoulState.cast(ClientSoulState.selectedSkill());
            for (int i = 0; i < HOTBAR.length; i++) {
                if (HOTBAR[i].consumeClick()) {
                    if (Screen.hasShiftDown()) ClientSoulState.castCounterpart(i);
                    else ClientSoulState.castHotbar(i);
                }
            }
            if (reset.consumeClick()) ClientSoulState.reset();
            if (meditate.consumeClick()) ClientSoulState.meditate();
            if (toggleArmor.consumeClick()) ClientSoulState.toggleBattleArmor();
            if (summonSpirit.consumeClick()) ClientSoulState.cycleSpirit();
            if (shake.consumeClick()) {
                ClientOptions.toggleShake();
                client.player.displayClientMessage(Component.translatable(shakeLabel()), true);
            }
            if (vfx.consumeClick()) {
                ClientOptions.toggleVfx();
                client.player.displayClientMessage(Component.translatable(vfxLabel()), true);
            }
        });
    }

    public static String vfxLabel() { return ClientOptions.highVfx ? "screen.dragonking.vfx_high" : "screen.dragonking.vfx_standard"; }
    public static String shakeLabel() { return ClientOptions.screenShakeEnabled ? "screen.dragonking.shake_on" : "screen.dragonking.shake_off"; }
    public static KeyMapping hotbarKey(int index) { return HOTBAR[index]; }
    public static KeyMapping selectedSkillKey() { return castSelected; }
    public static KeyMapping tangArtKey() { return tangArt; }
    public static KeyMapping chronicleKey() { return chronicle; }
    public static KeyMapping panelKey() { return panel; }
    public static KeyMapping meditateKey() { return meditate; }
    public static KeyMapping toggleArmorKey() { return toggleArmor; }
    public static KeyMapping summonSpiritKey() { return summonSpirit; }
    public static KeyMapping cycleSkillKey() { return cycleSkill; }
    public static List<KeyMapping> sharedBindings() { return sharedBindings; }

    private static KeyMapping key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.dragonking." + name, InputConstants.Type.KEYSYM,
            code, "key.categories.dragonking"));
    }
}
