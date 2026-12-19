package com.yourbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yourbound.YourBound;
import com.yourbound.entity.OkitaEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class OkitaRenderer extends MobRenderer<OkitaEntity, OkitaModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(YourBound.MODID, "textures/entity/okita_souji.png");

    public OkitaRenderer(EntityRendererProvider.Context context) {
        super(context, new OkitaModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.addLayer(new OkitaKatanaLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(OkitaEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void setupRotations(OkitaEntity entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick) {
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick);
        float lean = entity.getDodgeLean(partialTick);
        if (lean != 0.0F) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(-lean));
        }
    }
}
