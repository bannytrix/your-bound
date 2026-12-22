package com.yourbound.client;

import com.yourbound.YourBound;
import com.yourbound.item.KatanaItem;
import com.yourbound.item.KatanaPowers;
import com.yourbound.net.ActionPacket;
import com.yourbound.net.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ShieldItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = YourBound.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class KatanaClientEvents {
    private static boolean powerWasDown = false;
    private static boolean switchWasDown = false;
    private static boolean berserkWasDown = false;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        while (KatanaKeys.POWER.consumeClick()) {
            // so drena os cliques; usamos a deteccao abaixo
        }
        while (KatanaKeys.SWITCH.consumeClick()) {
            // idem
        }
        while (KatanaKeys.BERSERK.consumeClick()) {
            // idem
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            powerWasDown = false;
            switchWasDown = false;
            berserkWasDown = false;
            return;
        }
        boolean holding = mc.player.getMainHandItem().getItem() instanceof KatanaItem;
        boolean powerDown = KatanaKeys.POWER.isDown();
        boolean switchDown = KatanaKeys.SWITCH.isDown();
        // com escudo levantado (botao direito) o poder nao e solto: troque a tecla do poder se quiser os dois
        if (holding && powerDown && !powerWasDown && !mc.player.isUsingItem()) {
            ModNetwork.CHANNEL.sendToServer(new ActionPacket(KatanaPowers.ACTION_USE));
        }
        if (holding && switchDown && !switchWasDown) {
            ModNetwork.CHANNEL.sendToServer(new ActionPacket(KatanaPowers.ACTION_SWITCH));
        }
        boolean berserkDown = KatanaKeys.BERSERK.isDown();
        if (holding && berserkDown && !berserkWasDown) {
            ModNetwork.CHANNEL.sendToServer(new ActionPacket(KatanaPowers.ACTION_BERSERK));
        }
        berserkWasDown = berserkDown;
        powerWasDown = powerDown;
        switchWasDown = switchDown;
    }

    /** Com a katana na mao e o poder no botao direito, o clique nao deve tambem abrir portas, baus etc. */
    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.isUseItem() && mc.player != null
                && mc.player.getMainHandItem().getItem() instanceof KatanaItem
                && !(mc.player.getOffhandItem().getItem() instanceof ShieldItem)
                && KatanaKeys.POWER.matchesMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT)) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }
}
