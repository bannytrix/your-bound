package com.yourbound.client;

import com.yourbound.item.KatanaItem;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.settings.IKeyConflictContext;

/** As teclas das katanas so valem com uma katana do mod na mao (assim nao brigam com as teclas do jogo). */
public class KatanaKeyContext implements IKeyConflictContext {
    public static final KatanaKeyContext INSTANCE = new KatanaKeyContext();

    @Override
    public boolean isActive() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.screen == null && mc.player.getMainHandItem().getItem() instanceof KatanaItem;
    }

    @Override
    public boolean conflicts(IKeyConflictContext other) {
        return this == other;
    }
}
