package com.yourbound.item;

import com.yourbound.YourBound;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = YourBound.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class GutsEvents {
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer sp
                && sp.getPersistentData().contains("YourBoundGuts")) {
            GutsBerserk.tick(sp);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer dead) {
            GutsBerserk.reset(dead);
        }
        if (event.getSource().getEntity() instanceof ServerPlayer killer) {
            GutsBerserk.onKill(killer, event.getEntity());
        }
    }
}
