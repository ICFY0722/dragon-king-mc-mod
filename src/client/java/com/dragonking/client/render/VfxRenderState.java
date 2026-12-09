package com.dragonking.client.render;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public final class VfxRenderState extends RenderStateShard {
    private static final TransparencyStateShard ALPHA_ADDITIVE = new TransparencyStateShard(
        "dragonking_alpha_additive", () -> {
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE, SourceFactor.ZERO, DestFactor.ONE);
        }, () -> {
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        });
    private static boolean layerBlend;
    private static final TexturingStateShard KEEP_LAYER_BLEND = new TexturingStateShard(
        "dragonking_keep_layer_blend", () -> layerBlend = true, () -> layerBlend = false);

    private static final RenderType TRANSLUCENT = Layers.make("translucent", TRANSLUCENT_TRANSPARENCY, NO_CULL, LEQUAL_DEPTH_TEST, false);
    private static final RenderType SHELL = Layers.make("shell", TRANSLUCENT_TRANSPARENCY, CULL, LEQUAL_DEPTH_TEST, false);
    private static final RenderType ADDITIVE = Layers.make("additive", ALPHA_ADDITIVE, NO_CULL, LEQUAL_DEPTH_TEST, false);
    private static final RenderType PERIPHERY = Layers.make("periphery", ALPHA_ADDITIVE, NO_CULL, NO_DEPTH_TEST, false);
    private static final EmptyTextureStateShard NOISE = atlas(VfxTextures.noiseFbm(), null);
    private static final EmptyTextureStateShard RUNES = atlas(VfxTextures.runeBand(), VfxTextures.noiseFbm());
    private static final ShaderStateShard FLOW_SHADER = new ShaderStateShard(VfxShaders::flow);
    private static final ShaderStateShard RUNE_SHADER = new ShaderStateShard(VfxShaders::rune);
    private static final ShaderStateShard ASTRAL_SHADER = new ShaderStateShard(VfxShaders::astral);
    private static final RenderType FLOW_ADDITIVE = Layers.textured("flow_additive", false, FLOW_SHADER, NOISE, NO_CULL, true);
    private static final RenderType FLOW_TRANSLUCENT = Layers.textured("flow_translucent", false, FLOW_SHADER, NOISE, NO_CULL, false);
    private static final RenderType RUNE_ADDITIVE = Layers.textured("rune_additive", false, RUNE_SHADER, RUNES, NO_CULL, true);
    private static final RenderType RUNE_TRANSLUCENT = Layers.textured("rune_translucent", false, RUNE_SHADER, RUNES, NO_CULL, false);
    private static final RenderType ASTRAL_SHELL = Layers.textured("astral_shell", true, ASTRAL_SHADER, NOISE, CULL, false);
    private static final RenderType ASTRAL_ADDITIVE = Layers.textured("astral_additive", true, ASTRAL_SHADER, NOISE, NO_CULL, true);
    private static final RenderType ASTRAL_SHELL_GLOW = Layers.textured("astral_shell_glow", true, ASTRAL_SHADER, NOISE, CULL, true);
    private static final List<RenderType> WORLD_ORDER = List.of(SHELL, ASTRAL_SHELL, TRANSLUCENT, FLOW_TRANSLUCENT,
        RUNE_TRANSLUCENT, ADDITIVE, FLOW_ADDITIVE, RUNE_ADDITIVE, ASTRAL_ADDITIVE);
    private static final List<RenderType> GLOW_ORDER = List.of(ADDITIVE, FLOW_ADDITIVE, RUNE_ADDITIVE, ASTRAL_SHELL_GLOW, ASTRAL_ADDITIVE);

    private VfxRenderState() {
        super("dragonking_vfx", () -> {}, () -> {});
    }

    private static EmptyTextureStateShard atlas(ResourceLocation first, ResourceLocation second) {
        return new EmptyTextureStateShard(() -> {
            VfxTextures.ensureInitialized();
            RenderSystem.setShaderTexture(0, first);
            if (second != null) RenderSystem.setShaderTexture(1, second);
        }, () -> {});
    }

    // CompositeState is protected in the named client jar.
    private abstract static class Layers extends RenderType {
        private Layers() {
            super("dragonking_vfx_layers", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 2048,
                false, false, () -> {}, () -> {});
        }

        private static RenderType make(String name, TransparencyStateShard blend, CullStateShard cull,
                                       DepthTestStateShard depth, boolean sort) {
            return make(name, DefaultVertexFormat.POSITION_COLOR, RENDERTYPE_LIGHTNING_SHADER, NO_TEXTURE,
                blend, cull, depth, sort);
        }

        private static RenderType textured(String name, boolean normals, ShaderStateShard shader,
                                           EmptyTextureStateShard texture, CullStateShard cull, boolean additive) {
            VertexFormat format = normals ? DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL : DefaultVertexFormat.POSITION_TEX_COLOR;
            return make(name, format, shader, texture, additive ? ALPHA_ADDITIVE : TRANSLUCENT_TRANSPARENCY,
                cull, LEQUAL_DEPTH_TEST, false);
        }

        private static RenderType make(String name, VertexFormat format, ShaderStateShard shader,
                                       EmptyTextureStateShard texture, TransparencyStateShard blend, CullStateShard cull,
                                       DepthTestStateShard depth, boolean sort) {
            return RenderType.create("dragonking_" + name, format, VertexFormat.Mode.QUADS,
                2048, false, sort, CompositeState.builder()
                    .setShaderState(shader)
                    .setTextureState(texture)
                    .setTransparencyState(blend)
                    .setDepthTestState(depth)
                    .setCullState(cull)
                    .setWriteMaskState(COLOR_WRITE)
                    .setTexturingState(KEEP_LAYER_BLEND)
                    .createCompositeState(false));
        }
    }

    static RenderType smoothTranslucent() { return TRANSLUCENT; }
    static RenderType smoothShell() { return SHELL; }
    static RenderType smoothAdditive() { return ADDITIVE; }
    static RenderType periphery() { return PERIPHERY; }

    public static RenderType flowAdditive() { return FLOW_ADDITIVE; }
    public static RenderType flowTranslucent() { return FLOW_TRANSLUCENT; }
    public static RenderType runeAdditive() { return RUNE_ADDITIVE; }
    public static RenderType runeTranslucent() { return RUNE_TRANSLUCENT; }
    public static RenderType astralShell() { return ASTRAL_SHELL; }
    public static RenderType astralAdditive() { return ASTRAL_ADDITIVE; }

    static List<RenderType> worldOrder() { return WORLD_ORDER; }
    static List<RenderType> glowOrder() { return GLOW_ORDER; }

    static RenderType glowLayer(RenderType type) {
        if (type == FLOW_TRANSLUCENT) return FLOW_ADDITIVE;
        if (type == RUNE_TRANSLUCENT) return RUNE_ADDITIVE;
        if (type == ASTRAL_SHELL) return ASTRAL_SHELL_GLOW;
        return type;
    }

    // ShaderInstance normally reapplies the blend specified by the vanilla lightning shader JSON.
    public static boolean usesLayerBlend() { return layerBlend; }

    static void clearLayerBlend() { KEEP_LAYER_BLEND.clearRenderState(); }
}
