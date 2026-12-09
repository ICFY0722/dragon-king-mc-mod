package com.dragonking.client.render;

import com.dragonking.combat.SpiritSoulKind;
import com.dragonking.entity.SpiritSoulEntity;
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
import virtuoel.pehkui.util.ScaleUtils;

import java.util.function.DoubleFunction;

import static com.dragonking.client.render.VfxGeometry.TAU;
import static com.dragonking.client.render.VfxGeometry.polar;

public final class SpiritSoulRenderer extends EntityRenderer<SpiritSoulEntity> {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int GOLD = 0xffba40;
    private static final int IVORY = 0xffefae;

    public SpiritSoulRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public boolean shouldRender(SpiritSoulEntity spirit, Frustum frustum, double x, double y, double z) {
        if (!spirit.shouldRender(x, y, z) || spirit.kind() == SpiritSoulKind.NONE) return false;
        var bounds = spirit.getBoundingBox().inflate(1.45);
        if (spirit.attackTicks() > 0) bounds = bounds.expandTowards(spirit.attackTarget().subtract(spirit.position()));
        return frustum.isVisible(bounds);
    }

    @Override
    public void render(SpiritSoulEntity spirit, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = spirit.tickCount + partial;
        float alpha = .86f + .09f * Mth.sin(time * .18f);
        float attack = Mth.clamp((spirit.attackTicks() - partial) / SpiritSoulEntity.ATTACK_DURATION, 0, 1);
        Vec3 origin = new Vec3(spirit.xOld, spirit.yOld, spirit.zOld).lerp(spirit.position(), partial);
        // Pehkui scales the render pose before dispatch, so convert the world target into that pose's coordinates.
        float widthScale = ScaleUtils.getModelWidthScale(spirit, partial);
        float heightScale = ScaleUtils.getModelHeightScale(spirit, partial);
        Vec3 target = spirit.attackTarget().subtract(origin).multiply(1.0 / widthScale, 1.0 / heightScale, 1.0 / widthScale);
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        var effects = ManifestationRenderer.entityEffects();
        try {
            int haloColor = switch (spirit.kind()) {
                case JIN_YU, TYRANT_REX -> GOLD;
                case QILUO_TULIP -> 0x4ef09c;
                case THUNDER_VINE_SOUL -> 0xb85cff;
                case DEMON_WHITE_SHARK_SOUL -> 0x4de6ff;
                default -> IVORY;
            };
            VfxGeometry.runeBandRing(pose, effects, new Vec3(0, -.36, 0), 24, .56, .68, .018, 4,
                haloColor, alpha * .62f, true);
            for (int r = 0; r < 2; r++) {
                double orbit = time * .12 + r * Math.PI;
                VfxGeometry.flowRibbon(pose, effects, 12,
                    f -> polar(.62, orbit + f * 2.6, -.18 + .54 * f), UP,
                    f -> .022 + .032 * Math.sin(Math.PI * f), f -> VfxGeometry.endFade(f, .25),
                    2.0f, r == 0 ? haloColor : IVORY, alpha * .55f, true);
            }
            switch (spirit.kind()) {
                case JIN_YU -> jinYu(pose, effects, forward, target, time, alpha, attack);
                case TYRANT_REX -> rex(pose, effects, yaw, time, alpha, attack);
                case QILUO_TULIP -> tulip(pose, effects, target, time, alpha, attack);
                case THUNDER_VINE_SOUL -> thunderVine(pose, effects, target, time, alpha, attack);
                case DEMON_WHITE_SHARK_SOUL -> whiteShark(pose, effects, forward, target, time, alpha, attack);
                default -> { }
            }
        } finally {
            ManifestationRenderer.finishEntityEffects(effects);
        }
        super.render(spirit, yaw, partial, pose, buffers, light);
    }

    private static void jinYu(PoseStack pose, MultiBufferSource effects, Vec3 forward, Vec3 target, float time,
                              float alpha, float attack) {
        ManifestationRenderer.jinYu(pose, effects, new Vec3(0, .06, 0), forward, time, alpha);
        Vec3 side = forward.cross(UP);
        for (int i = 0; i < 2; i++) {
            double phase = time * .21 + i * Math.PI;
            VfxGeometry.flowRibbon(pose, effects, 17, f -> forward.scale(-.83 - f * .8)
                    .add(side.scale(.27 * Math.sin(phase - f * 7))).add(0, .07 + .19 * Math.cos(phase - f * 7), 0),
                UP, f -> .025 + .088 * (1 - f), f -> 1 - f, 2.2f, i == 0 ? GOLD : 0x267dff, alpha, true);
        }
        if (attack <= 0) return;
        Vec3 start = forward.scale(.76).add(0, .43, 0);
        for (int i = 0; i < 2; i++) {
            double phase = i * Math.PI + time * .43;
            VfxGeometry.radiantPath(pose, effects, 22, f -> start.lerp(target, f)
                    .add(side.scale(.27 * Math.sin(phase + f * 19) * Math.sin(Math.PI * f)))
                    .add(0, .20 * Math.cos(phase + f * 19) * Math.sin(Math.PI * f), 0),
                f -> .041 * VfxGeometry.endFade(f, .13), IVORY, i == 0 ? GOLD : 0x33dcff, 0x245aff, attack);
        }
        VfxGeometry.runeBandRing(pose, effects, target.add(0, -.20, 0), 20, .29, .39, .023, 6, GOLD, attack, true);
    }

    private static void rex(PoseStack pose, MultiBufferSource effects, float yaw, float time, float alpha, float attack) {
        pose.pushPose();
        try {
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            double sway = .16 * Math.sin(time * .19);
            double gape = .16 + attack * .26 + .04 * Math.sin(time * .23);
            Vec3 chest = new Vec3(0, .08, .09);
            Vec3 skull = new Vec3(0, .49, .59);
            Vec3 snout = new Vec3(0, .46, 1.02);
            Vec3 jaw = new Vec3(0, .41 - gape, .93);
            DoubleFunction<Vec3> spine = VfxGeometry.spline(new Vec3(sway, -.13, -1.37),
                new Vec3(sway * .72, -.04, -.70), chest.add(0, -.05, -.30), chest, skull);
            VfxGeometry.astralLoft(pose, effects, 24, 8, spine,
                f -> .026 + .36 * Math.pow(Math.sin(Math.PI * f), 1.5), .86, 0xc16b21, alpha, false);
            VfxGeometry.astralCrystal(pose, effects, spine.apply(.04), spine.apply(0).add(0, .02, -.14),
                .08, 4, 0xff7743, alpha, true);
            VfxGeometry.astralLoft(pose, effects, 12, 7,
                VfxGeometry.spline(chest, skull, snout, snout.add(0, -.035, .12)),
                f -> .095 + .15 * Math.sin(Math.PI * f), .77, 0xed9b30, alpha, false);
            Vec3 hinge = skull.add(0, -.14, -.09);
            VfxGeometry.astralCrystal(pose, effects, hinge, jaw.add(0, -.04, .13), .17, 6, 0xd54127, alpha, false);
            VfxGeometry.astralCrystal(pose, effects, hinge.add(0, -.10, 0), jaw, .089, 5, GOLD, alpha, true);
            for (int side = -1; side <= 1; side += 2) {
                Vec3 hip = chest.add(.23 * side, -.13, -.22);
                Vec3 knee = hip.add(.066 * side, -.25, .20);
                Vec3 talon = knee.add(-.015 * side, -.30, -.12);
                VfxGeometry.astralLoft(pose, effects, 8, 6, VfxGeometry.spline(hip, knee, talon, talon.add(0, -.035, .18)),
                    f -> .034 + .13 * (1 - f), 1.15, 0xdf771f, alpha, false);
                VfxGeometry.astralCrystal(pose, effects, chest.add(.18 * side, .02, .25),
                    chest.add(.27 * side, -.16, .53), .059, 4, GOLD, alpha, true);
                Vec3 eye = skull.add(.192 * side, -.012, .13);
                VfxGeometry.softOrb(pose, VfxGeometry.hot(effects), eye, new Vec3(side, .12, .41), .073, IVORY, alpha);
                for (int i = 0; i < 4; i++) {
                    Vec3 tooth = new Vec3(.12 * side, .357, .74 + .091 * i);
                    VfxGeometry.astralCrystal(pose, effects, tooth, tooth.add(0, -.11 + i * .016, .022),
                        .026, 4, IVORY, alpha, true);
                }
            }
            for (int i = 0; i < 5; i++) {
                Vec3 root = spine.apply(.39 + .10 * i).add(0, .17, 0);
                VfxGeometry.astralArmorPlate(pose, effects, root, root.add(0, .25, -.15), new Vec3(1, 0, 0),
                    .075, .033, 0xa73024, GOLD, alpha, false);
            }
            VfxGeometry.runeBandRing(pose, effects, new Vec3(0, -.65, 0), 28, .61, .79, .027, 7, GOLD, alpha, true);
            if (attack > 0) {
                pose.translate(0, .36, .90);
                pose.mulPose(Axis.YP.rotationDegrees(-90));
                VfxGeometry.crescent(pose, effects, .62 + .50 * (1 - attack), .13, 1.8, attack);
            }
        } finally {
            pose.popPose();
        }
    }

    private static void tulip(PoseStack pose, MultiBufferSource effects, Vec3 target, float time, float alpha, float attack) {
        Vec3 cup = new Vec3(0, .04, 0);
        VfxGeometry.astralCrystal(pose, effects, cup.add(0, -.44, 0), cup.add(0, .43, 0),
            .17, 6, 0x81f7b0, alpha, true);
        for (int layer = 0; layer < 2; layer++) {
            for (int petal = 0; petal < 6; petal++) {
                double angle = time * .038 + petal * TAU / 6 + layer * .52;
                double sway = .045 * Math.sin(time * .13 + petal);
                Vec3 root = cup.add(polar(.09 + layer * .05, angle, layer * .10));
                Vec3 tip = cup.add(polar(.54 - layer * .23 + sway, angle, .37 + layer * .32 + sway));
                int color = layer == 0 ? (petal % 2 == 0 ? 0xf49229 : 0xbc3038) : 0xffbd51;
                VfxGeometry.astralArmorPlate(pose, effects, root, tip, UP, .168 - layer * .049, .06,
                    color, layer == 0 ? GOLD : IVORY, alpha, false);
            }
        }
        for (int i = 0; i < 5; i++) {
            double rise = (time * .029 + i / 5.0) % 1;
            Vec3 center = polar(.27 + rise * .47, time * .14 + i * TAU / 5, -.24 + rise * 1.46);
            VfxGeometry.blossomFlower(pose, effects, center, UP, .102, 0x39d89d, 0xe0ffac,
                alpha * (float) Math.sin(Math.PI * rise));
        }
        if (attack > 0) {
            pose.pushPose();
            try {
                pose.translate(target.x, target.y + .17, target.z);
                double radius = .7 + (1 - attack) * 5.3;
                VfxGeometry.shockwave(pose, effects, radius, 36, 0x64e99a, attack);
                VfxGeometry.shockwave(pose, effects, radius * .83, 32, GOLD, .75f * attack);
            } finally {
                pose.popPose();
            }
        }
    }

    private static void thunderVine(PoseStack pose, MultiBufferSource effects, Vec3 target,
                                    float time, float alpha, float attack) {
        Vec3 core = new Vec3(0, .18, 0);
        VfxGeometry.blossomFlower(pose, effects, core, UP, .43, 0x8831f0, 0xe5b6ff, alpha);
        VfxGeometry.astralCrystal(pose, effects, core.add(0, -.48, 0), core.add(0, .45, 0),
            .18, 6, 0xc167ff, alpha, true);
        for (int i = 0; i < 4; i++) {
            double angle = i * TAU / 4 + time * .12;
            DoubleFunction<Vec3> tendril = f -> core.add(polar(.23 + .75 * f,
                angle + .79 * f + .32 * Math.sin(time * .26 + f * 8),
                -.12 - .59 * f + .17 * Math.sin(time * .34 + f * 12) * f));
            VfxGeometry.flowRibbon(pose, effects, 18, tendril, UP, f -> .077 * (1 - f) + .013,
                f -> VfxGeometry.endFade(f, .19), 3.8f, 0x933cff, alpha, true);
            VfxGeometry.radiantPath(pose, effects, 18, tendril, f -> .021 * VfxGeometry.endFade(f, .21),
                IVORY, 0xde97ff, 0x611ee9, alpha * .83f);
        }
        if (attack > 0) {
            VfxGeometry.branchingLightning(pose, effects, core, target, time * .84, .076,
                0x7835ff, 0xd278ff, IVORY, attack);
        }
    }

    private static void whiteShark(PoseStack pose, MultiBufferSource effects, Vec3 forward, Vec3 target,
                                   float time, float alpha, float attack) {
        Vec3 side = forward.cross(UP);
        Vec3 snout = forward.scale(.92).add(0, .14, 0);
        Vec3 mid = forward.scale(.10).add(0, .12, 0);
        Vec3 tail = forward.scale(-.95).add(side.scale(.24 * Math.sin(time * .24))).add(0, .10, 0);
        DoubleFunction<Vec3> body = VfxGeometry.spline(tail, mid, snout);
        VfxGeometry.astralLoft(pose, effects, 20, 8, body, f -> .05 + .27 * Math.sin(Math.PI * f), .78, 0x39b6e8, alpha, false);
        VfxGeometry.flowRibbon(pose, effects, 18, f -> mid.add(0, .28 * f, 0).add(forward.scale(-.38 * f)), UP,
            f -> .09 * (1 - f * .6), f -> 1 - f * .3, 2.0f, 0xc7f4ff, alpha, true);
        if (attack > 0) {
            VfxGeometry.radiantPath(pose, effects, 18, f -> snout.lerp(target, f),
                f -> .065 * VfxGeometry.endFade(f, .18), IVORY, 0x5be3ff, 0x2277d6, attack);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritSoulEntity spirit) { return InventoryMenu.BLOCK_ATLAS; }
}
