package com.dragonking.client.render;

import com.dragonking.client.model.beast.AzureBullPythonModel;
import com.dragonking.client.model.beast.CrimsonWyrmModel;
import com.dragonking.client.model.beast.DarkGoldBearModel;
import com.dragonking.client.model.beast.ShadowEvilTigerModel;
import com.dragonking.combat.RingAgeTier;
import com.dragonking.entity.beast.AzureBullPythonEntity;
import com.dragonking.entity.beast.CrimsonWyrmEntity;
import com.dragonking.entity.beast.DarkGoldBearEntity;
import com.dragonking.entity.beast.EarthKingScorpionEntity;
import com.dragonking.entity.beast.NetherWolfEntity;
import com.dragonking.entity.beast.ShadowEvilTigerEntity;
import com.dragonking.entity.beast.SpiritBeastEntity;
import com.dragonking.entity.beast.TitanApeEntity;
import com.dragonking.entity.beast.ThunderVineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleFunction;

import static com.dragonking.client.render.VfxGeometry.TAU;
import static com.dragonking.client.render.VfxGeometry.polar;

public final class BeastAuraRenderer {
    private static final double NEAR_DISTANCE_SQR = 14 * 14;
    private static final double DETAIL_DISTANCE_SQR = 32 * 32;
    private static final double EFFECT_DISTANCE_SQR = 56 * 56;
    private static final int OBSIDIAN = 0x433052;
    private static final int EVIL_THUNDER = 0x9a43ef;
    private static final int MOLTEN_GOLD = 0xffb841;
    private static final Vec3 ACROSS = new Vec3(1, 0, 0);

    private BeastAuraRenderer() {}

    private static double cameraDistanceSqr(SpiritBeastEntity beast) {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(beast.position());
    }

    private static float phase(SpiritBeastEntity beast, float partial) {
        return (beast.tickCount + partial) * .044f + beast.pressureSpin(partial) * .075f + beast.variant();
    }

    private static float intensity(SpiritBeastEntity beast, float phase) {
        return (beast.isAggressive() ? 1f : .68f) * (.86f + .14f * Mth.sin(phase * 2 + beast.getId()));
    }

    public static float eyeGlint(SpiritBeastEntity beast, float partial) {
        if (beast.ringTier() != RingAgeTier.YELLOW_100) return 1;
        if (!beast.isAggressive() && cameraDistanceSqr(beast) > NEAR_DISTANCE_SQR) return .72f;
        float glint = Math.max(0, Mth.sin(phase(beast, partial) * 3 + beast.getId()));
        return (beast.isAggressive() ? .83f : .69f) + (beast.isAggressive() ? .17f : .31f) * glint * glint;
    }

    public static void render(SpiritBeastEntity beast, PoseStack pose, float partial) {
        RingAgeTier tier = beast.ringTier();
        int years = beast.years();
        if (beast.isInvisible()) return;
        double distance = cameraDistanceSqr(beast);
        boolean miasma = years >= 1000 || (beast.isNaturallyAggressive() && !(beast instanceof ThunderVineEntity));
        boolean aura = distance <= EFFECT_DISTANCE_SQR && (years >= 100 || distance <= NEAR_DISTANCE_SQR);
        boolean emperor = tier == RingAgeTier.RED_100K || tier == RingAgeTier.ORANGE_GOLD || tier == RingAgeTier.GREEN_GOLD;
        boolean elder = years >= 10_000;
        boolean detailed = distance <= DETAIL_DISTANCE_SQR;
        boolean special = detailed && beast.specialTicks() > 0;
        if (!aura && !special) return;
        int steps = detailed ? 40 : 24;
        float phase = phase(beast, partial);
        float alpha = intensity(beast, phase);
        double radius = beast.getBbWidth() * (emperor ? .94 : .82);
        double height = beast.getBbHeight();
        int core = tier == RingAgeTier.BLACK_10K ? 0x9c66cd : tier.coreColor;
        int shadow = tier == RingAgeTier.BLACK_10K ? OBSIDIAN : tier.auraColor;

        var effects = ManifestationRenderer.entityEffects();
        try {
            if (special) BeastSpecialRenderer.render(beast, pose, effects, partial);
            if (!aura) return;
            if (miasma) renderMiasma(beast, pose, effects, partial, phase, alpha, radius, height, detailed);
            ring(pose, effects, phase, .07, radius, steps, core, alpha * (tier == RingAgeTier.YELLOW_100 ? .44f : .73f));
            if (beast.thunderAffinity()) {
                double crest = height * (.66 + .04 * Mth.sin(phase * 1.6f));
                ring(pose, effects, -phase * .86f, crest, radius * .91, steps, 0x9eb5ff, alpha * .53f);
            }
            if (tier == RingAgeTier.YELLOW_100) return;
            if (elder || emperor) {
                ring(pose, effects, -phase * 1.27f, .12, radius * .78, steps, shadow, alpha * .85f);
            }
            int blades = emperor ? 6 : elder ? 4 : 3;
            for (int i = 0; i < blades; i++) {
                double angle = i * TAU / blades - phase;
                double y = height * (.5 + .14 * Math.sin(2 * angle + phase));
                Vec3 root = polar(radius * (emperor ? 1.26 : 1.09), angle, y - height * .14);
                Vec3 tip = polar(radius * (emperor ? 1.52 : 1.28), angle + .27, y + height * (emperor ? .27 : .18));
                VfxGeometry.astralCrystal(pose, effects, root, tip, radius * (emperor ? .09 : .067), 4,
                    elder || emperor ? shadow : core, alpha * .78f, !elder || emperor);
                if (detailed) {
                    VfxGeometry.astralCrystal(pose, effects, root.lerp(tip, .42), tip,
                        radius * .035, 3, core, alpha * .55f, true);
                }
            }
            if (elder || emperor) {
                int plumes = detailed ? (emperor ? 4 : 3) : 2;
                for (int i = 0; i < plumes; i++) {
                    double angle = i * TAU / plumes + phase * .83;
                    double reach = radius * (emperor ? 1.07 : .89);
                    VfxGeometry.flowRibbon(pose, effects, detailed ? 13 : 7,
                        f -> polar(reach * (1 + .29 * f), angle + f * 2.25 + .15 * Math.sin(f * 9 + phase),
                            .12 + height * f * (emperor ? 1.27 : .88)),
                        ACROSS, f -> radius * (.055 + .12 * Math.sin(Math.PI * f)) * (1 - f),
                        f -> .95 * Math.sin(Math.PI * f), 1.7f, shadow, alpha * .76f, emperor);
                    if (detailed) {
                        VfxGeometry.flowRibbon(pose, effects, 10,
                            f -> polar(reach * (1.01 + .24 * f), angle + f * 2.25 + .15 * Math.sin(f * 9 + phase),
                                .13 + height * f * (emperor ? 1.22 : .83)),
                            ACROSS, f -> radius * .055 * (1 - f), f -> Math.sin(Math.PI * f),
                            1.4f, core, alpha * (emperor ? .67f : .42f), true);
                    }
                }
            }
            if (emperor) {
                pose.pushPose();
                try {
                    float facing = Mth.rotLerp(partial, beast.yBodyRotO, beast.yBodyRot);
                    pose.mulPose(Axis.YP.rotationDegrees(-facing));
                    pose.translate(0, height * .78, -radius * .63);
                    pose.mulPose(Axis.XP.rotationDegrees(83));
                    halo(pose, effects, phase, Math.max(radius * 1.16, height * .46), steps,
                        core, tier.highlightColor, alpha);
                } finally {
                    pose.popPose();
                }
            }
            if (beast instanceof TitanApeEntity || beast instanceof com.dragonking.entity.beast.ThousandTonAntEntity) {
                renderGravity(pose, effects, radius, height, phase, alpha, steps);
            }
            if (beast instanceof com.dragonking.entity.beast.TitanSnowDemonEntity
                || beast instanceof com.dragonking.entity.beast.DreamIcewormEntity) {
                ring(pose, effects, -phase * 1.15f, height * .62, radius * 1.15, steps, 0x7ef2ff, alpha * .75f);
            } else if (beast instanceof com.dragonking.entity.beast.ThreeHeadedMastiffEntity) {
                halo(pose, effects, phase * 1.3f, radius * 1.05, steps, 0xff4622, MOLTEN_GOLD, alpha * .78f);
            } else if (beast instanceof com.dragonking.entity.beast.GoldenSaintTigerEntity
                || beast instanceof com.dragonking.entity.beast.GoldenCrocodileEntity) {
                ring(pose, effects, phase * 1.25f, height * .56, radius * 1.12, steps, MOLTEN_GOLD, alpha * .80f);
            } else if (beast instanceof com.dragonking.entity.beast.EmeraldSwanEntity
                || beast instanceof com.dragonking.entity.beast.CrestedPhoenixSerpentEntity) {
                ring(pose, effects, phase * 1.1f, height * .52, radius * 1.08, steps, 0x4df2a4, alpha * .76f);
            }
        } finally {
            ManifestationRenderer.finishEntityEffects(effects);
        }
    }

    private static void renderMiasma(SpiritBeastEntity beast, PoseStack pose, MultiBufferSource effects, float partial,
                                     float phase, float alpha, double radius, double height, boolean detailed) {
        boolean molten = beast instanceof EarthKingScorpionEntity || beast instanceof CrimsonWyrmEntity
            || beast instanceof com.dragonking.entity.beast.ThreeHeadedMastiffEntity;
        boolean frost = beast instanceof com.dragonking.entity.beast.IceJadeScorpionEntity
            || beast instanceof com.dragonking.entity.beast.TitanSnowDemonEntity;
        boolean verdant = beast instanceof com.dragonking.entity.beast.CrestedPhoenixSerpentEntity
            || beast instanceof com.dragonking.entity.beast.DemonEyeTreeEntity;
        boolean ocean = beast instanceof com.dragonking.entity.beast.EvilOrcaKingEntity
            || beast instanceof com.dragonking.entity.beast.DemonWhiteSharkEntity;
        int smoke = molten ? 0x260912 : frost ? 0x0d2138 : verdant ? 0x10281c : ocean ? 0x0b1628 : 0x170c26;
        int ember = molten ? 0xff4a23 : frost ? 0x62e8ff : verdant ? 0x5df28f : ocean ? 0xff3b68 : 0xa43be8;
        float yaw = Mth.rotLerp(partial, beast.yBodyRotO, beast.yBodyRot);
        pose.pushPose();
        try {
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            for (int side : new int[] {-1, 1}) {
                int wisps = detailed ? 2 : 1;
                for (int i = 0; i < wisps; i++) {
                    double drift = phase + i * 2.3 + side * .85;
                    double rootZ = radius * (.37 - i * .65);
                    DoubleFunction<Vec3> spiral = f -> {
                        double theta = drift + side * f * 4;
                        double spread = radius * (.1 + .36 * f);
                        return new Vec3(side * radius * (.45 + f * .2) + Math.cos(theta) * spread,
                            height * (.49 + .68 * f), rootZ + Math.sin(theta) * spread - radius * f * .36);
                    };
                    VfxGeometry.flowRibbon(pose, effects, detailed ? 15 : 8, spiral, ACROSS,
                        f -> radius * (.12 + .22 * Math.sin(Math.PI * f)) * (1 - .72 * f),
                        f -> .55 * Math.sin(Math.PI * f) + .32 * (1 - f), 2.1f, smoke, alpha, false);
                    if (detailed) {
                        VfxGeometry.flowRibbon(pose, effects, 15, f -> spiral.apply(f).add(0, height * .035, 0), ACROSS,
                            f -> radius * .038 * (1 - f), f -> Math.sin(Math.PI * f),
                            2.6f, ember, alpha * .39f, true);
                    }
                }
            }
            if (beast.years() >= 1000 && (molten || frost || beast instanceof ShadowEvilTigerEntity
                || beast instanceof NetherWolfEntity
                || beast instanceof com.dragonking.entity.beast.EvilOrcaKingEntity)) {
                for (int side : new int[] {-1, 1}) {
                    for (int i = 0; i < (detailed ? 3 : 2); i++) {
                        double bob = .055 * Math.sin(phase * 2 + i * 1.6 + side);
                        Vec3 base = new Vec3(side * radius * (.66 - i * .16), height * (.66 + bob), radius * (.47 - i * .47));
                        Vec3 tip = base.add(side * radius * (.25 - i * .042), height * (.32 - i * .04), -radius * .25);
                        VfxGeometry.astralCrystal(pose, effects, base, tip, radius * .105, 4, smoke, alpha, false);
                        VfxGeometry.astralCrystal(pose, effects, base.lerp(tip, .26), tip.add(0, height * .065, 0),
                            radius * .047, 3, ember, alpha * .85f, true);
                    }
                }
            }
        } finally {
            pose.popPose();
        }
    }

    private static void ring(PoseStack pose, MultiBufferSource buffers, float phase, double height,
                             double radius, int steps, int color, float alpha) {
        pose.pushPose();
        try {
            pose.mulPose(Axis.YP.rotation(phase));
            VfxGeometry.runeBandRing(pose, buffers, new Vec3(0, height, 0), steps,
                radius * .86, radius, radius * .016, 6, color, alpha, true);
        } finally {
            pose.popPose();
        }
    }

    private static void halo(PoseStack pose, MultiBufferSource effects, float phase, double radius, int steps,
                             int color, int edge, float alpha) {
        ring(pose, effects, phase, 0, radius, steps, color, alpha * .88f);
        ring(pose, effects, -phase * .77f, .022, radius * .78, steps, edge, alpha * .55f);
        VfxGeometry.bevelRing(pose, VfxGeometry.hot(effects), steps, angle -> polar(radius, angle, 0),
            radius * .012, radius * .012, edge, alpha * .62f);
    }

    private static void renderGravity(PoseStack pose, MultiBufferSource effects, double radius, double height,
                                      float phase, float alpha, int steps) {
        pose.pushPose();
        try {
            pose.translate(0, height * .73, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(-16));
            ring(pose, effects, -1.46f * phase, 0, radius * 1.2, steps, EVIL_THUNDER, alpha * .77f);
            float pulse = 1 - (float) (phase / TAU - Math.floor(phase / TAU));
            VfxGeometry.shockwave(pose, effects, radius * (1.06 + .6 * pulse), steps,
                0x6431ae, alpha * (1 - pulse) * .73f);
        } finally {
            pose.popPose();
        }
    }

    public static void renderBearClaws(DarkGoldBearModel model, DarkGoldBearEntity bear, PoseStack pose, float partial) {
        if (cameraDistanceSqr(bear) > DETAIL_DISTANCE_SQR) return;
        float phase = phase(bear, partial);
        float swing = Mth.sin(bear.getAttackAnim(partial) * Mth.PI);
        float alpha = Math.min(1, intensity(bear, phase) * .84f + swing * .42f);
        var effects = ManifestationRenderer.entityEffects();
        try {
            for (int paw = 0; paw < 2; paw++) {
                pose.pushPose();
                try {
                    model.translateToPaw(pose, paw);
                    for (int claw = 0; claw < 3; claw++) {
                        pose.pushPose();
                        try {
                            model.translateToTalon(pose, paw, claw);
                            double spread = (claw - 1) * .16;
                            double reach = claw == 1 ? 1.75 : 1.58;
                            DoubleFunction<Vec3> blade = f -> new Vec3(spread * f * f, .035 - .08 * f + .48 * f * f,
                                -.13 - (reach - .13) * f);
                            VfxGeometry.astralLoft(pose, effects, 11, 5, blade,
                                f -> .118 * (1 - f) * (.69 + .62 * Math.sin(Math.PI * f)), .67, 0x541831, alpha, false);
                            VfxGeometry.astralLoft(pose, effects, 11, 3, f -> blade.apply(f).add(.015, .044 * (1 - f), 0),
                                f -> .052 * (1 - f), .58, MOLTEN_GOLD, alpha, true);
                            if (swing > .15f) {
                                Vec3 spark = blade.apply(.78).add(0, .08 * Mth.sin(phase * 5 + claw), -.1);
                                VfxGeometry.astralCrystal(pose, effects, spark, spark.add(spread, -.23, .35),
                                    .023, 3, 0xd48b2c, alpha * swing, true);
                            }
                        } finally {
                            pose.popPose();
                        }
                    }
                    if (swing > .2f) {
                        pose.translate(0, .28, -1.08);
                        pose.mulPose(Axis.ZP.rotationDegrees(paw == 0 ? -32 : 32));
                        VfxGeometry.crescent(pose, effects, .87, .11, 1.9, swing * alpha * .67f);
                    }
                } finally {
                    pose.popPose();
                }
            }
        } finally {
            ManifestationRenderer.finishEntityEffects(effects);
        }
    }

    public static void renderWyrm(CrimsonWyrmModel model, CrimsonWyrmEntity wyrm, PoseStack pose, float partial) {
        if (cameraDistanceSqr(wyrm) > DETAIL_DISTANCE_SQR) return;
        float phase = phase(wyrm, partial);
        float alpha = intensity(wyrm, phase);
        var effects = ManifestationRenderer.entityEffects();
        try {
            pose.pushPose();
            try {
                model.translateToHead(pose);
                pose.translate(0, -.72, .09);
                pose.mulPose(Axis.XP.rotationDegrees(-12));
                ring(pose, effects, phase, 0, .63, 28, 0xff5734, alpha);
                for (int i = 0; i < 5; i++) {
                    double angle = i * TAU / 5 + phase;
                    Vec3 ember = polar(.56, angle, 0);
                    VfxGeometry.astralCrystal(pose, effects, ember, polar(.68, angle + .2, -.23),
                        .034, 3, MOLTEN_GOLD, alpha * .82f, true);
                }
            } finally {
                pose.popPose();
            }
            for (int i = 0; i < 2; i++) {
                int side = i * 2 - 1;
                pose.pushPose();
                try {
                    model.translateToWingTip(pose, i);
                    trail(pose, effects, phase + i, side * .59, .31, 1.02, 0xff4b28, alpha);
                } finally {
                    pose.popPose();
                }
            }
        } finally {
            ManifestationRenderer.finishEntityEffects(effects);
        }
    }

    public static void renderTiger(ShadowEvilTigerModel model, ShadowEvilTigerEntity tiger, PoseStack pose, float partial) {
        if (cameraDistanceSqr(tiger) > DETAIL_DISTANCE_SQR) return;
        float phase = phase(tiger, partial);
        float alpha = intensity(tiger, phase);
        var effects = ManifestationRenderer.entityEffects();
        try {
            pose.pushPose();
            try {
                model.translateToHead(pose);
                pose.translate(0, -.14, .26);
                pose.mulPose(Axis.XP.rotationDegrees(90));
                halo(pose, effects, phase * 1.2f, .72, 28, EVIL_THUNDER, 0xe680ff, alpha);
            } finally {
                pose.popPose();
            }
            for (int i = 0; i < 2; i++) {
                pose.pushPose();
                try {
                    model.translateToWingTip(pose, i);
                    trail(pose, effects, phase + i, (i * 2 - 1) * .55, .38, .81, EVIL_THUNDER, alpha);
                } finally {
                    pose.popPose();
                }
            }
            pose.pushPose();
            try {
                model.translateToStinger(pose);
                trail(pose, effects, phase * 1.25f, .28, .4, .51, 0xc267ff, alpha);
            } finally {
                pose.popPose();
            }
        } finally {
            ManifestationRenderer.finishEntityEffects(effects);
        }
    }

    public static void renderAzure(AzureBullPythonModel model, AzureBullPythonEntity python, PoseStack pose, float partial) {
        if (cameraDistanceSqr(python) > DETAIL_DISTANCE_SQR) return;
        float phase = phase(python, partial);
        float alpha = intensity(python, phase);
        var effects = ManifestationRenderer.entityEffects();
        try {
            pose.pushPose();
            try {
                model.translateToHead(pose);
                pose.translate(0, -.21, .08);
                pose.mulPose(Axis.ZP.rotationDegrees(19));
                ring(pose, effects, phase, 0, 1.14, 32, 0x45def1, alpha * .83f);
                for (int i = 0; i < 2; i++) {
                    double angle = phase + i * Math.PI;
                    VfxGeometry.flowRibbon(pose, effects, 12,
                        f -> polar(1.12 + .09 * Math.sin(10 * f + phase), angle + f * 3.7,
                            -.11 + .23 * Math.sin(Math.PI * f)),
                        ACROSS, f -> .04 + .04 * f, f -> Math.sin(Math.PI * f),
                        1.5f, i == 0 ? 0x58edff : 0x407bff, alpha, true);
                }
            } finally {
                pose.popPose();
            }
        } finally {
            ManifestationRenderer.finishEntityEffects(effects);
        }
    }

    private static void trail(PoseStack pose, MultiBufferSource effects, float phase, double x, double y, double z,
                              int color, float alpha) {
        VfxGeometry.flowRibbon(pose, effects, 12,
            f -> new Vec3(x * f, -y * f + .12 * Math.sin(9 * f + phase) * f, z * f),
            ACROSS, f -> .10 * (1 - f), f -> (1 - f) * (.58 + .42 * Math.sin(8 * f + phase)),
            1.4f, color, alpha, true);
    }
}
