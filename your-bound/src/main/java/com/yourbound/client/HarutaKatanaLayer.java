package com.yourbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yourbound.entity.HarutaEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.joml.Vector3f;

/** Desenha a katana (modelo baseado nas katanas do JujutsuCraft) na mao direita. */
public class HarutaKatanaLayer extends RenderLayer<HarutaEntity, HarutaModel> {
    public HarutaKatanaLayer(RenderLayerParent<HarutaEntity, HarutaModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, HarutaEntity entity,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (entity.isInvisible() || !entity.hasSword()) {
            return;
        }
        HarutaModel model = this.getParentModel();

        PoseStack tmp = new PoseStack();
        model.rightArm.translateAndRotate(tmp);
        float handX = -0.5F / 16.0F;
        Vector3f hand = tmp.last().pose().transformPosition(new Vector3f(handX, 9.5F / 16.0F, 0.0F));

        poseStack.pushPose();
        poseStack.translate(hand.x(), hand.y(), hand.z());
        poseStack.mulPose(Axis.YP.rotation(model.bladeY));
        poseStack.mulPose(Axis.XP.rotation(model.bladeX));
        poseStack.mulPose(Axis.ZP.rotation(model.bladeZ));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(SwordMesh.HARUTA.texture()));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
        SwordMesh.HARUTA.render(vc, poseStack.last(), overlay, light);
        poseStack.popPose();
    }
}
