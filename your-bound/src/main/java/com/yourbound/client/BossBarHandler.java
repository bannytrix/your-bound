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

/**
 * Barras de vida proprias dos bosses do Your Bound.
 * Musashi: vermelha. Okita: azul-celeste. Haruta: roxa, com 6 losangos dos milagres restantes. Todas com degrade de preto no topo.
 */
@Mod.EventBusSubscriber(modid = YourBound.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class BossBarHandler {
    private static final String MUSASHI_KEY = "entity.your_bound.musashi";
    private static final String OKITA_KEY = "entity.your_bound.okita_souji";
    private static final String HARUTA_KEY = "entity.your_bound.haruta_shigemo";
    private static final String RENGOKU_KEY = "entity.your_bound.rengoku_kyojuro";
    private static final String GUTS_KEY = "entity.your_bound.guts";

    // cores: {fundo, moldura, topo(preto), meio, base, nome}
    private static final int[] MUSASHI_COLORS = {0xFF120505, 0xFF4A0E0E, 0xFF0B0000, 0xFF8E0D0D, 0xFFE02424, 0xFFEADADA};
    private static final int[] OKITA_COLORS = {0xFF050A12, 0xFF0E2A4A, 0xFF00060B, 0xFF1B5FA8, 0xFF6FC3FF, 0xFFE6F3FF};
    private static final int[] RENGOKU_COLORS = {0xFF120800, 0xFF5A2400, 0xFF0B0300, 0xFFC24A00, 0xFFFFB347, 0xFFFFEBD0};
    private static final int[] GUTS_COLORS = {0xFF080808, 0xFF3A3A3A, 0xFF000000, 0xFF4A1212, 0xFFB81818, 0xFFE8E0E0};
    private static final int[] HARUTA_COLORS = {0xFF0A0510, 0xFF3A1A5A, 0xFF050008, 0xFF6A25B0, 0xFFB86BFF, 0xFFF0E0FF};

    private static int theme(LerpingBossEvent bar) {
        if (bar.getName().getContents() instanceof TranslatableContents tc) {
            if (MUSASHI_KEY.equals(tc.getKey())) {
                return 1;
            }
            if (OKITA_KEY.equals(tc.getKey())) {
                return 2;
            }
            if (HARUTA_KEY.equals(tc.getKey())) {
                return 3;
            }
            if (RENGOKU_KEY.equals(tc.getKey())) {
                return 4;
            }
            if (GUTS_KEY.equals(tc.getKey())) {
                return 5;
            }
        }
        return 0;
    }

    @SubscribeEvent
    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        LerpingBossEvent bar = event.getBossEvent();
        int th = theme(bar);
        if (th == 0) {
            return;
        }
        event.setCanceled(true);
        int[] c = th == 1 ? MUSASHI_COLORS : (th == 2 ? OKITA_COLORS : (th == 3 ? HARUTA_COLORS : (th == 4 ? RENGOKU_COLORS : GUTS_COLORS)));
        float mark = (th == 1 || th == 4 || th == 5) ? 0.5F : (th == 2 ? 0.4F : -1.0F);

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
        g.drawString(mc.font, name, cx - nameW / 2, top - 10, c[5], true);

        // moldura
        g.fill(left - 2, top - 2, left + barW + 2, top + barH + 2, 0xFF050505);
        g.fill(left - 1, top - 1, left + barW + 1, top + barH + 1, c[1]);
        g.fill(left, top, left + barW, top + barH, c[0]);

        // vida: preto no topo -> cor viva embaixo
        int fw = Math.round(barW * progress);
        if (fw > 0) {
            int mid = top + barH / 2 + 1;
            g.fillGradient(left, top, left + fw, mid, c[2], c[3]);
            g.fillGradient(left, mid, left + fw, top + barH, c[3], c[4]);
        }
        // marca da fase de furia
        if (mark > 0.0F) {
            int mx = left + Math.round(barW * mark);
            g.fill(mx, top, mx + 1, top + barH, 0xFF000000);
        }
        // Haruta: 6 losangos = milagres restantes
        if (th == 3 && bar.getName().getContents() instanceof TranslatableContents tc2) {
            Object[] args = tc2.getArgs();
            int miracles = args.length > 0 && args[0] instanceof Integer i ? i : 0;
            int py = top + barH + 5;
            int startX = cx - (6 * 8) / 2;
            for (int n = 0; n < 6; n++) {
                int px = startX + n * 8;
                int col = n < miracles ? 0xFFE8C6FF : 0xFF2A1840;
                g.fill(px + 2, py, px + 4, py + 6, col);
                g.fill(px, py + 2, px + 6, py + 4, col);
            }
        }

        event.setIncrement(th == 3 ? 36 : 28);
    }
}
