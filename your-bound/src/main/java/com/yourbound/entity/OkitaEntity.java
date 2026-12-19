package com.yourbound.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Okita Souji - espadachim veloz. Pouca vida, golpes rapidos e certeiros (ela te acompanha com a mira),
 * pensados para serem BLOQUEADOS com escudo: bloquear 3 golpes seguidos a deixa tonta (leva +50% de dano).
 * Tem uma chance baixa de se esquivar dos seus golpes (animacao de desvio).
 */
public class OkitaEntity extends Monster {
    public static final int NONE = 0;
    public static final int THRUST = 1;     // Sandan-zuki: tres estocadas quase juntas
    public static final int RUSH = 2;       // sequencia de 5 cortes
    public static final int SHUKUCHI = 3;   // avanco relampago + corte
    public static final int SANDAN2 = 4;    // duas Sandan-zuki seguidas (furia)
    public static final int DODGE = 5;
    public static final int STAGGER = 6;
    public static final int POWERUP = 7;
    public static final int INTRO = 8;
    public static final int[] DURATION = {0, 40, 44, 36, 64, 10, 36, 40, 50};

    private static final EntityDataAccessor<Integer> DATA_ATTACK =
            SynchedEntityData.defineId(OkitaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ENRAGED =
            SynchedEntityData.defineId(OkitaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_DODGE_DIR =
            SynchedEntityData.defineId(OkitaEntity.class, EntityDataSerializers.INT);
    private static final UUID ENRAGE_SPEED_ID = UUID.fromString("5f0c7c1e-3b7e-4d0a-9f55-2a6a3d7b1c22");

    private static final DustParticleOptions DUST_BLUE = new DustParticleOptions(new Vector3f(0.6F, 0.85F, 1.0F), 1.3F);
    private static final DustParticleOptions DUST_PINK = new DustParticleOptions(new Vector3f(1.0F, 0.55F, 0.75F), 1.3F);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.your_bound.okita_souji"),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);

    private int animTicks = 0;
    private int cooldown = 30;
    private int lastAttack = NONE;
    private int dashPhase = 0;
    private int blockedCount = 0;
    private int lastBlockTick = 0;
    private int dodgeCooldown = 0;
    private boolean staggerNow = false;

    public OkitaEntity(EntityType<? extends OkitaEntity> type, Level level) {
        super(type, level);
        this.xpReward = 200;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 130.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.40D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3D)
                .add(Attributes.ARMOR, 4.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D) {
            @Override
            public boolean canUse() {
                return mob.getTarget() == null && super.canUse();
            }
        });
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ATTACK, NONE);
        this.entityData.define(DATA_ENRAGED, false);
        this.entityData.define(DATA_DODGE_DIR, 1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ATTACK.equals(key)) {
            this.animTicks = 0;
        }
    }

    public int getAttack() {
        return this.entityData.get(DATA_ATTACK);
    }

    private void setAttack(int id) {
        this.entityData.set(DATA_ATTACK, id);
    }

    public boolean isEnraged() {
        return this.entityData.get(DATA_ENRAGED);
    }

    public int getAnimTicks() {
        return this.animTicks;
    }

    /** Inclinacao lateral do corpo durante o desvio (graus; + = para a direita dela). */
    public float getDodgeLean(float partialTick) {
        if (getAttack() != DODGE) {
            return 0.0F;
        }
        float s = Mth.clamp((this.animTicks + partialTick) / 10.0F, 0.0F, 1.0F);
        return this.entityData.get(DATA_DODGE_DIR) * Mth.sin(s * (float) Math.PI) * 32.0F;
    }

    private void setEnraged(boolean value) {
        this.entityData.set(DATA_ENRAGED, value);
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(ENRAGE_SPEED_ID);
            if (value) {
                speed.addPermanentModifier(new AttributeModifier(ENRAGE_SPEED_ID, "Okita enraged",
                        0.12D, AttributeModifier.Operation.MULTIPLY_BASE));
            }
        }
    }

    // ------------------------------------------------------------------ ciclo de vida

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.animTicks++;
            if (isEnraged() && this.tickCount % 3 == 0) {
                this.level().addParticle(ParticleTypes.CHERRY_LEAVES, getRandomX(0.7D),
                        getY() + this.random.nextDouble() * 2.2D, getRandomZ(0.7D), 0.0D, -0.02D, 0.0D);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && isAlive()) {
            int atk = getAttack();
            if (atk == DODGE || atk == INTRO) {
                return false;
            }
            if (atk == NONE && this.dodgeCooldown <= 0 && source.getEntity() != null
                    && this.random.nextFloat() < (isEnraged() ? 0.40F : 0.30F)) {
                dodge(source.getEntity());
                return false;
            }
            if (atk == STAGGER) {
                amount *= 1.5F;
            }
        }
        return super.hurt(source, amount);
    }

    private void dodge(Entity attacker) {
        double dx = getX() - attacker.getX();
        double dz = getZ() - attacker.getZ();
        double len = Math.max(Math.sqrt(dx * dx + dz * dz), 0.001D);
        int sign = this.random.nextBoolean() ? 1 : -1;
        double px = -dz / len * sign;
        double pz = dx / len * sign;
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        double side = px * (-look.z) + pz * look.x;
        this.entityData.set(DATA_DODGE_DIR, side >= 0.0D ? 1 : -1);
        startAttack(DODGE);
        setDeltaMovement(px * 1.0D + dx / len * 0.15D, 0.12D, pz * 1.0D + dz / len * 0.15D);
        this.hasImpulse = true;
        this.dodgeCooldown = 40;
        playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.9F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 1.0D, getZ(), 10, 0.3D, 0.5D, 0.3D, 0.05D);
            sl.sendParticles(dust(), getX(), getY() + 1.0D, getZ(), 12, 0.4D, 0.7D, 0.4D, 0.0D);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        ambientFx();
        if (this.dodgeCooldown > 0) {
            this.dodgeCooldown--;
        }
        if (this.blockedCount > 0 && this.tickCount - this.lastBlockTick > 120) {
            this.blockedCount = 0;
        }

        int atk = getAttack();
        LivingEntity target = getTarget();
        if (atk != NONE) {
            runAttack(atk, target != null && target.isAlive() ? target : null);
            return;
        }
        if (target == null || !target.isAlive()) {
            return;
        }
        if (!isEnraged() && this.getHealth() <= this.getMaxHealth() * 0.4F) {
            startAttack(POWERUP);
            return;
        }

        double dist = horizontalDistTo(target);
        this.getLookControl().setLookAt(target, 60.0F, 60.0F);
        if (dist > 2.6D) {
            if (this.tickCount % 4 == 0 || this.getNavigation().isDone()) {
                this.getNavigation().moveTo(target, 1.3D);
            }
        } else {
            this.getNavigation().stop();
        }
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }
        int next = chooseAttack(dist);
        if (next != NONE) {
            startAttack(next);
        } else {
            this.cooldown = 4;
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Enraged", isEnraged());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
        if (tag.getBoolean("Enraged")) {
            setEnraged(true);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PILLAGER_DEATH;
    }

    // ------------------------------------------------------------------ IA de combate

    /** Chamado pelo ritual de invocacao. */
    public void startIntro() {
        this.cooldown = 20;
        startAttack(INTRO);
    }

    private void startAttack(int id) {
        this.lastAttack = id;
        this.dashPhase = 0;
        this.animTicks = 0;
        if (id == STAGGER) {
            this.blockedCount = 0;
        }
        setAttack(id);
    }

    private void endAttack() {
        this.dashPhase = 0;
        this.cooldown = isEnraged() ? 4 + this.random.nextInt(8) : 12 + this.random.nextInt(10);
        setAttack(NONE);
    }

    private int chooseAttack(double dist) {
        boolean e = isEnraged();
        List<int[]> o = new ArrayList<>();
        if (dist <= 4.8D) {
            o.add(new int[]{THRUST, 4});
            o.add(new int[]{RUSH, 4});
            if (e) {
                o.add(new int[]{SANDAN2, 4});
            }
        } else if (dist <= 16.0D) {
            o.add(new int[]{SHUKUCHI, 5});
            if (dist <= 7.0D) {
                o.add(new int[]{THRUST, 2});
            }
        } else {
            o.add(new int[]{SHUKUCHI, 3});
        }
        if (o.size() > 1) {
            o.removeIf(x -> x[0] == this.lastAttack);
        }
        int total = 0;
        for (int[] x : o) {
            total += x[1];
        }
        int r = this.random.nextInt(total);
        for (int[] x : o) {
            r -= x[1];
            if (r < 0) {
                return x[0];
            }
        }
        return NONE;
    }

    private void runAttack(int atk, @Nullable LivingEntity target) {
        int t = this.animTicks;
        swordTrail();
        switch (atk) {
            case THRUST -> thrustRound(t, target);
            case SANDAN2 -> {
                if (t < 22) {
                    thrustRound(t, target);
                } else {
                    thrustRound(t - 22, target);
                }
            }
            case RUSH -> {
                if (t == 0) windupSound();
                if (t <= 23) face(target, 40.0F);
                if (t == 7 || t == 11 || t == 15 || t == 19 || t == 23) lunge(0.45D);
                if (t == 8 || t == 16 || t == 24) strike(-35.0D, 3.6D, 0.15D, 7.0F, 0.3F);
                if (t == 12 || t == 20) strike(35.0D, 3.6D, 0.15D, 7.0F, 0.3F);
            }
            case SHUKUCHI -> {
                if (t == 0) {
                    playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 1.7F);
                }
                if (t <= 9) face(target, 50.0F);
                if (t == 10) {
                    this.dashPhase = 1;
                    playSound(SoundEvents.ENDERMAN_TELEPORT, 1.2F, 1.8F);
                }
                if (this.dashPhase == 1) shukuchiTick(t, target);
            }
            case STAGGER -> {
                if (t % 4 == 0 && this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2.1D, getZ(), 4, 0.3D, 0.1D, 0.3D, 0.1D);
                }
                if (t == 0) playSound(SoundEvents.PILLAGER_HURT, 1.2F, 0.7F);
            }
            case POWERUP -> {
                if (t == 0) {
                    setEnraged(true);
                    playSound(SoundEvents.PLAYER_LEVELUP, 1.5F, 0.6F);
                }
                if (t <= 20) face(target, 30.0F);
                if (t == 12 && this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 1.0D, getZ(), 60, 2.0D, 1.0D, 2.0D, 0.05D);
                    Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
                    arc(position().add(0.0D, 0.6D, 0.0D), look, 0.0D, 3.0D, 330.0D, 32, DUST_PINK);
                    playSound(SoundEvents.ENDER_DRAGON_GROWL, 1.2F, 1.8F);
                }
            }
            case INTRO -> {
                if (t == 0) playSound(SoundEvents.PILLAGER_CELEBRATE, 1.5F, 1.2F);
                if (t <= 30) face(target, 30.0F);
                if (t == 6) BossDialogue.say(this, "dialogue.your_bound.okita_souji.intro" + (1 + this.random.nextInt(3)));
                if (t == 14 && this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 1.0D, getZ(), 70, 1.8D, 1.0D, 1.8D, 0.08D);
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.0D, getZ(), 30, 1.0D, 1.0D, 1.0D, 0.4D);
                }
            }
            default -> { }
        }
        if (this.staggerNow && atk != STAGGER) {
            this.staggerNow = false;
            startAttack(STAGGER);
            return;
        }
        if (!(atk == SHUKUCHI && this.dashPhase == 1)) {
            this.getNavigation().stop();
        }
        this.animTicks++;
        if (this.animTicks >= DURATION[atk]) {
            endAttack();
        }
    }

    /** Uma rodada de Sandan-zuki: tres estocadas em t = 12, 15 e 18. */
    private void thrustRound(int t, @Nullable LivingEntity target) {
        if (t == 0) windupSound();
        if (t <= 10 || t == 13 || t == 16) face(target, t <= 10 ? 45.0F : 30.0F);
        if (t == 11 || t == 14 || t == 17) lunge(0.8D);
        if (t == 12 || t == 15 || t == 18) {
            Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
            lineFx(position().add(0.0D, 1.2D, 0.0D), look, 4.6D);
            playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.1F, 1.5F);
            if (this.level() instanceof ServerLevel sl) {
                Vec3 p = position().add(0.0D, 1.2D, 0.0D).add(look.scale(3.0D));
                sl.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 5, 0.2D, 0.2D, 0.2D, 0.2D);
            }
            meleeHit(4.6D, 0.8D, 9.0F, 0.4F);
        }
    }

    private void shukuchiTick(int t, @Nullable LivingEntity target) {
        face(target, 60.0F);
        double dist = target == null ? 99.0D : horizontalDistTo(target);
        if (dist <= 2.4D || t >= 20 || (t > 11 && this.horizontalCollision)) {
            this.dashPhase = 2;
            Vec3 mv = getDeltaMovement();
            setDeltaMovement(0.0D, mv.y, 0.0D);
            strike(-35.0D, 4.0D, 0.0D, 12.0F, 0.8F);
            return;
        }
        Vec3 d = Vec3.directionFromRotation(0.0F, getYRot());
        Vec3 mv = getDeltaMovement();
        setDeltaMovement(d.x * 1.9D, mv.y, d.z * 1.9D);
        this.hasImpulse = true;
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.3D, getZ(), 3, 0.2D, 0.1D, 0.2D, 0.02D);
            sl.sendParticles(dust(), getX(), getY() + 1.0D, getZ(), 5, 0.3D, 0.6D, 0.3D, 0.0D);
        }
    }

    // ------------------------------------------------------------------ ferramentas

    public boolean isValidVictim(LivingEntity e) {
        if (e == this || !e.isAlive()) {
            return false;
        }
        if (e instanceof Player p) {
            return !p.isCreative() && !p.isSpectator();
        }
        return e == getTarget();
    }

    private void strike(double thetaDeg, double reach, double minDot, float dmg, float knock) {
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        Vec3 center = position().add(0.0D, 1.0D, 0.0D).add(look.scale(0.4D));
        arc(center, look, thetaDeg, 2.6D, 150.0D, 13, dust());
        if (this.level() instanceof ServerLevel sl) {
            Vec3 p = center.add(look.scale(2.2D));
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.1F, 1.2F + this.random.nextFloat() * 0.3F);
        meleeHit(reach, minDot, dmg, knock);
    }

    private void meleeHit(double reach, double minDot, float baseDamage, float knock) {
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        AABB area = getBoundingBox().inflate(reach, 1.5D, reach);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, area, this::isValidVictim)) {
            double dx = e.getX() - getX();
            double dz = e.getZ() - getZ();
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len - e.getBbWidth() * 0.5D > reach) {
                continue;
            }
            if (len > 1.0E-4D && (dx * look.x + dz * look.z) / len < minDot) {
                continue;
            }
            boolean blocking = e instanceof Player p && p.isBlocking();
            impactFx(e);
            if (e.hurt(this.damageSources().mobAttack(this), scaled(baseDamage))) {
                e.knockback(knock, Mth.sin(getYRot() * Mth.DEG_TO_RAD), -Mth.cos(getYRot() * Mth.DEG_TO_RAD));
            }
            if (blocking) {
                this.blockedCount++;
                this.lastBlockTick = this.tickCount;
                if (this.blockedCount >= 3) {
                    this.staggerNow = true;
                }
            }
        }
    }

    private void lineFx(Vec3 from, Vec3 dir, double length) {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        for (double s = 0.8D; s <= length; s += 0.4D) {
            Vec3 p = from.add(dir.scale(s));
            sl.sendParticles(dust(), p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private void arc(Vec3 center, Vec3 forward, double thetaDeg, double radius, double spanDeg, int pts, ParticleOptions p) {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        Vec3 side = forward.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
        double th = Math.toRadians(thetaDeg);
        Vec3 a = side.scale(Math.cos(th)).add(0.0D, Math.sin(th), 0.0D);
        for (int i = 0; i < pts; i++) {
            double ang = Math.toRadians(-spanDeg / 2.0D + spanDeg * i / (pts - 1.0D));
            Vec3 pos = center.add(forward.scale(Math.cos(ang) * radius)).add(a.scale(Math.sin(ang) * radius));
            sl.sendParticles(p, pos.x, pos.y, pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private void swordTrail() {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        double bx = getX() + look.x * 1.1D;
        double bz = getZ() + look.z * 1.1D;
        sl.sendParticles(dust(), bx, getY() + 1.4D, bz, 4, 0.55D, 0.6D, 0.55D, 0.0D);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, bx, getY() + 1.4D, bz, 2, 0.5D, 0.5D, 0.5D, 0.05D);
        if (this.animTicks % 2 == 0) {
            sl.sendParticles(ParticleTypes.CHERRY_LEAVES, bx, getY() + 1.3D, bz, 2, 0.5D, 0.4D, 0.5D, 0.02D);
        }
        sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1D, getZ(), 1, 0.3D, 0.02D, 0.3D, 0.01D);
    }

    private void impactFx(LivingEntity e) {
        if (this.level() instanceof ServerLevel sl) {
            double y = e.getY() + e.getBbHeight() * 0.6D;
            sl.sendParticles(ParticleTypes.CRIT, e.getX(), y, e.getZ(), 18, 0.35D, 0.4D, 0.35D, 0.4D);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), y, e.getZ(), 10, 0.4D, 0.4D, 0.4D, 0.25D);
            sl.sendParticles(dust(), e.getX(), y, e.getZ(), 12, 0.4D, 0.5D, 0.4D, 0.0D);
            sl.sendParticles(ParticleTypes.CHERRY_LEAVES, e.getX(), y, e.getZ(), 6, 0.4D, 0.4D, 0.4D, 0.05D);
        }
    }

    private void ambientFx() {
        if (this.tickCount % 3 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 1.8D, getZ(), 1, 0.5D, 0.5D, 0.5D, 0.01D);
            if (getDeltaMovement().horizontalDistanceSqr() > 0.02D) {
                sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1D, getZ(), 2, 0.2D, 0.02D, 0.2D, 0.01D);
                sl.sendParticles(dust(), getX(), getY() + 0.8D, getZ(), 3, 0.3D, 0.5D, 0.3D, 0.0D);
            }
        }
    }

    private ParticleOptions dust() {
        return isEnraged() ? DUST_PINK : DUST_BLUE;
    }

    private float scaled(float base) {
        float diff = switch (this.level().getDifficulty()) {
            case PEACEFUL, EASY -> 0.7F;
            case NORMAL -> 1.0F;
            case HARD -> 1.3F;
        };
        return base * diff * (isEnraged() ? 1.15F : 1.0F);
    }

    private void face(@Nullable LivingEntity target, float step) {
        if (target == null) {
            return;
        }
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        float want = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        float yaw = Mth.approachDegrees(getYRot(), want, step);
        setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    private void lunge(double power) {
        Vec3 d = Vec3.directionFromRotation(0.0F, getYRot());
        setDeltaMovement(getDeltaMovement().add(d.x * power, 0.0D, d.z * power));
        this.hasImpulse = true;
    }

    private void windupSound() {
        playSound(SoundEvents.ARMOR_EQUIP_IRON, 0.9F, 1.6F);
    }

    private double horizontalDistTo(LivingEntity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
}
