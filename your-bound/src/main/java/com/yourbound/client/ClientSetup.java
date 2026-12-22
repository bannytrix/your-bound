package com.yourbound.client;

import com.yourbound.YourBound;
import com.yourbound.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = YourBound.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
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
