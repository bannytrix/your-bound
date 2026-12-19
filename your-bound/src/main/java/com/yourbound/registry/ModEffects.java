package com.yourbound.registry;

import com.yourbound.YourBound;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, YourBound.MODID);

    /** Queixo Quebrado: tela cinza/tonta e movimento invertido (o efeito visual e feito no cliente). */
    public static final RegistryObject<MobEffect> JAW_BROKEN = EFFECTS.register("jaw_broken", JawBrokenEffect::new);

    private static class JawBrokenEffect extends MobEffect {
        JawBrokenEffect() {
            super(MobEffectCategory.HARMFUL, 0x7A7A7A);
        }
    }
}
