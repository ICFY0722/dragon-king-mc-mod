package com.dragonking.client.render;

import com.dragonking.client.ClientOptions;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.function.BooleanSupplier;

public final class VfxBloomPipeline {
    private static final Logger LOGGER = LoggerFactory.getLogger("dragonking");
    private static final Matrix4f CLIP_PROJECTION = new Matrix4f();
    private static final BlendMode OPAQUE = new BlendMode();
    private static final float BLOOM_STRENGTH = .88f;
    private static final float[] CLEAR_COLOR = new float[4];
    private static final int[] SCISSOR_BOX = new int[4];
    private static final int[] TEXTURE_BINDINGS = new int[3];
    private static final int[] SHADER_TEXTURES = new int[3];
    private static final String[] SAMPLERS = {"Sampler0", "Sampler1", "Sampler2"};

    private static TextureTarget glowHalf;
    private static TextureTarget quarterA, quarterB;
    private static TextureTarget eighthA, eighthB;
    private static GlowBatches glowBatches;
    private static BufferBuilder fullscreen;
    private static MultiBufferSource captureSource;
    private static boolean capturePaused;
    private static int checkedDepthSource = -1;
    private static boolean failed;

    private VfxBloomPipeline() {}

    static void beginCapture(MultiBufferSource worldSource) {
        endCapture();
        if (enabled()) captureSource = worldSource;
    }

    static VertexConsumer buffer(MultiBufferSource source, RenderType layer) {
        VertexConsumer primary = source.getBuffer(layer);
        if (capturePaused || source != captureSource) return primary;
        if (glowBatches == null) glowBatches = new GlowBatches();
        VertexConsumer glow = glowBatches.getBuffer(VfxRenderState.glowLayer(layer));
        return new TeeVertexConsumer(primary, glow);
    }

    static boolean pauseCapture() {
        boolean previous = capturePaused;
        capturePaused = true;
        return previous;
    }

    static void restoreCapture(boolean previous) {
        capturePaused = previous;
    }

    private static boolean enabled() {
        return ClientOptions.highVfx && !failed && VfxShaders.bloomReady() && !ShaderPack.ACTIVE.getAsBoolean();
    }

    public static boolean shouldRun() {
        return captureSource != null && glowBatches != null && glowBatches.hasGeometry() && enabled();
    }

    /** Draw one independent effect batch in the current hand or GUI projection. */
    public static void drawWithBloom(MultiBufferSource.BufferSource source, Runnable draw) {
        if (source == captureSource) {
            draw.run();
            return;
        }
        boolean scoped = captureSource == null;
        if (scoped) beginCapture(source);
        try {
            draw.run();
            source.endBatch();
            if (scoped && shouldRun()) render(Minecraft.getInstance().getMainRenderTarget());
        } finally {
            if (scoped) endCapture();
        }
    }

    static void endCapture() {
        captureSource = null;
        if (glowBatches != null) glowBatches.discardPending();
    }

    static void render(RenderTarget main) {
        try {
            renderPass(main);
        } catch (RuntimeException | LinkageError error) {
            failed = true;
            LOGGER.warn("Disabling Dragon King emissive bloom after a render failure", error);
        }
    }

    private static void renderPass(RenderTarget main) {
        ShaderInstance previousShader = RenderSystem.getShader();
        float[] fogColor = RenderSystem.getShaderFogColor().clone();
        boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        if (scissor) GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, SCISSOR_BOX);
        GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE, CLEAR_COLOR);
        try {
            for (int unit = 0; unit < SAMPLERS.length; unit++) {
                RenderSystem.activeTexture(GL13.GL_TEXTURE0 + unit);
                TEXTURE_BINDINGS[unit] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
                SHADER_TEXTURES[unit] = RenderSystem.getShaderTexture(unit);
            }
        } finally {
            RenderSystem.activeTexture(GL13.GL_TEXTURE0);
        }
        try {
            RenderSystem.disableScissor();
            ensureTargets(main.width, main.height);
            glowHalf.copyDepthFrom(main);
            if (checkedDepthSource != main.frameBufferId) {
                int error = GL11.glGetError();
                if (error != GL11.GL_NO_ERROR) {
                    throw new IllegalStateException("Half-resolution bloom depth copy failed (OpenGL " + error + ")");
                }
                checkedDepthSource = main.frameBufferId;
            }
            glowHalf.bindWrite(true);
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.clearColor(0, 0, 0, 0);
            RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX);
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.depthMask(false);
            RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            // Vanilla lightning fades to the fog color. The glow buffer needs that fade without fog radiance.
            RenderSystem.setShaderFogColor(0, 0, 0, fogColor[3]);
            VfxShaders.setGlowPass(true);
            if (scissor) {
                double sx = glowHalf.width / (double) main.width;
                double sy = glowHalf.height / (double) main.height;
                int x = (int) Math.floor(SCISSOR_BOX[0] * sx);
                int y = (int) Math.floor(SCISSOR_BOX[1] * sy);
                int right = (int) Math.ceil((SCISSOR_BOX[0] + SCISSOR_BOX[2]) * sx);
                int top = (int) Math.ceil((SCISSOR_BOX[1] + SCISSOR_BOX[3]) * sy);
                GL11.glScissor(x, y, SCISSOR_BOX[2] == 0 ? 0 : right - x, SCISSOR_BOX[3] == 0 ? 0 : top - y);
                GlStateManager._enableScissorTest();
            }
            glowBatches.endBatch();
            VfxShaders.setGlowPass(false);
            if (scissor) {
                RenderSystem.disableScissor();
                restoreScissorBox();
            }

            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            downsampleGaussian(glowHalf, quarterA, quarterB);
            downsampleGaussian(quarterA, eighthA, eighthB);

            main.bindWrite(true);
            ShaderInstance composite = VfxShaders.bloomComposite();
            composite.setSampler(SAMPLERS[0], glowHalf.getColorTextureId());
            composite.setSampler(SAMPLERS[1], quarterA.getColorTextureId());
            composite.setSampler(SAMPLERS[2], eighthA.getColorTextureId());
            composite.safeGetUniform("BloomStrength").set(BLOOM_STRENGTH);
            if (scissor) GlStateManager._enableScissorTest();
            drawFullscreen(composite, true);
        } finally {
            VfxShaders.setGlowPass(false);
            VfxRenderState.clearLayerBlend();
            main.bindWrite(true);
            RenderSystem.clearColor(CLEAR_COLOR[0], CLEAR_COLOR[1], CLEAR_COLOR[2], CLEAR_COLOR[3]);
            for (int unit = 0; unit < SAMPLERS.length; unit++) {
                RenderSystem.setShaderTexture(unit, SHADER_TEXTURES[unit]);
                RenderSystem.activeTexture(GL13.GL_TEXTURE0 + unit);
                RenderSystem.bindTexture(TEXTURE_BINDINGS[unit]);
            }
            RenderSystem.activeTexture(GL13.GL_TEXTURE0);
            RenderSystem.setShader(() -> previousShader);
            OPAQUE.apply();
            RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.depthMask(true);
            RenderSystem.colorMask(true, true, true, true);
            if (cull) RenderSystem.enableCull();
            else RenderSystem.disableCull();
            if (scissor) {
                restoreScissorBox();
                GlStateManager._enableScissorTest();
            }
            RenderSystem.setShaderFogColor(fogColor[0], fogColor[1], fogColor[2], fogColor[3]);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            BufferUploader.reset();
        }
    }

    private static void restoreScissorBox() {
        GL11.glScissor(SCISSOR_BOX[0], SCISSOR_BOX[1], SCISSOR_BOX[2], SCISSOR_BOX[3]);
    }

    private static void downsampleGaussian(TextureTarget source, TextureTarget target, TextureTarget scratch) {
        // Filter at the destination pixel spacing while writing the smaller horizontal pass.
        blur(source, scratch, (float) source.width / scratch.width, 0);
        blur(scratch, target, 0, 1);
    }

    private static void blur(TextureTarget source, TextureTarget target, float dx, float dy) {
        target.bindWrite(true);
        ShaderInstance shader = VfxShaders.bloomBlur();
        shader.setSampler(SAMPLERS[0], source.getColorTextureId());
        shader.safeGetUniform("TexelSize").set(1f / source.width, 1f / source.height);
        shader.safeGetUniform("BlurDir").set(dx, dy);
        drawFullscreen(shader, false);
    }

    private static void drawFullscreen(ShaderInstance shader, boolean composite) {
        if (fullscreen == null) fullscreen = new BufferBuilder(256);
        shader.safeGetUniform("ProjMat").set(CLIP_PROJECTION);
        try {
            shader.apply();
            if (composite) {
                RenderSystem.enableBlend();
                RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
                RenderSystem.blendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            } else {
                RenderSystem.disableBlend();
            }
            fullscreen.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            fullscreen.vertex(-1, -1, 0).uv(0, 0).endVertex();
            fullscreen.vertex(1, -1, 0).uv(1, 0).endVertex();
            fullscreen.vertex(1, 1, 0).uv(1, 1).endVertex();
            fullscreen.vertex(-1, 1, 0).uv(0, 1).endVertex();
            BufferUploader.draw(fullscreen.end());
        } finally {
            shader.clear();
        }
    }

    private static void ensureTargets(int width, int height) {
        int halfWidth = Math.max(1, width / 2);
        int halfHeight = Math.max(1, height / 2);
        if (glowHalf != null && glowHalf.width == halfWidth && glowHalf.height == halfHeight) return;
        destroyTargets();
        try {
            glowHalf = target(halfWidth, halfHeight, true);
            quarterA = target(width / 4, height / 4, false);
            quarterB = target(width / 4, height / 4, false);
            eighthA = target(width / 8, height / 8, false);
            eighthB = target(width / 8, height / 8, false);
        } catch (RuntimeException | LinkageError error) {
            destroyTargets();
            throw error;
        }
    }

    private static TextureTarget target(int width, int height, boolean depth) {
        TextureTarget target = new TextureTarget(Math.max(1, width), Math.max(1, height), depth, Minecraft.ON_OSX);
        try {
            target.setFilterMode(GL11.GL_LINEAR);
            target.bindRead();
            // TextureTarget allocates RGBA8. Replace its color storage while keeping its framebuffer and depth attachment.
            GlStateManager._texImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA16F, target.width, target.height,
                0, GL11.GL_RGBA, GL11.GL_FLOAT, null);
            if (GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_INTERNAL_FORMAT) != GL30.GL_RGBA16F) {
                throw new IllegalStateException("RGBA16F bloom color attachment could not be allocated");
            }
            target.unbindRead();
            target.bindWrite(false);
            target.checkStatus();
            return target;
        } catch (RuntimeException | LinkageError error) {
            target.destroyBuffers();
            throw error;
        }
    }

    public static void destroy() {
        RenderSystem.assertOnRenderThread();
        endCapture();
        destroyTargets();
        failed = false;
    }

    private static void destroyTargets() {
        for (TextureTarget target : new TextureTarget[]{glowHalf, quarterA, quarterB, eighthA, eighthB}) {
            if (target != null) target.destroyBuffers();
        }
        glowHalf = quarterA = quarterB = eighthA = eighthB = null;
        checkedDepthSource = -1;
    }

    private static final class GlowBatches extends MultiBufferSource.BufferSource {
        GlowBatches() {
            super(new BufferBuilder(256), VfxGeometry.fixedBuffers(VfxRenderState.glowOrder()));
        }

        boolean hasGeometry() {
            for (BufferBuilder buffer : startedBuffers) {
                if (!buffer.isCurrentBatchEmpty()) return true;
            }
            return false;
        }

        void discardPending() {
            for (BufferBuilder buffer : fixedBuffers.values()) {
                // A failed RenderType.end can remove the builder from startedBuffers before closing it.
                if (buffer.building()) buffer.end().release();
            }
            startedBuffers.clear();
            lastState = Optional.empty();
        }
    }

    private record TeeVertexConsumer(VertexConsumer primary, VertexConsumer glow) implements VertexConsumer {
        @Override public VertexConsumer vertex(double x, double y, double z) {
            primary.vertex(x, y, z);
            glow.vertex(x, y, z);
            return this;
        }

        @Override public VertexConsumer color(int red, int green, int blue, int alpha) {
            primary.color(red, green, blue, alpha);
            glow.color(red, green, blue, alpha);
            return this;
        }

        @Override public VertexConsumer uv(float u, float v) {
            primary.uv(u, v);
            glow.uv(u, v);
            return this;
        }

        @Override public VertexConsumer overlayCoords(int u, int v) {
            primary.overlayCoords(u, v);
            glow.overlayCoords(u, v);
            return this;
        }

        @Override public VertexConsumer uv2(int u, int v) {
            primary.uv2(u, v);
            glow.uv2(u, v);
            return this;
        }

        @Override public VertexConsumer normal(float x, float y, float z) {
            primary.normal(x, y, z);
            glow.normal(x, y, z);
            return this;
        }

        @Override public void endVertex() {
            primary.endVertex();
            glow.endVertex();
        }

        @Override public void defaultColor(int red, int green, int blue, int alpha) {
            primary.defaultColor(red, green, blue, alpha);
            glow.defaultColor(red, green, blue, alpha);
        }

        @Override public void unsetDefaultColor() {
            primary.unsetDefaultColor();
            glow.unsetDefaultColor();
        }
    }

    private static final class ShaderPack {
        static final BooleanSupplier ACTIVE = find();

        private static BooleanSupplier find() {
            for (String apiName : new String[]{"net.irisshaders.iris.api.v0.IrisApi", "net.coderbot.iris.api.v0.IrisApi"}) {
                try {
                    Class<?> api = Class.forName(apiName);
                    Object instance = api.getMethod("getInstance").invoke(null);
                    Method inUse = api.getMethod("isShaderPackInUse");
                    return () -> {
                        try {
                            return Boolean.TRUE.equals(inUse.invoke(instance));
                        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                            return true;
                        }
                    };
                } catch (ClassNotFoundException missing) {
                    // Older Iris/Oculus releases can expose the same API in the previous namespace.
                } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                    return () -> true;
                }
            }
            boolean unknownShaderMod = FabricLoader.getInstance().isModLoaded("iris")
                || FabricLoader.getInstance().isModLoaded("oculus");
            return () -> unknownShaderMod;
        }
    }
}
