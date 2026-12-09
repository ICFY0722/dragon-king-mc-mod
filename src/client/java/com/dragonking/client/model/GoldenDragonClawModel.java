package com.dragonking.client.model;

import com.dragonking.DragonKingMod;
import com.dragonking.client.render.VfxGeometry;
import com.dragonking.combat.CastPhase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleFunction;
import java.util.function.DoubleUnaryOperator;

public final class GoldenDragonClawModel {
    private static final ResourceLocation ARMOR = DragonKingMod.id("textures/entity/golden_dragon_claw.png");
    private static final RenderType ARMOR_LAYER = RenderType.entityCutoutNoCull(ARMOR);
    private static final Vec3 FRONT = new Vec3(0, 0, -1);
    private static final int OBSIDIAN = 0x352127;
    private static final int BRONZE = 0x956126;
    private static final int GOLD = 0xe2a34c;
    private static final int CHAMPAGNE = 0xffe79c;
    private final ModelPart lining = lining();

    private static ModelPart lining() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("lining", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-2.38f, .75f, -1.77f, 3.15f, 7.75f, 3.54f)
            .texOffs(0, 22).addBox(-2.27f, 8.42f, -1.73f, 3.13f, 2.44f, 3.46f), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    public void render(PoseStack pose, MultiBufferSource buffers, MultiBufferSource effects,
                       int light, float age, float castAge, boolean firstPerson) {
        float flexEnd = CastPhase.IMPACT.tick + 10;
        float flex = castAge >= CastPhase.RELEASE.tick && castAge < flexEnd
            ? Mth.sin((castAge - CastPhase.RELEASE.tick) * Mth.PI / (flexEnd - CastPhase.RELEASE.tick)) : 0;
        float pulse = .62f + .12f * Mth.sin(age * .083f) + .13f * flex;
        lining.render(pose, buffers.getBuffer(ARMOR_LAYER), light, OverlayTexture.NO_OVERLAY);
        if (buffers instanceof MultiBufferSource.BufferSource source) source.endBatch(ARMOR_LAYER);

        DoubleFunction<Vec3> cuff = VfxGeometry.spline(new Vec3(-.055, -.012, 0), new Vec3(-.061, .28, 0),
            new Vec3(-.076, .49, -.015), new Vec3(-.076, .69, -.018), new Vec3(-.061, .77, .015));
        VfxGeometry.astralLoft(pose, effects, 16, 14, cuff,
            f -> .114 + .126 * Math.pow(Math.sin(Math.PI * f), .67), .94, OBSIDIAN, .99f, false);
        sculptScales(pose, effects, pulse);
        VfxGeometry.softOrb(pose, VfxGeometry.hot(effects), new Vec3(-.06, .589, -.248),
            FRONT, .069, CHAMPAGNE, pulse * .85f);
        for (int i = 0; i < 4; i++) talon(pose, effects, i, age, flex, pulse);
        if (firstPerson) forearmVeins(pose, effects, age, pulse);
        else flameWreath(pose, effects, age, flex, pulse);
    }

    private static void sculptScales(PoseStack pose, MultiBufferSource effects, float pulse) {
        for (int row = 0; row < 5; row++) {
            double y = .149 + row * .104;
            double armorRadius = .157 + .016 * Math.min(row, 3);
            for (int i = -2; i <= 2; i++) {
                double angle = i * .61 + .13 * (row % 2);
                Vec3 root = new Vec3(-.065 + armorRadius * Math.sin(angle), y - .105,
                    -.036 - armorRadius * Math.cos(angle));
                Vec3 point = new Vec3(-.065 + (armorRadius + .055) * Math.sin(angle + .17 * i),
                    y + .092 - .017 * Math.abs(i), -.036 - (armorRadius + .032) * Math.cos(angle + .17 * i));
                Vec3 out = new Vec3(Math.sin(angle), -.16, -Math.cos(angle));
                scale(pose, effects, root, point, out, .063 - .005 * Math.abs(i), row % 2 == 0 ? BRONZE : GOLD, pulse);
            }
        }
        for (int i = -2; i <= 2; i++) {
            double bank = i;
            Vec3 root = new Vec3(-.067 + bank * .075, .553 - .018 * Math.abs(bank), -.186);
            Vec3 end = new Vec3(-.061 + bank * .087, .741 + .023 * Math.cos(bank), -.181 + .033 * Math.abs(bank));
            scale(pose, effects, root, end, new Vec3(.32 * bank, 0, -1), .066, GOLD, pulse);
        }
    }

    private static void scale(PoseStack pose, MultiBufferSource effects, Vec3 root, Vec3 tip, Vec3 outward,
                              double width, int metal, float pulse) {
        Vec3 normal = outward.normalize();
        DoubleFunction<Vec3> curve = f -> root.lerp(tip, f)
            .add(normal.scale(width * (.18 + .77 * Math.sin(Math.PI * f))));
        DoubleUnaryOperator taper = f -> width * (.07 + .93 * Math.pow(Math.sin(Math.PI * f), .76));
        VfxGeometry.astralLoft(pose, effects, 8, 9, curve, taper, .35, metal, .98f, false);
        VfxGeometry.flowRibbon(pose, effects, 8, f -> curve.apply(f).add(normal.scale(taper.applyAsDouble(f) * .54)),
            normal, f -> width * .14, f -> 1 - Math.abs(2 * f - 1), 1.9f, CHAMPAGNE, pulse * .54f, true);
    }

    private static void talon(PoseStack pose, MultiBufferSource effects, int i, float age, float flex, float pulse) {
        boolean thumb = i == 3;
        double bank = i - 1;
        double length = (thumb ? .228 : .354 - .049 * Math.abs(bank)) * (1 + .14 * flex);
        double hook = .156 + .086 * (1 - flex) + .019 * Math.sin(age * .078 + i * .63);
        Vec3 root = thumb ? new Vec3(.125, .624, .086) : new Vec3(-.069 + bank * .112, .699, -.107 + .019 * Math.abs(bank));
        double splay = thumb ? .194 : bank * .064;
        DoubleFunction<Vec3> claw = VfxGeometry.spline(root, root.add(splay * .51, length * .36, -.013),
            root.add(splay * .88, length * .72, hook * .13),
            root.add(splay, length * .91, hook * .53),
            root.add(splay * .75, length * .83, hook));
        DoubleUnaryOperator tendon = f -> .0017 + (thumb ? .056 : .051) * Math.pow(1 - f, .63);
        VfxGeometry.astralLoft(pose, effects, 13, 10, claw, tendon, .67, i == 1 ? GOLD : BRONZE, 1, false);
        DoubleFunction<Vec3> cuttingEdge = f -> claw.apply(f).add(0, -tendon.applyAsDouble(f) * .47,
            tendon.applyAsDouble(f) * .76);
        VfxGeometry.flowRibbon(pose, effects, 13, cuttingEdge, new Vec3(0, 0, 1),
            f -> .016 * (1 - f) + .002, f -> .84 * (1 - .69 * f), 2.9f, CHAMPAGNE, pulse, true);
        VfxGeometry.smoothRimStrip(pose, effects, 10, cuttingEdge, f -> .010 * (1 - f),
            f -> 1 - f, 0xff963f, pulse * .83f);
    }

    private static void forearmVeins(PoseStack pose, MultiBufferSource effects, float age, float pulse) {
        for (int i = 0; i < 3; i++) {
            double phase = i * 1.16 - 1.42;
            DoubleFunction<Vec3> vein = f -> {
                double angle = phase + .56 * f + .10 * Math.sin(age * .10 + 5 * f + phase);
                return new Vec3(-.063 + .147 * Math.sin(angle), .19 + .51 * f, -.009 - .147 * Math.cos(angle));
            };
            VfxGeometry.smoothRimStrip(pose, effects, 10, vein, f -> .009, f -> Math.sin(Math.PI * f),
                CHAMPAGNE, pulse * .55f);
        }
    }

    private static void flameWreath(PoseStack pose, MultiBufferSource effects, float age, float flex, float pulse) {
        pose.pushPose();
        pose.translate(-.063, .445, -.009);
        pose.mulPose(Axis.YP.rotationDegrees(age * 3.1f));
        VfxGeometry.runeBandRing(pose, effects, Vec3.ZERO, 40, .228, .278, .014, 4, CHAMPAGNE, pulse * .69f, true);
        pose.popPose();
        for (int i = 0; i < 6; i++) {
            double phase = age * .089 + i * VfxGeometry.TAU / 6;
            DoubleFunction<Vec3> wisp = f -> {
                double a = phase + f * 4.9 + .27 * Math.sin(phase - 7 * f);
                return new Vec3(-.063 + (.22 + .18 * f) * Math.cos(a),
                    .66 - (.52 + .093 * Math.sin(phase)) * f, (.237 + .16 * f) * Math.sin(a));
            };
            VfxGeometry.flowRibbon(pose, effects, 16, wisp, FRONT,
                f -> .012 + (.064 + .037 * flex) * Math.sin(Math.PI * f),
                f -> Math.pow(Math.sin(Math.PI * f), .78), 4.9f,
                i % 3 == 0 ? CHAMPAGNE : 0xf78b31, pulse * .83f, true);
            if (i % 2 == 0) {
                double seed = Math.floor(age / 3) * 1.58 + i;
                DoubleFunction<Vec3> arc = f -> wisp.apply(.22 + .62 * f)
                    .add(.028 * Math.sin(56 * f + seed), .031 * Math.sin(29 * f - seed), .038 * Math.sin(47 * f + seed));
                VfxGeometry.smoothRimStrip(pose, effects, 12, arc, f -> .009 + .008 * flex,
                    f -> Math.sin(Math.PI * f), CHAMPAGNE, pulse * .68f);
            }
        }
    }
}
