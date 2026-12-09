package com.dragonking.client;

import com.dragonking.combat.CastPhase;
import com.dragonking.client.render.SoulRingRenderer;
import com.dragonking.network.ModNetworking;
import com.dragonking.network.ModNetworking.ViewCast;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

public final class CameraShakeHandler {
    public record Offset(float yaw, float pitch) {}
    private static final Offset REST = new Offset(0, 0);
    private static LocalPlayer tremorPlayer;
    private static long tremorStarted;
    private static float tremorStrength;

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.BEAST_TREMOR, (client, handler, buffer, response) -> {
            if (buffer.readableBytes() != Float.BYTES) return;
            float strength = buffer.readFloat();
            if (!Float.isFinite(strength)) return;
            client.execute(() -> {
                if (client.getConnection() != handler || client.player == null || !ClientOptions.screenShakeEnabled) return;
                long now = client.player.level().getGameTime();
                if (client.player == tremorPlayer && now - tremorStarted < 6 && strength < tremorStrength) return;
                tremorPlayer = client.player;
                tremorStarted = now;
                tremorStrength = Mth.clamp(strength, 0, .56f);
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> tremorPlayer = null);
    }

    public static Offset sample(Entity cameraEntity, float partial) {
        var local = Minecraft.getInstance().player;
        if (!ClientOptions.screenShakeEnabled || local == null || local != cameraEntity) return REST;
        Offset castShake = sampleCast(local, partial);
        if (local != tremorPlayer) return castShake;
        float t = local.level().getGameTime() - tremorStarted + partial;
        float amount = tremorStrength * SoulRingRenderer.window(t, 0, 2, 5, 16);
        if (amount == 0) return castShake;
        return new Offset(castShake.yaw() + Mth.sin(t * 1.54f) * amount * .4f,
            castShake.pitch() + Mth.sin(t * 1.12f) * amount);
    }

    private static Offset sampleCast(LocalPlayer local, float partial) {
        ViewCast cast = ClientSoulState.localCast();
        if (cast == null) return REST;
        float t = ClientSoulState.age(local, partial);
        float strength = switch (cast.combat()) {
            case ENTANGLE -> .42f;
            case SPIKES -> .56f;
            case THUNDER -> .78f;
            case CLAW -> .71f;
        };
        if (cast.skillId().equals("dg-9")) strength = 1.02f;
        float impact = t - CastPhase.IMPACT.tick;
        float amount = strength * SoulRingRenderer.window(impact, 0, 3, 5, 21);
        if (amount == 0) return REST;
        return new Offset(Mth.sin(impact * .36f) * amount * .34f, Mth.sin(impact * .72f) * amount);
    }
}
