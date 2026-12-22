package com.yourbound.registry;

import com.yourbound.YourBound;
import com.yourbound.item.KatanaItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, YourBound.MODID);

    public static final RegistryObject<Item> MUSASHI_SPAWN_EGG = ITEMS.register("musashi_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.MUSASHI, 0x16213E, 0xB01E28, new Item.Properties()));

    public static final RegistryObject<Item> OKITA_SPAWN_EGG = ITEMS.register("okita_souji_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.OKITA, 0x2B6CB0, 0xF4A7C0, new Item.Properties()));

    public static final RegistryObject<Item> HARUTA_SPAWN_EGG = ITEMS.register("haruta_shigemo_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.HARUTA, 0x5B2A86, 0xEFE6FF, new Item.Properties()));

    public static final RegistryObject<Item> RENGOKU_SPAWN_EGG = ITEMS.register("rengoku_kyojuro_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.RENGOKU, 0xE0581A, 0xFFD27A, new Item.Properties()));

    public static final RegistryObject<Item> GUTS_SPAWN_EGG = ITEMS.register("guts_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.GUTS, 0x14110F, 0x9A1212, new Item.Properties()));

    public static final RegistryObject<Item> KATANA_GUTS = ITEMS.register("katana_guts",
            () -> new KatanaItem(KatanaItem.Kind.GUTS, new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> KATANA_MUSASHI = ITEMS.register("katana_musashi",
            () -> new KatanaItem(KatanaItem.Kind.MUSASHI, new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> KATANA_OKITA = ITEMS.register("katana_okita",
            () -> new KatanaItem(KatanaItem.Kind.OKITA, new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> KATANA_HARUTA = ITEMS.register("katana_haruta",
            () -> new KatanaItem(KatanaItem.Kind.HARUTA, new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> KATANA_RENGOKU = ITEMS.register("katana_rengoku",
            () -> new KatanaItem(KatanaItem.Kind.RENGOKU, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
}
