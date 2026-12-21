package com.yourbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yourbound.YourBound;
import com.yourbound.entity.RengokuEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class RengokuRenderer extends MobRenderer<RengokuEntity, RengokuModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(YourBound.MODID, "textures/entity/rengoku_kyojuro.png");

    public RengokuRenderer(EntityRendererProvider.Context context) {
        super(context, new RengokuModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.addLayer(new RengokuKatanaLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(RengokuEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void setupRotations(RengokuEntity entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick) {
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick);
        float spin = entity.getSpinDegrees(partialTick);
        if (spin != 0.0F) {
            poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        }
    }
}
