package com.yourbound.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class KatanaKeys {
    public static final String CATEGORY = "key.categories.your_bound";

    /** Soltar o poder selecionado da katana (padrao: botao direito do mouse). */
    public static final KeyMapping POWER = new KeyMapping("key.your_bound.power", KatanaKeyContext.INSTANCE,
            InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT, CATEGORY);

    /** Trocar entre o poder 1 e o poder 2 (padrao: R). */
    public static final KeyMapping SWITCH = new KeyMapping("key.your_bound.switch", KatanaKeyContext.INSTANCE,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);

    /** Ativar o Berserk da katana do Guts (aparece depois de matar 10 mobs com ela). */
    public static final KeyMapping BERSERK = new KeyMapping("key.your_bound.berserk", KatanaKeyContext.INSTANCE,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);

    private KatanaKeys() {}
}
