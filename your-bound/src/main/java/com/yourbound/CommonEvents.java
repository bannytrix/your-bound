package com.yourbound;

import com.yourbound.entity.HarutaEntity;
import com.yourbound.entity.LivingSwordEntity;
import com.yourbound.registry.ModEffects;
import com.yourbound.item.GutsBerserk;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = YourBound.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CommonEvents {
    /** Enquanto estiver com Queixo Quebrado, os golpes do Haruta e da espada dele nunca matam (deixam 1 de vida). */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof ServerPlayer sp && GutsBerserk.isActive(sp)) {
            event.setAmount(event.getAmount() * GutsBerserk.reduction(event.getSource()));
        }
        if (!victim.hasEffect(ModEffects.JAW_BROKEN.get())) {
            return;
        }
        if (event.getSource().is(DamageTypeTags.IS_FALL)) {
            event.setCanceled(true);   // o quebra-queixo lanca para o alto, mas a queda nao machuca
            return;
        }
        if (event.getSource().getEntity() instanceof HarutaEntity
                || event.getSource().getDirectEntity() instanceof LivingSwordEntity) {
            float max = Math.max(0.0F, victim.getHealth() - 1.0F);
            if (event.getAmount() > max) {
                event.setAmount(max);
            }
        }
    }
}
