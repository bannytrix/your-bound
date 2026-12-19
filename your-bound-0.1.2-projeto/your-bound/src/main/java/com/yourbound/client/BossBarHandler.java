package com.yourbound.client;

import com.yourbound.YourBound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Barra de vida propria do Musashi: vermelha, com degrade de preto no topo (e sombra no topo da tela). */
@Mod.EventBusSubscriber(modid = YourBound.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class BossBarHandler {
    private static final String NAME_KEY = "entity.your_bound.musashi";

    private static boolean isMusashi(LerpingBossEvent bar) {
        return bar.getName().getContents() instanceof TranslatableContents tc && NAME_KEY.equals(tc.getKey());
    }

    @SubscribeEvent
    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        LerpingBossEvent bar = event.getBossEvent();
        if (!isMusashi(bar)) {
            return;
        }
        event.setCanceled(true);

        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = event.getGuiGraphics();
        int screenW = event.getWindow().getGuiScaledWidth();
        int cx = screenW / 2;
        int barW = 220;
        int barH = 9;
        int left = cx - barW / 2;
        int top = event.getY();
        float progress = Mth.clamp(bar.getProgress(), 0.0F, 1.0F);

        // sombra preta degradada no topo da tela
        g.fillGradient(0, 0, screenW, 70, 0xAA000000, 0x00000000);

        // nome
        Component name = bar.getName();
        int nameW = mc.font.width(name);
        g.drawString(mc.font, name, cx - nameW / 2, top - 10, 0xFFEADADA, true);

        // moldura
        g.fill(left - 2, top - 2, left + barW + 2, top + barH + 2, 0xFF050505);
        g.fill(left - 1, top - 1, left + barW + 1, top + barH + 1, 0xFF4A0E0E);
        g.fill(left, top, left + barW, top + barH, 0xFF120505);

        // vida: preto no topo -> vermelho vivo embaixo
        int fw = Math.round(barW * progress);
        if (fw > 0) {
            int mid = top + barH / 2 + 1;
            g.fillGradient(left, top, left + fw, mid, 0xFF0B0000, 0xFF8E0D0D);
            g.fillGradient(left, mid, left + fw, top + barH, 0xFF8E0D0D, 0xFFE02424);
        }
        // marca dos 50% (onde ele entra em furia)
        g.fill(left + barW / 2, top, left + barW / 2 + 1, top + barH, 0xFF000000);

        event.setIncrement(28);
    }
}
