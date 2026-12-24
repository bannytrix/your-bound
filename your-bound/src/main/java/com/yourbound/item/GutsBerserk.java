package com.yourbound.item;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import com.yourbound.registry.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * Berserk da katana do Guts: matar 10 mobs com ela libera a tecla V. Dura 30 s e da armadura propria
 * (equivalente a diamante) + protecao II contra todos os tipos de dano.
 */
public final class GutsBerserk {
    public static final int KILLS_NEEDED = 10;
    public static final int DURATION = 600;

    private static final String KEY = "YourBoundGuts";
    private static final UUID ARMOR_ID = UUID.fromString("7e1f2a90-5c33-4b0a-8d2e-1a9b6c4d7e51");
    private static final UUID TOUGH_ID = UUID.fromString("7e1f2a90-5c33-4b0a-8d2e-1a9b6c4d7e52");
    private static final UUID DMG_ID = UUID.fromString("7e1f2a90-5c33-4b0a-8d2e-1a9b6c4d7e53");
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.8F, 0.05F, 0.05F), 1.6F);

    private GutsBerserk() {}

    private static CompoundTag data(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(KEY)) {
            root.put(KEY, new CompoundTag());
        }
        return root.getCompound(KEY);
    }

    private static boolean holdingGuts(ServerPlayer p) {
        return p.getMainHandItem().getItem() instanceof KatanaItem k && k.kind == KatanaItem.Kind.GUTS;
    }

    public static boolean isActive(ServerPlayer p) {
        return p.getPersistentData().contains(KEY) && data(p).getInt("ticks") > 0;
    }

    /** Contagem de abates com a katana do Guts. */
    public static void onKill(ServerPlayer p, LivingEntity victim) {
        if (!(victim instanceof Mob) || !holdingGuts(p) || isActive(p)) {
            return;
        }
        CompoundTag d = data(p);
        if (d.getBoolean("ready")) {
            return;
        }
        int kills = d.getInt("kills") + 1;
        d.putInt("kills", kills);
        if (kills >= KILLS_NEEDED) {
            d.putBoolean("ready", true);
            p.displayClientMessage(Component.translatable("power.your_bound.berserk_ready"), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.6F, 1.4F);
        } else {
            p.displayClientMessage(Component.translatable("power.your_bound.berserk_kills", kills, KILLS_NEEDED), true);
        }
    }

    public static void activate(ServerPlayer p) {
        if (!holdingGuts(p)) {
            return;
        }
        CompoundTag d = data(p);
        if (isActive(p)) {
            return;
        }
        if (!d.getBoolean("ready")) {
            p.displayClientMessage(Component.translatable("power.your_bound.berserk_locked",
                    d.getInt("kills"), KILLS_NEEDED), true);
            return;
        }
        d.putInt("ticks", DURATION);
        d.putBoolean("ready", false);
        d.putInt("kills", 0);
        apply(p);
        p.addEffect(new MobEffectInstance(ModEffects.BERSERK.get(), DURATION, 0, false, false, true));
        p.displayClientMessage(Component.translatable("power.your_bound.berserk_on"), true);
        ServerLevel level = p.serverLevel();
        level.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.4F, 0.6F);
        level.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE, SoundSource.PLAYERS, 1.4F, 0.6F);
        level.sendParticles(RED, p.getX(), p.getY() + 1.0D, p.getZ(), 60, 0.8D, 1.0D, 0.8D, 0.0D);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 1.0D, p.getZ(), 40, 0.6D, 1.0D, 0.6D, 0.1D);
    }

    public static void tick(ServerPlayer p) {
        CompoundTag d = data(p);
        int t = d.getInt("ticks");
        if (t <= 0) {
            return;
        }
        d.putInt("ticks", t - 1);
        AttributeInstance armor = p.getAttribute(Attributes.ARMOR);
        if (armor != null && armor.getModifier(ARMOR_ID) == null) {
            apply(p);
        }
        if (!p.hasEffect(ModEffects.BERSERK.get())) {
            p.addEffect(new MobEffectInstance(ModEffects.BERSERK.get(), t, 0, false, false, true));
        }
        if (p.tickCount % 2 == 0) {
            ServerLevel level = p.serverLevel();
            level.sendParticles(RED, p.getX(), p.getY() + 1.0D, p.getZ(), 4, 0.4D, 0.9D, 0.4D, 0.0D);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 0.2D, p.getZ(), 1, 0.3D, 0.1D, 0.3D, 0.02D);
        }
        if (t - 1 <= 0) {
            remove(p);
            p.displayClientMessage(Component.translatable("power.your_bound.berserk_off"), true);
        }
    }

    public static void reset(ServerPlayer p) {
        if (p.getPersistentData().contains(KEY)) {
            CompoundTag d = data(p);
            d.putInt("ticks", 0);
            d.putInt("kills", 0);
            d.putBoolean("ready", false);
        }
        remove(p);
    }

    private static void mod(ServerPlayer p, Attribute attr, UUID id, String name, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst != null) {
            inst.removeModifier(id);
            inst.addTransientModifier(new AttributeModifier(id, name, amount, op));
        }
    }

    private static void apply(ServerPlayer p) {
        mod(p, Attributes.ARMOR, ARMOR_ID, "Berserk armor", 20.0D, AttributeModifier.Operation.ADDITION);          // como 4 pecas de diamante
        mod(p, Attributes.ARMOR_TOUGHNESS, TOUGH_ID, "Berserk toughness", 8.0D, AttributeModifier.Operation.ADDITION);
        mod(p, Attributes.ATTACK_DAMAGE, DMG_ID, "Berserk fury", 0.3D, AttributeModifier.Operation.MULTIPLY_BASE);
    }

    private static void remove(ServerPlayer p) {
        p.removeEffect(ModEffects.BERSERK.get());
        for (UUID id : new UUID[]{ARMOR_ID, TOUGH_ID, DMG_ID}) {
            for (Attribute a : new Attribute[]{Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS, Attributes.ATTACK_DAMAGE}) {
                AttributeInstance inst = p.getAttribute(a);
                if (inst != null) {
                    inst.removeModifier(id);
                }
            }
        }
    }

    /**
     * Protecao II em todos os tipos de dano: Protecao II (2 EPF) + Fogo II/Explosao II/Projetil II (+4 EPF
     * nos respectivos tipos). Cada ponto de EPF reduz 4% do dano (max. 80%).
     */
    public static float reduction(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return 1.0F;
        }
        int epf = 2;
        if (source.is(DamageTypeTags.IS_FIRE)) {
            epf += 4;
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            epf += 4;
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            epf += 4;
        }
        return 1.0F - Math.min(20, epf) * 0.04F;
    }
}
