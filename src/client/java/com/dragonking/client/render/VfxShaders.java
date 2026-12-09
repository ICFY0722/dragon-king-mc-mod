package com.dragonking.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;

public final class VfxShaders {
    private static ShaderInstance flow;
    private static ShaderInstance rune;
    private static ShaderInstance astral;
    private static ShaderInstance bloomBlur;
    private static ShaderInstance bloomComposite;

    private VfxShaders() {}

    public static void register(CoreShaderRegistrationCallback.RegistrationContext context) throws IOException {
        flow = rune = astral = bloomBlur = bloomComposite = null;
        context.register(id("vfx_flow"), DefaultVertexFormat.POSITION_TEX_COLOR, shader -> flow = shader);
        context.register(id("vfx_rune"), DefaultVertexFormat.POSITION_TEX_COLOR, shader -> rune = shader);
        context.register(id("vfx_astral"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL, shader -> astral = shader);
        context.register(id("vfx_bloom_blur"), DefaultVertexFormat.POSITION_TEX, shader -> bloomBlur = shader);
        context.register(id("vfx_bloom_composite"), DefaultVertexFormat.POSITION_TEX, shader -> bloomComposite = shader);
    }

    private static ResourceLocation id(String name) {
        return new ResourceLocation("dragonking", name);
    }

    public static ShaderInstance flow() {
        return flow != null ? flow : GameRenderer.getPositionTexColorShader();
    }

    public static ShaderInstance rune() {
        return rune != null ? rune : GameRenderer.getPositionTexColorShader();
    }

    public static ShaderInstance astral() {
        return astral != null ? astral : GameRenderer.getPositionTexColorNormalShader();
    }

    public static ShaderInstance bloomBlur() { return bloomBlur; }
    public static ShaderInstance bloomComposite() { return bloomComposite; }

    static boolean bloomReady() {
        return flow != null && rune != null && astral != null && bloomBlur != null && bloomComposite != null;
    }

    public static void setFrameTime(float seconds) {
        setTime(flow, seconds);
        setTime(rune, seconds);
        setTime(astral, seconds);
    }

    public static void setTime(ShaderInstance shader, float seconds) {
        if (shader != null) shader.safeGetUniform("VfxTime").set(seconds);
    }

    /** Parameters apply to the whole batch using this shader. */
    public static void setParams(ShaderInstance shader, float x, float y, float z, float w) {
        if (shader != null) shader.safeGetUniform("VfxParams").set(x, y, z, w);
    }

    static void setGlowPass(boolean capture) {
        int value = capture ? 1 : 0;
        if (flow != null) flow.safeGetUniform("VfxGlowPass").set(value);
        if (rune != null) rune.safeGetUniform("VfxGlowPass").set(value);
        if (astral != null) astral.safeGetUniform("VfxGlowPass").set(value);
    }
}
