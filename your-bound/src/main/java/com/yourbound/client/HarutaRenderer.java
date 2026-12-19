package com.yourbound.client;

import com.yourbound.YourBound;
import com.yourbound.entity.HarutaEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class HarutaRenderer extends MobRenderer<HarutaEntity, HarutaModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(YourBound.MODID, "textures/entity/haruta_shigemo.png");

    public HarutaRenderer(EntityRendererProvider.Context context) {
        super(context, new HarutaModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
        this.addLayer(new HarutaKatanaLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(HarutaEntity entity) {
        return TEXTURE;
    }
}
