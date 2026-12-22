package com.yourbound.ritual;

import com.yourbound.YourBound;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.brewing.PlayerBrewedPotionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Gatilhos dos rituais de invocacao. */
@Mod.EventBusSubscriber(modid = YourBound.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class RitualEvents {
    private static final Set<UUID> EATING_GOLDEN = new HashSet<>();

    /** Musashi: espada de pedra destruida no fogo ou na lava. */
    @SubscribeEvent
    public static void onItemGone(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl) || !(event.getEntity() instanceof ItemEntity item)) {
            return;
        }
        if (!item.getItem().is(Items.STONE_SWORD) || item.getRemovalReason() != Entity.RemovalReason.DISCARDED) {
            return;
        }
        boolean burned = item.isInLava() || item.isOnFire()
                || sl.getBlockState(item.blockPosition()).is(BlockTags.FIRE)
                || sl.getBlockState(item.blockPosition()).is(BlockTags.CAMPFIRES);
        if (!burned) {
            return;
        }
        Player p = sl.getNearestPlayer(item, 48.0D);
        if (p instanceof ServerPlayer sp) {
            RitualManager.start(sp, RitualManager.Type.MUSASHI);
        }
    }

    /** Okita (1): comer uma maca dourada. */
    @SubscribeEvent
    public static void onUseStart(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            ItemStack s = event.getItem();
            if (s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE)) {
                EATING_GOLDEN.add(p.getUUID());
            } else {
                EATING_GOLDEN.remove(p.getUUID());
            }
        }
    }

    @SubscribeEvent
    public static void onUseStop(LivingEntityUseItemEvent.Stop event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            EATING_GOLDEN.remove(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void onUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer p && EATING_GOLDEN.remove(p.getUUID())) {
            RitualManager.start(p, RitualManager.Type.OKITA);
        }
    }

    /** Okita (2): retirar uma pocao (qualquer uma) do suporte de pocoes. */
    @SubscribeEvent
    public static void onBrew(PlayerBrewedPotionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            RitualManager.start(p, RitualManager.Type.OKITA);
        }
    }

    /** Rengoku: apagar uma fogueira ACESA despejando um balde de agua nela. */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !event.getItemStack().is(Items.WATER_BUCKET)) {
            return;
        }
        Level level = event.getLevel();
        BlockState st = level.getBlockState(event.getPos());
        if (!st.is(BlockTags.CAMPFIRES)) {
            return;
        }
        if (st.hasProperty(BlockStateProperties.LIT) && st.getValue(BlockStateProperties.LIT)
                && st.hasProperty(BlockStateProperties.WATERLOGGED) && !st.getValue(BlockStateProperties.WATERLOGGED)) {
            RitualManager.start(p, RitualManager.Type.RENGOKU);
        }
    }

    /** Guts: matar um mob "encantado" (em modo amor, depois de ganhar comida) ou domado, de qualquer mod. */
    @SubscribeEvent
    public static void onSacrifice(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) {
            return;
        }
        LivingEntity v = event.getEntity();
        boolean charmed = (v instanceof Animal a && a.isInLove())
                || (v instanceof TamableAnimal t && t.isTame())
                || (v instanceof AbstractHorse h && h.isTamed());
        if (charmed) {
            RitualManager.start(killer, RitualManager.Type.GUTS);
        }
    }

    /** Haruta: sobreviver a uma queda forte com 1,5 coracao ou menos (um "milagre"). */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !event.getSource().is(DamageTypeTags.IS_FALL)) {
            return;
        }
        float after = p.getHealth() - event.getAmount();
        if (event.getAmount() >= 6.0F && after > 0.0F && after <= 3.0F) {
            RitualManager.start(p, RitualManager.Type.HARUTA);
        }
    }
}
