package com.yourbound.registry;

import com.yourbound.YourBound;
import com.yourbound.entity.MusashiEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, YourBound.MODID);

    public static final RegistryObject<EntityType<MusashiEntity>> MUSASHI = ENTITIES.register("musashi",
            () -> EntityType.Builder.of(MusashiEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build("musashi"));
}
