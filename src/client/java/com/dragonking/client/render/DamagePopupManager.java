package com.dragonking.client.render;

import com.dragonking.network.ModNetworking;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class DamagePopupManager {
    private static final int MAX_AGE = 24;
    private static final int MAX_POPUPS = 96;
    private static final List<Popup> POPUPS = new ArrayList<>();
    private static ClientLevel level;
    private static int tick;

    private record Popup(double x, double y, double z, String text, int color, int born) {}

    private static final class RenderBuffers {
        private static final MultiBufferSource.BufferSource TEXT = MultiBufferSource.immediate(new BufferBuilder(4096));
    }

    private DamagePopupManager() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.DAMAGE_POPUP, (client, handler, buffer, response) -> {
            var popup = ModNetworking.readDamagePopup(buffer);
            client.execute(() -> {
                if (client.getConnection() != handler || client.level == null) return;
                checkLevel(client.level);
                if (POPUPS.size() >= MAX_POPUPS) POPUPS.remove(0);
                ThreadLocalRandom jitter = ThreadLocalRandom.current();
                POPUPS.add(new Popup(popup.x() + jitter.nextDouble(-.28, .28), popup.y(),
                    popup.z() + jitter.nextDouble(-.28, .28), formatAmount(popup.amount()), popup.color(), tick));
                ManifestationRenderer.hitBurst(new Vec3(popup.x(), popup.y(), popup.z()), popup.amount(), popup.color());
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> checkLevel(null));
    }

    public static void tick(Minecraft client) {
        checkLevel(client.level);
        tick++;
        POPUPS.removeIf(popup -> tick - popup.born() >= MAX_AGE);
    }

    private static void checkLevel(ClientLevel current) {
        if (level == current) return;
        POPUPS.clear();
        level = current;
    }

    static String formatAmount(float amount) {
        return Math.abs(amount - Math.round(amount)) < .05f ? "-" + Math.round(amount)
            : String.format(Locale.ROOT, "-%.1f", amount);
    }

    static void render(Minecraft client, PoseStack pose, Camera camera, float partial) {
        checkLevel(client.level);
        if (POPUPS.isEmpty()) return;
        Font font = client.font;
        Vec3 eye = camera.getPosition();
        var buffers = RenderBuffers.TEXT;
        for (Popup popup : POPUPS) {
            if (eye.distanceToSqr(popup.x(), popup.y(), popup.z()) > 64 * 64) continue;
            float age = tick - popup.born() + partial;
            int alpha = Mth.clamp(Math.round(255 * (MAX_AGE - age) / 6), 0, 255);
            if (alpha < 8) continue;
            pose.pushPose();
            pose.translate(popup.x() - eye.x, popup.y() - eye.y + .12 + .03 * age, popup.z() - eye.z);
            pose.mulPose(camera.rotation());
            pose.scale(-.032f, -.032f, .032f);
            font.drawInBatch(popup.text(), -font.width(popup.text()) / 2f, -font.lineHeight, alpha << 24 | popup.color(),
                true, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
