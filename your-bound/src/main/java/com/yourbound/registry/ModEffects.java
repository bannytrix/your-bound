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

    /** Efeito "Berserk": so existe para o cliente desenhar a armadura do Guts (o poder em si e feito em GutsBerserk). */
    public static final RegistryObject<MobEffect> BERSERK = EFFECTS.register("berserk", BerserkEffect::new);

    private static class BerserkEffect extends MobEffect {
        BerserkEffect() {
            super(MobEffectCategory.BENEFICIAL, 0x8A0A0A);
        }
    }

    private static class JawBrokenEffect extends MobEffect {
        JawBrokenEffect() {
            super(MobEffectCategory.HARMFUL, 0x7A7A7A);
        }
    }
}
