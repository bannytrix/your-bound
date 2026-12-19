package com.yourbound.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Onda de corte lancada pelo Musashi. Nao e uma entidade do mundo: vive dentro do boss,
 * anda em linha reta, desenha uma meia-lua de particulas e machuca quem encostar nela.
 * Formatos: baixa (precisa pular), alta (precisa desviar de lado) e diagonal.
 */
public class SlashWave {
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(0.88F, 0.96F, 1.0F), 1.5F);
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.12F, 0.12F), 1.5F);

    private Vec3 pos;          // pes da onda (no chao)
    private final Vec3 dir;    // direcao horizontal
    private final Vec3 axis;   // eixo longo do corte
    private final Vec3 thick;  // eixo da espessura
    private final double halfLong;
    private final double halfThick;
    private final double yCenter;
    private final float damage;
    private final double speed;
    private final boolean enraged;
    private final Set<UUID> hit = new HashSet<>();
    private int life = 0;
    private static final int MAX_LIFE = 36;

    public SlashWave(Vec3 start, Vec3 dir, double thetaDeg, double halfLong, double halfThick,
                     double yCenter, float damage, double speed, boolean enraged) {
        this.pos = start;
        this.dir = dir;
        Vec3 side = dir.cross(UP).normalize();
        double th = Math.toRadians(thetaDeg);
        this.axis = side.scale(Math.cos(th)).add(0.0D, Math.sin(th), 0.0D);
        this.thick = dir.cross(this.axis);
        this.halfLong = halfLong;
        this.halfThick = halfThick;
        this.yCenter = yCenter;
        this.damage = damage;
        this.speed = speed;
        this.enraged = enraged;
    }

    /** @return false quando a onda acabou. */
    public boolean tick(ServerLevel level, MusashiEntity owner) {
        life++;
        double prevY = pos.y;
        Vec3 next = pos.add(dir.scale(speed));
        double gy = groundY(level, next, prevY);
        if (gy > prevY + 1.25D) {          // parede alta na frente
            impact(level, pos.add(0.0D, yCenter, 0.0D));
            return false;
        }
        pos = new Vec3(next.x, gy, next.z);
        Vec3 c = pos.add(0.0D, yCenter, 0.0D);

        BlockPos bp = BlockPos.containing(c);
        BlockState st = level.getBlockState(bp);
        if (!st.getCollisionShape(level, bp).isEmpty()) {
            impact(level, c);
            return false;
        }
        if (life > MAX_LIFE) {
            return false;
        }

        AABB box = new AABB(c, c).inflate(Math.max(halfLong, 1.0D) + 1.5D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, owner::isValidVictim)) {
            if (hit.contains(e.getUUID())) {
                continue;
            }
            if (touches(e, c)) {
                hit.add(e.getUUID());
                e.hurt(level.damageSources().mobAttack(owner), damage);
            }
        }

        drawCrescent(level, c);
        return true;
    }

    private boolean touches(LivingEntity e, Vec3 c) {
        double h = e.getBbHeight();
        double halfW = e.getBbWidth() * 0.5D;
        double[] heights = {0.1D, h * 0.33D, h * 0.66D, h - 0.1D};
        for (double dy : heights) {
            Vec3 p = new Vec3(e.getX(), e.getY() + dy, e.getZ());
            Vec3 r = p.subtract(c);
            double f = r.dot(dir);
            double l = r.dot(axis);
            double m = r.dot(thick);
            if (Math.abs(f) <= 0.9D && Math.abs(l) <= halfLong + halfW && Math.abs(m) <= halfThick + 0.2D) {
                return true;
            }
        }
        return false;
    }

    private void drawCrescent(ServerLevel level, Vec3 c) {
        DustParticleOptions dust = enraged ? RED : WHITE;
        int n = 9;
        for (int i = 0; i < n; i++) {
            double t = -1.0D + 2.0D * i / (n - 1);
            Vec3 p = c.add(axis.scale(t * halfLong)).add(dir.scale(0.5D - t * t * 0.9D));
            level.sendParticles(dust, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 1, 0.05D, 0.05D, 0.05D, 0.01D);
        if (life % 3 == 0) {
            Vec3 tip = c.add(axis.scale(halfLong)).add(dir.scale(-0.4D));
            Vec3 tip2 = c.add(axis.scale(-halfLong)).add(dir.scale(-0.4D));
            level.sendParticles(ParticleTypes.CRIT, tip.x, tip.y, tip.z, 2, 0.1D, 0.1D, 0.1D, 0.05D);
            level.sendParticles(ParticleTypes.CRIT, tip2.x, tip2.y, tip2.z, 2, 0.1D, 0.1D, 0.1D, 0.05D);
        }
    }

    private void impact(ServerLevel level, Vec3 c) {
        level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 14, 0.5D, 0.5D, 0.5D, 0.25D);
        level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 6, 0.3D, 0.3D, 0.3D, 0.05D);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.6F, 1.5F);
    }

    private static double groundY(Level level, Vec3 p, double fallback) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(p.x, fallback + 1.2D, p.z);
        for (int i = 0; i < 7; i++) {
            BlockState s = level.getBlockState(m);
            VoxelShape shape = s.getCollisionShape(level, m);
            if (!shape.isEmpty()) {
                return m.getY() + shape.max(Direction.Axis.Y);
            }
            m.move(0, -1, 0);
        }
        return fallback;
    }
}
