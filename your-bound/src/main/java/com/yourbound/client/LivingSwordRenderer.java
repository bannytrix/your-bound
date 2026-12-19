package com.yourbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yourbound.entity.LivingSwordEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Desenha a katana viva (com a mao do Haruta no cabo) voando, girando ou atordoada. */
public class LivingSwordRenderer extends EntityRenderer<LivingSwordEntity> {
    public LivingSwordRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(LivingSwordEntity entity) {
        return SwordMesh.HARUTA.texture();
    }

    @Override
    public void render(LivingSwordEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        int st = entity.getState();
        if (st == LivingSwordEntity.LAUNCH || st == LivingSwordEntity.RETURN || st == LivingSwordEntity.STUN
                || st == LivingSwordEntity.DASH) {
            poseStack.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTick) * 40.0F));
        }
        int light = (st == LivingSwordEntity.JAW || st == LivingSwordEntity.TELL) ? 15728880 : packedLight;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(SwordMesh.HARUTA.texture()));
        SwordMesh.HARUTA.render(vc, poseStack.last(), OverlayTexture.NO_OVERLAY, light);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }
}
