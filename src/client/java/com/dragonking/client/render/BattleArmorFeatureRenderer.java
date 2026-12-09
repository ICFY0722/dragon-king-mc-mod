package com.dragonking.client.render;

import com.dragonking.client.ClientSoulState;
import com.dragonking.item.BattleArmorHelper;
import com.dragonking.network.ModNetworking.Visual;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleFunction;

public final class BattleArmorFeatureRenderer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final Vec3 VERTICAL = new Vec3(0, 1, 0);
    private static final Vec3 FRONT = new Vec3(0, 0, -1);
    private static final int[] SIDES = {-1, 1};
    private static final int[] METAL = {0, 0x72d9ec, 0xa599ff, 0x629cfa, 0xffbb4e};
    private static final int[] LIGHT = {0, 0xdeffff, 0xf3caff, 0xffd16c, 0x8cecff};
    private static boolean preview;

    public BattleArmorFeatureRenderer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    public static void drawPreview(Runnable render) {
        boolean previous = preview;
        preview = true;
        try {
            render.run();
        } finally {
            preview = previous;
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float swing,
                       float swingAmount, float partial, float age, float yaw, float pitch) {
        if (player.isInvisible() || player.isSpectator()) return;
        var client = Minecraft.getInstance();
        if (!preview && player == client.player && client.options.getCameraType().isFirstPerson()) return;
        var visual = ClientSoulState.visual(player);
        int helmet = effectiveWord(player, EquipmentSlot.HEAD, visual);
        int chest = effectiveWord(player, EquipmentSlot.CHEST, visual);
        int legs = effectiveWord(player, EquipmentSlot.LEGS, visual);
        int feet = effectiveWord(player, EquipmentSlot.FEET, visual);
        if (helmet == 0 && chest == 0 && legs == 0 && feet == 0) return;

        var effects = ManifestationRenderer.entityEffects();
        float time = player.tickCount + (preview ? Minecraft.getInstance().getFrameTime() : partial);
        var model = getParentModel();
        try {
            if (helmet > 0) onPart(pose, model.head, () -> crown(pose, effects, helmet));
            if (chest > 0) {
                onPart(pose, model.body, () -> {
                    breastplate(pose, effects, chest);
                    if (chest <= 2) {
                        for (int side : SIDES) fins(pose, effects, chest, side);
                        crest(pose, effects, chest);
                    } else {
                        float flap = (float) Math.sin(time * (player.onGround() ? .085 : .16));
                        for (int side : SIDES) wing(pose, effects, chest, side, flap);
                        if (chest == 4) halo(pose, effects, time);
                    }
                });
                onPart(pose, model.leftArm, () -> arm(pose, effects, chest, 1));
                onPart(pose, model.rightArm, () -> arm(pose, effects, chest, -1));
            }
            if (legs > 0 || feet > 0) {
                onPart(pose, model.leftLeg, () -> leg(pose, effects, legs, feet, 1));
                onPart(pose, model.rightLeg, () -> leg(pose, effects, legs, feet, -1));
            }
        } finally {
            ManifestationRenderer.finishEntityEffects(effects);
        }
    }

    private static int effectiveWord(AbstractClientPlayer player, EquipmentSlot slot, Visual visual) {
        int vaultWord = visual != null && visual.battleArmorManifested() ? visual.vaultWord(slot) : 0;
        return Math.max(BattleArmorHelper.slotWord(player, slot), vaultWord);
    }

    private static void onPart(PoseStack pose, ModelPart part, Runnable render) {
        if (!part.visible) return;
        pose.pushPose();
        try {
            part.translateAndRotate(pose);
            render.run();
        } finally {
            pose.popPose();
        }
    }

    private static void crown(PoseStack pose, MultiBufferSource effects, int word) {
        plate(pose, effects, word, new Vec3(0, -.33, -.323), new Vec3(0, -.625, -.335), FRONT, .087, .049);
        VfxGeometry.astralCrystal(pose, effects, new Vec3(0, -.46, -.368), new Vec3(0, -.61, -.38),
            .026, 4, LIGHT[word], .95f, false);
        for (int side : SIDES) {
            plate(pose, effects, word, new Vec3(side * .036, -.43, -.327),
                new Vec3(side * .30, -.505, -.33), FRONT, .065, .029);
            plate(pose, effects, word, new Vec3(side * .30, -.44, -.32),
                new Vec3(side * .414, -.665, .105), new Vec3(side, -.35, 0), .074, .044);
        }
    }

    private static void breastplate(PoseStack pose, MultiBufferSource effects, int word) {
        for (int side : SIDES) {
            plate(pose, effects, word, new Vec3(side * .023, .42, -.226),
                new Vec3(side * .255, .119, -.215), FRONT, .101, .060);
            plate(pose, effects, word, new Vec3(side * .05, .134, -.215),
                new Vec3(side * .265, .025, -.195), new Vec3(0, -.28, -1), .034, .028);
        }
        VfxGeometry.astralCrystal(pose, effects, new Vec3(0, .227, -.287), new Vec3(0, .402, -.286),
            .042, 4, LIGHT[word], .97f, false);
    }

    private static void arm(PoseStack pose, MultiBufferSource effects, int word, int side) {
        Vec3 shoulder = new Vec3(side * .65, -.7, -.25);
        Vec3 outer = new Vec3(side, 0, -.42);
        plate(pose, effects, word, new Vec3(-side * .035, -.14, -.075),
            new Vec3(side * .37, -.057, -.09), shoulder, .163, .058);
        plate(pose, effects, word, new Vec3(side * .10, -.022, -.205),
            new Vec3(side * .323, .204, -.119), outer, .094, .045);
        plate(pose, effects, word, new Vec3(side * .12, .087, -.201),
            new Vec3(side * .276, .25, -.061), outer, .057, .028);
        if (word >= 2) {
            plate(pose, effects, word, new Vec3(side * .188, .562, -.156),
                new Vec3(side * .325, .312, -.102), outer, .064, .052);
        }
    }

    private static void leg(PoseStack pose, MultiBufferSource effects, int legs, int feet, int side) {
        if (legs > 0) {
            plate(pose, effects, legs, new Vec3(-side * .032, .475, -.193), new Vec3(side * .114, .295, -.183),
                FRONT, .082, .040);
        }
        if (feet > 0) {
            plate(pose, effects, feet, new Vec3(side * .085, .723, -.179),
                new Vec3(side * .222, .468, -.103), new Vec3(side * .70, 0, -.65), .071, .043);
        }
    }

    private static void plate(PoseStack pose, MultiBufferSource effects, int word, Vec3 root, Vec3 tip,
                              Vec3 outward, double width, double relief) {
        VfxGeometry.astralArmorPlate(pose, effects, root, tip, outward, width, relief, METAL[word], LIGHT[word], .98f, false);
    }

    private static void fins(PoseStack pose, MultiBufferSource buffers, int word, int side) {
        Vec3 root = new Vec3(side * .20, .115, .18);
        for (int feather = 0; feather <= word + 1; feather++) {
            Vec3 tip = new Vec3(side * (.58 - feather * .07), -.10 + feather * .11, .33 + feather * .07);
            VfxGeometry.astralCrystal(pose, buffers, root.add(0, feather * .055, 0), tip, .048, 5,
                feather % 2 == 0 ? LIGHT[word] : METAL[word], .90f, true);
        }
        var beam = VfxGeometry.spline(root, root.add(side * .24, -.04, .18), new Vec3(side * .54, .16, .42));
        VfxGeometry.flowRibbon(pose, buffers, 10, beam, VERTICAL, f -> .018 + .042 * Math.sin(Math.PI * f),
            f -> 1 - .5f * f, 1.4f, LIGHT[word], .66f, true);
    }

    private static void crest(PoseStack pose, MultiBufferSource buffers, int word) {
        VfxGeometry.astralCrystal(pose, buffers, new Vec3(0, .105, -.165),
            new Vec3(0, .38, -.185), .054, 4, LIGHT[word], .95f, true);
        VfxGeometry.runeBandRing(pose, buffers, new Vec3(0, .18, .22), 24, .21, .26, .014, 3,
            METAL[word], .56f, true);
    }

    private static void wing(PoseStack pose, MultiBufferSource buffers, int word, int side, float flap) {
        double extent = word == 4 ? 1.56 : 1.24;
        DoubleFunction<Vec3> spar = VfxGeometry.spline(new Vec3(side * .16, .26, .17),
            new Vec3(side * .50, -.08, .29), new Vec3(side * (.84 * extent), -.38, .47 + flap * .09),
            new Vec3(side * extent, -.29, .74 + flap * .24));
        VfxGeometry.flowRibbon(pose, buffers, 18, spar, VERTICAL, f -> .022 + .096 * Math.sin(Math.PI * f),
            f -> .54 + .46 * Math.sin(Math.PI * f), 1.4f, METAL[word], .92f, true);

        int plumes = word == 4 ? 9 : 7;
        for (int i = 0; i < plumes; i++) {
            double along = .22 + i * .08;
            Vec3 root = spar.apply(along);
            double span = Math.sin(Math.PI * along);
            Vec3 tip = root.add(side * (.15 + .34 * span), (.38 + .46 * span) * (1 - i * .055), .32 + .24 * span + flap * .10);
            int color = word == 4 ? (i < 4 ? LIGHT[word] : METAL[word]) : (i % 3 == 0 ? LIGHT[word] : METAL[word]);
            var plume = VfxGeometry.spline(root, root.lerp(tip, .57).add(side * .075, .04, -.045), tip);
            VfxGeometry.flowRibbon(pose, buffers, 10, plume, new Vec3(side, 0, .3),
                f -> .010 + .095 * Math.sin(Math.PI * f), f -> 1 - .60 * f, 1.3f, color, .78f, true);
            VfxGeometry.astralCrystal(pose, buffers, plume.apply(.40), tip, .031, 4, color, .86f, true);
        }
    }

    private static void halo(PoseStack pose, MultiBufferSource buffers, float time) {
        Vec3 center = new Vec3(0, .085, .56);
        double spin = time * .036;
        VfxGeometry.runeBandRing(pose, buffers, (radius, angle, height) -> center.add(radius * Math.cos(angle + spin),
            radius * Math.sin(angle + spin), height), 44, .46, .53, .021, 5, METAL[4], .78f, true);
        VfxGeometry.runeBandRing(pose, buffers, (radius, angle, height) -> center.add(radius * Math.cos(angle - spin * 1.4),
            radius * Math.sin(angle - spin * 1.4), height + .03), 36, .31, .35, .014, 4, LIGHT[4], .68f, true);
        for (int i = 0; i < 6; i++) {
            double angle = spin + Math.PI * i / 3;
            Vec3 radial = new Vec3(Math.cos(angle), Math.sin(angle), 0);
            VfxGeometry.astralCrystal(pose, buffers, center.add(radial.scale(.45)), center.add(radial.scale(.68)),
                .054, 4, i % 2 == 0 ? LIGHT[4] : METAL[4], .90f, true);
        }
    }
}
