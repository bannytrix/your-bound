package com.yourbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yourbound.YourBound;
import com.yourbound.registry.ModEffects;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Armadura do Guts (capacete, peitoral, calcas e botas, modelos do mod Berserk) desenhada por cima do jogador
 * enquanto o efeito Berserk estiver ativo. Nao mexe no inventario nem tem o efeito de tela do mod original.
 */
public class BerserkArmorLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation HELM = loc("guts_helm");
    public static final ModelLayerLocation CHEST = loc("guts_chest");
    public static final ModelLayerLocation LEGS = loc("guts_legs");
    public static final ModelLayerLocation BOOTS = loc("guts_boots");

    private static final ResourceLocation TEX_HELM = tex("helm");
    private static final ResourceLocation TEX_CHEST = tex("chest");
    private static final ResourceLocation TEX_LEGS = tex("legs");
    private static final ResourceLocation TEX_BOOTS = tex("boots");

    private final HumanoidModel<AbstractClientPlayer> helm;
    private final HumanoidModel<AbstractClientPlayer> chest;
    private final HumanoidModel<AbstractClientPlayer> legs;
    private final HumanoidModel<AbstractClientPlayer> boots;

    public BerserkArmorLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        ModelPart h = models.bakeLayer(HELM);
        ModelPart c = models.bakeLayer(CHEST);
        ModelPart l = models.bakeLayer(LEGS);
        ModelPart b = models.bakeLayer(BOOTS);
        this.helm = piece(Map.of("head", h.getChild("Head")));
        this.chest = piece(Map.of("body", c.getChild("Body"), "left_arm", c.getChild("LeftArm"), "right_arm", c.getChild("RightArm")));
        this.legs = piece(Map.of("left_leg", l.getChild("LeftLeg"), "right_leg", l.getChild("RightLeg")));
        this.boots = piece(Map.of("left_leg", b.getChild("LeftLeg"), "right_leg", b.getChild("RightLeg")));
    }

    private static ModelLayerLocation loc(String name) {
        return new ModelLayerLocation(new ResourceLocation(YourBound.MODID, name), "main");
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(YourBound.MODID, "textures/armor/" + name + ".png");
    }

    private static HumanoidModel<AbstractClientPlayer> piece(Map<String, ModelPart> parts) {
        ModelPart empty = new ModelPart(Collections.emptyList(), Collections.emptyMap());
        Map<String, ModelPart> all = new HashMap<>();
        for (String n : new String[]{"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            all.put(n, parts.getOrDefault(n, empty));
        }
        return new HumanoidModel<>(new ModelPart(Collections.emptyList(), all));
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !player.hasEffect(ModEffects.BERSERK.get())) {
            return;
        }
        draw(poseStack, buffer, light, this.legs, TEX_LEGS);
        draw(poseStack, buffer, light, this.boots, TEX_BOOTS);
        draw(poseStack, buffer, light, this.chest, TEX_CHEST);
        draw(poseStack, buffer, light, this.helm, TEX_HELM);
    }

    private void draw(PoseStack poseStack, MultiBufferSource buffer, int light, HumanoidModel<AbstractClientPlayer> model,
                      ResourceLocation texture) {
        this.getParentModel().copyPropertiesTo(model);
        VertexConsumer vc = buffer.getBuffer(RenderType.armorCutoutNoCull(texture));
        model.renderToBuffer(poseStack, vc, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
