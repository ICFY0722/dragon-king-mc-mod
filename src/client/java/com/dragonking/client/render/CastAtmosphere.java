package com.dragonking.client.render;

import com.dragonking.client.ClientSoulState;
import com.dragonking.combat.CastPhase;
import com.dragonking.combat.SoulSkillRegistry.Combat;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public record CastAtmosphere(Vec3 color, float strength, float fogEnd, float darken) {
    private static final CastAtmosphere CLEAR = new CastAtmosphere(Vec3.ZERO, 0, 72, 0);
    private static final Vec3 THUNDER = new Vec3(.045, .019, .092);
    private static final Vec3 SPIKES = new Vec3(.015, .036, .109);
    private static final Vec3 ENTANGLE = new Vec3(.014, .034, .084);
    private static final Vec3 CLAW = new Vec3(.111, .037, .031);

    static float fogRange(Combat combat) {
        return switch (combat) {
            case ENTANGLE -> 72f;
            case SPIKES -> 66f;
            case THUNDER -> 58f;
            case CLAW -> 64f;
        };
    }

    static float shade(Combat combat) {
        return switch (combat) {
            case ENTANGLE, SPIKES -> .10f;
            case THUNDER -> .22f;
            case CLAW -> .16f;
        };
    }

    public static CastAtmosphere sample(ClientLevel level, Vec3 camera, float partial) {
        if (level == null) return CLEAR;
        Vec3 color = Vec3.ZERO;
        double total = 0;
        double fogEnd = 0;
        float peak = 0;
        float darken = 0;
        for (var player : level.players()) {
            var view = ClientSoulState.visual(player);
            if (view == null || view.cast() == null || player.isInvisible() || player.isSpectator()) continue;
            var cast = view.cast();
            double distance = Math.sqrt(Math.min(camera.distanceToSqr(player.position()), camera.distanceToSqr(cast.ground())));
            double near = Mth.clamp((64 - distance) / 46, 0, 1);
            float age = ClientSoulState.age(player, partial);
            float strength = (float) (near * near * (3 - 2 * near))
                * SoulRingRenderer.window(age, CastPhase.MANIFESTATION.tick, CastPhase.RELEASE.tick + 2,
                    CastPhase.RECOVERY.tick, CastPhase.END);
            if (strength <= 0) continue;
            Vec3 tone = switch (cast.combat()) {
                case ENTANGLE -> ENTANGLE;
                case SPIKES -> SPIKES;
                case THUNDER -> THUNDER;
                case CLAW -> CLAW;
            };
            float range = fogRange(cast.combat());
            float shade = shade(cast.combat());
            double weight = strength * strength;
            color = color.add(tone.scale(weight));
            fogEnd += range * weight;
            total += weight;
            peak = Math.max(peak, strength);
            float impactShade = SoulRingRenderer.window(age, CastPhase.RELEASE.tick - 1, CastPhase.IMPACT.tick,
                CastPhase.IMPACT.tick + 7, CastPhase.RECOVERY.tick + 3);
            darken = Math.max(darken, strength * shade * (.62f + .38f * impactShade));
        }
        return total > 0 ? new CastAtmosphere(color.scale(1 / total), peak, Mth.clamp((float) (fogEnd / total), 58f, 72f), darken) : CLEAR;
    }
}
