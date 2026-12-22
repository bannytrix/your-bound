package com.yourbound;

import com.yourbound.entity.GutsEntity;
import com.yourbound.entity.HarutaEntity;
import com.yourbound.entity.MusashiEntity;
import com.yourbound.entity.OkitaEntity;
import com.yourbound.entity.RengokuEntity;
import com.yourbound.net.ModNetwork;
import com.yourbound.registry.ModCreativeTabs;
import com.yourbound.registry.ModEffects;
import com.yourbound.registry.ModEntities;
import com.yourbound.registry.ModItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(YourBound.MODID)
public class YourBound {
    public static final String MODID = "your_bound";

    public YourBound() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(bus);
        ModItems.ITEMS.register(bus);
        ModEffects.EFFECTS.register(bus);
        ModCreativeTabs.TABS.register(bus);
        bus.addListener(this::commonSetup);
        bus.addListener(this::onAttributes);
        bus.addListener(this::onCreativeTab);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::init);
    }

    private void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.MUSASHI.get(), MusashiEntity.createAttributes().build());
        event.put(ModEntities.OKITA.get(), OkitaEntity.createAttributes().build());
        event.put(ModEntities.HARUTA.get(), HarutaEntity.createAttributes().build());
        event.put(ModEntities.RENGOKU.get(), RengokuEntity.createAttributes().build());
        event.put(ModEntities.GUTS.get(), GutsEntity.createAttributes().build());
    }

    private void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.MUSASHI_SPAWN_EGG.get());
            event.accept(ModItems.OKITA_SPAWN_EGG.get());
            event.accept(ModItems.HARUTA_SPAWN_EGG.get());
            event.accept(ModItems.RENGOKU_SPAWN_EGG.get());
            event.accept(ModItems.GUTS_SPAWN_EGG.get());
        }
    }
}
