package com.yourbound.client;

import com.yourbound.YourBound;
import com.yourbound.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Efeito Queixo Quebrado no cliente: tela cinza e tonta, camera balancando e movimento INVERTIDO. */
@Mod.EventBusSubscriber(modid = YourBound.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class JawClientEvents {
    private static boolean shaderOn = false;

    private static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.hasEffect(ModEffects.JAW_BROKEN.get());
    }

    @SubscribeEvent
    public static void onMovement(MovementInputUpdateEvent event) {
        if (!event.getEntity().hasEffect(ModEffects.JAW_BROKEN.get())) {
            return;
        }
        Input in = event.getInput();
        in.forwardImpulse = -in.forwardImpulse;
        in.leftImpulse = -in.leftImpulse;
        boolean up = in.up;
        in.up = in.down;
        in.down = up;
        boolean left = in.left;
        in.left = in.right;
        in.right = left;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        boolean on = active();
        if (on && !shaderOn) {
            mc.gameRenderer.loadEffect(new ResourceLocation("shaders/post/desaturate.json"));
            shaderOn = true;
        } else if (!on && shaderOn) {
            mc.gameRenderer.shutdownEffect();
            shaderOn = false;
        }
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (active() && mc.player != null) {
            float t = mc.player.tickCount + (float) event.getPartialTick();
            event.setRoll((float) Math.sin(t * 0.17D) * 7.0F);
            event.setYaw(event.getYaw() + (float) Math.sin(t * 0.11D) * 2.0F);
            event.setPitch(event.getPitch() + (float) Math.cos(t * 0.13D) * 1.5F);
        }
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || mc.player == null) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        float t = mc.player.tickCount + event.getPartialTick();
        int pulse = (int) (0x28 + 0x18 * Math.sin(t * 0.2D));
        g.fill(0, 0, w, h, (pulse << 24) | 0x808080);
        g.fillGradient(0, 0, w, h / 3, 0xAA000000, 0x00000000);
        g.fillGradient(0, h * 2 / 3, w, h, 0x00000000, 0xAA000000);
    }
}
