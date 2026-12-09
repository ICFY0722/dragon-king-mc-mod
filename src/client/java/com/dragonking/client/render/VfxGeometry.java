package com.dragonking.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleFunction;
import java.util.function.DoubleUnaryOperator;
import java.util.function.IntToDoubleFunction;

public final class VfxGeometry {
    public static final double TAU = Math.PI * 2;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final Vec3 LIGHT_DIRECTION = new Vec3(-.46, .80, .38).normalize();
    private static final double FIRST_PERSON_AIM = 28;
    private static final double FIRST_PERSON_FADE = 31.5;
    private static final double AIM_SECANT = 1 / Math.cos(Math.toRadians(FIRST_PERSON_AIM));
    private static final Corridor FIRST_PERSON_CORRIDOR = new Corridor(0, FIRST_PERSON_AIM, FIRST_PERSON_FADE);
    private static final RingProfile BEVEL = new RingProfile(
        new double[]{-.62, .62, 1, 1, .62, -.62, -1, -1},
        new double[]{1, 1, .42, -.42, -1, -1, -.42, .42},
        new double[]{1.22, 1.08, .90, .63, .45, .61, .78, 1.03});
    private static final RingProfile FILAMENT = new RingProfile(
        new double[]{0, 1, 0, -1}, new double[]{1, 0, -1, 0}, new double[]{1.18, .88, .59, 1.01});
    private static final RenderType SHELL = VfxRenderState.smoothShell();
    private static final RenderType TRANSLUCENT = VfxRenderState.smoothTranslucent();
    private static final RenderType BLOOM = VfxRenderState.smoothAdditive();
    private static final double[] GLOW_BANDS = {-1, -.75, -.5, -.25, 0, .25, .5, .75, 1};
    private static final float[] GLOW_OPACITY = {0, .098f, .373f, .784f, 1, .784f, .373f, .098f, 0};
    private static final double[] BLADE_OFFSETS = {0, -.13, -.42, -1, -.42, -.13};
    private static final double[] BLADE_HEIGHTS = {0, .13, .086, 0, -.086, -.13};
    private static final int[] BLADE_COLORS = {0xfff6cf, 0xffcf5c, 0xff8728, 0xe0321f, 0xaa212b, 0xffad26};
    private static final float[] BLADE_OPACITY = {.96f, .92f, .66f, 0, .58f, .86f};
    private static final float[] RUNE_BEVEL_UV = {0, .15f, .85f, 1};
    // Geometry is submitted on the render thread. Borrow scratch so a nested path callback can render safely.
    private static final ArrayDeque<Sections> SECTION_POOL = new ArrayDeque<>();
    private static final Map<Integer, UnitCircle> CIRCLES = new HashMap<>();
    private static Sightline sightline;

    private VfxGeometry() {}

    private record Corridor(double clearDepth, double aimTangent, double fadeTangent, boolean thirdPerson) {
        Corridor(double clearDepth, double aimDegrees, double fadeDegrees) {
            this(clearDepth, Math.tan(Math.toRadians(aimDegrees)), Math.tan(Math.toRadians(fadeDegrees)), clearDepth > 0);
        }

        private double tunnelRadius(double depth) {
            return 1.15 + .70 * depth / clearDepth;
        }

        float fade(double depth, double spreadSquared) {
            if (depth <= 0) return 0;
            double inner = depth * aimTangent;
            double outer = depth * fadeTangent;
            if (thirdPerson && depth <= clearDepth) {
                inner = tunnelRadius(depth);
                outer = inner + .25;
            } else if (!thirdPerson && depth < 3.4) {
                inner = Math.max(.68 + depth * .26, inner);
            }
            outer = Math.max(inner + .30, outer);
            float fraction = (float) Mth.clamp((spreadSquared - inner * inner) / (outer * outer - inner * inner), 0, 1);
            return fraction * fraction * (3 - 2 * fraction);
        }

        double exclusionBound(double minDepth, double maxDepth) {
            if (thirdPerson) {
                double near = minDepth <= clearDepth ? tunnelRadius(Math.min(maxDepth, clearDepth)) : 0;
                double far = maxDepth > clearDepth ? maxDepth * aimTangent : 0;
                return Math.max(near, far);
            }
            double near = minDepth < 3.4 ? .68 + Math.min(maxDepth, 3.4) * .26 : 0;
            return Math.max(near, maxDepth * aimTangent);
        }
    }

    static final class Sightline {
        private final Vector3f eye;
        private final Vector3f forward;
        private final Vector3f right;
        private final Vector3f up;
        private final Corridor corridor;
        private final Vector3f[] points = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
        private final float[] horizontal = new float[4];
        private final float[] vertical = new float[4];
        private final float[] depth = new float[4];
        private final float[] opacity = new float[4];
        private final int[] colors = new int[4];
        private final float[] u = new float[4];
        private final float[] v = new float[4];
        private final Vector3f[] normals = new Vector3f[4];
        private int count;

        Sightline(Vector3f eye, Vector3f forward, Corridor corridor) {
            this.eye = eye;
            this.forward = forward;
            this.corridor = corridor;
            Vector3f axis = Math.abs(forward.y) > .9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
            right = forward.cross(axis, new Vector3f()).normalize();
            up = right.cross(forward, new Vector3f());
        }

        // Test the complete quad, since a wide facet can cross the sightline with all four corners outside it.
        void submit(VertexConsumer out, float x, float y, float z, int color, float alpha) {
            submit(out, x, y, z, color, alpha, false, 0, 0, null);
        }

        void submit(VertexConsumer out, float x, float y, float z, int color, float alpha,
                    boolean textured, float texU, float texV, Vector3f normal) {
            int i = count++;
            points[i].set(x, y, z);
            colors[i] = color;
            u[i] = texU;
            v[i] = texV;
            normals[i] = normal;
            x -= eye.x;
            y -= eye.y;
            z -= eye.z;
            horizontal[i] = x * right.x + y * right.y + z * right.z;
            vertical[i] = x * up.x + y * up.y + z * up.z;
            depth[i] = x * forward.x + y * forward.y + z * forward.z;
            double spread = horizontal[i] * horizontal[i] + vertical[i] * vertical[i];
            opacity[i] = alpha * corridor.fade(depth[i], spread);
            if (count < 4) return;
            count = 0;
            if (opacity[0] + opacity[1] + opacity[2] + opacity[3] < 1 / 255f) return;
            if (touchesCorridor(0, 1, 2) || touchesCorridor(0, 2, 3)) return;
            for (int corner = 0; corner < 4; corner++) {
                Vector3f point = points[corner];
                out.vertex(point.x, point.y, point.z);
                if (textured) out.uv(u[corner], v[corner]);
                writeColor(out, colors[corner], opacity[corner]);
                Vector3f n = normals[corner];
                if (n != null) out.normal(n.x, n.y, n.z);
                out.endVertex();
            }
        }

        private boolean touchesCorridor(int first, int second, int third) {
            double maxDepth = Math.max(depth[first], Math.max(depth[second], depth[third]));
            if (maxDepth <= 0) return false;
            double minDepth = Math.min(depth[first], Math.min(depth[second], depth[third]));
            double radius = corridor.exclusionBound(minDepth, maxDepth);
            double nearest = hitsCenter(first, second, third) ? 0 : Math.min(edgeDistanceSquared(first, second),
                Math.min(edgeDistanceSquared(second, third), edgeDistanceSquared(third, first)));
            return nearest <= radius * radius;
        }

        private double edgeDistanceSquared(int start, int end) {
            double x = horizontal[start], y = vertical[start];
            double dx = horizontal[end] - x, dy = vertical[end] - y;
            double lengthSquared = dx * dx + dy * dy;
            double fraction = lengthSquared == 0 ? 0 : Mth.clamp(-(x * dx + y * dy) / lengthSquared, 0, 1);
            x += fraction * dx;
            y += fraction * dy;
            return x * x + y * y;
        }
        private boolean hitsCenter(int a, int b, int c) {
            float ab = horizontal[a] * vertical[b] - horizontal[b] * vertical[a];
            float bc = horizontal[b] * vertical[c] - horizontal[c] * vertical[b];
            float ca = horizontal[c] * vertical[a] - horizontal[a] * vertical[c];
            if (ab + bc + ca == 0) return false;
            return ab >= 0 && bc >= 0 && ca >= 0 || ab <= 0 && bc <= 0 && ca <= 0;
        }
    }

    static Sightline protectSightline(PoseStack pose, Vec3 eye, Vec3 forward) {
        return protectSightline(pose, eye, forward, FIRST_PERSON_CORRIDOR);
    }

    static Sightline protectThirdPersonSightline(PoseStack pose, Vec3 eye, Vec3 forward, double clearDepth) {
        return protectSightline(pose, eye, forward, new Corridor(clearDepth, 18, 19.8));
    }

    private static Sightline protectSightline(PoseStack pose, Vec3 eye, Vec3 forward, Corridor corridor) {
        var matrix = pose.last().pose();
        Sightline previous = sightline;
        sightline = new Sightline(matrix.transformPosition((float) eye.x, (float) eye.y, (float) eye.z, new Vector3f()),
            matrix.transformDirection((float) forward.x, (float) forward.y, (float) forward.z, new Vector3f()).normalize(), corridor);
        return previous;
    }

    static void restoreSightline(Sightline previous) {
        sightline = previous;
    }

    static float boundsFade(PoseStack pose, Vec3 center, double extent) {
        if (sightline == null) return 1;
        var delta = pose.last().pose().transformPosition((float) center.x, (float) center.y, (float) center.z, new Vector3f())
            .sub(sightline.eye);
        double depth = delta.dot(sightline.forward);
        double far = depth + extent;
        if (far <= 0) return 0;
        double nearest = Math.max(0, Math.sqrt(Math.max(0, delta.lengthSquared() - depth * depth)) - extent);
        if (nearest <= sightline.corridor.exclusionBound(depth - extent, far)) return 0;
        return sightline.corridor.fade(far, nearest * nearest);
    }

    static float peripheralFade(Vec3 center, Vec3 eye, Vec3 forward, double extent) {
        Vec3 delta = center.subtract(eye);
        double depth = delta.dot(forward);
        double radial = Math.max(0, Math.sqrt(Math.max(0, delta.lengthSqr() - depth * depth)) - extent * AIM_SECANT);
        return FIRST_PERSON_CORRIDOR.fade(depth, radial * radial);
    }

    private record RingProfile(double[] radial, double[] vertical, double[] shade) {}

    private static final class UnitCircle {
        final double[] cos;
        final double[] sin;

        UnitCircle(int steps) {
            cos = new double[steps];
            sin = new double[steps];
            for (int i = 0; i < steps; i++) {
                double angle = TAU * i / steps;
                cos[i] = Math.cos(angle);
                sin[i] = Math.sin(angle);
            }
        }
    }

    private record Sections(Vec3[] first, Vec3[] second) {}

    private static Sections borrowSections(int size) {
        Sections sections = SECTION_POOL.pollFirst();
        return sections != null && sections.first.length >= size ? sections
            : new Sections(new Vec3[size], new Vec3[size]);
    }

    public static MultiBufferSource.BufferSource orderedBatches() {
        // Dynamic player skins use the fallback builder.
        return MultiBufferSource.immediateWithBuffers(fixedBuffers(VfxRenderState.worldOrder()), new BufferBuilder(2048));
    }

    static Map<RenderType, BufferBuilder> fixedBuffers(List<RenderType> layers) {
        Map<RenderType, BufferBuilder> fixed = new LinkedHashMap<>();
        for (RenderType type : layers) fixed.put(type, new BufferBuilder(2048));
        return fixed;
    }

    static VertexConsumer solid(MultiBufferSource buffers) {
        return buffers.getBuffer(TRANSLUCENT);
    }

    static VertexConsumer shell(MultiBufferSource buffers) {
        return buffers.getBuffer(SHELL);
    }

    public static VertexConsumer hot(MultiBufferSource buffers) {
        return VfxBloomPipeline.buffer(buffers, BLOOM);
    }

    public static VertexConsumer flow(MultiBufferSource buffers, boolean additive) {
        return VfxBloomPipeline.buffer(buffers, additive ? VfxRenderState.flowAdditive() : VfxRenderState.flowTranslucent());
    }

    public static VertexConsumer rune(MultiBufferSource buffers, boolean additive) {
        return VfxBloomPipeline.buffer(buffers, additive ? VfxRenderState.runeAdditive() : VfxRenderState.runeTranslucent());
    }

    public static VertexConsumer astral(MultiBufferSource buffers, boolean additive) {
        return VfxBloomPipeline.buffer(buffers, additive ? VfxRenderState.astralAdditive() : VfxRenderState.astralShell());
    }

    public static void grassBlade(PoseStack pose, MultiBufferSource buffers, int steps, DoubleFunction<Vec3> spine,
                                  DoubleUnaryOperator width, double camber, int rootColor, int bladeColor,
                                  int edgeColor, int veinColor, float alpha) {
        curvedLeaf(pose, buffers, steps, spine, width, camber, null, rootColor, bladeColor, edgeColor, veinColor, alpha);
    }

    private static void curvedLeaf(PoseStack pose, MultiBufferSource buffers, int steps, DoubleFunction<Vec3> spine,
                                   DoubleUnaryOperator width, double camber, Vec3 initialAcross,
                                   int rootColor, int bladeColor, int edgeColor, int veinColor, float alpha) {
        if (steps < 1 || alpha < 1 / 255f) return;
        var surface = buffers.getBuffer(TRANSLUCENT);
        Vec3 previous = spine.apply(0);
        Vec3 next = spine.apply(1.0 / steps);
        Vec3 along = tangent(previous, next);
        Vec3 across = initialAcross == null ? side(along) : transport(initialAcross, along);
        LeafSection section = leafSection(previous, along, across, width, camber, 0);
        for (int i = 1; i <= steps; i++) {
            double f = i / (double) steps;
            double before = (i - 1.0) / steps;
            Vec3 at = next;
            next = i == steps ? at : spine.apply((i + 1.0) / steps);
            along = tangent(previous, next);
            across = transport(across, along);
            LeafSection tip = leafSection(at, along, across, width, camber, f);
            int base = mix(rootColor, bladeColor, Math.min(1, before * 3.2));
            int end = mix(rootColor, bladeColor, Math.min(1, f * 3.2));
            int baseRib = mix(base, veinColor, Math.min(.72, before * 1.65));
            int tipRib = mix(end, veinColor, Math.min(.72, f * 1.65));
            int baseEdge = mix(base, edgeColor, Math.min(.46, before * 1.25));
            int tipEdge = mix(end, edgeColor, Math.min(.46, f * 1.25));
            leafFace(pose, surface, section.left, section.rib, tip.rib, tip.left, baseEdge, baseRib, tipRib, tipEdge, alpha);
            leafFace(pose, surface, tip.right, tip.rib, section.rib, section.right, tipEdge, tipRib, baseRib, baseEdge, alpha);
            section = tip;
            previous = at;
        }
    }

    private record LeafSection(Vec3 left, Vec3 rib, Vec3 right) {}

    private static LeafSection leafSection(Vec3 at, Vec3 along, Vec3 across, DoubleUnaryOperator width,
                                           double camber, double f) {
        double profile = .032 + (.26 + 2.27 * Math.sin(Math.PI * f)) * Math.pow(1 - f, 1.52);
        Vec3 normal = across.cross(along);
        double twist = .39 * Math.sin(Math.PI * f) - .35 * f;
        Vec3 span = across.scale(Math.cos(twist)).add(normal.scale(Math.sin(twist)))
            .scale(Math.max(0, width.applyAsDouble(f)) * profile);
        Vec3 rib = at.add(span.cross(along).scale(camber * (.72 + .28 * Math.cos(TAU * f))));
        return new LeafSection(at.subtract(span), rib, at.add(span));
    }

    private static void leafFace(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                                 int edgeA, int ribA, int ribB, int edgeB, float alpha) {
        vertex(pose, out, a, edgeA, alpha * .72f);
        vertex(pose, out, b, ribA, alpha);
        vertex(pose, out, c, ribB, alpha);
        vertex(pose, out, d, edgeB, alpha * .72f);
    }

    public static void blossomFlower(PoseStack pose, MultiBufferSource buffers, Vec3 center, Vec3 normal,
                                     double radius, int petalColor, int coreColor, float alpha) {
        if (radius <= 0 || alpha < 1 / 255f) return;
        Vec3 axis = normal.lengthSqr() < .001 ? UP : normal.normalize();
        Vec3 across = side(axis);
        Vec3 up = axis.cross(across);
        int rim = mix(petalColor, 0xe4ffff, .62);
        for (int i = 0; i < 5; i++) {
            double angle = i * TAU / 5;
            Vec3 petal = combine(across, Math.cos(angle), up, Math.sin(angle));
            DoubleFunction<Vec3> cup = f -> center.add(petal.scale(radius * (.078 + .922 * f)))
                .add(axis.scale(radius * (.51 * f * f - .085 * Math.sin(Math.PI * f))));
            curvedLeaf(pose, buffers, 4, cup, f -> radius * (.28 + .15 * f), -.29, axis.cross(petal),
                mix(petalColor, coreColor, .47), petalColor, rim, rim, alpha);
        }
        softOrb(pose, hot(buffers), center.add(axis.scale(radius * .13)), axis, radius * .28, coreColor, alpha);
    }

    /** Joins two sampled edges. The edges are mapped to v=0 and v=1. */
    public static void flowStrip(PoseStack pose, MultiBufferSource buffers, int steps,
                                 DoubleFunction<Vec3> leftEdge, DoubleFunction<Vec3> rightEdge,
                                 DoubleUnaryOperator opacity, float lengthScale, int color, float alpha, boolean additive) {
        if (steps < 1) return;
        VertexConsumer out = flow(buffers, additive);
        Vec3 left = leftEdge.apply(0);
        Vec3 right = rightEdge.apply(0);
        float previousAlpha = alpha * (float) opacity.applyAsDouble(0);
        for (int i = 1; i <= steps; i++) {
            double f = i / (double) steps;
            Vec3 nextLeft = leftEdge.apply(f);
            Vec3 nextRight = rightEdge.apply(f);
            float nextAlpha = alpha * (float) opacity.applyAsDouble(f);
            texturedStripSegment(pose, out, left, right, nextLeft, nextRight, lengthScale * (i - 1) / steps,
                lengthScale * i / steps, color, previousAlpha, nextAlpha);
            left = nextLeft;
            right = nextRight;
            previousAlpha = nextAlpha;
        }
    }

    /** Sweeps a strip along a centerline using a parallel-transported width axis. */
    public static void flowRibbon(PoseStack pose, MultiBufferSource buffers, int steps, DoubleFunction<Vec3> path,
                                   Vec3 initialAcross, DoubleUnaryOperator halfWidth, DoubleUnaryOperator opacity,
                                   float lengthScale, int color, float alpha, boolean additive) {
        if (steps < 1) return;
        VertexConsumer out = flow(buffers, additive);
        Vec3 previous = path.apply(0);
        Vec3 next = path.apply(1.0 / steps);
        Vec3 across = transport(initialAcross, tangent(previous, next));
        Vec3 offset = across.scale(halfWidth.applyAsDouble(0));
        float previousAlpha = alpha * (float) opacity.applyAsDouble(0);
        for (int i = 1; i <= steps; i++) {
            double f = i / (double) steps;
            Vec3 at = next;
            next = i == steps ? at : path.apply((i + 1.0) / steps);
            across = transport(across, tangent(previous, next));
            Vec3 nextOffset = across.scale(halfWidth.applyAsDouble(f));
            float nextAlpha = alpha * (float) opacity.applyAsDouble(f);
            texturedStripSegment(pose, out, previous.subtract(offset), previous.add(offset), at.subtract(nextOffset),
                at.add(nextOffset), lengthScale * (i - 1) / steps, lengthScale * i / steps, color, previousAlpha, nextAlpha);
            previous = at;
            offset = nextOffset;
            previousAlpha = nextAlpha;
        }
    }

    private static void texturedStripSegment(PoseStack pose, VertexConsumer out, Vec3 left, Vec3 right,
                                             Vec3 nextLeft, Vec3 nextRight, float u0, float u1,
                                             int color, float alpha0, float alpha1) {
        texturedVertex(pose, out, left, u0, 0, color, alpha0, null);
        texturedVertex(pose, out, nextLeft, u1, 0, color, alpha1, null);
        texturedVertex(pose, out, nextRight, u1, 1, color, alpha1, null);
        texturedVertex(pose, out, right, u0, 1, color, alpha0, null);
    }

    /** An XZ annulus with an elevated face and sloped inner and outer edges. Repeats count whole atlas wraps. */
    public static void runeBandRing(PoseStack pose, MultiBufferSource buffers, Vec3 center, int steps, double innerRadius,
                                    double outerRadius, double bevelHeight, int repeats, int color, float alpha,
                                    boolean additive) {
        runeBandRing(pose, buffers, (radius, angle, height) -> center.add(polar(radius, angle, height)),
            steps, innerRadius, outerRadius, bevelHeight, repeats, color, alpha, additive);
    }

    @FunctionalInterface
    interface RingSurface {
        Vec3 point(double radius, double angle, double height);
    }

    static void runeBandRing(PoseStack pose, MultiBufferSource buffers, RingSurface surface, int steps, double innerRadius,
                             double outerRadius, double bevelHeight, int repeats, int color, float alpha, boolean additive) {
        if (steps < 3 || innerRadius < 0 || outerRadius <= innerRadius || repeats < 1) return;
        VertexConsumer out = rune(buffers, additive);
        double width = outerRadius - innerRadius;
        Sections scratch = borrowSections(RUNE_BEVEL_UV.length);
        Vec3[] previous = scratch.first;
        Vec3[] next = scratch.second;
        try {
            runeSection(previous, surface, 0, innerRadius, width, bevelHeight);
            for (int i = 1; i <= steps; i++) {
                runeSection(next, surface, TAU * (i % steps) / steps, innerRadius, width, bevelHeight);
                float u0 = repeats * ((i - 1f) / steps);
                float u1 = repeats * (i / (float) steps);
                for (int j = 1; j < RUNE_BEVEL_UV.length; j++) {
                    float v0 = RUNE_BEVEL_UV[j - 1];
                    float v1 = RUNE_BEVEL_UV[j];
                    texturedVertex(pose, out, previous[j - 1], u0, v0, color, alpha, null);
                    texturedVertex(pose, out, next[j - 1], u1, v0, color, alpha, null);
                    texturedVertex(pose, out, next[j], u1, v1, color, alpha, null);
                    texturedVertex(pose, out, previous[j], u0, v1, color, alpha, null);
                }
                Vec3[] swap = previous;
                previous = next;
                next = swap;
            }
        } finally {
            SECTION_POOL.addFirst(scratch);
        }
    }

    private static void runeSection(Vec3[] section, RingSurface surface, double angle, double radius, double width,
                                    double bevelHeight) {
        for (int j = 0; j < RUNE_BEVEL_UV.length; j++) {
            double r = radius + width * RUNE_BEVEL_UV[j];
            double height = j == 0 || j == RUNE_BEVEL_UV.length - 1 ? 0 : bevelHeight;
            section[j] = surface.point(r, angle, height);
        }
    }

    public static void softOrb(PoseStack pose, VertexConsumer out, Vec3 center, Vec3 normal, double radius,
                               int color, float alpha) {
        Vec3 across = side(normal);
        Vec3 up = normal.cross(across).normalize();
        UnitCircle circle = CIRCLES.computeIfAbsent(12, UnitCircle::new);
        int core = mix(color, 0xfff5de, .64);
        for (int i = 0; i < 12; i++) {
            int j = (i + 1) % 12;
            Vec3 a = combine(across, radius * circle.cos[i], up, radius * circle.sin[i]);
            Vec3 b = combine(across, radius * circle.cos[j], up, radius * circle.sin[j]);
            Vec3 innerA = center.add(a.scale(.35));
            Vec3 innerB = center.add(b.scale(.35));
            gradient(pose, out, center, center, innerB, innerA, core, color, alpha, alpha, alpha * .55f, alpha * .55f);
            gradient(pose, out, innerA, innerB, center.add(b), center.add(a), color, color, alpha * .55f, alpha * .55f, 0, 0);
        }
    }

    /** A cylindrical rune gate with v=0 at its base and v=1 at its top. */
    public static void runeCylinder(PoseStack pose, MultiBufferSource buffers, Vec3 base, Vec3 top, int steps,
                                     double radius, int repeats, int color, float alpha, boolean additive) {
        Vec3 axis = top.subtract(base);
        if (steps < 3 || radius <= 0 || repeats < 1 || axis.lengthSqr() < 1e-8) return;
        VertexConsumer out = rune(buffers, additive);
        axis = axis.normalize();
        Vec3 across = side(axis).scale(radius);
        Vec3 up = axis.cross(across);
        UnitCircle circle = CIRCLES.computeIfAbsent(steps, UnitCircle::new);
        Vec3 previous = across;
        for (int i = 1; i <= steps; i++) {
            int j = i % steps;
            Vec3 next = combine(across, circle.cos[j], up, circle.sin[j]);
            texturedStripSegment(pose, out, base.add(previous), top.add(previous), base.add(next), top.add(next),
                repeats * ((i - 1f) / steps), repeats * (i / (float) steps), color, alpha, alpha);
            previous = next;
        }
    }

    public static Vec3 polar(double radius, double angle, double height) {
        return new Vec3(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
    }

    static void bevelRing(PoseStack pose, VertexConsumer out, int steps, DoubleFunction<Vec3> center,
                          double halfWidth, double halfHeight, int color, float alpha) {
        ring(pose, out, steps, center, 0, halfWidth, halfHeight, color, alpha, BEVEL);
    }

    static void filament(PoseStack pose, VertexConsumer out, int steps, double radius, double halfWidth,
                         double halfHeight, int color, float alpha) {
        ring(pose, out, steps, null, radius, halfWidth, halfHeight, color, alpha, FILAMENT);
    }

    private static void ring(PoseStack pose, VertexConsumer out, int steps, DoubleFunction<Vec3> center,
                             double radius, double width, double height, int color, float alpha, RingProfile profile) {
        if (steps < 3) return;
        UnitCircle circle = CIRCLES.computeIfAbsent(steps, UnitCircle::new);
        int sides = profile.radial.length;
        Sections scratch = borrowSections(sides);
        try {
            Vec3[] previous = scratch.first;
            Vec3[] next = scratch.second;
            Vec3 first = ringCenter(circle, center, radius, 0);
            Vec3 second = ringCenter(circle, center, radius, 1);
            Vec3 last = ringCenter(circle, center, radius, steps - 1);
            Vec3 at = first;
            Vec3 after = second;
            ringSection(previous, first, last, second, width, height, profile);
            double lightX = .06 * Math.cos(.9);
            double lightZ = .06 * Math.sin(.9);
            for (int i = 1; i <= steps; i++) {
                Vec3 before = at;
                at = after;
                after = i < steps - 2 ? ringCenter(circle, center, radius, i + 1)
                    : i == steps - 2 ? last : i == steps - 1 ? first : second;
                ringSection(next, at, before, after, width, height, profile);
                int index = i % steps;
                double azimuthLight = .94 + lightX * circle.cos[index] - lightZ * circle.sin[index];
                for (int j = 0; j < sides; j++) {
                    int k = (j + 1) % sides;
                    int faceColor = tint(color, profile.shade[j] * azimuthLight);
                    face(pose, out, previous[j], next[j], next[k], previous[k], faceColor, faceColor, alpha, alpha);
                }
                Vec3[] swap = previous;
                previous = next;
                next = swap;
            }
        } finally {
            SECTION_POOL.addFirst(scratch);
        }
    }

    private static Vec3 ringCenter(UnitCircle circle, DoubleFunction<Vec3> center, double radius, int index) {
        return center == null ? new Vec3(circle.cos[index] * radius, 0, circle.sin[index] * radius)
            : center.apply(TAU * index / circle.cos.length);
    }

    private static void ringSection(Vec3[] section, Vec3 at, Vec3 before, Vec3 after, double width, double height,
                                    RingProfile profile) {
        double x = after.z - before.z;
        double z = before.x - after.x;
        double length = Math.sqrt(x * x + z * z);
        double scale = length < 1e-4 ? 0 : width / length;
        for (int i = 0; i < profile.radial.length; i++) {
            section[i] = at.add(x * scale * profile.radial[i], height * profile.vertical[i], z * scale * profile.radial[i]);
        }
    }

    static void shockwave(PoseStack pose, MultiBufferSource buffers, double radius, int steps, int color, float alpha) {
        filament(pose, hot(buffers), steps, radius, .031, .026, mix(color, 0xfff5df, .66), alpha * .84f);
        mistWaveRibbon(pose, hot(buffers), steps, f -> polar(radius, TAU * f, 0),
            a -> .26, color, tint(color, .45), alpha * .51f);
    }

    public static void compassHalo(PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer brass = solid(buffers);
        VertexConsumer light = hot(buffers);
        bevelRing(pose, brass, 48, a -> polar(1.30, a, 0), .023, .012, 0xbb843f, .68f);
        filament(pose, light, 48, 1.23, .009, .008, 0xffd087, .39f);
        bevelRing(pose, light, 48, a -> polar(.91 + .09 * Math.cos(8 * a), a, 0),
            .012, .008, 0xffb455, .46f);
        for (int i = 0; i < 8; i++) {
            double a = TAU * i / 8;
            boolean cardinal = (i & 1) == 0;
            Vec3 tip = polar(cardinal ? 1.48 : 1.36, a, 0);
            Vec3 root = polar(cardinal ? .72 : 1.03, a, 0);
            diamond(pose, brass, polar(1.30, a, 0), cardinal ? .065 : .038, .021, 0xe3a451, .66f);
            for (int sign = -1; sign <= 1; sign += 2) {
                Vec3 shoulder = polar(cardinal ? 1.07 : 1.15, a + sign * .082, 0);
                wire(pose, light, 6, spline(root, shoulder, tip), f -> .006 + .005 * Math.sin(Math.PI * f),
                    0xffcd79, cardinal ? .54f : .34f);
            }
        }
    }

    // Cross-section order runs from the hot cutting edge around the convex blade to its fading tail.
    static void crescent(PoseStack pose, MultiBufferSource buffers, double radius, double width, double sweep,
                         float alpha) {
        if (alpha > .7f) {
            float backing = Mth.clamp((alpha - .7f) / .3f, 0f, 1f);
            flowRibbon(pose, buffers, 36, f -> bladePoint(radius, width, sweep, f, -.55, .02),
                UP, f -> width * (.15 + .32 * Math.sin(Math.PI * f)), f -> endFade(f, .22),
                3.8f, 0xbd570f, alpha * backing, false);
        }
        crescent(pose, buffers, radius, width, sweep, BLADE_COLORS, 0xffb535, 0xff6328, alpha);
    }

    static void crescent(PoseStack pose, MultiBufferSource buffers, double radius, double width, double sweep,
                         int[] colors, int innerFlame, int outerFlame, float alpha) {
        var out = solid(buffers);
        int steps = 36;
        int sides = BLADE_OFFSETS.length;
        Sections scratch = borrowSections(sides);
        try {
            Vec3[] previous = scratch.first;
            Vec3[] next = scratch.second;
            bladeSection(previous, radius, width, sweep, 0);
            float previousAlpha = 0;
            for (int i = 1; i <= steps; i++) {
                double f = i / (double) steps;
                bladeSection(next, radius, width, sweep, f);
                float nextAlpha = alpha * endFade(f, .16);
                for (int j = 0; j < sides; j++) {
                    int k = (j + 1) % sides;
                    gradient(pose, out, previous[j], next[j], next[k], previous[k], colors[j], colors[k],
                        BLADE_OPACITY[j] * previousAlpha, BLADE_OPACITY[j] * nextAlpha,
                        BLADE_OPACITY[k] * nextAlpha, BLADE_OPACITY[k] * previousAlpha);
                }
                Vec3[] swap = previous;
                previous = next;
                next = swap;
                previousAlpha = nextAlpha;
            }
        } finally {
            SECTION_POOL.addFirst(scratch);
        }
        DoubleFunction<Vec3> edge = f -> bladePoint(radius, width, sweep, f, 0, 0);
        radiantPath(pose, buffers, steps, edge, f -> width * .057 * endFade(f, .16),
            colors[0], colors[5], colors[3], alpha);
        for (int i = 0; i < 3; i++) {
            double trail = .60 + .52 * i;
            DoubleFunction<Vec3> flame = f -> bladePoint(radius, width, sweep, f,
                -trail - .20 * Math.sin(19 * f + trail), -.11 * trail)
                .add(0, .18 * trail * Math.sin(Math.PI * f), 0);
            flowRibbon(pose, buffers, steps, flame, UP, f -> width * (.10 + .37 * Math.sin(Math.PI * f)),
                f -> endFade(f, .23), 4.4f + i, i == 0 ? innerFlame : outerFlame, alpha * (.99f - .17f * i), true);
        }
    }

    private static void bladeSection(Vec3[] section, double radius, double width, double sweep, double f) {
        double angle = (f - .5) * sweep;
        double x = Math.cos(angle);
        double z = Math.sin(angle);
        double taper = width * bladeTaper(f);
        double lift = width * .26 * Math.sin(TAU * f);
        for (int i = 0; i < BLADE_OFFSETS.length; i++) {
            double r = radius + BLADE_OFFSETS[i] * taper;
            section[i] = new Vec3(x * r - radius * .76, lift + BLADE_HEIGHTS[i] * taper, z * r);
        }
    }

    private static Vec3 bladePoint(double radius, double width, double sweep, double f, double offset, double height) {
        double taper = width * bladeTaper(f);
        double angle = (f - .5) * sweep;
        double r = radius + offset * taper;
        return new Vec3(Math.cos(angle) * r - radius * .76,
            height * taper + width * .26 * Math.sin(TAU * f), Math.sin(angle) * r);
    }

    private static double bladeTaper(double f) {
        return f <= 0 || f >= 1 ? 0 : Math.pow(Math.sin(Math.PI * f), .78);
    }

    static void crescentScar(PoseStack pose, MultiBufferSource buffers, double radius, double width, double sweep,
                             float alpha) {
        crescentScar(pose, buffers, radius, width, sweep, 0xfff1c0, 0xff9a39, 0xd92731, alpha);
    }

    static void crescentScar(PoseStack pose, MultiBufferSource buffers, double radius, double width, double sweep,
                             int core, int body, int aura, float alpha) {
        DoubleFunction<Vec3> fracture = f -> bladePoint(radius, width, sweep, .08 + .84 * f, .18, .06)
            .add(0, .10 * Math.sin(TAU * f) + .051 * Math.sin(f * 87), .054 * Math.sin(f * 63));
        rift(pose, buffers, 28, fracture, .039, core, body, aura, alpha);
    }

    static void rift(PoseStack pose, MultiBufferSource buffers, int steps, DoubleFunction<Vec3> path,
                     double width, float alpha) {
        rift(pose, buffers, steps, path, width, 0xfff1c0, 0xff9a39, 0xd92731, alpha);
    }

    private static void rift(PoseStack pose, MultiBufferSource buffers, int steps, DoubleFunction<Vec3> path,
                             double width, int core, int body, int aura, float alpha) {
        mistWaveRibbon(pose, solid(buffers), steps, path, f -> width * (2.8 + 2 * Math.sin(Math.PI * f)),
            .54, 0x882c1d, 0x3c1722, alpha * .74f);
        radiantPath(pose, buffers, steps, path, f -> width * endFade(f, .27)
            * (.73 + .27 * Math.sin(Math.PI * f)), core, body, aura, alpha);
    }

    public static void doubleLayerBeam(PoseStack pose, MultiBufferSource buffers, Vec3 start, Vec3 end,
                                       double glowRadius, double bodyRadius, double coreRadius,
                                       int glowColor, int bodyColor, int coreColor, float alpha) {
        doubleLayerBeam(pose, buffers, 1, f -> start.lerp(end, f), glowRadius, bodyRadius, coreRadius,
            glowColor, bodyColor, coreColor, alpha);
    }

    static void doubleLayerBeam(PoseStack pose, MultiBufferSource buffers, int steps, DoubleFunction<Vec3> path,
                                double glowRadius, double bodyRadius, double coreRadius,
                                int glowColor, int bodyColor, int coreColor, float alpha) {
        multiShellBeam(pose, buffers, steps, path, glowRadius, bodyRadius, coreRadius, glowColor, bodyColor, coreColor, alpha);
    }

    static void multiShellBeam(PoseStack pose, MultiBufferSource buffers, int steps, DoubleFunction<Vec3> path,
                               double glowRadius, double bodyRadius, double coreRadius,
                               int glowColor, int bodyColor, int coreColor, float alpha) {
        int segments = Math.max(4, steps);
        DoubleUnaryOperator profile = f -> .32 + .68 * Math.sin(Math.PI * f);
        smoothRimStrip(pose, buffers, segments, path, f -> glowRadius * profile.applyAsDouble(f),
            f -> .28 + .72 * endFade(f, .23), glowColor, alpha * .80f);
        sweep(pose, hot(buffers), segments, 4, path, f -> bodyRadius * profile.applyAsDouble(f), bodyColor, alpha * .31f);
        sweep(pose, hot(buffers), segments, 4, path, f -> coreRadius * profile.applyAsDouble(f), coreColor, alpha * .89f);
    }

    static void radiantPath(PoseStack pose, MultiBufferSource buffers, int steps, DoubleFunction<Vec3> path,
                            DoubleUnaryOperator width, int core, int body, int aura, float alpha) {
        var out = hot(buffers);
        smoothRimStrip(pose, out, steps, path, f -> width.applyAsDouble(f) * 3.5, f -> 1, aura, alpha * .98f, 2);
        wire(pose, out, steps, path, width, body, alpha * .56f);
        wire(pose, out, steps, path, f -> width.applyAsDouble(f) * .48, core, alpha * .90f);
    }

    static void branchingLightning(PoseStack pose, MultiBufferSource buffers, Vec3 start, Vec3 end,
                                    double phase, double width, int glow, int body, int core, float alpha) {
        Vec3 axis = end.subtract(start).normalize();
        if (axis.lengthSqr() < .001) return;
        Vec3 lateral = side(axis);
        Vec3 vertical = axis.cross(lateral);
        double spread = Math.min(.55, start.distanceTo(end) * .11);
        DoubleFunction<Vec3> bolt = f -> start.lerp(end, f)
            .add(lateral.scale(Math.sin(f * 83 + phase) * Math.sin(Math.PI * f) * spread))
            .add(vertical.scale(Math.cos(f * 57 - phase) * Math.sin(Math.PI * f) * spread * .66));
        doubleLayerBeam(pose, buffers, 20, bolt, width * 2.6, width, width * .36, glow, body, core, alpha);
        for (int i = 0; i < 3; i++) {
            double from = .23 + i * .16;
            double to = from + .23;
            Vec3 root = bolt.apply(from);
            Vec3 tip = start.lerp(end, to).add(lateral.scale((i % 2 == 0 ? 1 : -1) * spread * 2.1))
                .add(vertical.scale(spread * (.6 - i * .4)));
            radiantPath(pose, buffers, 7, f -> root.lerp(tip, f)
                    .add(vertical.scale(Math.sin(23 * f + phase) * Math.sin(Math.PI * f) * spread * .42)),
                f -> width * .6 * (1 - f), core, body, glow, alpha * .72f);
        }
    }

    static void lightPillar(PoseStack pose, MultiBufferSource buffers, Vec3 foot, Vec3 end, double radius,
                            int body, int core, float alpha) {
        int steps = Math.max(4, (int) Math.ceil(foot.distanceTo(end) * 2));
        DoubleFunction<Vec3> axis = f -> foot.lerp(end, f);
        var glow = hot(buffers);
        smoothRimStrip(pose, glow, steps, axis, f -> radius * (1 - .53 * f),
            f -> (1 - f) * (1 - f), body, alpha * 2.05f);
        smoothRimStrip(pose, glow, steps, axis, f -> radius * (.32 - .23 * f),
            f -> (1 - f) * (1 - f), core, alpha);
    }

    static void lightNeedle(PoseStack pose, VertexConsumer out, Vec3 tip, Vec3 velocity, double width,
                            double length, int color, float alpha) {
        Vec3 axis = velocity.normalize();
        Vec3 tail = tip.subtract(axis.scale(length));
        Vec3 shoulder = tip.subtract(axis.scale(length * .16));
        Vec3 a = side(axis).scale(width);
        Vec3 b = axis.cross(a);
        int core = mix(color, 0xfff8e9, .86);
        needlePlane(pose, out, tip, shoulder, tail, a, color, core, alpha);
        needlePlane(pose, out, tip, shoulder, tail, b, color, core, alpha);
    }

    private static void needlePlane(PoseStack pose, VertexConsumer out, Vec3 tip, Vec3 shoulder, Vec3 tail,
                                    Vec3 across, int color, int core, float alpha) {
        Vec3 a = shoulder.add(across);
        Vec3 b = shoulder.subtract(across);
        gradient(pose, out, a, tail, tail, b, color, color, alpha * .36f, 0, 0, alpha * .36f);
        gradient(pose, out, a, tip, tip, b, color, color, alpha * .36f, 0, 0, alpha * .36f);
        Vec3 narrow = across.scale(.31);
        gradient(pose, out, shoulder.add(narrow), tail.lerp(shoulder, .20), tail.lerp(shoulder, .20),
            shoulder.subtract(narrow), core, core, alpha, 0, 0, alpha);
        gradient(pose, out, shoulder.add(narrow), tip, tip, shoulder.subtract(narrow),
            core, core, alpha, alpha * .53f, alpha * .53f, alpha);
    }

    // Intersecting sheets share four Gaussian bands per side and a transparent outer boundary.
    public static void smoothRimStrip(PoseStack pose, MultiBufferSource buffers, int steps, DoubleFunction<Vec3> path,
                                      DoubleUnaryOperator width, DoubleUnaryOperator strength, int color, float alpha) {
        if (steps < 1) return;
        smoothRimStrip(pose, hot(buffers), steps, path, width, strength, color, alpha);
    }

    static void smoothRimStrip(PoseStack pose, VertexConsumer out, int steps, DoubleFunction<Vec3> path,
                               DoubleUnaryOperator width, DoubleUnaryOperator strength, int color, float alpha) {
        smoothRimStrip(pose, out, steps, path, width, strength, color, alpha, 3);
    }

    private static void smoothRimStrip(PoseStack pose, VertexConsumer out, int steps, DoubleFunction<Vec3> path,
                                       DoubleUnaryOperator width, DoubleUnaryOperator strength, int color, float alpha,
                                       int sheetCount) {
        if (steps < 1) return;
        UnitCircle planes = CIRCLES.computeIfAbsent(sheetCount * 2, UnitCircle::new);
        Vec3 previous = path.apply(0);
        Vec3 next = path.apply(1.0 / steps);
        Vec3 axis = tangent(previous, next);
        Vec3 across = side(axis);
        Vec3 backA = across.scale(width.applyAsDouble(0));
        Vec3 backB = axis.cross(backA);
        float backAlpha = alpha * .37f * (float) strength.applyAsDouble(0);
        for (int i = 1; i <= steps; i++) {
            double f = i / (double) steps;
            Vec3 at = next;
            next = i == steps ? at : path.apply((i + 1.0) / steps);
            axis = tangent(previous, next);
            across = transport(across, axis);
            Vec3 a = across.scale(width.applyAsDouble(f));
            Vec3 b = axis.cross(a);
            float opacity = alpha * .37f * (float) strength.applyAsDouble(f);
            for (int plane = 0; plane < sheetCount; plane++) {
                double x = planes.cos[plane], y = planes.sin[plane];
                softStrip(pose, out, previous, at, combine(backA, x, backB, y), combine(a, x, b, y),
                    color, color, backAlpha, opacity);
            }
            previous = at;
            backA = a;
            backB = b;
            backAlpha = opacity;
        }
    }

    static void mistWaveRibbon(PoseStack pose, VertexConsumer out, int steps, DoubleFunction<Vec3> path,
                               DoubleUnaryOperator width, int crest, int edge, float alpha) {
        mistWaveRibbon(pose, out, steps, path, width, .28, crest, edge, alpha);
    }

    static void mistWaveRibbon(PoseStack pose, VertexConsumer out, int steps, DoubleFunction<Vec3> path,
                               DoubleUnaryOperator width, double curl, int crest, int edge, float alpha) {
        Vec3 previous = path.apply(0);
        Vec3 back = UP.scale(width.applyAsDouble(0));
        float backAlpha = 0;
        for (int i = 1; i <= steps; i++) {
            double f = i / (double) steps;
            Vec3 next = path.apply(f);
            double x = next.z - previous.z;
            double z = previous.x - next.x;
            double length = Math.sqrt(x * x + z * z);
            double span = width.applyAsDouble(f);
            double lean = length < 1e-4 ? 0 : curl * (1 + .68 * Math.sin(f * TAU)) * span / length;
            Vec3 across = new Vec3(x * lean, span, z * lean);
            float opacity = alpha * endFade(f, .21) * (float) (.78 + .22 * Math.sin(f * TAU * 2 + .7));
            softStrip(pose, out, previous, next, back, across, crest, edge, backAlpha, opacity);
            previous = next;
            back = across;
            backAlpha = opacity;
        }
    }

    private static void softStrip(PoseStack pose, VertexConsumer out, Vec3 start, Vec3 end, Vec3 a, Vec3 b,
                                  int center, int edge, float startAlpha, float endAlpha) {
        double left = GLOW_BANDS[0];
        float leftAlpha = GLOW_OPACITY[0];
        int leftColor = edge;
        for (int i = 1; i < GLOW_BANDS.length; i++) {
            double x = GLOW_BANDS[i];
            float rightAlpha = GLOW_OPACITY[i];
            int rightColor = center == edge ? center : mix(center, edge, Math.abs(x));
            offsetVertex(pose, out, start, a, left, leftColor, startAlpha * leftAlpha);
            offsetVertex(pose, out, end, b, left, leftColor, endAlpha * leftAlpha);
            offsetVertex(pose, out, end, b, x, rightColor, endAlpha * rightAlpha);
            offsetVertex(pose, out, start, a, x, rightColor, startAlpha * rightAlpha);
            left = x;
            leftAlpha = rightAlpha;
            leftColor = rightColor;
        }
    }

    // Two intersecting strips give the tiny filigree stems a profile from oblique angles.
    static void wire(PoseStack pose, VertexConsumer out, int steps, DoubleFunction<Vec3> path,
                     DoubleUnaryOperator radius, int color, float alpha) {
        if (steps < 1) return;
        Vec3 previous = path.apply(0);
        Vec3 next = path.apply(1.0 / steps);
        Vec3 axis = tangent(previous, next);
        Vec3 across = side(axis);
        Vec3 backA = across.scale(radius.applyAsDouble(0));
        Vec3 backB = axis.cross(backA);
        for (int i = 1; i <= steps; i++) {
            Vec3 at = next;
            next = i == steps ? at : path.apply((i + 1.0) / steps);
            axis = tangent(previous, next);
            across = transport(across, axis);
            Vec3 a = across.scale(radius.applyAsDouble(i / (double) steps));
            Vec3 b = axis.cross(a);
            wireFace(pose, out, previous, at, backA, a, color, alpha);
            wireFace(pose, out, previous, at, backB, b, color, alpha);
            previous = at;
            backA = a;
            backB = b;
        }
    }

    private static void wireFace(PoseStack pose, VertexConsumer out, Vec3 start, Vec3 end, Vec3 a, Vec3 b,
                                 int color, float alpha) {
        offsetVertex(pose, out, start, a, 1, color, alpha);
        offsetVertex(pose, out, end, b, 1, color, alpha);
        offsetVertex(pose, out, end, b, -1, color, alpha);
        offsetVertex(pose, out, start, a, -1, color, alpha);
    }

    static float endFade(double f, double margin) {
        double x = Math.max(0, Math.min(1, Math.min(f, 1 - f) / margin));
        return (float) (x * x * (3 - 2 * x));
    }

    public static void peripheralFlash(PoseStack pose, MultiBufferSource.BufferSource buffers, int width, int height,
                                       int color, float alpha) {
        VertexConsumer out = buffers.getBuffer(VfxRenderState.periphery());
        Vec3[] outer = {Vec3.ZERO, new Vec3(width, 0, 0), new Vec3(width, height, 0), new Vec3(0, height, 0)};
        Vec3 center = new Vec3(width * .5, height * .5, 0);
        for (int i = 0; i < outer.length; i++) {
            Vec3 a = outer[i];
            Vec3 b = outer[(i + 1) % outer.length];
            face(pose, out, a, b, b.lerp(center, .12), a.lerp(center, .12), color, color, alpha, 0);
        }
        float fog = RenderSystem.getShaderFogStart();
        RenderSystem.setShaderFogStart(Float.MAX_VALUE);
        try {
            buffers.endBatch(VfxRenderState.periphery());
        } finally {
            RenderSystem.setShaderFogStart(fog);
        }
    }

    static void link(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, double radius, int color, float alpha) {
        if (a.distanceToSqr(b) < 1.0e-8) return;
        Vec3 axis = b.subtract(a).normalize();
        Vec3 side = side(axis);
        Vec3 up = axis.cross(side);
        Vec3[] start = section(a, side, up, 4, radius);
        Vec3[] end = section(b, side, up, 4, radius);
        connect(pose, out, start, end, 4, color, alpha);
        cap(pose, out, start, a, 4, color, alpha, false);
        cap(pose, out, end, b, 4, color, alpha, true);
    }

    static void sweep(PoseStack pose, VertexConsumer out, int steps, int sides, DoubleFunction<Vec3> path,
                      DoubleUnaryOperator radius, int color, float alpha) {
        loft(pose, out, steps, sides, path, radius, 1, color, alpha);
    }

    static void loft(PoseStack pose, VertexConsumer out, int steps, int sides, DoubleFunction<Vec3> path,
                     DoubleUnaryOperator radius, double aspect, int color, float alpha) {
        if (steps < 1) return;
        UnitCircle circle = CIRCLES.computeIfAbsent(sides, UnitCircle::new);
        Sections scratch = borrowSections(sides);
        try {
            Vec3[] previous = scratch.first;
            Vec3[] next = scratch.second;
            Vec3 before = path.apply(0);
            Vec3 after = path.apply(1.0 / steps);
            Vec3 axis = tangent(before, after);
            Vec3 across = side(axis);
            fillSection(previous, circle, before, across, axis.cross(across), radius.applyAsDouble(0), aspect);
            cap(pose, out, previous, before, sides, color, alpha, false);
            for (int i = 1; i <= steps; i++) {
                Vec3 at = after;
                after = i == steps ? at : path.apply((i + 1.0) / steps);
                axis = tangent(before, after);
                across = transport(across, axis);
                fillSection(next, circle, at, across, axis.cross(across), radius.applyAsDouble(i / (double) steps), aspect);
                connect(pose, out, previous, next, sides, color, alpha);
                Vec3[] swap = previous;
                previous = next;
                next = swap;
                before = at;
            }
            cap(pose, out, previous, before, sides, color, alpha, true);
        } finally {
            SECTION_POOL.addFirst(scratch);
        }
    }

    /** A capped elliptical loft with a smooth normal field and a duplicated UV seam. */
    public static void astralLoft(PoseStack pose, MultiBufferSource buffers, int steps, int sides, DoubleFunction<Vec3> path,
                                  DoubleUnaryOperator radius, double aspect, int color, float alpha, boolean additive) {
        astralLoft(pose, buffers, steps, sides, path, radius, f -> 1, aspect, color, alpha, additive);
    }

    static void astralLoft(PoseStack pose, MultiBufferSource buffers, int steps, int sides, DoubleFunction<Vec3> path,
                           DoubleUnaryOperator radius, DoubleUnaryOperator opacity, double aspect, int color,
                           float alpha, boolean additive) {
        if (steps < 1 || sides < 3 || aspect <= 0) return;
        astralLoft(pose, astral(buffers, additive), steps, sides, i -> i / (double) steps, path, radius,
            opacity, aspect, color, alpha);
    }

    private static void astralLoft(PoseStack pose, VertexConsumer out, int steps, int sides, IntToDoubleFunction fraction,
                                   DoubleFunction<Vec3> path, DoubleUnaryOperator radius, DoubleUnaryOperator opacity,
                                   double aspect, int color, float alpha) {
        UnitCircle circle = CIRCLES.computeIfAbsent(sides, UnitCircle::new);
        Vec3[] centers = new Vec3[steps + 1];
        float[] coordinates = new float[steps + 1];
        float[] coverage = new float[steps + 1];
        for (int i = 0; i <= steps; i++) {
            double f = fraction.applyAsDouble(i);
            centers[i] = path.apply(f);
            coordinates[i] = (float) f;
            coverage[i] = alpha * (float) opacity.applyAsDouble(f);
        }
        Vec3[][] rings = new Vec3[steps + 1][sides];
        Vec3[][] normals = new Vec3[steps + 1][sides];
        Vec3 axis = tangent(centers[0], centers[1]);
        Vec3 across = side(axis);
        for (int i = 0; i <= steps; i++) {
            axis = tangent(centers[Math.max(0, i - 1)], centers[Math.min(steps, i + 1)]);
            across = transport(across, axis);
            fillSection(rings[i], circle, centers[i], across, axis.cross(across), radius.applyAsDouble(fraction.applyAsDouble(i)), aspect);
        }
        for (int i = 0; i <= steps; i++) {
            int before = Math.max(0, i - 1);
            int after = Math.min(steps, i + 1);
            axis = tangent(centers[before], centers[after]);
            for (int j = 0; j < sides; j++) {
                Vec3 azimuth = rings[i][(j + 1) % sides].subtract(rings[i][(j + sides - 1) % sides]);
                Vec3 along = rings[after][j].subtract(rings[before][j]);
                Vec3 normal = azimuth.cross(along).normalize();
                normals[i][j] = normal.lengthSqr() > 0 ? normal : (i == 0 ? axis.scale(-1) : axis);
            }
        }
        for (int i = 1; i <= steps; i++) {
            for (int j = 0; j < sides; j++) {
                int next = (j + 1) % sides;
                float u0 = j / (float) sides;
                float u1 = (j + 1f) / sides;
                texturedVertex(pose, out, rings[i - 1][j], u0, coordinates[i - 1], color, coverage[i - 1], normals[i - 1][j]);
                texturedVertex(pose, out, rings[i - 1][next], u1, coordinates[i - 1], color, coverage[i - 1], normals[i - 1][next]);
                texturedVertex(pose, out, rings[i][next], u1, coordinates[i], color, coverage[i], normals[i][next]);
                texturedVertex(pose, out, rings[i][j], u0, coordinates[i], color, coverage[i], normals[i][j]);
            }
        }
        astralCap(pose, out, centers[0], rings[0], circle, tangent(centers[1], centers[0]), color, coverage[0], false);
        astralCap(pose, out, centers[steps], rings[steps], circle, tangent(centers[steps - 1], centers[steps]), color, coverage[steps], true);
    }

    private static void astralCap(PoseStack pose, VertexConsumer out, Vec3 center, Vec3[] ring, UnitCircle circle,
                                  Vec3 normal, int color, float alpha, boolean forward) {
        if (ring[0].distanceToSqr(center) < 1e-12) return;
        for (int i = 0; i < ring.length; i++) {
            int next = (i + 1) % ring.length;
            int first = forward ? i : next;
            int second = forward ? next : i;
            texturedVertex(pose, out, ring[first], .5f + .5f * (float) circle.cos[first],
                .5f + .5f * (float) circle.sin[first], color, alpha, normal);
            texturedVertex(pose, out, ring[second], .5f + .5f * (float) circle.cos[second],
                .5f + .5f * (float) circle.sin[second], color, alpha, normal);
            texturedVertex(pose, out, center, .5f, .5f, color, alpha, normal);
            texturedVertex(pose, out, center, .5f, .5f, color, alpha, normal);
        }
    }

    public static void astralCrystal(PoseStack pose, MultiBufferSource buffers, Vec3 base, Vec3 tip, double radius,
                                     int sides, int color, float alpha, boolean additive) {
        if (sides < 3 || radius <= 0 || tip.distanceToSqr(base) < 1e-8) return;
        double[] profile = {0, .24, .72, 1};
        astralLoft(pose, astral(buffers, additive), profile.length - 1, sides, i -> profile[i], f -> base.lerp(tip, f),
            f -> radius * (f < .24 ? .57 : f < .72 ? 1 : f < 1 ? .69 : 0), f -> 1, 1, color, alpha);
    }

    private static Vec3 tangent(Vec3 before, Vec3 after) {
        return unit(after.x - before.x, after.y - before.y, after.z - before.z, UP);
    }

    // Parallel transport the cross-section across bends.
    private static Vec3 transport(Vec3 previous, Vec3 axis) {
        double projection = previous.dot(axis);
        Vec3 across = unit(previous.x - axis.x * projection, previous.y - axis.y * projection,
            previous.z - axis.z * projection, Vec3.ZERO);
        return across == Vec3.ZERO ? side(axis) : across;
    }

    private static Vec3 unit(double x, double y, double z, Vec3 fallback) {
        double length = Math.sqrt(x * x + y * y + z * z);
        return length < 1e-4 ? fallback : new Vec3(x / length, y / length, z / length);
    }

    private static Vec3 combine(Vec3 a, double x, Vec3 b, double y) {
        return new Vec3(a.x * x + b.x * y, a.y * x + b.y * y, a.z * x + b.z * y);
    }

    public static DoubleFunction<Vec3> spline(Vec3... points) {
        return f -> {
            double at = f * (points.length - 1);
            int i = Math.min((int) at, points.length - 2);
            double t = at - i;
            Vec3 a = points[Math.max(0, i - 1)];
            Vec3 b = points[i];
            Vec3 c = points[i + 1];
            Vec3 d = points[Math.min(points.length - 1, i + 2)];
            double t2 = t * t;
            double t3 = t2 * t;
            double wa = -.5 * t + t2 - .5 * t3;
            double wb = 1 - 2.5 * t2 + 1.5 * t3;
            double wc = .5 * t + 2 * t2 - 1.5 * t3;
            double wd = -.5 * t2 + .5 * t3;
            return new Vec3(a.x * wa + b.x * wb + c.x * wc + d.x * wd,
                a.y * wa + b.y * wb + c.y * wc + d.y * wd, a.z * wa + b.z * wb + c.z * wc + d.z * wd);
        };
    }

    private static Vec3 side(Vec3 direction) {
        return direction.cross(Math.abs(direction.y) > .91 ? EAST : UP).normalize();
    }

    private static Vec3[] section(Vec3 center, Vec3 side, Vec3 up, int sides, double radius) {
        Vec3[] points = new Vec3[sides];
        fillSection(points, CIRCLES.computeIfAbsent(sides, UnitCircle::new), center, side, up, radius, 1);
        return points;
    }

    private static void fillSection(Vec3[] points, UnitCircle circle, Vec3 center, Vec3 side, Vec3 up,
                                    double radius, double aspect) {
        for (int i = 0; i < circle.cos.length; i++) {
            double x = circle.cos[i] * radius;
            double y = circle.sin[i] * radius * aspect;
            points[i] = center.add(side.x * x + up.x * y, side.y * x + up.y * y, side.z * x + up.z * y);
        }
    }

    private static void connect(PoseStack pose, VertexConsumer out, Vec3[] from, Vec3[] to, int sides, int color, float alpha) {
        for (int i = 0; i < sides; i++) {
            int n = (i + 1) % sides;
            shadeFace(pose, out, from[i], from[n], to[n], to[i], color, alpha);
        }
    }

    private static void cap(PoseStack pose, VertexConsumer out, Vec3[] points, Vec3 center,
                            int sides, int color, float alpha, boolean top) {
        for (int i = 0; i < sides; i++) {
            int n = (i + 1) % sides;
            if (top) shadeFace(pose, out, points[i], points[n], center, center, color, alpha);
            else shadeFace(pose, out, points[n], points[i], center, center, color, alpha);
        }
    }

    public static void diamond(PoseStack pose, VertexConsumer out, Vec3 center, double width, double height,
                               int color, float alpha) {
        Vec3 top = center.add(0, height, 0);
        Vec3 bottom = center.add(0, -height * .72, 0);
        for (int i = 0; i < 4; i++) {
            Vec3 a = center.add(polar(width, i * TAU / 4, 0));
            Vec3 b = center.add(polar(width, (i + 1) * TAU / 4, 0));
            shadeFace(pose, out, b, a, top, top, color, alpha);
            shadeFace(pose, out, a, b, bottom, bottom, color, alpha);
        }
    }

    static void crystal(PoseStack pose, VertexConsumer out, Vec3 base, Vec3 tip, double radius, int sides,
                        int color, float alpha) {
        Vec3 axis = tip.subtract(base);
        if (axis.lengthSqr() < 1.0e-8) return;
        Vec3 forward = axis.normalize();
        Vec3 side = side(forward);
        Vec3 up = forward.cross(side);
        Vec3[] foot = section(base, side, up, sides, radius * .57);
        Vec3[] shoulder = section(base.add(axis.scale(.24)), side, up, sides, radius);
        Vec3[] crown = section(base.add(axis.scale(.72)), side, up, sides, radius * .69);
        cap(pose, out, foot, base, sides, color, alpha, false);
        connect(pose, out, foot, shoulder, sides, tint(color, .64), alpha);
        connect(pose, out, shoulder, crown, sides, color, alpha);
        cap(pose, out, crown, tip, sides, tint(color, 1.36), alpha, true);
    }

    // A tapered shield with a recessed edge bevel and a raised, faceted central ridge.
    public static void armorPlate(PoseStack pose, MultiBufferSource buffers, Vec3 root, Vec3 tip,
                                  Vec3 outward, double width, double relief, int metal, int bevel, float alpha) {
        Plate plate = plate(root, tip, outward, width, relief);
        VertexConsumer out = solid(buffers);
        for (int i = 0; i < plate.outline.length; i++) {
            int next = (i + 1) % plate.outline.length;
            shadeFace(pose, out, plate.outline[i], plate.outline[next], plate.inset[next], plate.inset[i], bevel, alpha);
            shadeFace(pose, out, plate.inset[i], plate.inset[next], plate.ridge, plate.ridge, metal, alpha);
        }
    }

    public static void astralArmorPlate(PoseStack pose, MultiBufferSource buffers, Vec3 root, Vec3 tip,
                                        Vec3 outward, double width, double relief, int metal, int bevel, float alpha,
                                        boolean additive) {
        Vec3 lengthAxis = tip.subtract(root);
        double length = lengthAxis.length();
        if (width <= 0 || length < 1e-4) return;
        Vec3 axis = lengthAxis.scale(1 / length);
        Plate plate = plate(root, tip, outward, width, relief);
        if (plate.across.lengthSqr() == 0) return;
        int count = plate.outline.length;
        Vec3[] bevelFaces = new Vec3[count];
        Vec3[] ridgeFaces = new Vec3[count];
        Vec3 ridgeNormal = Vec3.ZERO;
        for (int i = 0; i < count; i++) {
            int next = (i + 1) % count;
            Vec3 a = plate.outline[i];
            Vec3 b = plate.outline[next];
            Vec3 c = plate.inset[next];
            Vec3 d = plate.inset[i];
            bevelFaces[i] = b.subtract(a).cross(c.subtract(a)).add(c.subtract(a).cross(d.subtract(a)));
            ridgeFaces[i] = c.subtract(d).cross(plate.ridge.subtract(d));
            ridgeNormal = ridgeNormal.add(ridgeFaces[i]);
        }
        Vec3 side = plate.across.scale(1 / (2 * width * width));
        ridgeNormal = ridgeNormal.normalize();
        Vec3[] outlineNormals = new Vec3[count];
        Vec3[] insetNormals = new Vec3[count];
        for (int i = 0; i < count; i++) {
            int previous = (i + count - 1) % count;
            Vec3 edgeNormal = bevelFaces[previous].add(bevelFaces[i]);
            outlineNormals[i] = edgeNormal.normalize();
            insetNormals[i] = edgeNormal.add(ridgeFaces[previous]).add(ridgeFaces[i]).normalize();
        }
        VertexConsumer out = astral(buffers, additive);
        Vec3 uvAxis = axis.scale(1 / length);
        for (int i = 0; i < count; i++) {
            int next = (i + 1) % count;
            plateVertex(pose, out, plate.outline[i], root, side, uvAxis, bevel, alpha, outlineNormals[i]);
            plateVertex(pose, out, plate.outline[next], root, side, uvAxis, bevel, alpha, outlineNormals[next]);
            plateVertex(pose, out, plate.inset[next], root, side, uvAxis, bevel, alpha, insetNormals[next]);
            plateVertex(pose, out, plate.inset[i], root, side, uvAxis, bevel, alpha, insetNormals[i]);
            plateVertex(pose, out, plate.inset[i], root, side, uvAxis, metal, alpha, insetNormals[i]);
            plateVertex(pose, out, plate.inset[next], root, side, uvAxis, metal, alpha, insetNormals[next]);
            plateVertex(pose, out, plate.ridge, root, side, uvAxis, metal, alpha, ridgeNormal);
            plateVertex(pose, out, plate.ridge, root, side, uvAxis, metal, alpha, ridgeNormal);
        }
    }

    private static void plateVertex(PoseStack pose, VertexConsumer out, Vec3 point, Vec3 root, Vec3 side, Vec3 axis,
                                    int color, float alpha, Vec3 normal) {
        Vec3 offset = point.subtract(root);
        texturedVertex(pose, out, point, (float) (.5 + offset.dot(side)), (float) offset.dot(axis), color, alpha, normal);
    }

    private record Plate(Vec3[] outline, Vec3[] inset, Vec3 ridge, Vec3 across) {}

    private static Plate plate(Vec3 root, Vec3 tip, Vec3 outward, double width, double relief) {
        Vec3 axis = tip.subtract(root).normalize();
        Vec3 across = axis.cross(outward).normalize().scale(width);
        Vec3 rise = across.cross(axis).normalize().scale(relief);
        Vec3 mid = root.lerp(tip, .44);
        Vec3[] outline = {root, root.lerp(tip, .20).add(across.scale(.73)), mid.add(across), tip,
            mid.subtract(across), root.lerp(tip, .20).subtract(across.scale(.73))};
        Vec3[] inset = new Vec3[outline.length];
        for (int i = 0; i < outline.length; i++) inset[i] = outline[i].lerp(mid, .16).add(rise.scale(.42));
        return new Plate(outline, inset, mid.add(rise), across);
    }

    static void shadeFace(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                          int color, float alpha) {
        Vec3 normal = normal(a, b, c, d);
        int shaded = tint(color, .46 + .78 * Math.max(0, normal.dot(LIGHT_DIRECTION)));
        face(pose, out, a, b, c, d, shaded, shaded, alpha, alpha);
    }

    static void face(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                     int edgeColor, int farColor, float edgeAlpha, float farAlpha) {
        gradient(pose, out, a, b, c, d, edgeColor, farColor, edgeAlpha, edgeAlpha, farAlpha, farAlpha);
    }

    private static Vec3 normal(Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        Vec3 normal = triangleNormal(a, b, c, Vec3.ZERO);
        return normal == Vec3.ZERO ? triangleNormal(a, c, d, UP) : normal;
    }

    private static Vec3 triangleNormal(Vec3 a, Vec3 b, Vec3 c, Vec3 fallback) {
        double ux = b.x - a.x, uy = b.y - a.y, uz = b.z - a.z;
        double vx = c.x - a.x, vy = c.y - a.y, vz = c.z - a.z;
        return unit(uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx, fallback);
    }

    static void gradient(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                         int color, int farColor, float aAlpha, float bAlpha, float cAlpha, float dAlpha) {
        vertex(pose, out, a, color, aAlpha);
        vertex(pose, out, b, color, bAlpha);
        vertex(pose, out, c, farColor, cAlpha);
        vertex(pose, out, d, farColor, dAlpha);
    }

    private static void vertex(PoseStack pose, VertexConsumer out, Vec3 v, int color, float alpha) {
        vertex(pose, out, v.x, v.y, v.z, color, alpha);
    }

    private static void offsetVertex(PoseStack pose, VertexConsumer out, Vec3 at, Vec3 offset, double amount,
                                     int color, float alpha) {
        vertex(pose, out, at.x + offset.x * amount, at.y + offset.y * amount, at.z + offset.z * amount, color, alpha);
    }

    private static void vertex(PoseStack pose, VertexConsumer out, double x, double y, double z, int color, float alpha) {
        var matrix = pose.last().pose();
        if (sightline == null) {
            writeColor(out.vertex(matrix, (float) x, (float) y, (float) z), color, alpha).endVertex();
        } else {
            float px = (float) (matrix.m00() * x + matrix.m10() * y + matrix.m20() * z + matrix.m30());
            float py = (float) (matrix.m01() * x + matrix.m11() * y + matrix.m21() * z + matrix.m31());
            float pz = (float) (matrix.m02() * x + matrix.m12() * y + matrix.m22() * z + matrix.m32());
            sightline.submit(out, px, py, pz, color, alpha);
        }
    }

    private static void texturedVertex(PoseStack pose, VertexConsumer out, Vec3 point, float u, float v,
                                       int color, float alpha, Vec3 normal) {
        var transform = pose.last();
        Vector3f n = normal == null ? null : transform.normal()
            .transform((float) normal.x, (float) normal.y, (float) normal.z, new Vector3f());
        if (n != null && n.lengthSquared() > 0) n.normalize();
        float x = (float) point.x;
        float y = (float) point.y;
        float z = (float) point.z;
        if (sightline == null) {
            writeColor(out.vertex(transform.pose(), x, y, z).uv(u, v), color, alpha);
            if (n != null) out.normal(n.x, n.y, n.z);
            out.endVertex();
        } else {
            Vector3f position = transform.pose().transformPosition(x, y, z, new Vector3f());
            sightline.submit(out, position.x, position.y, position.z, color, alpha, true, u, v, n);
        }
    }

    private static VertexConsumer writeColor(VertexConsumer out, int color, float alpha) {
        return out.color(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, alpha);
    }

    static int mix(int a, int b, double f) {
        int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int blue = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return r << 16 | g << 8 | blue;
    }

    static int tint(int color, double multiplier) {
        int r = Math.min(255, (int) (((color >> 16) & 255) * multiplier));
        int g = Math.min(255, (int) (((color >> 8) & 255) * multiplier));
        int b = Math.min(255, (int) ((color & 255) * multiplier));
        return r << 16 | g << 8 | b;
    }
}
