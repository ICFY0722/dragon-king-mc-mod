package com.dragonking.client.render;

import com.dragonking.client.ClientOptions;
import com.dragonking.entity.BlueSilverSpikeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleFunction;

public final class BlueSilverSpikeRenderer extends EntityRenderer<BlueSilverSpikeEntity> {
    static final int ROOT = 0x124b45;
    static final int LEAF = 0x258c9a;
    private static final int ICE = 0xc4f4ff;
    private static final int GOLD = 0xffe27a;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    public BlueSilverSpikeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(BlueSilverSpikeEntity entity, Frustum frustum, double x, double y, double z) {
        return entity.shouldRender(x, y, z) && frustum.isVisible(entity.getBoundingBox()
            .inflate(2.85 + entity.spireHeight() * .55, .42, 2.85 + entity.spireHeight() * .55).expandTowards(0, entity.spireHeight() + .96, 0));
    }

    @Override
    public void render(BlueSilverSpikeEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = entity.tickCount + partial;
        double unfold = Mth.clamp(t / 12, 0, 1);
        double grow = unfold * unfold * (3 - 2 * unfold);
        float fade = Mth.clamp((BlueSilverSpikeEntity.LIFETIME_TICKS - t) / 10, 0, 1);
        if (grow <= 0 || fade <= 0) return;

        var effects = ManifestationRenderer.entityEffects();
        boolean center = entity.lean() == 0;
        pose.pushPose();
        try {
            drawCluster(pose, effects, entity, center, t, grow, fade);
        } finally {
            pose.popPose();
        }
        ManifestationRenderer.finishEntityEffects(effects);
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    private static void drawCluster(PoseStack pose, MultiBufferSource buffers, BlueSilverSpikeEntity entity,
                                    boolean center, float t, double grow, float fade) {
        double height = entity.spireHeight() * grow;
        double radius = center ? .29 : .18;
        float alpha = fade * (float) Math.min(1, grow * 2.5) * .64f;
        drawCluster(pose, buffers, height, radius, entity.getYRot(), entity.lean(), center, t, grow, alpha);
    }

    static void drawCluster(PoseStack pose, MultiBufferSource buffers, double height, double radius,
                            float yaw, float lean, boolean center, float time, double grow, float alpha) {
        tuft(pose, buffers, Vec3.ZERO, grow, yaw * Mth.DEG_TO_RAD, time,
            center ? 10 : 5, alpha);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(lean));
        lance(pose, buffers, Vec3.ZERO, UP, height, radius, time, .41, center ? 4 : 3, center, alpha);
        if (center) qiRibbons(pose, buffers, height, radius, time, alpha);
        pose.popPose();
        int runners = center ? 2 : 1;
        for (int i = 0; i < runners; i++) {
            double angle = i * VfxGeometry.TAU / runners + yaw * Mth.DEG_TO_RAD;
            floweringRunner(pose, buffers, Vec3.ZERO, .80 * grow, time, angle, alpha * .85f);
        }
    }

    static void lance(PoseStack pose, MultiBufferSource buffers, Vec3 base, Vec3 axis, double height,
                      double radius, float time, double phase, int blades, boolean hero, float alpha) {
        if (height <= 0 || alpha < 1 / 255f) return;
        Vec3 u = axis.cross(new Vec3(0, 0, 1)).normalize();
        Vec3 across = u.lengthSqr() < .001 ? new Vec3(1, 0, 0) : u;
        Vec3 other = axis.cross(across);
        DoubleFunction<Vec3> stem = f -> base.add(axis.scale(height * (f - .13 * Math.pow(f, 5))))
            .add(across.scale(height * (.18 * Math.pow(f, 3) + .05 * f * Math.sin(time * .12 + phase + f * 2.5))))
            .add(other.scale(height * .10 * f * f * Math.sin(phase + 3.6 * f)));
        int steps = ClientOptions.highVfx ? 8 : 6;
        if (hero) {
            VfxGeometry.radiantPath(pose, buffers, steps, stem, f -> radius * (.11 * (1 - f) + .012),
                ICE, 0x45e6af, 0x2378ba, alpha * .65f);
        }
        for (int i = 0; i < blades; i++) {
            double start = i * .035;
            double swirl = phase + i * VfxGeometry.TAU / blades;
            DoubleFunction<Vec3> spine = f -> {
                double angle = swirl + 5.8 * f + .24 * f * Math.sin(time * .12 + swirl + f * 2.5);
                double reach = radius * (.13 + .56 * Math.sin(Math.PI * f) + .72 * f * f);
                return stem.apply(start + (1 - start) * f)
                    .add(across.scale(reach * Math.cos(angle))).add(other.scale(reach * Math.sin(angle)));
            };
            VfxGeometry.grassBlade(pose, buffers, steps, spine, f -> radius * .43, .28,
                ROOT, i % 2 == 0 ? LEAF : 0x335cb4, 0x71cbd2, i % 3 == 0 ? GOLD : ICE, alpha * .88f);
        }
    }

    static void tuft(PoseStack pose, MultiBufferSource buffers, Vec3 base, double scale, double phase,
                     float time, int blades, float alpha) {
        if (scale <= 0 || alpha < 1 / 255f) return;
        int steps = ClientOptions.highVfx ? 4 : 3;
        for (int i = 0; i < blades; i++) {
            double angle = phase + i * 2.39996;
            double fraction = (i * .61803398875 + .28) % 1;
            double height = scale * (.45 + 1.40 * fraction);
            double bend = scale * (.22 + .87 * (1 - fraction));
            Vec3 root = base.add(VfxGeometry.polar(scale * (.04 + .055 * (i % 5)), angle, 0));
            DoubleFunction<Vec3> leaf = f -> root.add(VfxGeometry.polar(bend * Math.pow(f, 1.42),
                angle + .47 * f * f + .32 * f * Math.sin(time * .12 + angle + f * 2.5),
                height * (1.42 * f - .46 * Math.pow(f, 4))));
            VfxGeometry.grassBlade(pose, buffers, steps, leaf, f -> scale * (.055 + .075 * fraction), .32,
                ROOT, VfxGeometry.mix(LEAF, 0x3567c2, fraction), 0x76d6cd, i % 4 == 0 ? GOLD : ICE, alpha);
        }
    }

    static void floweringRunner(PoseStack pose, MultiBufferSource buffers, Vec3 base, double scale,
                                float time, double angle, float alpha) {
        if (scale <= 0 || alpha < 1 / 255f) return;
        DoubleFunction<Vec3> stem = f -> base.add(VfxGeometry.polar(scale * (.07 + .82 * f),
            angle + (1.08 + .19 * Math.sin(time * .12 + angle)) * f + 1.5 * f * f * f,
            scale * (.075 + .59 * Math.sin(Math.PI * f * .82) + .32 * f * f)));
        StatusEffectRenderer.vine(pose, buffers, stem, ClientOptions.highVfx ? 10 : 7,
            scale * .052, alpha, 3, Math.sin(angle) > .5);
    }

    private static void qiRibbons(PoseStack pose, MultiBufferSource buffers, double height, double radius,
                                  float time, float alpha) {
        int steps = ClientOptions.highVfx ? 24 : 16;
        for (int i = 0; i < 3; i++) {
            double phase = -.038 * time + i * VfxGeometry.TAU / 3;
            DoubleFunction<Vec3> silk = f -> VfxGeometry.polar(radius * (1.38 + 1.05 * Math.sin(Math.PI * f)),
                phase + f * VfxGeometry.TAU * 1.43, height * (.055 + 1.01 * f));
            VfxGeometry.flowRibbon(pose, buffers, steps, silk, UP,
                f -> radius * (.09 + .28 * Math.sin(Math.PI * f)), f -> VfxGeometry.endFade(f, .18),
                5.6f, i == 1 ? GOLD : ICE, alpha * .89f, true);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(BlueSilverSpikeEntity entity) {
        // EntityRenderer requires a location. The leaves use procedural geometry.
        return InventoryMenu.BLOCK_ATLAS;
    }
}
