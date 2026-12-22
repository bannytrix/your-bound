package com.yourbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yourbound.entity.GutsEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.joml.Vector3f;

/** Desenha a katana (modelo baseado nas katanas do JujutsuCraft) na mao direita. */
public class GutsKatanaLayer extends RenderLayer<GutsEntity, GutsModel> {
    public GutsKatanaLayer(RenderLayerParent<GutsEntity, GutsModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, GutsEntity entity,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) {
            return;
        }
        GutsModel model = this.getParentModel();

        PoseStack tmp = new PoseStack();
        model.rightArm.translateAndRotate(tmp);
        float handX = -1.0F / 16.0F;
        Vector3f hand = tmp.last().pose().transformPosition(new Vector3f(handX, 9.5F / 16.0F, 0.0F));

        poseStack.pushPose();
        poseStack.translate(hand.x(), hand.y(), hand.z());
        poseStack.mulPose(Axis.YP.rotation(model.bladeY));
        poseStack.mulPose(Axis.XP.rotation(model.bladeX));
        poseStack.mulPose(Axis.ZP.rotation(model.bladeZ));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(SwordMesh.GUTS.texture()));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
        SwordMesh.GUTS.render(vc, poseStack.last(), overlay, light);
        poseStack.popPose();
    }
}
