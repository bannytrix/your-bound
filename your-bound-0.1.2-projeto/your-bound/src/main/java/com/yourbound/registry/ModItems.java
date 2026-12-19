package com.yourbound.registry;

import com.yourbound.YourBound;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, YourBound.MODID);

    public static final RegistryObject<Item> MUSASHI_SPAWN_EGG = ITEMS.register("musashi_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.MUSASHI, 0x16213E, 0xB01E28, new Item.Properties()));
}
