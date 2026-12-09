package com.dragonking.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import java.util.ArrayList;
import java.util.List;

public final class VfxTextures {
    private static final ResourceLocation RUNE_BAND = new ResourceLocation("dragonking", "dynamic/rune_band");
    private static final ResourceLocation NOISE_FBM = new ResourceLocation("dragonking", "dynamic/noise_fbm");
    private static final int MOTIF = 128;
    private static final int NOISE_SIZE = 256;
    private static boolean runeRegistered;
    private static boolean noiseRegistered;

    private VfxTextures() {}

    public static ResourceLocation runeBand() { return RUNE_BAND; }
    public static ResourceLocation noiseFbm() { return NOISE_FBM; }

    public static void ensureInitialized() {
        RenderSystem.assertOnRenderThread();
        if (runeRegistered && noiseRegistered) return;
        int activeUnit = GlStateManager._getActiveTexture();
        RenderSystem.activeTexture(GL13.GL_TEXTURE0);
        int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try {
            if (!runeRegistered) {
                register(RUNE_BAND, createRuneBand());
                runeRegistered = true;
            }
            if (!noiseRegistered) {
                register(NOISE_FBM, createNoise());
                noiseRegistered = true;
            }
        } finally {
            RenderSystem.bindTexture(previous);
            RenderSystem.activeTexture(activeUnit);
        }
    }

    private static void register(ResourceLocation id, NativeImage pixels) {
        DynamicTexture texture = null;
        try {
            texture = new DynamicTexture(pixels);
            texture.setFilter(true, false);
            texture.bind();
            RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
            Minecraft.getInstance().getTextureManager().register(id, texture);
        } catch (RuntimeException | LinkageError error) {
            if (texture == null) pixels.close();
            else texture.close();
            throw error;
        }
    }

    private static NativeImage createRuneBand() {
        NativeImage image = new NativeImage(1024, 128, false);
        List<Stroke> glyphs = new ArrayList<>();
        List<Stroke> nodes = new ArrayList<>();
        polyline(glyphs, 1.4, 20, 83, 20, 45, 29, 35, 37, 45, 37, 66, 28, 74, 23, 70);
        polyline(glyphs, 1.0, 13, 53, 20, 48, 29, 55, 44, 55, 48, 61, 42, 68, 35, 68);
        polyline(glyphs, 1.1, 15, 75, 11, 80, 21, 88, 29, 81, 46, 81, 43, 75);
        polyline(glyphs, 1.4, 83, 43, 93, 35, 102, 44, 113, 44, 113, 78, 101, 90, 92, 81, 83, 81, 83, 43);
        polyline(glyphs, 1.1, 89, 52, 104, 52, 110, 59, 96, 70, 96, 81);
        polyline(glyphs, 1.0, 89, 76, 103, 76, 108, 69, 97, 60, 97, 42);
        polyline(nodes, 1.25, 58, 62, 64, 54, 70, 62, 64, 70, 58, 62);
        polyline(nodes, .85, 60, 101, 64, 96, 68, 101, 64, 106, 60, 101);
        polyline(nodes, .85, 60, 25, 64, 20, 68, 25, 64, 30, 60, 25);
        for (int side : new int[]{-1, 1}) {
            curve(glyphs, 1.1, 64, 52, 64 + side * 8, 41, 64 + side * 15, 45);
            curve(glyphs, 1.1, 64 + side * 15, 45, 64 + side * 10, 53, 64, 52);
            curve(glyphs, 1.05, 64, 73, 64 + side * 13, 70, 64 + side * 13, 61);
            curve(glyphs, 1.05, 64 + side * 13, 61, 64 + side * 19, 76, 64, 83);
            curve(glyphs, .95, 64, 48, 64 + side * 7, 41, 64, 34);
            curve(glyphs, .95, 64, 83, 64 + side * 7, 79, 64, 73);
        }
        for (int x = 4; x < MOTIF; x += 4) {
            int length = x % 16 == 0 ? 9 : x % 8 == 0 ? 6 : 3;
            polyline(nodes, .62, x, 17, x, 17 + length);
            polyline(nodes, .62, x, 111, x, 111 - length);
        }

        for (int y = 0; y < image.getHeight(); y++) {
            double edge = Math.min(y + .5, image.getHeight() - y - .5);
            double rail = Math.max(coverage(Math.abs(edge - 8) - 1.05),
                .78 * coverage(Math.abs(edge - 13) - 1.45));
            double metal = smooth(3.0, 10.0, edge)
                * (.42 + .43 * (1 - smooth(14, 30, edge)));
            for (int x = 0; x < MOTIF; x++) {
                double script = coverage(distance(glyphs, x + .5, y + .5));
                double ornament = coverage(distance(nodes, x + .5, y + .5));
                int pixel = rgba(script, rail, ornament, metal);
                for (int tile = x; tile < image.getWidth(); tile += MOTIF) image.setPixelRGBA(tile, y, pixel);
            }
        }
        return image;
    }

    private record Stroke(double x, double y, double dx, double dy, double inverseLengthSquared, double radius) {
        double distance(double px, double py) {
            double xOffset = px - x;
            double yOffset = py - y;
            double t = clamp((xOffset * dx + yOffset * dy) * inverseLengthSquared);
            return Math.hypot(xOffset - t * dx, yOffset - t * dy) - radius;
        }
    }

    private static void polyline(List<Stroke> strokes, double radius, double... points) {
        for (int i = 2; i < points.length; i += 2) {
            segment(strokes, radius, points[i - 2], points[i - 1], points[i], points[i + 1]);
        }
    }

    private static void segment(List<Stroke> strokes, double radius, double x0, double y0, double x1, double y1) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        strokes.add(new Stroke(x0, y0, dx, dy, 1 / (dx * dx + dy * dy), radius));
    }

    private static void curve(List<Stroke> strokes, double radius, double x0, double y0, double cx, double cy,
                              double x1, double y1) {
        double lastX = x0;
        double lastY = y0;
        for (int i = 1; i <= 8; i++) {
            double t = i / 8.0;
            double s = 1 - t;
            double x = s * s * x0 + 2 * s * t * cx + t * t * x1;
            double y = s * s * y0 + 2 * s * t * cy + t * t * y1;
            segment(strokes, radius, lastX, lastY, x, y);
            lastX = x;
            lastY = y;
        }
    }

    private static double distance(List<Stroke> strokes, double x, double y) {
        double distance = Double.POSITIVE_INFINITY;
        for (Stroke stroke : strokes) distance = Math.min(distance, stroke.distance(x, y));
        return distance;
    }

    private static double coverage(double signedDistance) {
        return 1 - smooth(-.68, .68, signedDistance);
    }

    private static NativeImage createNoise() {
        NativeImage image = new NativeImage(NOISE_SIZE, NOISE_SIZE, false);
        for (int y = 0; y < NOISE_SIZE; y++) {
            for (int x = 0; x < NOISE_SIZE; x++) {
                double u = (x + .5) / NOISE_SIZE;
                double v = (y + .5) / NOISE_SIZE;
                double cloud = fractal(u, v, 4, 5, 19, true);
                double warpX = fractal(u, v, 4, 4, 37, false) - .5;
                double warpY = fractal(u, v, 4, 4, 71, false) - .5;
                double curl = fractal(u + warpY * .20, v - warpX * .25, 8, 4, 97, true);
                double plasma = Math.pow(smooth(.29, .91, curl), 1.65);
                double cracks = cellVeins(u + warpX * .033, v + warpY * .033);
                double shimmer = .43 * value(u, v, 64, 149) + .57 * value(u, v, 128, 163);
                double spark = .26 * shimmer + .74 * smooth(.57, .89, shimmer);
                image.setPixelRGBA(x, y, rgba(cloud, plasma, cracks, spark));
            }
        }
        return image;
    }

    private static double fractal(double u, double v, int period, int octaves, int seed, boolean ridged) {
        double sum = 0;
        double weight = 1;
        double total = 0;
        for (int octave = 0; octave < octaves; octave++) {
            double sample = value(u, v, period, seed + octave * 47);
            sum += weight * (ridged ? 1 - Math.abs(2 * sample - 1) : sample);
            total += weight;
            weight *= .52;
            period *= 2;
        }
        return sum / total;
    }

    private static double value(double u, double v, int period, int seed) {
        double x = u * period;
        double y = v * period;
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        double tx = smooth(0, 1, x - ix);
        double ty = smooth(0, 1, y - iy);
        double low = lerp(hash(ix, iy, period, seed), hash(ix + 1, iy, period, seed), tx);
        double high = lerp(hash(ix, iy + 1, period, seed), hash(ix + 1, iy + 1, period, seed), tx);
        return lerp(low, high, ty);
    }

    private static double cellVeins(double u, double v) {
        int period = 16;
        double x = u * period;
        double y = v * period;
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        double nearest = Double.POSITIVE_INFINITY;
        double second = Double.POSITIVE_INFINITY;
        for (int cy = iy - 2; cy <= iy + 2; cy++) {
            for (int cx = ix - 2; cx <= ix + 2; cx++) {
                double dx = cx + .15 + .70 * hash(cx, cy, period, 113) - x;
                double dy = cy + .15 + .70 * hash(cx, cy, period, 131) - y;
                double squared = dx * dx + dy * dy;
                if (squared < nearest) {
                    second = nearest;
                    nearest = squared;
                } else if (squared < second) {
                    second = squared;
                }
            }
        }
        return 1 - smooth(.025, .26, Math.sqrt(second) - Math.sqrt(nearest));
    }

    private static double hash(int x, int y, int period, int seed) {
        int bits = Math.floorMod(x, period) * 0x1f123bb5 ^ Math.floorMod(y, period) * 0x5f356495 ^ seed * 0x27d4eb2d;
        bits ^= bits >>> 16;
        bits *= 0x7feb352d;
        bits ^= bits >>> 15;
        bits *= 0x846ca68b;
        bits ^= bits >>> 16;
        return (bits >>> 8) / 16777215.0;
    }

    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }

    private static double smooth(double edge0, double edge1, double x) {
        double t = clamp((x - edge0) / (edge1 - edge0));
        return t * t * (3 - 2 * t);
    }

    private static double clamp(double x) { return Math.max(0, Math.min(1, x)); }

    private static int rgba(double r, double g, double b, double a) {
        return channel(r) | channel(g) << 8 | channel(b) << 16 | channel(a) << 24;
    }

    private static int channel(double value) { return (int) Math.round(clamp(value) * 255); }
}
