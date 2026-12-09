package com.dragonking.client.render;

import com.dragonking.DragonKingMod;
import com.dragonking.client.model.EvilSoulMasterModel;
import com.dragonking.entity.EvilSoulMasterEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class EvilSoulMasterRenderer extends MobRenderer<EvilSoulMasterEntity, EvilSoulMasterModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(DragonKingMod.id("evil_soul_master"), "main");
    private static final ResourceLocation TEXTURE = DragonKingMod.id("textures/entity/evil_soul_master.png");

    public EvilSoulMasterRenderer(EntityRendererProvider.Context context) {
        super(context, new EvilSoulMasterModel(context.bakeLayer(LAYER)), .4f);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, EvilSoulMasterEntity entity,
                               float limb, float speed, float partial, float age, float yaw, float pitch) {
                if (entity.isInvisible()) return;
                var effects = ManifestationRenderer.entityEffects();
                var glow = VfxGeometry.hot(effects);
                float pulse = .7f + .18f * Mth.sin(age * .13f);
                pose.pushPose();
                getParentModel().moveToHead(pose);
                Vec3 outward = new Vec3(0, 0, -1);
                for (int sign : new int[] {-1, 1}) {
                    Vec3 eye = new Vec3(.131 * sign, -.28, -.287);
                    VfxGeometry.softOrb(pose, glow, eye, outward, .078, 0xd01837, pulse * .58f);
                    VfxGeometry.diamond(pose, glow, eye.add(0, 0, -.004), .052, .022, 0xff5b63, pulse);
                }
                pose.popPose();
                for (int ring = 0; ring < 2; ring++) {
                    double radius = .73 + .18 * ring;
                    double phase = age * (ring == 0 ? .075 : -.061);
                    double y = .41 + .37 * ring;
                    VfxGeometry.RingSurface orbit = (r, angle, h) ->
                        VfxGeometry.polar(r, angle, y + Math.sin(angle + phase) * .12 + h);
                    VfxGeometry.runeBandRing(pose, effects, orbit, 48, radius - .045, radius + .045, .018, 4,
                        ring == 0 ? 0x211221 : 0x9e1730, .91f, false);
                    VfxGeometry.bevelRing(pose, glow, 48, angle -> orbit.point(radius + .04, angle, .017),
                        .009, .009, ring == 0 ? 0x64384f : 0xf02b49, pulse);
                    for (int sigil = 0; sigil < 3; sigil++) {
                        Vec3 at = orbit.point(radius, phase + sigil * VfxGeometry.TAU / 3, -.055);
                        VfxGeometry.astralCrystal(pose, effects, at.add(0, .07, 0), at.add(0, -.105, 0),
                            .038, 4, ring == 0 ? 0x8c455f : 0xff4d63, pulse, true);
                    }
                }
                ManifestationRenderer.finishEntityEffects(effects);
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(EvilSoulMasterEntity entity) { return TEXTURE; }
}
