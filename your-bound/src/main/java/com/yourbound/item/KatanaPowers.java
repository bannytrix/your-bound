package com.yourbound.item;

import com.yourbound.TaskScheduler;
import com.yourbound.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Os 2 poderes de cada katana (executados no servidor). */
public final class KatanaPowers {
    public static final int ACTION_USE = 0;
    public static final int ACTION_SWITCH = 1;
    public static final int ACTION_BERSERK = 2;

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(0.92F, 0.96F, 1.0F), 1.5F);
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.6F, 0.85F, 1.0F), 1.4F);
    private static final DustParticleOptions PURPLE = new DustParticleOptions(new Vector3f(0.72F, 0.35F, 1.0F), 1.4F);
    private static final DustParticleOptions ORANGE = new DustParticleOptions(new Vector3f(1.0F, 0.5F, 0.1F), 1.5F);

    private KatanaPowers() {}

    public static void handle(ServerPlayer p, int action) {
        ItemStack stack = p.getMainHandItem();
        if (!(stack.getItem() instanceof KatanaItem k)) {
            return;
        }
        if (action == ACTION_BERSERK) {
            GutsBerserk.activate(p);
        } else if (action == ACTION_SWITCH) {
            int np = 1 - KatanaItem.getPower(stack);
            KatanaItem.setPower(stack, np);
            String suffix = (k.kind == KatanaItem.Kind.GUTS && GutsBerserk.isActive(p)) ? ".berserk" : "";
            p.displayClientMessage(Component.translatable("power.your_bound.selected",
                    Component.translatable("power.your_bound." + k.id() + "." + (np + 1) + suffix)), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 0.8F, 1.6F);
        } else if (action == ACTION_USE) {
            use(p, stack, k, KatanaItem.getPower(stack));
        }
    }

    private static void use(ServerPlayer p, ItemStack stack, KatanaItem k, int power) {
        if (p.getCooldowns().isOnCooldown(stack.getItem())) {
            p.displayClientMessage(Component.translatable("power.your_bound.cooldown"), true);
            return;
        }
        int cd = switch (k.kind) {
            case MUSASHI -> power == 0 ? musashiWave(p) : musashiIai(p);
            case OKITA -> power == 0 ? okitaThrusts(p) : okitaShukuchi(p);
            case HARUTA -> power == 0 ? harutaThrow(p) : harutaJaw(p);
            case RENGOKU -> power == 0 ? rengokuDash(p) : rengokuTiger(p);
            case GUTS -> power == 0 ? gutsSmash(p) : gutsSweep(p);
        };
        if (cd <= 0) {
            return;
        }
        p.getCooldowns().addCooldown(stack.getItem(), cd);
        stack.hurtAndBreak(2, p, pl -> pl.broadcastBreakEvent(InteractionHand.MAIN_HAND));
    }

    // ------------------------------------------------------------------ MUSASHI

    /** Poder 1: Onda de Corte - meia-lua vertical que avanca 18 blocos. */
    private static int musashiWave(ServerPlayer p) {
        sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.7F);
        wave(p, fwd(p), 90.0D, 18, 1.0D, 17.0F, 1.7D, 0.5D, 1.3D, 0, WHITE);
        return 80;
    }

    /** Poder 2: Iaijutsu - avanco relampago com corte. */
    private static int musashiIai(ServerPlayer p) {
        Vec3 dir = fwd(p);
        sound(p, SoundEvents.PLAYER_ATTACK_STRONG, 1.5F, 0.6F);
        dash(p, dir, 1.9D, 6, 20.0F, 0, WHITE);
        finishSlash(p, dir, 6, 20.0F, 0, WHITE);
        return 140;
    }

    // ------------------------------------------------------------------ OKITA

    /** Poder 1: Sandan-zuki - tres estocadas quase simultaneas. */
    private static int okitaThrusts(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        for (int d : new int[]{1, 5, 9}) {
            TaskScheduler.later(level, d, () -> {
                if (!p.isAlive()) {
                    return;
                }
                Vec3 dir = fwd(p);
                p.setDeltaMovement(dir.x * 0.9D, p.getDeltaMovement().y, dir.z * 0.9D);
                p.hurtMarked = true;
                line(level, p.position().add(0.0D, 1.2D, 0.0D), dir, 4.6D, BLUE);
                level.sendParticles(ParticleTypes.CRIT, p.getX() + dir.x * 3.0D, p.getY() + 1.2D, p.getZ() + dir.z * 3.0D,
                        6, 0.2D, 0.2D, 0.2D, 0.2D);
                sound(p, SoundEvents.PLAYER_ATTACK_STRONG, 1.2F, 1.5F);
                coneHit(p, dir, 4.6D, 0.8D, 7.0F, 0.15D, 0, false, BLUE, true);
            });
        }
        return 60;
    }

    /** Poder 2: Shukuchi - some e reaparece atras do alvo (ou da um salto curto) com um corte. */
    private static int okitaShukuchi(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 eye = p.getEyePosition();
        LivingEntity best = null;
        double bestD = 1.0E9D;
        AABB box = p.getBoundingBox().expandTowards(look.scale(12.0D)).inflate(2.0D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> valid(p, x))) {
            Vec3 to = e.getEyePosition().subtract(eye);
            double d = to.length();
            if (d > 12.0D || d < 0.1D || to.normalize().dot(look) < 0.93D) {
                continue;
            }
            if (d < bestD) {
                best = e;
                bestD = d;
            }
        }
        Vec3 from = p.position();
        if (best != null) {
            Vec3 d = new Vec3(best.getX() - p.getX(), 0.0D, best.getZ() - p.getZ());
            d = d.lengthSqr() < 1.0E-4D ? fwd(p) : d.normalize();
            Vec3[] tries = {best.position().add(d.scale(1.7D)), best.position().add(d.scale(1.7D)).add(0.0D, 1.0D, 0.0D),
                    best.position().subtract(d.scale(1.7D))};
            for (Vec3 dest : tries) {
                if (level.noCollision(p, p.getBoundingBox().move(dest.x - p.getX(), dest.y - p.getY(), dest.z - p.getZ()))) {
                    Vec3 face = best.position().subtract(dest);
                    float yaw = (float) (Mth.atan2(face.z, face.x) * (180.0D / Math.PI)) - 90.0F;
                    p.teleportTo(level, dest.x, dest.y, dest.z, yaw, p.getXRot());
                    afterimage(level, from, dest);
                    best.hurt(p.damageSources().playerAttack(p), 14.0F);
                    level.sendParticles(ParticleTypes.CRIT, best.getX(), best.getY() + best.getBbHeight() * 0.6D, best.getZ(),
                            16, 0.4D, 0.4D, 0.4D, 0.4D);
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK, best.getX(), best.getY() + 1.0D, best.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    sound(p, SoundEvents.ENDERMAN_TELEPORT, 1.2F, 1.7F);
                    return 100;
                }
            }
            p.displayClientMessage(Component.translatable("power.your_bound.blocked"), true);
            return 20;
        }
        Vec3 dir = fwd(p);
        for (double dist = 9.0D; dist >= 2.0D; dist -= 1.0D) {
            Vec3 dest = from.add(dir.scale(dist));
            if (level.noCollision(p, p.getBoundingBox().move(dest.x - p.getX(), 0.0D, dest.z - p.getZ()))) {
                p.teleportTo(dest.x, from.y, dest.z);
                afterimage(level, from, dest);
                sound(p, SoundEvents.ENDERMAN_TELEPORT, 1.2F, 1.7F);
                return 60;
            }
        }
        p.displayClientMessage(Component.translatable("power.your_bound.blocked"), true);
        return 20;
    }

    // ------------------------------------------------------------------ HARUTA

    /** Poder 1: Arremesso da Espada - a lamina voa para frente e volta, ferindo na ida e na volta. */
    private static int harutaThrow(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 dir = p.getLookAngle().normalize();
        Vec3 start = p.getEyePosition().add(dir.scale(0.8D));
        BlockHitResult r = level.clip(new ClipContext(start, start.add(dir.scale(16.0D)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, p));
        double maxDist = r.getType() == HitResult.Type.MISS ? 16.0D : Math.max(2.0D, r.getLocation().distanceTo(start) - 0.4D);
        Vec3 far = start.add(dir.scale(maxDist));
        Set<UUID> hitOut = new HashSet<>();
        Set<UUID> hitBack = new HashSet<>();
        sound(p, SoundEvents.TRIDENT_THROW, 1.6F, 0.8F);
        for (int i = 1; i <= 10; i++) {
            final int step = i;
            TaskScheduler.later(level, i, () -> bladeStep(p, level, start.add(far.subtract(start).scale(step / 10.0D)), hitOut, 10.0F));
        }
        for (int j = 1; j <= 10; j++) {
            final int step = j;
            TaskScheduler.later(level, 10 + j, () -> {
                if (p.isAlive()) {
                    Vec3 pos = far.add(p.getEyePosition().subtract(far).scale(step / 10.0D));
                    bladeStep(p, level, pos, hitBack, 8.0F);
                }
            });
        }
        TaskScheduler.later(level, 21, () -> sound(p, SoundEvents.TRIDENT_RETURN, 1.4F, 1.0F));
        return 120;
    }

    private static void bladeStep(ServerPlayer p, ServerLevel level, Vec3 pos, Set<UUID> hit, float dmg) {
        level.sendParticles(PURPLE, pos.x, pos.y, pos.z, 6, 0.25D, 0.25D, 0.25D, 0.0D);
        level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 2, 0.15D, 0.15D, 0.15D, 0.01D);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, pos.x, pos.y, pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        AABB box = new AABB(pos, pos).inflate(1.6D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> valid(p, x))) {
            if (hit.add(e.getUUID())) {
                if (e.hurt(p.damageSources().playerAttack(p), dmg)) {
                    level.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * 0.6D, e.getZ(), 14, 0.4D, 0.4D, 0.4D, 0.4D);
                }
            }
        }
    }

    /** Poder 2: Quebra-Queixo - uppercut brutal: lanca para o alto e aplica Queixo Quebrado (recarga longa). */
    private static int harutaJaw(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 dir = fwd(p);
        LivingEntity best = null;
        double bestD = 1.0E9D;
        AABB box = p.getBoundingBox().inflate(4.6D, 1.5D, 4.6D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> valid(p, x))) {
            double dx = e.getX() - p.getX();
            double dz = e.getZ() - p.getZ();
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len > 4.6D || (len > 1.0E-4D && (dx * dir.x + dz * dir.z) / len < 0.7D)) {
                continue;
            }
            if (len < bestD) {
                best = e;
                bestD = len;
            }
        }
        if (best == null) {
            p.displayClientMessage(Component.translatable("power.your_bound.no_target"), true);
            return 20;
        }
        float dmg = 26.0F;
        if (best instanceof Player) {
            dmg = Math.min(dmg, Math.max(0.0F, best.getHealth() - 1.0F));
        }
        if (dmg > 0.0F) {
            best.hurt(p.damageSources().playerAttack(p), dmg);
        }
        best.setDeltaMovement(best.getDeltaMovement().add(0.0D, 1.1D, 0.0D));
        best.hurtMarked = true;
        best.fallDistance = 0.0F;
        best.addEffect(new MobEffectInstance(ModEffects.JAW_BROKEN.get(), 120, 0));
        best.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
        best.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
        level.sendParticles(ParticleTypes.EXPLOSION, best.getX(), best.getY() + 1.0D, best.getZ(), 2, 0.4D, 0.4D, 0.4D, 0.0D);
        level.sendParticles(ParticleTypes.CRIT, best.getX(), best.getY() + 1.6D, best.getZ(), 40, 0.6D, 0.8D, 0.6D, 0.5D);
        level.sendParticles(PURPLE, best.getX(), best.getY() + 1.2D, best.getZ(), 40, 0.7D, 1.0D, 0.7D, 0.0D);
        sound(p, SoundEvents.WARDEN_ATTACK_IMPACT, 1.8F, 1.0F);
        return 860;
    }

    // ------------------------------------------------------------------ RENGOKU

    /** Poder 1: 1a Forma, Fogo Desconhecido - avanco em linha reta e um corte horizontal em chamas. */
    private static int rengokuDash(ServerPlayer p) {
        Vec3 dir = fwd(p);
        sound(p, SoundEvents.BLAZE_SHOOT, 1.6F, 0.8F);
        dash(p, dir, 1.8D, 6, 18.0F, 5, ParticleTypes.FLAME);
        finishSlash(p, dir, 6, 18.0F, 5, ORANGE);
        return 70;
    }

    /** Poder 2: 5a Forma, Tigre de Chamas - investida com varios cortes e um cone de fogo. */
    private static int rengokuTiger(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        for (int d : new int[]{1, 5, 9}) {
            TaskScheduler.later(level, d, () -> {
                if (!p.isAlive()) {
                    return;
                }
                Vec3 dir = fwd(p);
                p.setDeltaMovement(dir.x * 0.55D, p.getDeltaMovement().y, dir.z * 0.55D);
                p.hurtMarked = true;
                for (int i = 0; i < 16; i++) {
                    double dist = 1.0D + level.random.nextDouble() * 4.0D;
                    double sp = dist * 0.22D;
                    Vec3 pt = p.position().add(dir.scale(dist)).add((level.random.nextDouble() - 0.5D) * sp * 2.0D,
                            1.0D + (level.random.nextDouble() - 0.4D) * sp * 2.0D, (level.random.nextDouble() - 0.5D) * sp * 2.0D);
                    level.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 1, 0.0D, 0.0D, 0.0D, 0.02D);
                    if (i % 3 == 0) {
                        level.sendParticles(ORANGE, pt.x, pt.y, pt.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    }
                }
                arc(level, p.position().add(0.0D, 1.0D, 0.0D).add(dir.scale(0.4D)), dir, (d == 5) ? -35.0D : 35.0D, 2.8D, 150.0D, 14, ORANGE);
                sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F, 0.7F);
                coneHit(p, dir, 5.0D, 0.3D, 8.0F, 0.2D, 5, false, ORANGE, true);
            });
        }
        return 160;
    }

    // ------------------------------------------------------------------ GUTS

    /** Poder 1: Golpe do Mata-Dragao (Berserk: Golpe Berserker, bem maior). */
    private static int gutsSmash(ServerPlayer p) {
        boolean b = GutsBerserk.isActive(p);
        ServerLevel level = p.serverLevel();
        sound(p, SoundEvents.ARMOR_EQUIP_IRON, 1.4F, 0.5F);
        TaskScheduler.later(level, 6, () -> {
            if (!p.isAlive()) {
                return;
            }
            Vec3 d = fwd(p);
            Vec3 impact = p.position().add(d.scale(b ? 4.0D : 3.2D));
            double r = b ? 7.0D : 4.5D;
            groundHit(p, impact, r, b ? 36.0F : 24.0F, 1.8D);
            arc(level, p.position().add(0.0D, 1.1D, 0.0D), d, 90.0D, 3.0D, 150.0D, 14, b ? ORANGE : WHITE);
            level.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y + 0.5D, impact.z, b ? 4 : 2, r * 0.3D, 0.3D, r * 0.3D, 0.0D);
            sound(p, SoundEvents.GENERIC_EXPLODE, 1.6F, 0.7F);
            if (b) {
                for (int ring = 1; ring <= 3; ring++) {
                    final int rr = ring;
                    TaskScheduler.later(level, rr * 2, () -> {
                        for (int i = 0; i < 28; i++) {
                            double ang = Math.PI * 2.0D * i / 28.0D;
                            level.sendParticles(ORANGE, impact.x + Math.cos(ang) * rr * 2.4D, impact.y + 0.2D,
                                    impact.z + Math.sin(ang) * rr * 2.4D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                        }
                    });
                }
            }
        });
        return b ? 70 : 100;
    }

    /** Poder 2: Varredura Titanica (Berserk: Ciclone Berserker, 4 giros). */
    private static int gutsSweep(ServerPlayer p) {
        boolean b = GutsBerserk.isActive(p);
        ServerLevel level = p.serverLevel();
        sound(p, SoundEvents.ARMOR_EQUIP_IRON, 1.4F, 0.5F);
        if (!b) {
            TaskScheduler.later(level, 6, () -> {
                if (!p.isAlive()) {
                    return;
                }
                Vec3 d = fwd(p);
                arc(level, p.position().add(0.0D, 1.0D, 0.0D), d, 0.0D, 4.8D, 180.0D, 26, WHITE);
                arc(level, p.position().add(0.0D, 1.6D, 0.0D), d, 0.0D, 3.2D, 180.0D, 18, WHITE);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX() + d.x * 3.0D, p.getY() + 1.2D, p.getZ() + d.z * 3.0D, 3, 1.0D, 0.2D, 1.0D, 0.0D);
                sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.8F, 0.5F);
                coneHit(p, d, 6.0D, 0.0D, 20.0F, 1.6D, 0, false, WHITE);
            });
            return 120;
        }
        for (int d : new int[]{2, 6, 10, 14}) {
            TaskScheduler.later(level, d, () -> {
                if (!p.isAlive()) {
                    return;
                }
                Vec3 f = fwd(p);
                arc(level, p.position().add(0.0D, 1.0D, 0.0D), f, 0.0D, 6.0D, 330.0D, 40, ORANGE);
                arc(level, p.position().add(0.0D, 1.7D, 0.0D), f, 0.0D, 4.2D, 330.0D, 30, WHITE);
                sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.8F, 0.6F);
                coneHit(p, f, 6.5D, -2.0D, 14.0F, 0.3D, 0, false, ORANGE, true);
            });
        }
        return 80;
    }

    /** Golpe em area no chao (detritos, dano e lancamento). */
    private static void groundHit(ServerPlayer p, Vec3 center, double radius, float dmg, double knock) {
        ServerLevel level = p.serverLevel();
        net.minecraft.world.level.block.state.BlockState bs = level.getBlockState(BlockPos.containing(center).below());
        if (bs.isAir()) {
            bs = net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
        }
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, bs), center.x, center.y + 0.4D, center.z,
                (int) (radius * 14), radius * 0.5D, 0.3D, radius * 0.5D, 0.3D);
        AABB box = new AABB(center.x - radius, center.y - 2.0D, center.z - radius, center.x + radius, center.y + 3.0D, center.z + radius);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> valid(p, x))) {
            double dx = e.getX() - center.x;
            double dz = e.getZ() - center.z;
            if (Math.sqrt(dx * dx + dz * dz) - e.getBbWidth() * 0.5D > radius) {
                continue;
            }
            if (e.hurt(p.damageSources().playerAttack(p), dmg)) {
                double ex = e.getX() - p.getX();
                double ez = e.getZ() - p.getZ();
                double len = Math.max(Math.sqrt(ex * ex + ez * ez), 0.001D);
                e.knockback(knock, -ex / len, -ez / len);
                e.setDeltaMovement(e.getDeltaMovement().add(0.0D, 0.55D, 0.0D));
                e.hurtMarked = true;
                level.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * 0.6D, e.getZ(), 14, 0.4D, 0.4D, 0.4D, 0.4D);
            }
        }
    }

    // ------------------------------------------------------------------ ferramentas

    private static Vec3 fwd(ServerPlayer p) {
        Vec3 l = p.getLookAngle();
        Vec3 h = new Vec3(l.x, 0.0D, l.z);
        return h.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : h.normalize();
    }

    private static boolean valid(ServerPlayer p, LivingEntity e) {
        return e != p && e.isAlive() && !(e instanceof ArmorStand) && !e.isAlliedTo(p);
    }

    private static void sound(ServerPlayer p, net.minecraft.sounds.SoundEvent s, float vol, float pitch) {
        p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, vol, pitch);
    }

    private static void afterimage(ServerLevel level, Vec3 from, Vec3 to) {
        level.sendParticles(ParticleTypes.POOF, from.x, from.y + 1.0D, from.z, 12, 0.3D, 0.6D, 0.3D, 0.05D);
        level.sendParticles(BLUE, from.x, from.y + 1.0D, from.z, 12, 0.4D, 0.7D, 0.4D, 0.0D);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, to.x, to.y + 1.0D, to.z, 24, 0.8D, 0.8D, 0.8D, 0.05D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y + 1.0D, to.z, 12, 0.5D, 0.7D, 0.5D, 0.3D);
    }

    private static void line(ServerLevel level, Vec3 from, Vec3 dir, double length, ParticleOptions o) {
        for (double s = 0.8D; s <= length; s += 0.4D) {
            Vec3 pt = from.add(dir.scale(s));
            level.sendParticles(o, pt.x, pt.y, pt.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void arc(ServerLevel level, Vec3 center, Vec3 forward, double thetaDeg, double radius, double spanDeg,
                            int pts, ParticleOptions o) {
        Vec3 side = forward.cross(UP).normalize();
        double th = Math.toRadians(thetaDeg);
        Vec3 a = side.scale(Math.cos(th)).add(0.0D, Math.sin(th), 0.0D);
        for (int i = 0; i < pts; i++) {
            double ang = Math.toRadians(-spanDeg / 2.0D + spanDeg * i / (pts - 1.0D));
            Vec3 pos = center.add(forward.scale(Math.cos(ang) * radius)).add(a.scale(Math.sin(ang) * radius));
            level.sendParticles(o, pos.x, pos.y, pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    /** Golpe em cone na frente do jogador. */
    private static int coneHit(ServerPlayer p, Vec3 dir, double reach, double minDot, float dmg, double knock,
                               int fireSecs, boolean launch, ParticleOptions fx) {
        return coneHit(p, dir, reach, minDot, dmg, knock, fireSecs, launch, fx, false);
    }

    /** resetIFrames = true: zera a invulnerabilidade do alvo para que TODOS os golpes de um combo causem dano. */
    private static int coneHit(ServerPlayer p, Vec3 dir, double reach, double minDot, float dmg, double knock,
                               int fireSecs, boolean launch, ParticleOptions fx, boolean resetIFrames) {
        ServerLevel level = p.serverLevel();
        AABB box = p.getBoundingBox().inflate(reach, 1.5D, reach);
        int n = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> valid(p, x))) {
            double dx = e.getX() - p.getX();
            double dz = e.getZ() - p.getZ();
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len - e.getBbWidth() * 0.5D > reach) {
                continue;
            }
            if (len > 1.0E-4D && (dx * dir.x + dz * dir.z) / len < minDot) {
                continue;
            }
            if (resetIFrames) {
                e.invulnerableTime = 0;
            }
            if (e.hurt(p.damageSources().playerAttack(p), dmg)) {
                n++;
                e.knockback(knock, -dir.x, -dir.z);
                if (fireSecs > 0) {
                    e.setSecondsOnFire(fireSecs);
                }
                if (launch) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0.0D, 0.6D, 0.0D));
                    e.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * 0.6D, e.getZ(), 12, 0.4D, 0.4D, 0.4D, 0.35D);
                level.sendParticles(fx, e.getX(), e.getY() + e.getBbHeight() * 0.6D, e.getZ(), 10, 0.4D, 0.5D, 0.4D, 0.0D);
            }
        }
        return n;
    }

    /** Avanco rapido ferindo quem estiver no caminho. */
    private static void dash(ServerPlayer p, Vec3 dir, double speed, int ticks, float dmg, int fireSecs, ParticleOptions trail) {
        ServerLevel level = p.serverLevel();
        Set<UUID> hit = new HashSet<>();
        for (int i = 0; i < ticks; i++) {
            TaskScheduler.later(level, i + 1, () -> {
                if (!p.isAlive()) {
                    return;
                }
                p.setDeltaMovement(dir.x * speed, p.getDeltaMovement().y, dir.z * speed);
                p.hurtMarked = true;
                p.fallDistance = 0.0F;
                AABB box = p.getBoundingBox().inflate(1.2D, 0.4D, 1.2D);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> valid(p, x))) {
                    if (hit.add(e.getUUID())) {
                        if (e.hurt(p.damageSources().playerAttack(p), dmg)) {
                            if (fireSecs > 0) {
                                e.setSecondsOnFire(fireSecs);
                            }
                            level.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * 0.6D, e.getZ(), 14, 0.4D, 0.4D, 0.4D, 0.4D);
                        }
                    }
                }
                level.sendParticles(trail, p.getX(), p.getY() + 0.8D, p.getZ(), 8, 0.3D, 0.5D, 0.3D, 0.02D);
                level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.1D, p.getZ(), 2, 0.2D, 0.02D, 0.2D, 0.01D);
            });
        }
    }

    /** Corte horizontal no fim do avanco. */
    private static void finishSlash(ServerPlayer p, Vec3 dir, int afterTicks, float dmg, int fireSecs, ParticleOptions fx) {
        ServerLevel level = p.serverLevel();
        TaskScheduler.later(level, afterTicks + 1, () -> {
            if (!p.isAlive()) {
                return;
            }
            Vec3 d = fwd(p);
            arc(level, p.position().add(0.0D, 1.0D, 0.0D).add(d.scale(0.4D)), d, 0.0D, 2.8D, 160.0D, 14, fx);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX() + d.x * 2.0D, p.getY() + 1.2D, p.getZ() + d.z * 2.0D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, 0.8F);
            coneHit(p, d, 3.6D, -0.2D, dmg * 0.6F, 0.8D, fireSecs, false, fx);
        });
    }

    private static boolean touches(LivingEntity e, Vec3 c, Vec3 dir, Vec3 axis, Vec3 thick, double halfLong, double halfThick) {
        double h = e.getBbHeight();
        double halfW = e.getBbWidth() * 0.5D;
        double[] heights = {0.1D, h * 0.33D, h * 0.66D, h - 0.1D};
        for (double dy : heights) {
            Vec3 r = new Vec3(e.getX(), e.getY() + dy, e.getZ()).subtract(c);
            if (Math.abs(r.dot(dir)) <= 0.9D && Math.abs(r.dot(axis)) <= halfLong + halfW && Math.abs(r.dot(thick)) <= halfThick + 0.2D) {
                return true;
            }
        }
        return false;
    }

    /** Onda de corte: meia-lua que anda em linha reta ferindo quem tocar. */
    private static void wave(ServerPlayer p, Vec3 dir, double thetaDeg, int steps, double speed, float dmg, double halfLong,
                             double halfThick, double yCenter, int fireSecs, ParticleOptions dust) {
        ServerLevel level = p.serverLevel();
        Vec3 side = dir.cross(UP).normalize();
        double th = Math.toRadians(thetaDeg);
        Vec3 axis = side.scale(Math.cos(th)).add(0.0D, Math.sin(th), 0.0D);
        Vec3 thick = dir.cross(axis);
        Vec3 start = new Vec3(p.getX(), p.getY(), p.getZ()).add(dir.scale(1.2D));
        Set<UUID> hit = new HashSet<>();
        boolean[] done = {false};
        for (int i = 1; i <= steps; i++) {
            final int step = i;
            TaskScheduler.later(level, i, () -> {
                if (done[0]) {
                    return;
                }
                Vec3 c = start.add(dir.scale(speed * step)).add(0.0D, yCenter, 0.0D);
                BlockPos bp = BlockPos.containing(c);
                if (!level.getBlockState(bp).getCollisionShape(level, bp).isEmpty()) {
                    done[0] = true;
                    level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 14, 0.5D, 0.5D, 0.5D, 0.25D);
                    return;
                }
                AABB box = new AABB(c, c).inflate(Math.max(halfLong, 1.0D) + 1.5D);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> valid(p, x))) {
                    if (!hit.contains(e.getUUID()) && touches(e, c, dir, axis, thick, halfLong, halfThick)) {
                        hit.add(e.getUUID());
                        if (e.hurt(p.damageSources().playerAttack(p), dmg) && fireSecs > 0) {
                            e.setSecondsOnFire(fireSecs);
                        }
                    }
                }
                for (int k = 0; k < 9; k++) {
                    double t = -1.0D + 2.0D * k / 8.0D;
                    Vec3 pt = c.add(axis.scale(t * halfLong)).add(dir.scale(0.5D - t * t * 0.9D));
                    level.sendParticles(dust, pt.x, pt.y, pt.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
                level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 1, 0.05D, 0.05D, 0.05D, 0.01D);
            });
        }
    }
}
