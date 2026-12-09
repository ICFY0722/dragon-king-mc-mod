package com.dragonking.client.render;

import com.dragonking.client.ClientSoulState;
import com.dragonking.entity.StoryNpcEntity;
import com.dragonking.story.StoryNpcKind;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class StoryNpcRenderer extends HumanoidMobRenderer<StoryNpcEntity, PlayerModel<StoryNpcEntity>> {
    private final PlayerModel<StoryNpcEntity> wideModel;
    private final PlayerModel<StoryNpcEntity> slimModel;

    public StoryNpcRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.45f);
        this.wideModel = this.model;
        this.slimModel = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new HumanoidArmorLayer<>(this,
            new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
            new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
            context.getModelManager()));
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, StoryNpcEntity entity,
                               float limb, float speed, float partial, float age, float yaw, float pitch) {
                StoryNpcKind kind = entity.npcKind();
                var story = ClientSoulState.story();
                boolean isQuestTarget = story.active() && !entity.isTrialHostile() && story.targetNpc() == kind;
                boolean hasAura = kind == StoryNpcKind.GU_YUENA || kind == StoryNpcKind.TEEN_NAER || kind == StoryNpcKind.YUN_MING
                    || kind == StoryNpcKind.WU_CHANGKONG || kind == StoryNpcKind.HOLY_GHOST_ENVOY
                    || kind == StoryNpcKind.HALUOSHA || kind == StoryNpcKind.DEMON_EMPRESS
                    || kind == StoryNpcKind.ABYSSAL_SOVEREIGN || kind == StoryNpcKind.YUANEN_YEHUI
                    || kind == StoryNpcKind.MU_YE || kind == StoryNpcKind.LONG_YUE || kind == StoryNpcKind.A_RUHENG
                    || kind == StoryNpcKind.LENG_YAOZHU || kind == StoryNpcKind.ZHEN_HUA
                    || kind == StoryNpcKind.QIANGU_DONGFENG || kind == StoryNpcKind.LONG_YEYUE
                    || kind == StoryNpcKind.TANG_SAN_PROJECTION || kind == StoryNpcKind.TANG_HAO_AYIN
                    || kind == StoryNpcKind.ZANG_XIN || kind == StoryNpcKind.JIANG_WUYUE
                    || kind == StoryNpcKind.ZHANG_HUANYUN || kind == StoryNpcKind.DI_TIAN || kind == StoryNpcKind.DRAGON_SOUL;
                if (!hasAura && !isQuestTarget) return;

                var effects = ManifestationRenderer.entityEffects();
                var glow = VfxGeometry.hot(effects);
                float pulse = 0.65f + 0.22f * Mth.sin(age * 0.11f);
                if (isQuestTarget) {
                    double bob = 2.28 + Math.sin(age * 0.16) * 0.08;
                    VfxGeometry.diamond(pose, glow, new Vec3(0, bob, 0), 0.16, 0.075, 0xffd24a, 0.95f);
                    VfxGeometry.softOrb(pose, glow, new Vec3(0, bob, 0), new Vec3(0, 1, 0), 0.11, 0xffe48a, 0.65f);
                }
                if (hasAura) {
                    int primaryColor = switch (kind) {
                        case GU_YUENA, TEEN_NAER -> 0xd9c2ff;
                        case YUN_MING, QIANGU_DONGFENG, LONG_YEYUE, ZHEN_HUA -> 0xffd15c;
                        case MU_YE, LONG_YUE, JIANG_WUYUE, A_RUHENG, DRAGON_SOUL -> 0xffa83b;
                        case LENG_YAOZHU, ZHANG_HUANYUN -> 0xff6b52;
                        case DI_TIAN -> 0x5c5b8c;
                        case HOLY_GHOST_ENVOY, HALUOSHA -> 0xf02b49;
                        case ABYSSAL_SOVEREIGN, DEMON_EMPRESS -> 0xb85cff;
                        case YUANEN_YEHUI, ZANG_XIN -> 0xb374ff;
                        case TANG_SAN_PROJECTION -> 0x45d6ff;
                        case TANG_HAO_AYIN -> 0x48eb96;
                        default -> 0x7ae2ff;
                    };
                    int ringCount = (kind == StoryNpcKind.GU_YUENA || kind == StoryNpcKind.ABYSSAL_SOVEREIGN
                        || kind == StoryNpcKind.TANG_SAN_PROJECTION || kind == StoryNpcKind.HALUOSHA
                        || kind == StoryNpcKind.DEMON_EMPRESS) ? 3 : 2;
                    for (int r = 0; r < ringCount; r++) {
                        double radius = 0.72 + 0.16 * r;
                        double phase = age * (r % 2 == 0 ? 0.055 : -0.048);
                        double y = 0.55 + 0.34 * r;
                        VfxGeometry.RingSurface orbit = (rad, angle, h) ->
                            VfxGeometry.polar(rad, angle, y + Math.sin(angle + phase) * 0.08 + h);
                        VfxGeometry.bevelRing(pose, glow, 40, angle -> orbit.point(radius, angle, 0.0),
                            0.011, 0.011, primaryColor, pulse * (entity.isTrialHostile() ? 1.0f : 0.62f));
                        if (kind == StoryNpcKind.GU_YUENA || kind == StoryNpcKind.ABYSSAL_SOVEREIGN) {
                            for (int s = 0; s < 3; s++) {
                                Vec3 at = orbit.point(radius, phase + s * VfxGeometry.TAU / 3.0, -0.04);
                                VfxGeometry.diamond(pose, glow, at, 0.055, 0.025,
                                    kind == StoryNpcKind.GU_YUENA ? 0x99f2ff : 0xe49eff, pulse);
                            }
                        }
                    }
                }
                ManifestationRenderer.finishEntityEffects(effects);
            }
        });
    }

    @Override
    public void render(StoryNpcEntity entity, float yaw, float partialTicks, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        this.model = entity.npcKind().slim ? slimModel : wideModel;
        super.render(entity, yaw, partialTicks, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(StoryNpcEntity entity) {
        return entity.npcKind().skinTexture();
    }
}
