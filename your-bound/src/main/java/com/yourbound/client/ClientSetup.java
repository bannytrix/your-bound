package com.yourbound.client;

import com.yourbound.YourBound;
import com.yourbound.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = YourBound.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BerserkArmorLayer.HELM, GutsArmorModels::helm);
        event.registerLayerDefinition(BerserkArmorLayer.CHEST, GutsArmorModels::chest);
        event.registerLayerDefinition(BerserkArmorLayer.LEGS, GutsArmorModels::legs);
        event.registerLayerDefinition(BerserkArmorLayer.BOOTS, GutsArmorModels::boots);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new BerserkArmorLayer(renderer, event.getEntityModels()));
            }
        }
    }


    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(KatanaKeys.POWER);
        event.register(KatanaKeys.SWITCH);
        event.register(KatanaKeys.BERSERK);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.MUSASHI.get(), MusashiRenderer::new);
        event.registerEntityRenderer(ModEntities.OKITA.get(), OkitaRenderer::new);
        event.registerEntityRenderer(ModEntities.HARUTA.get(), HarutaRenderer::new);
        event.registerEntityRenderer(ModEntities.RENGOKU.get(), RengokuRenderer::new);
        event.registerEntityRenderer(ModEntities.GUTS.get(), GutsRenderer::new);
        event.registerEntityRenderer(ModEntities.SWORD.get(), LivingSwordRenderer::new);
    }
}
