package com.yourbound.entity;

import com.yourbound.registry.ModEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A katana do Haruta, com vida propria. Segue o jogador, ataca sozinha (corte avancando, corte para cima,
 * arremesso tipo bumerangue) e pode usar o Quebra-Queixo. Pode ser atacada: fica ATORDOADA, mas nunca morre.
 */
public class LivingSwordEntity extends Entity {
    public static final int FOLLOW = 0;
    public static final int TELL = 1;
    public static final int DASH = 2;
    public static final int UPPER = 3;
    public static final int LAUNCH = 4;
    public static final int RETURN = 5;
    public static final int STUN = 6;
    public static final int JAW = 7;

    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(LivingSwordEntity.class, EntityDataSerializers.INT);

    private static final DustParticleOptions PURPLE = new DustParticleOptions(new Vector3f(0.72F, 0.35F, 1.0F), 1.3F);
    private static final DustParticleOptions DARK = new DustParticleOptions(new Vector3f(0.35F, 0.1F, 0.55F), 1.1F);
    private static final DustParticleOptions RING = new DustParticleOptions(new Vector3f(1.0F, 0.2F, 0.45F), 1.2F);

    private UUID ownerId;
    private int orphan = 0;
    private int stateTick = 0;
    private int cooldown = 40;
    private int stun = 0;
    private int nextAttack = DASH;
    private double travelled = 0.0D;
    private boolean recalling = false;
    private Vec3 aim = new Vec3(0.0D, 0.0D, 1.0D);
    private Vec3 origin = Vec3.ZERO;
    private Vec3 lockPos = Vec3.ZERO;
    private final Set<UUID> hitSet = new HashSet<>();

    // interpolacao no cliente
    private double lx, ly, lz;
    private float lyaw, lpitch;
    private int lsteps = 0;

    public LivingSwordEntity(EntityType<? extends LivingSwordEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_STATE, FOLLOW);
    }

    public int getState() {
        return this.entityData.get(DATA_STATE);
    }

    private void setState(int s) {
        this.entityData.set(DATA_STATE, s);
        this.stateTick = 0;
    }

    public void setOwner(HarutaEntity owner) {
        this.ownerId = owner.getUUID();
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.lx = x;
        this.ly = y;
        this.lz = z;
        this.lyaw = yRot;
        this.lpitch = xRot;
        this.lsteps = 3;
    }

    // ------------------------------------------------------------------ comandos do Haruta

    public void throwAt(Vec3 point) {
        this.aim = point.subtract(position()).normalize();
        this.origin = position();
        this.travelled = 0.0D;
        this.recalling = false;
        this.hitSet.clear();
        faceDir(this.aim);
        setState(LAUNCH);
    }

    public void recall() {
        this.recalling = true;
        if (this.stun <= 0 && getState() != JAW) {
            this.hitSet.clear();
            setState(RETURN);
        }
    }

    public boolean canJaw() {
        return this.stun <= 0 && (getState() == FOLLOW || getState() == TELL);
    }

    public void beginJaw() {
        this.hitSet.clear();
        setState(JAW);
    }

    // ------------------------------------------------------------------ vida propria

    private HarutaEntity getOwner() {
        if (this.ownerId != null && this.level() instanceof ServerLevel sl) {
            Entity e = sl.getEntity(this.ownerId);
            if (e instanceof HarutaEntity h) {
                return h;
            }
        }
        return null;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || this.isRemoved()) {
            return false;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.getEntity() instanceof HarutaEntity) {
            return false; // ela nao morre
        }
        this.stun = 80;
        this.hitSet.clear();
        setState(STUN);
        Entity attacker = source.getEntity();
        Vec3 push = attacker == null ? Vec3.ZERO : position().subtract(attacker.position()).normalize().scale(0.6D);
        setDeltaMovement(push.x, 0.3D, push.z);
        this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.8F, 1.6F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.4D, getZ(), 18, 0.4D, 0.4D, 0.4D, 0.3D);
            sl.sendParticles(PURPLE, getX(), getY() + 0.4D, getZ(), 12, 0.4D, 0.4D, 0.4D, 0.0D);
        }
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            clientTick();
            return;
        }
        HarutaEntity owner = getOwner();
        if (owner == null || !owner.isAlive()) {
            if (++this.orphan > 30) {
                this.discard();
            }
            return;
        }
        this.orphan = 0;
        this.stateTick++;
        LivingEntity target = owner.getTarget();
        if (target != null && !target.isAlive()) {
            target = null;
        }

        if (this.stun > 0) {
            stunTick(owner);
        } else {
            switch (getState()) {
                case FOLLOW -> followTick(owner, target);
                case TELL -> tellTick(owner, target);
                case DASH -> dashTick(owner);
                case UPPER -> upperTick(owner, target);
                case LAUNCH -> launchTick(owner);
                case RETURN -> returnTick(owner);
                case JAW -> jawTick(owner, target);
                default -> setState(FOLLOW);
            }
        }
        this.move(MoverType.SELF, getDeltaMovement());
        this.hasImpulse = true;
        trail();
    }

    private void clientTick() {
        if (this.lsteps > 0) {
            double d = 1.0D / this.lsteps;
            setPos(getX() + (this.lx - getX()) * d, getY() + (this.ly - getY()) * d, getZ() + (this.lz - getZ()) * d);
            setYRot(getYRot() + Mth.wrapDegrees(this.lyaw - getYRot()) * (float) d);
            setXRot(getXRot() + (this.lpitch - getXRot()) * (float) d);
            this.lsteps--;
        }
        int st = getState();
        if (st != FOLLOW && this.tickCount % 2 == 0) {
            this.level().addParticle(PURPLE, getX(), getY() + 0.3D, getZ(), 0.0D, 0.0D, 0.0D);
        }
        if (st == JAW || st == TELL) {
            this.level().addParticle(ParticleTypes.PORTAL, getX() + (this.random.nextDouble() - 0.5D),
                    getY() + this.random.nextDouble(), getZ() + (this.random.nextDouble() - 0.5D), 0.0D, 0.1D, 0.0D);
        }
    }

    private void trail() {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        Vec3 v = getDeltaMovement();
        if (v.lengthSqr() > 0.05D) {
            sl.sendParticles(DARK, getX(), getY() + 0.3D, getZ(), 3, 0.15D, 0.15D, 0.15D, 0.0D);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.3D, getZ(), 1, 0.1D, 0.1D, 0.1D, 0.01D);
        }
    }

    private void faceDir(Vec3 d) {
        if (d.lengthSqr() < 1.0E-5D) {
            return;
        }
        Vec3 n = d.normalize();
        setYRot((float) (Mth.atan2(-n.x, n.z) * (180.0D / Math.PI)));
        setXRot((float) -(Math.asin(Mth.clamp(n.y, -1.0D, 1.0D)) * (180.0D / Math.PI)));
    }

    private void steerTo(Vec3 dest, double factor, double max) {
        Vec3 to = dest.subtract(position()).scale(factor);
        if (to.length() > max) {
            to = to.normalize().scale(max);
        }
        setDeltaMovement(to);
    }

    // ------------------------------------------------------------------ estados

    private void stunTick(HarutaEntity owner) {
        this.stun--;
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.85D, v.y - 0.04D, v.z * 0.85D);
        setYRot(getYRot() + 28.0F);
        setXRot(Mth.clamp(getXRot() + 6.0F, -80.0F, 80.0F));
        if (this.tickCount % 3 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.3D, getZ(), 2, 0.2D, 0.2D, 0.2D, 0.1D);
        }
        if (this.stun == 0) {
            this.cooldown = 40;
            if (this.recalling) {
                this.hitSet.clear();
                setState(RETURN);
            } else {
                setState(FOLLOW);
            }
        }
    }

    private void followTick(HarutaEntity owner, LivingEntity target) {
        if (this.cooldown > 0) {
            this.cooldown--;
        }
        Vec3 desired;
        if (target != null) {
            double a = this.tickCount * 0.06D;
            desired = target.position().add(Math.cos(a) * 3.4D, 1.6D + Math.sin(this.tickCount * 0.1D) * 0.3D, Math.sin(a) * 3.4D);
            Vec3 look = target.getEyePosition().subtract(position());
            faceDir(look);
        } else {
            double a = this.tickCount * 0.05D;
            desired = owner.position().add(Math.cos(a) * 1.6D, 2.3D, Math.sin(a) * 1.6D);
            faceDir(getDeltaMovement());
        }
        steerTo(desired, 0.12D, 0.7D);
        if (this.cooldown <= 0 && target != null && owner.isSwordAggressive()
                && position().distanceToSqr(target.position()) < 28.0D * 28.0D) {
            int r = this.random.nextInt(3);
            this.nextAttack = r == 0 ? DASH : (r == 1 ? UPPER : LAUNCH);
            setState(TELL);
            this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.HOSTILE, 1.0F, 0.5F);
        }
    }

    private void tellTick(HarutaEntity owner, LivingEntity target) {
        setDeltaMovement((this.random.nextDouble() - 0.5D) * 0.08D, (this.random.nextDouble() - 0.5D) * 0.08D,
                (this.random.nextDouble() - 0.5D) * 0.08D);
        if (target != null && this.stateTick <= 12) {
            Vec3 look = target.getEyePosition().subtract(position());
            this.aim = look.normalize();
            faceDir(look);
        }
        if (this.stateTick >= 16) {
            this.hitSet.clear();
            this.travelled = 0.0D;
            this.origin = position();
            setState(this.nextAttack);
            this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.3F, 0.7F);
            if (this.nextAttack == UPPER && target != null) {
                this.lockPos = target.position().add(this.aim.scale(-1.6D).multiply(1.0D, 0.0D, 1.0D)).add(0.0D, -0.3D, 0.0D);
            }
        }
    }

    private void dashTick(HarutaEntity owner) {
        setDeltaMovement(this.aim.scale(1.1D));
        faceDir(this.aim);
        slashArc(this.aim, 1.0D);
        hitNearby(owner, 1.6D, 8.0F, false);
        if (this.stateTick >= 10) {
            this.cooldown = 50;
            setState(FOLLOW);
        }
    }

    private void upperTick(HarutaEntity owner, LivingEntity target) {
        if (this.stateTick <= 8) {
            steerTo(this.lockPos, 0.35D, 1.2D);
            faceDir(new Vec3(this.aim.x, 0.6D, this.aim.z));
        } else if (this.stateTick <= 15) {
            setDeltaMovement(this.aim.x * 0.25D, 0.95D, this.aim.z * 0.25D);
            faceDir(new Vec3(0.0D, 1.0D, 0.0D));
            slashArc(new Vec3(this.aim.x, 0.0D, this.aim.z).normalize(), 90.0D);
            hitNearby(owner, 1.8D, 9.0F, true);
        } else {
            this.cooldown = 50;
            setState(FOLLOW);
        }
    }

    private void launchTick(HarutaEntity owner) {
        setDeltaMovement(this.aim.scale(1.5D));
        this.travelled += 1.5D;
        faceDir(this.aim);
        hitNearby(owner, 1.1D, 10.0F, false);
        if (this.travelled >= 28.0D || this.horizontalCollision || this.verticalCollision) {
            this.hitSet.clear();
            setState(RETURN);
            this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RETURN, SoundSource.HOSTILE, 1.2F, 1.0F);
        }
    }

    private void returnTick(HarutaEntity owner) {
        Vec3 dest = this.recalling ? owner.position().add(0.0D, 1.4D, 0.0D) : this.origin;
        double speed = Math.min(1.5D, 0.5D + this.stateTick * 0.08D);
        Vec3 to = dest.subtract(position());
        double len = to.length();
        if (len < 1.8D) {
            if (this.recalling) {
                owner.catchSword(this);
                return;
            }
            this.cooldown = 60;
            setState(FOLLOW);
            return;
        }
        setDeltaMovement(to.scale(speed / len));
        faceDir(to);
        hitNearby(owner, 1.1D, 8.0F, false);
    }

    private void jawTick(HarutaEntity owner, LivingEntity target) {
        int t = this.stateTick;
        if (t == 1) {
            this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 1.5F, 1.2F);
        }
        if (t <= 18) {
            if (target != null) {
                this.lockPos = target.position();
            }
            steerTo(this.lockPos.add(0.0D, 0.3D, 0.0D), 0.4D, 1.0D);
            faceDir(new Vec3(0.0D, 1.0D, 0.0D));
        } else if (t < 26) {
            setDeltaMovement(Vec3.ZERO);
            ring();
        } else if (t == 26) {
            setDeltaMovement(0.0D, 1.2D, 0.0D);
            this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 2.0F, 1.0F);
            AABB box = new AABB(this.lockPos.x - 1.8D, this.lockPos.y - 1.0D, this.lockPos.z - 1.8D,
                    this.lockPos.x + 1.8D, this.lockPos.y + 3.5D, this.lockPos.z + 1.8D);
            for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box, owner::isValidVictim)) {
                jawHit(owner, e);
            }
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.EXPLOSION, this.lockPos.x, this.lockPos.y + 1.0D, this.lockPos.z, 2, 0.5D, 0.5D, 0.5D, 0.0D);
                sl.sendParticles(ParticleTypes.CRIT, this.lockPos.x, this.lockPos.y + 1.6D, this.lockPos.z, 40, 0.6D, 0.8D, 0.6D, 0.5D);
                sl.sendParticles(PURPLE, this.lockPos.x, this.lockPos.y + 1.2D, this.lockPos.z, 40, 0.7D, 1.0D, 0.7D, 0.0D);
            }
        } else if (t < 34) {
            setDeltaMovement(0.0D, 0.6D, 0.0D);
        } else {
            this.cooldown = 120;
            setState(FOLLOW);
        }
    }

    private void ring() {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        for (int i = 0; i < 16; i++) {
            double ang = Math.PI * 2.0D * i / 16.0D + this.tickCount * 0.2D;
            sl.sendParticles(RING, this.lockPos.x + Math.cos(ang) * 1.5D, this.lockPos.y + 0.1D,
                    this.lockPos.z + Math.sin(ang) * 1.5D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private void jawHit(HarutaEntity owner, LivingEntity v) {
        DamageSource src = this.level().damageSources().mobProjectile(this, owner);
        if (v instanceof Player p && p.isBlocking()) {
            p.getCooldowns().addCooldown(Items.SHIELD, 100);
            p.stopUsingItem();
            this.level().broadcastEntityEvent(p, (byte) 30);
            v.hurt(src, owner.scaled(4.0F));
            v.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
            return;
        }
        float dmg = Math.min(owner.scaled(20.0F), Math.max(0.0F, v.getHealth() - 1.0F));
        if (dmg > 0.0F) {
            v.hurt(src, dmg);
        }
        v.setDeltaMovement(v.getDeltaMovement().add(0.0D, 1.0D, 0.0D));
        v.hurtMarked = true;
        v.fallDistance = 0.0F;
        v.addEffect(new MobEffectInstance(ModEffects.JAW_BROKEN.get(), 160, 0));
        v.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 220, 0));
        v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
    }

    private void hitNearby(HarutaEntity owner, double radius, float dmg, boolean knockUp) {
        AABB box = getBoundingBox().inflate(radius);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box, owner::isValidVictim)) {
            if (this.hitSet.contains(e.getUUID())) {
                continue;
            }
            double d = e.getBoundingBox().getCenter().distanceTo(position());
            if (d > radius + e.getBbWidth() * 0.5D + 0.4D) {
                continue;
            }
            this.hitSet.add(e.getUUID());
            DamageSource src = this.level().damageSources().mobProjectile(this, owner);
            if (CombatUtil.hit(e, src, owner.scaled(dmg)) && knockUp) {
                e.setDeltaMovement(e.getDeltaMovement().add(0.0D, 0.7D, 0.0D));
                e.hurtMarked = true;
            }
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * 0.6D, e.getZ(), 18, 0.4D, 0.4D, 0.4D, 0.35D);
                sl.sendParticles(PURPLE, e.getX(), e.getY() + e.getBbHeight() * 0.6D, e.getZ(), 12, 0.4D, 0.5D, 0.4D, 0.0D);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + e.getBbHeight() * 0.6D, e.getZ(), 8, 0.4D, 0.4D, 0.4D, 0.2D);
            }
        }
    }

    /** Meia-lua de particulas na frente da lamina (thetaDeg = inclinacao do plano do corte). */
    private void slashArc(Vec3 forward, double thetaDeg) {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        Vec3 f = forward.normalize();
        Vec3 side = f.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (side.lengthSqr() < 1.0E-4D) {
            return;
        }
        side = side.normalize();
        double th = Math.toRadians(thetaDeg);
        Vec3 a = side.scale(Math.cos(th)).add(0.0D, Math.sin(th), 0.0D);
        for (int i = 0; i < 9; i++) {
            double t = -1.0D + 2.0D * i / 8.0D;
            Vec3 p = position().add(a.scale(t * 1.6D)).add(f.scale(0.6D - t * t * 0.8D));
            sl.sendParticles(PURPLE, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerId = tag.getUUID("Owner");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerId != null) {
            tag.putUUID("Owner", this.ownerId);
        }
    }
}
