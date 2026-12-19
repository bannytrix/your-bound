package com.yourbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yourbound.YourBound;
import com.yourbound.entity.MusashiEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class MusashiRenderer extends MobRenderer<MusashiEntity, MusashiModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(YourBound.MODID, "textures/entity/musashi.png");

    public MusashiRenderer(EntityRendererProvider.Context context) {
        super(context, new MusashiModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.addLayer(new KatanaLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(MusashiEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void setupRotations(MusashiEntity entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick) {
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick);
        float spin = entity.getSpinDegrees(partialTick);
        if (spin != 0.0F) {
            poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        }
    }
}
