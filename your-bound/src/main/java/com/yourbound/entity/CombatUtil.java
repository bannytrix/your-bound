package com.yourbound.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class CombatUtil {
    private CombatUtil() {}

    /** Causa dano; se a vitima bloqueou com escudo, o escudo gasta DURABILIDADE EM DOBRO. */
    public static boolean hit(LivingEntity victim, DamageSource source, float damage) {
        Player shielded = victim instanceof Player p && p.isBlocking() ? p : null;
        boolean hurt = victim.hurt(source, damage);
        if (shielded != null) {
            ItemStack shield = shielded.getUseItem();
            if (!shield.isEmpty()) {
                shield.hurtAndBreak(1 + (int) damage, shielded, pl -> pl.broadcastBreakEvent(pl.getUsedItemHand()));
            }
        }
        return hurt;
    }
}
