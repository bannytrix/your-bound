package com.yourbound.ritual;

import com.yourbound.YourBound;
import com.yourbound.entity.GutsEntity;
import com.yourbound.entity.HarutaEntity;
import com.yourbound.entity.MusashiEntity;
import com.yourbound.entity.OkitaEntity;
import com.yourbound.entity.RengokuEntity;
import com.yourbound.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Rituais de invocacao: cada chefe aparece com uma animacao propria, a ~7 blocos do jogador que fez o ritual.
 * Musashi: espada de pedra queimada. Okita: maca dourada comida / pocao retirada do suporte. Haruta: queda quase fatal.
 */
@Mod.EventBusSubscriber(modid = YourBound.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RitualManager {
    public enum Type { MUSASHI, OKITA, HARUTA, RENGOKU, GUTS }

    private static final class Ritual {
        final ServerLevel level;
        final Vec3 pos;
        final Type type;
        final UUID player;
        int tick = 0;

        Ritual(ServerLevel level, Vec3 pos, Type type, UUID player) {
            this.level = level;
            this.pos = pos;
            this.type = type;
            this.player = player;
        }
    }

    private static final DustParticleOptions DUST_WHITE = new DustParticleOptions(new Vector3f(0.95F, 0.95F, 1.0F), 1.5F);
    private static final DustParticleOptions DUST_RED = new DustParticleOptions(new Vector3f(0.9F, 0.1F, 0.1F), 1.4F);
    private static final DustParticleOptions DUST_BLUE = new DustParticleOptions(new Vector3f(0.6F, 0.85F, 1.0F), 1.3F);
    private static final DustParticleOptions DUST_PURPLE = new DustParticleOptions(new Vector3f(0.72F, 0.35F, 1.0F), 1.4F);
    private static final DustParticleOptions DUST_GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.3F), 1.4F);

    private static final List<Ritual> ACTIVE = new ArrayList<>();
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private RitualManager() {}

    public static void start(ServerPlayer player, Type type) {
        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            player.displayClientMessage(Component.translatable("ritual.your_bound.peaceful"), true);
            return;
        }
        long now = level.getGameTime();
        Long last = LAST.get(player.getUUID());
        if (last != null && now - last < 200L) {
            return;
        }
        if (bossNearby(level, player, type)) {
            player.displayClientMessage(Component.translatable("ritual.your_bound.busy"), true);
            return;
        }
        Vec3 spot = findSpot(level, player);
        if (spot == null) {
            return;
        }
        LAST.put(player.getUUID(), now);
        ACTIVE.add(new Ritual(level, spot, type, player.getUUID()));
        player.displayClientMessage(Component.translatable("ritual.your_bound." + type.name().toLowerCase(Locale.ROOT)), true);
    }

    private static boolean bossNearby(ServerLevel level, ServerPlayer p, Type type) {
        var box = p.getBoundingBox().inflate(100.0D);
        for (Ritual r : ACTIVE) {
            if (r.type == type && r.level == level) {
                return true;
            }
        }
        return switch (type) {
            case MUSASHI -> !level.getEntitiesOfClass(MusashiEntity.class, box, e -> e.isAlive()).isEmpty();
            case OKITA -> !level.getEntitiesOfClass(OkitaEntity.class, box, e -> e.isAlive()).isEmpty();
            case HARUTA -> !level.getEntitiesOfClass(HarutaEntity.class, box, e -> e.isAlive()).isEmpty();
            case RENGOKU -> !level.getEntitiesOfClass(RengokuEntity.class, box, e -> e.isAlive()).isEmpty();
            case GUTS -> !level.getEntitiesOfClass(GutsEntity.class, box, e -> e.isAlive()).isEmpty();
        };
    }

    private static Vec3 findSpot(ServerLevel level, ServerPlayer p) {
        RandomSource r = level.random;
        for (int i = 0; i < 24; i++) {
            double ang = r.nextDouble() * Math.PI * 2.0D;
            double d = 6.0D + r.nextDouble() * 2.5D;
            int x = Mth.floor(p.getX() + Math.cos(ang) * d);
            int z = Mth.floor(p.getZ() + Math.sin(ang) * d);
            for (int dy = 3; dy >= -6; dy--) {
                BlockPos feet = new BlockPos(x, p.getBlockY() + dy, z);
                if (standable(level, feet)) {
                    return new Vec3(x + 0.5D, feet.getY(), z + 0.5D);
                }
            }
        }
        return null;
    }

    private static boolean standable(ServerLevel level, BlockPos feet) {
        BlockPos below = feet.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                && level.getBlockState(feet.above(2)).getCollisionShape(level, feet.above(2)).isEmpty()
                && level.getFluidState(feet).isEmpty();
    }

    // ------------------------------------------------------------------ animacao

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || ACTIVE.isEmpty()) {
            return;
        }
        Iterator<Ritual> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Ritual r = it.next();
            if (r.level != level) {
                continue;
            }
            if (!tickRitual(r)) {
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStop(ServerStoppingEvent event) {
        ACTIVE.clear();
        LAST.clear();
    }

    private static boolean tickRitual(Ritual r) {
        int t = r.tick++;
        int total;
        switch (r.type) {
            case MUSASHI -> {
                musashiFx(r, t);
                total = 56;
            }
            case OKITA -> {
                okitaFx(r, t);
                total = 46;
            }
            case RENGOKU -> {
                rengokuFx(r, t);
                total = 56;
            }
            case GUTS -> {
                gutsFx(r, t);
                total = 72;
            }
            default -> {
                harutaFx(r, t);
                total = 64;
            }
        }
        if (t >= total) {
            spawn(r);
            return false;
        }
        return true;
    }

    private static void sound(Ritual r, SoundEvent s, float vol, float pitch) {
        r.level.playSound(null, r.pos.x, r.pos.y, r.pos.z, s, SoundSource.HOSTILE, vol, pitch);
    }

    private static void crossSlash(Ritual r, double angleDeg) {
        double a = Math.toRadians(angleDeg);
        for (double s = -2.6D; s <= 2.6D; s += 0.2D) {
            r.level.sendParticles(DUST_WHITE, r.pos.x + Math.cos(a) * s, r.pos.y + 1.2D + Math.sin(a) * s, r.pos.z,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        r.level.sendParticles(ParticleTypes.CRIT, r.pos.x, r.pos.y + 1.2D, r.pos.z, 20, 0.4D, 0.4D, 0.4D, 0.5D);
        sound(r, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.7F);
    }

    private static void musashiFx(Ritual r, int t) {
        ServerLevel l = r.level;
        double rad = 4.0D * (1.0D - t / 56.0D) + 0.4D;
        for (int i = 0; i < 14; i++) {
            double ang = t * 0.25D + i * Math.PI * 2.0D / 14.0D;
            double x = r.pos.x + Math.cos(ang) * rad;
            double z = r.pos.z + Math.sin(ang) * rad;
            l.sendParticles(ParticleTypes.FLAME, x, r.pos.y + 0.2D + (t % 10) * 0.05D, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            if (i % 3 == 0) {
                l.sendParticles(DUST_RED, x, r.pos.y + 0.6D, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        if (t % 4 == 0) {
            l.sendParticles(ParticleTypes.LARGE_SMOKE, r.pos.x, r.pos.y + 0.2D, r.pos.z, 2, 0.8D, 0.1D, 0.8D, 0.01D);
        }
        if (t == 0) {
            sound(r, SoundEvents.FIRECHARGE_USE, 1.5F, 0.6F);
        }
        if (t == 28) {
            crossSlash(r, 45.0D);
        }
        if (t == 38) {
            crossSlash(r, -45.0D);
        }
        if (t == 50) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(l);
            if (bolt != null) {
                bolt.moveTo(r.pos);
                bolt.setVisualOnly(true);
                l.addFreshEntity(bolt);
            }
        }
    }

    private static void okitaFx(Ritual r, int t) {
        ServerLevel l = r.level;
        l.sendParticles(ParticleTypes.CHERRY_LEAVES, r.pos.x, r.pos.y + 0.2D + t * 0.04D, r.pos.z, 6, 1.5D, 0.3D, 1.5D, 0.05D);
        double rad = 2.5D * (1.0D - t / 46.0D) + 0.3D;
        for (int k = 0; k < 3; k++) {
            double ang = t * 0.5D + k * 2.094D;
            l.sendParticles(DUST_BLUE, r.pos.x + Math.cos(ang) * rad, r.pos.y + 0.3D + (t % 20) * 0.1D,
                    r.pos.z + Math.sin(ang) * rad, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (t % 5 == 0) {
            l.sendParticles(ParticleTypes.ELECTRIC_SPARK, r.pos.x, r.pos.y + 1.0D, r.pos.z, 4, 0.6D, 0.8D, 0.6D, 0.2D);
        }
        if (t == 0) {
            sound(r, SoundEvents.PILLAGER_CELEBRATE, 1.5F, 1.6F);
        }
        if (t == 30) {
            sound(r, SoundEvents.ENDERMAN_TELEPORT, 1.2F, 1.7F);
        }
        if (t == 42) {
            l.sendParticles(ParticleTypes.FLASH, r.pos.x, r.pos.y + 1.0D, r.pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            l.sendParticles(ParticleTypes.POOF, r.pos.x, r.pos.y + 1.0D, r.pos.z, 20, 0.5D, 0.8D, 0.5D, 0.1D);
            l.sendParticles(ParticleTypes.CHERRY_LEAVES, r.pos.x, r.pos.y + 1.0D, r.pos.z, 60, 1.5D, 1.0D, 1.5D, 0.1D);
        }
    }

    private static void rengokuFx(Ritual r, int t) {
        ServerLevel l = r.level;
        for (int k = 0; k < 4; k++) {
            double ang = t * 0.35D + k * Math.PI / 2.0D;
            double rad = 0.6D + t * 0.05D;
            l.sendParticles(ParticleTypes.FLAME, r.pos.x + Math.cos(ang) * rad, r.pos.y + 0.1D + (t % 24) * 0.12D,
                    r.pos.z + Math.sin(ang) * rad, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        l.sendParticles(DUST_RED, r.pos.x, r.pos.y + 0.5D + t * 0.03D, r.pos.z, 3, 0.5D, 0.4D, 0.5D, 0.0D);
        if (t == 0) {
            sound(r, SoundEvents.FIRECHARGE_USE, 1.6F, 0.7F);
        }
        if (t == 24) {
            for (int i = 0; i < 40; i++) {
                double ang = Math.PI * 2.0D * i / 40.0D;
                l.sendParticles(ParticleTypes.FLAME, r.pos.x + Math.cos(ang) * 3.0D, r.pos.y + 0.1D, r.pos.z + Math.sin(ang) * 3.0D,
                        2, 0.0D, 0.3D, 0.0D, 0.02D);
            }
            sound(r, SoundEvents.BLAZE_AMBIENT, 1.6F, 0.6F);
        }
        if (t >= 40 && t < 54) {
            for (int i = 0; i < 6; i++) {
                l.sendParticles(ParticleTypes.FLAME, r.pos.x, r.pos.y + (t - 40) * 0.5D + i * 0.4D, r.pos.z, 3, 0.4D, 0.2D, 0.4D, 0.05D);
            }
            l.sendParticles(ParticleTypes.LAVA, r.pos.x, r.pos.y + 1.0D, r.pos.z, 1, 0.6D, 0.5D, 0.6D, 0.0D);
        }
        if (t == 40) {
            sound(r, SoundEvents.BLAZE_SHOOT, 2.0F, 0.5F);
        }
        if (t == 52) {
            l.sendParticles(ParticleTypes.FLASH, r.pos.x, r.pos.y + 1.0D, r.pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            l.sendParticles(ParticleTypes.EXPLOSION, r.pos.x, r.pos.y + 0.8D, r.pos.z, 3, 0.6D, 0.5D, 0.6D, 0.0D);
            sound(r, SoundEvents.GENERIC_EXPLODE, 1.2F, 1.2F);
        }
    }

    /** Sacrificio: um circulo vermelho, bruma escura, um raio sem trovao e o Guts surge pisando no chao. */
    private static void gutsFx(Ritual r, int t) {
        ServerLevel l = r.level;
        double rad = 3.2D - t * 0.02D;
        for (int i = 0; i < 24; i++) {
            double ang = t * 0.12D + i * Math.PI * 2.0D / 24.0D;
            l.sendParticles(DUST_RED, r.pos.x + Math.cos(ang) * rad, r.pos.y + 0.1D, r.pos.z + Math.sin(ang) * rad, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (t % 2 == 0) {
            l.sendParticles(ParticleTypes.SOUL, r.pos.x, r.pos.y + 0.2D, r.pos.z, 2, 1.4D, 0.3D, 1.4D, 0.02D);
            l.sendParticles(ParticleTypes.LARGE_SMOKE, r.pos.x, r.pos.y + 0.3D, r.pos.z, 3, 1.8D, 0.2D, 1.8D, 0.01D);
        }
        if (t >= 20) {
            l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, r.pos.x, r.pos.y + (t - 20) * 0.08D, r.pos.z, 2, 0.5D, 0.1D, 0.5D, 0.01D);
        }
        if (t == 0) {
            sound(r, SoundEvents.WARDEN_EMERGE, 1.6F, 0.8F);
        }
        if (t == 48) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(l);
            if (bolt != null) {
                bolt.moveTo(r.pos);
                bolt.setVisualOnly(true);
                l.addFreshEntity(bolt);
            }
        }
        if (t == 68) {
            l.sendParticles(ParticleTypes.EXPLOSION, r.pos.x, r.pos.y + 0.6D, r.pos.z, 3, 1.0D, 0.3D, 1.0D, 0.0D);
            l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, r.pos.x, r.pos.y + 0.5D, r.pos.z, 20, 1.5D, 0.3D, 1.5D, 0.05D);
            sound(r, SoundEvents.ANVIL_LAND, 1.8F, 0.5F);
        }
    }

    private static void harutaFx(Ritual r, int t) {
        ServerLevel l = r.level;
        for (int k = 0; k < 3; k++) {
            double ang = t * 0.3D + k * 2.094D;
            double y = r.pos.y + (t % 32) * 0.1D;
            l.sendParticles(k == 0 ? DUST_GOLD : DUST_PURPLE, r.pos.x + Math.cos(ang) * 1.2D, y, r.pos.z + Math.sin(ang) * 1.2D,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        l.sendParticles(ParticleTypes.END_ROD, r.pos.x, r.pos.y + t * 0.05D, r.pos.z, 1, 0.2D, 0.1D, 0.2D, 0.01D);
        if (t % 8 == 0) {
            l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, r.pos.x, r.pos.y + 1.0D, r.pos.z, 10, 0.5D, 0.8D, 0.5D, 0.2D);
            l.sendParticles(ParticleTypes.ENCHANT, r.pos.x, r.pos.y + 1.5D, r.pos.z, 15, 1.0D, 1.0D, 1.0D, 0.8D);
        }
        if (t == 0) {
            sound(r, SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 0.7F);
        }
        if (t == 40) {
            sound(r, SoundEvents.TOTEM_USE, 0.8F, 1.4F);
        }
        if (t == 60) {
            l.sendParticles(ParticleTypes.FLASH, r.pos.x, r.pos.y + 1.0D, r.pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, r.pos.x, r.pos.y + 1.0D, r.pos.z, 70, 0.8D, 1.2D, 0.8D, 0.4D);
        }
    }

    // ------------------------------------------------------------------ surgimento

    private static void spawn(Ritual r) {
        ServerLevel l = r.level;
        Player p = l.getPlayerByUUID(r.player);
        switch (r.type) {
            case MUSASHI -> {
                MusashiEntity e = ModEntities.MUSASHI.get().create(l);
                if (e != null) {
                    place(e, r, p);
                    e.startIntro();
                    l.addFreshEntity(e);
                }
            }
            case OKITA -> {
                OkitaEntity e = ModEntities.OKITA.get().create(l);
                if (e != null) {
                    place(e, r, p);
                    e.startIntro();
                    l.addFreshEntity(e);
                }
            }
            case GUTS -> {
                GutsEntity e = ModEntities.GUTS.get().create(l);
                if (e != null) {
                    place(e, r, p);
                    e.startIntro();
                    l.addFreshEntity(e);
                }
            }
            case RENGOKU -> {
                RengokuEntity e = ModEntities.RENGOKU.get().create(l);
                if (e != null) {
                    place(e, r, p);
                    e.startIntro();
                    l.addFreshEntity(e);
                }
            }
            default -> {
                HarutaEntity e = ModEntities.HARUTA.get().create(l);
                if (e != null) {
                    place(e, r, p);
                    e.startIntro();
                    l.addFreshEntity(e);
                }
            }
        }
    }

    private static void place(Mob mob, Ritual r, Player p) {
        float yaw = 0.0F;
        if (p != null) {
            yaw = (float) (Mth.atan2(p.getZ() - r.pos.z, p.getX() - r.pos.x) * (180.0D / Math.PI)) - 90.0F;
        }
        mob.moveTo(r.pos.x, r.pos.y, r.pos.z, yaw, 0.0F);
        mob.setYHeadRot(yaw);
        mob.yBodyRot = yaw;
        if (p != null && !p.isCreative() && !p.isSpectator()) {
            mob.setTarget(p);
        }
    }
}
