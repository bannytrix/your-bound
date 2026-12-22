package com.yourbound.client;

import com.yourbound.YourBound;
import com.yourbound.entity.GutsEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GutsRenderer extends MobRenderer<GutsEntity, GutsModel> {
    private static final ResourceLocation NORMAL = new ResourceLocation(YourBound.MODID, "textures/entity/guts.png");
    private static final ResourceLocation ARMOR = new ResourceLocation(YourBound.MODID, "textures/entity/guts_armor.png");

    public GutsRenderer(EntityRendererProvider.Context context) {
        super(context, new GutsModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.6F);
        this.addLayer(new GutsKatanaLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(GutsEntity entity) {
        return entity.isArmored() ? ARMOR : NORMAL;
    }
}
