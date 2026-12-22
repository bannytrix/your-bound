package com.yourbound.registry;

import com.yourbound.YourBound;
import com.yourbound.entity.GutsEntity;
import com.yourbound.entity.HarutaEntity;
import com.yourbound.entity.LivingSwordEntity;
import com.yourbound.entity.MusashiEntity;
import com.yourbound.entity.OkitaEntity;
import com.yourbound.entity.RengokuEntity;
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

    public static final RegistryObject<EntityType<OkitaEntity>> OKITA = ENTITIES.register("okita_souji",
            () -> EntityType.Builder.of(OkitaEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build("okita_souji"));

    public static final RegistryObject<EntityType<HarutaEntity>> HARUTA = ENTITIES.register("haruta_shigemo",
            () -> EntityType.Builder.of(HarutaEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build("haruta_shigemo"));

    public static final RegistryObject<EntityType<RengokuEntity>> RENGOKU = ENTITIES.register("rengoku_kyojuro",
            () -> EntityType.Builder.of(RengokuEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build("rengoku_kyojuro"));

    public static final RegistryObject<EntityType<GutsEntity>> GUTS = ENTITIES.register("guts",
            () -> EntityType.Builder.of(GutsEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.0F)
                    .clientTrackingRange(10)
                    .build("guts"));

    public static final RegistryObject<EntityType<LivingSwordEntity>> SWORD = ENTITIES.register("living_sword",
            () -> EntityType.Builder.<LivingSwordEntity>of(LivingSwordEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .fireImmune()
                    .build("living_sword"));
}
