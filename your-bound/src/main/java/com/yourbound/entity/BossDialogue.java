package com.yourbound.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public final class BossDialogue {
    private BossDialogue() {}

    /** Manda uma fala do chefe no chat para os jogadores proximos: "<Nome> fala". */
    public static void say(LivingEntity speaker, String langKey) {
        if (!(speaker.level() instanceof ServerLevel sl)) {
            return;
        }
        Component msg = Component.translatable("chat.type.text", speaker.getDisplayName(), Component.translatable(langKey));
        for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(speaker) < 64.0D * 64.0D) {
                p.sendSystemMessage(msg);
            }
        }
    }
}
