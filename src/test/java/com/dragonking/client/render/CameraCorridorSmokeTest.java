package com.dragonking.client.render;

import com.dragonking.client.ClientOptions;
import com.dragonking.combat.CastPhase;
import com.dragonking.combat.SoulSkillRegistry.Combat;
import com.dragonking.combat.SoulSkillRegistry.System;
import com.dragonking.network.ModNetworking.ViewCast;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class CameraCorridorSmokeTest {
    private static final Vec3 FORWARD = new Vec3(0, 0, 1);
    private static final Vec3 TARGET = new Vec3(0, 0, 7);
    private static final double AIM_28 = Math.tan(Math.toRadians(28));
    private static final double AIM_18 = Math.tan(Math.toRadians(18));

    private CameraCorridorSmokeTest() {}

    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (boolean highVfx : new boolean[]{false, true}) {
            ClientOptions.highVfx = highVfx;
            verify(new View(new Vec3(0, 1.62, 0), FORWARD, true));
            verify(new View(new Vec3(0, 1.62, -4), FORWARD, false));
            verify(new View(new Vec3(0, 2.09, -1.5), new Vec3(0, -.47, 1.5).normalize(), false));
            verify(new View(new Vec3(0, 1.62, 4), FORWARD.scale(-1), false));
        }
        for (Combat combat : Combat.values()) {
            require(CastAtmosphere.shade(combat) <= .22f, combat + " darkens too much");
            float fog = CastAtmosphere.fogRange(combat);
            require(fog >= 58f && fog <= 72f, combat + " terrain fog range out of bounds");
        }
        require(CastAtmosphere.sample(null, Vec3.ZERO, 0).fogEnd() >= 58f, "Clear fog range out of bounds");
        java.lang.System.out.println("Camera corridor smoke test passed in first person and three F5 setups (both VFX presets).");
    }

    private static void verify(View view) {
        PoseStack pose = new PoseStack();
        var previous = view.firstPerson
            ? VfxGeometry.protectSightline(pose, view.eye, view.look)
            : VfxGeometry.protectThirdPersonSightline(pose, view.eye, view.look, view.clearDepth());
        try {
            verifyMaskEdges(pose, view);
            float time = 137.5f;
            for (int tick : new int[]{51, 57, 65}) {
                ViewCast cast = new ViewCast(1, Combat.ENTANGLE, tick, Vec3.ZERO, FORWARD, TARGET.add(0, 1, 0), TARGET);
                var rings = view.firstPerson ? new SoulRingRenderer.Sightline(view.eye, view.look) : null;
                var terrain = new ManifestationRenderer.Terrain(1, TARGET, point -> 0);
                verifyDraw("Soul rings", view, buffers -> SoulRingRenderer.render(pose, buffers, System.BLUE_SILVER,
                    8, time, cast, tick, FORWARD, false, view.firstPerson, rings, point -> new Vec3(point.x, 0, point.z)));
                verifyDraw("Dragon Titan", view, buffers -> ManifestationRenderer.dragonTitan(pose, buffers,
                    Vec3.ZERO, FORWARD, tick, time, 1));
                verifyDraw("CLAW impact", view, buffers -> ManifestationRenderer.clawImpact(pose, buffers,
                    terrain, Vec3.ZERO, FORWARD, TARGET, tick, time, 1));
                verifyDraw("SPIKES impact", view, buffers -> ManifestationRenderer.spikeImpact(pose, buffers,
                    terrain, Vec3.ZERO, tick, time, 1));
                verifyDraw("THUNDER sky", view, buffers -> ManifestationRenderer.thunderSky(pose, buffers, TARGET, tick, time, 1));
                verifyDraw("THUNDER prison", view, buffers -> ManifestationRenderer.thunderPrison(pose, buffers,
                    terrain, Vec3.ZERO, TARGET, tick, time, 1));
                verifyDraw("ENTANGLE impact", view, buffers -> ManifestationRenderer.entangleImpact(pose, buffers,
                    terrain, Vec3.ZERO, TARGET, tick, time, 1));
            }
        } finally {
            VfxGeometry.restoreSightline(previous);
        }
    }

    private static void verifyMaskEdges(PoseStack pose, View view) {
        QuadCapture capture = new QuadCapture("Synthetic facet", view);
        facet(pose, capture, view, .08, 0, 2);
        facet(pose, capture, view, 1.4, .11, .06);
        facet(pose, capture, view, view.firstPerson ? 5 : view.clearDepth() - .2, .4, .06);
        facet(pose, capture, view, view.clearDepth() + 2, .4, .06);
        require(capture.quads == 0 && capture.count == 0, "Protected synthetic facets were submitted: " + view);
        facet(pose, capture, view, 2, 4, .12);
        require(capture.quads == 1 && capture.count == 0, "Clear synthetic facet was culled: " + view);
    }

    private static void facet(PoseStack pose, QuadCapture capture, View view, double depth, double offset, double size) {
        Vec3 center = view.eye.add(view.look.scale(depth)).add(offset, 0, 0);
        Vec3 up = new Vec3(1, 0, 0).cross(view.look).normalize().scale(size);
        VfxGeometry.face(pose, capture, center.add(-size, 0, 0).subtract(up), center.add(size, 0, 0).subtract(up),
            center.add(size, 0, 0).add(up), center.add(-size, 0, 0).add(up), 0xffffff, 0xffffff, 1, 1);
    }

    private static void verifyDraw(String name, View view, Consumer<MultiBufferSource> draw) {
        Map<RenderType, QuadCapture> captures = new HashMap<>();
        draw.accept(type -> captures.computeIfAbsent(type, unused -> new QuadCapture(name, view)));
        int quads = 0;
        for (QuadCapture capture : captures.values()) {
            require(capture.count == 0, name + " emitted an incomplete quad");
            quads += capture.quads;
        }
        require(quads > 0, name + " was completely culled: " + view);
    }

    private record View(Vec3 eye, Vec3 look, boolean firstPerson) {
        double clearDepth() {
            return eye.distanceTo(new Vec3(0, 1.2, 0)) + 1.4;
        }

        Vec3 project(Vec3 world) {
            Vec3 point = world.subtract(eye);
            return new Vec3(point.x, point.dot(new Vec3(1, 0, 0).cross(look)), point.dot(look));
        }

        double maxRadius(double minDepth, double maxDepth) {
            if (firstPerson) {
                double bubble = minDepth < 3.4 ? .68 + .26 * Math.min(3.4, maxDepth) : 0;
                return Math.max(bubble, maxDepth * AIM_28);
            }
            double clear = clearDepth();
            double tunnel = minDepth <= clear ? 1.15 + .70 * Math.min(clear, maxDepth) / clear : 0;
            return Math.max(tunnel, maxDepth > clear ? maxDepth * AIM_18 : 0);
        }
    }

    private static final class QuadCapture implements VertexConsumer {
        private final String name;
        private final View view;
        private final Vec3[] vertices = new Vec3[4];
        private Vec3 next;
        private int count;
        private int quads;

        QuadCapture(String name, View view) {
            this.name = name;
            this.view = view;
        }

        @Override public VertexConsumer vertex(double worldX, double worldY, double worldZ) {
            next = view.project(new Vec3(worldX, worldY, worldZ));
            return this;
        }

        @Override public VertexConsumer color(int red, int green, int blue, int alpha) { return this; }
        @Override public VertexConsumer uv(float horizontal, float vertical) { return this; }
        @Override public VertexConsumer overlayCoords(int horizontal, int vertical) { return this; }
        @Override public VertexConsumer uv2(int horizontal, int vertical) { return this; }
        @Override public VertexConsumer normal(float horizontal, float vertical, float depth) { return this; }
        @Override public void defaultColor(int red, int green, int blue, int alpha) {}
        @Override public void unsetDefaultColor() {}

        @Override public void endVertex() {
            vertices[count++] = next;
            if (count != 4) return;
            count = 0;
            quads++;
            require(clear(vertices[0], vertices[1], vertices[2], 0) && clear(vertices[0], vertices[2], vertices[3], 0),
                name + " emitted a quad into " + view + ": " + java.util.Arrays.toString(vertices));
        }

        private boolean clear(Vec3 first, Vec3 second, Vec3 third, int subdivision) {
            double far = Math.max(first.z, Math.max(second.z, third.z));
            if (far <= 0) return true;
            double near = Math.min(first.z, Math.min(second.z, third.z));
            double horizontal = distanceToInterval(first.x, second.x, third.x);
            double vertical = distanceToInterval(first.y, second.y, third.y);
            if (Math.hypot(horizontal, vertical) > view.maxRadius(near, far) - 1e-6) return true;
            if (subdivision == 16) return false;
            Vec3 firstMid = first.lerp(second, .5);
            Vec3 secondMid = second.lerp(third, .5);
            Vec3 thirdMid = third.lerp(first, .5);
            return clear(first, firstMid, thirdMid, subdivision + 1) && clear(firstMid, second, secondMid, subdivision + 1)
                && clear(thirdMid, secondMid, third, subdivision + 1) && clear(firstMid, secondMid, thirdMid, subdivision + 1);
        }

        private static double distanceToInterval(double first, double second, double third) {
            double low = Math.min(first, Math.min(second, third));
            double high = Math.max(first, Math.max(second, third));
            return Math.max(0, Math.max(low, -high));
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
