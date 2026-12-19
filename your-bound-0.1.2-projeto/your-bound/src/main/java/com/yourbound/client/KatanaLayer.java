package com.yourbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yourbound.YourBound;
import com.yourbound.entity.MusashiEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Desenha a katana (modelo proprio, 84 triangulos) na mao direita do Musashi. */
public class KatanaLayer extends RenderLayer<MusashiEntity, MusashiModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(YourBound.MODID, "textures/entity/katana.png");

    public KatanaLayer(RenderLayerParent<MusashiEntity, MusashiModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, MusashiEntity entity,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) {
            return;
        }
        MusashiModel model = this.getParentModel();

        // posicao da mao direita no espaco do modelo
        PoseStack tmp = new PoseStack();
        model.rightArm.translateAndRotate(tmp);
        Vector3f hand = tmp.last().pose().transformPosition(new Vector3f(-1.0F / 16.0F, 9.5F / 16.0F, 0.0F));

        poseStack.pushPose();
        poseStack.translate(hand.x(), hand.y(), hand.z());
        poseStack.mulPose(Axis.YP.rotation(model.bladeY));
        poseStack.mulPose(Axis.XP.rotation(model.bladeX));
        poseStack.mulPose(Axis.ZP.rotation(model.bladeZ));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        Matrix3f nm = pose.normal();
        float[] d = KatanaMeshData.DATA;
        int stride = KatanaMeshData.STRIDE;
        for (int tri = 0; tri + 3 * stride <= d.length; tri += 3 * stride) {
            for (int v = 0; v < 3; v++) {
                put(vc, mat, nm, d, tri + v * stride, overlay, light);
            }
            put(vc, mat, nm, d, tri + 2 * stride, overlay, light); // quad degenerado
        }
        poseStack.popPose();
    }

    private static void put(VertexConsumer vc, Matrix4f mat, Matrix3f nm, float[] d, int o, int overlay, int light) {
        vc.vertex(mat, d[o], d[o + 1], d[o + 2])
                .color(255, 255, 255, 255)
                .uv(d[o + 6], d[o + 7])
                .overlayCoords(overlay)
                .uv2(light)
                .normal(nm, d[o + 3], d[o + 4], d[o + 5])
                .endVertex();
    }
}
