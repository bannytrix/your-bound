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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Kyojuro Rengoku, o Pilar da Chama. Usa SOMENTE tecnicas da Respiracao da Chama que existem na obra:
 * 1a Forma Fogo Desconhecido, 2a Sol Escaldante Ascendente, 3a Universo Flamejante,
 * 4a Ondulacao de Chamas Florescentes, 5a Tigre de Chamas e 9a Forma Rengoku.
 * (As formas 6, 7 e 8 nunca foram mostradas, entao nao existem aqui.)
 */
public class RengokuEntity extends Monster {
    public static final int NONE = 0;
    public static final int UNKNOWING_FIRE = 1;      // 1a forma
    public static final int RISING_SUN = 2;          // 2a forma
    public static final int BLAZING_UNIVERSE = 3;    // 3a forma
    public static final int BLOOMING = 4;            // 4a forma
    public static final int FLAME_TIGER = 5;         // 5a forma
    public static final int RENGOKU = 6;             // 9a forma
    public static final int INTRO = 7;
    public static final int POWERUP = 8;
    public static final int[] DURATION = {0, 44, 36, 44, 50, 56, 84, 60, 44};

    private static final EntityDataAccessor<Integer> DATA_ATTACK =
            SynchedEntityData.defineId(RengokuEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ENRAGED =
            SynchedEntityData.defineId(RengokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final UUID ENRAGE_SPEED_ID = UUID.fromString("8a1d6a72-91c0-4f0e-b6a4-3d6a5e9b7c33");

    private static final DustParticleOptions DUST_ORANGE = new DustParticleOptions(new Vector3f(1.0F, 0.5F, 0.1F), 1.5F);
    private static final DustParticleOptions DUST_RED = new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.05F), 1.4F);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.your_bound.rengoku_kyojuro"),
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
    private final Set<UUID> dashHit = new HashSet<>();

    private int animTicks = 0;
    private int cooldown = 40;
    private int ultCooldown = 300;
    private int lastAttack = NONE;
    private int dashPhase = 0;
    private double dashLen = 8.0D;
    private Vec3 dashDir = Vec3.ZERO;
    private Vec3 dashStart = Vec3.ZERO;
    private Vec3 lastPos = Vec3.ZERO;

    public RengokuEntity(EntityType<? extends RengokuEntity> type, Level level) {
        super(type, level);
        this.xpReward = 280;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 240.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.33D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.ARMOR, 5.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6D) {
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

    /** Giro do corpo inteiro na 4a forma (movimento circular). */
    public float getSpinDegrees(float partialTick) {
        if (getAttack() != BLOOMING) {
            return 0.0F;
        }
        float s = Mth.clamp((this.animTicks + partialTick - 14.0F) / 20.0F, 0.0F, 1.0F);
        return s * 720.0F;
    }

    private void setEnraged(boolean value) {
        this.entityData.set(DATA_ENRAGED, value);
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(ENRAGE_SPEED_ID);
            if (value) {
                speed.addPermanentModifier(new AttributeModifier(ENRAGE_SPEED_ID, "Rengoku enraged",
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
            if (this.tickCount % 2 == 0) {
                this.level().addParticle(isEnraged() ? ParticleTypes.FLAME : DUST_ORANGE, getRandomX(0.6D),
                        getY() + this.random.nextDouble() * 2.0D, getRandomZ(0.6D), 0.0D, 0.03D, 0.0D);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            int atk = getAttack();
            if (atk == INTRO) {
                return false;
            }
            // 4a forma: o giro tambem DEFENDE (reduz muito o dano recebido)
            if (atk == BLOOMING && this.animTicks >= 12 && this.animTicks <= 36) {
                amount *= 0.35F;
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.2D, getZ(), 8, 0.5D, 0.5D, 0.5D, 0.05D);
                }
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        ambientFx();
        if (this.ultCooldown > 0) {
            this.ultCooldown--;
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
        if (!isEnraged() && this.getHealth() <= this.getMaxHealth() * 0.5F) {
            startAttack(POWERUP);
            return;
        }

        double dist = horizontalDistTo(target);
        this.getLookControl().setLookAt(target, 40.0F, 40.0F);
        if (dist > 3.0D) {      // o Pilar da Chama nunca recua: avanca sempre
            if (this.tickCount % 5 == 0 || this.getNavigation().isDone()) {
                this.getNavigation().moveTo(target, 1.15D);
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
            this.cooldown = 8;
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
    public boolean fireImmune() {
        return true;   // Pilar da Chama: imune ao proprio fogo
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VINDICATOR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }

    // ------------------------------------------------------------------ IA de combate

    /** Chamado pelo ritual de invocacao. */
    public void startIntro() {
        this.cooldown = 30;
        startAttack(INTRO);
    }

    private void startAttack(int id) {
        this.lastAttack = id;
        this.dashHit.clear();
        this.dashPhase = 0;
        this.animTicks = 0;
        setAttack(id);
    }

    private void endAttack() {
        this.dashPhase = 0;
        this.cooldown = isEnraged() ? 8 + this.random.nextInt(10) : 18 + this.random.nextInt(12);
        setAttack(NONE);
    }

    private int chooseAttack(double dist) {
        boolean e = isEnraged();
        if (e && this.ultCooldown <= 0 && dist <= 18.0D && this.random.nextFloat() < 0.6F) {
            return RENGOKU;
        }
        List<int[]> o = new ArrayList<>();
        if (dist <= 4.4D) {
            o.add(new int[]{RISING_SUN, 3});
            o.add(new int[]{BLAZING_UNIVERSE, 3});
            o.add(new int[]{BLOOMING, e ? 3 : 2});
        } else if (dist <= 10.0D) {
            o.add(new int[]{UNKNOWING_FIRE, 4});
            o.add(new int[]{FLAME_TIGER, 4});
        } else {
            o.add(new int[]{UNKNOWING_FIRE, 3});
            o.add(new int[]{FLAME_TIGER, 2});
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
        flameTrail();
        switch (atk) {
            case UNKNOWING_FIRE -> {
                if (t == 0) windupSound();
                if (t <= 14) face(target, 30.0F);
                if (t >= 4 && t < 16 && t % 2 == 0) feetFire();
                if (t == 14) {
                    this.dashDir = Vec3.directionFromRotation(0.0F, getYRot());
                    double dist = target == null ? 8.0D : horizontalDistTo(target);
                    this.dashLen = Mth.clamp(dist + 2.0D, 5.0D, 13.0D);
                }
                if (t == 16) {
                    this.dashPhase = 1;
                    this.dashStart = position();
                    this.lastPos = position();
                    playSound(SoundEvents.BLAZE_SHOOT, 1.4F, 0.8F);
                }
                if (this.dashPhase == 1) unknowingFireDash(t);
            }
            case RISING_SUN -> {
                if (t == 0) windupSound();
                if (t <= 10) face(target, 30.0F);
                if (t == 11) lunge(0.5D);
                if (t == 12) {
                    slashFx(90.0D);
                    flameBurstFront(2.4D, 22);
                    meleeHit(3.8D, 0.1D, 10.0F, 0.8F, true, false);
                }
            }
            case BLAZING_UNIVERSE -> {
                if (t == 0) windupSound();
                if (t <= 18) face(target, 30.0F);
                if (t == 19) lunge(0.6D);
                if (t == 20) {
                    slashFx(90.0D);
                    Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
                    Vec3 impact = position().add(look.scale(3.0D));
                    areaFx(impact, 3.2D);
                    areaHit(impact, 3.2D, 12.0F, 1.1F);
                }
            }
            case BLOOMING -> {
                if (t == 0) windupSound();
                if (t <= 12) face(target, 30.0F);
                if (t == 18 || t == 24 || t == 30) {
                    Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
                    arc(position().add(0.0D, 0.9D, 0.0D), look, 0.0D, 3.4D, 330.0D, 32, dust());
                    arc(position().add(0.0D, 1.5D, 0.0D), look, 0.0D, 2.4D, 330.0D, 24, DUST_RED);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F, 0.7F);
                    meleeHit(4.0D, -2.0D, 7.0F, 1.0F, false, true);
                }
            }
            case FLAME_TIGER -> {
                if (t == 0) windupSound();
                if (t <= 16) face(target, 30.0F);
                if (t == 18) {
                    this.dashPhase = 1;
                    playSound(SoundEvents.BLAZE_SHOOT, 1.5F, 0.6F);
                }
                if (t >= 18 && t <= 26) {
                    Vec3 d = Vec3.directionFromRotation(0.0F, getYRot());
                    setDeltaMovement(d.x * 0.85D, getDeltaMovement().y, d.z * 0.85D);
                    this.hasImpulse = true;
                    tigerFx();
                }
                if (t == 20 || t == 26) strike(-35.0D, 4.4D, 0.0D, 6.0F, 0.5F);
                if (t == 23 || t == 29) strike(35.0D, 4.4D, 0.0D, 6.0F, 0.5F);
            }
            case RENGOKU -> ninthForm(t, target);
            case INTRO -> {
                if (t == 0) playSound(SoundEvents.BLAZE_AMBIENT, 1.5F, 0.7F);
                if (t <= 30) face(target, 10.0F);
                if (t == 14) BossDialogue.say(this, "dialogue.your_bound.rengoku_kyojuro.intro" + (1 + this.random.nextInt(3)));
                if (t == 16) {
                    Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
                    arc(position().add(0.0D, 0.3D, 0.0D), look, 0.0D, 3.0D, 330.0D, 36, DUST_ORANGE);
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.0D, getZ(), 60, 1.2D, 1.0D, 1.2D, 0.1D);
                    }
                    playSound(SoundEvents.FIRECHARGE_USE, 1.4F, 0.8F);
                }
            }
            case POWERUP -> {
                if (t == 0) {
                    setEnraged(true);
                    playSound(SoundEvents.ENDER_DRAGON_GROWL, 1.8F, 1.3F);
                }
                if (t <= 18) face(target, 20.0F);
                if (t == 16) roarFx();
            }
            default -> { }
        }
        if (!(this.dashPhase == 1 && (atk == UNKNOWING_FIRE || atk == RENGOKU))) {
            this.getNavigation().stop();
        }
        this.animTicks++;
        if (this.animTicks >= DURATION[atk]) {
            endAttack();
        }
    }

    /** 1a Forma: avanca em linha reta e termina com UM corte horizontal. */
    private void unknowingFireDash(int t) {
        sweepHit(10.0F, 1.2F);
        double travelled = position().subtract(this.dashStart).horizontalDistance();
        if (travelled >= this.dashLen || (t > 17 && this.horizontalCollision) || t >= 26) {
            this.dashPhase = 2;
            Vec3 mv = getDeltaMovement();
            setDeltaMovement(0.0D, mv.y, 0.0D);
            slashFx(0.0D);
            meleeHit(3.6D, -0.2D, 10.0F, 0.9F, false, false);
            return;
        }
        this.lastPos = position();
        Vec3 mv = getDeltaMovement();
        setDeltaMovement(this.dashDir.x * 1.8D, mv.y, this.dashDir.z * 1.8D);
        this.hasImpulse = true;
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.2D, getZ(), 6, 0.3D, 0.1D, 0.3D, 0.02D);
            sl.sendParticles(DUST_ORANGE, getX(), getY() + 1.0D, getZ(), 5, 0.3D, 0.6D, 0.3D, 0.0D);
        }
    }

    /** 9a Forma: avanca a toda velocidade e finaliza com uma explosao de chamas. */
    private void ninthForm(int t, @Nullable LivingEntity target) {
        if (t == 0) {
            this.ultCooldown = 600;
            playSound(SoundEvents.BEACON_ACTIVATE, 1.5F, 0.6F);
        }
        if (t <= 30) face(target, 25.0F);
        if (t >= 4 && t < 34 && this.level() instanceof ServerLevel sl) {
            double rad = 2.5D - t * 0.06D;
            for (int i = 0; i < 4; i++) {
                double ang = t * 0.5D + i * Math.PI / 2.0D;
                sl.sendParticles(ParticleTypes.FLAME, getX() + Math.cos(ang) * rad, getY() + 0.2D + (t % 12) * 0.15D,
                        getZ() + Math.sin(ang) * rad, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            if (t % 3 == 0) {
                sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.5D, getZ(), 2, 0.6D, 0.2D, 0.6D, 0.0D);
            }
        }
        if (t == 30) {
            this.dashDir = Vec3.directionFromRotation(0.0F, getYRot());
            double dist = target == null ? 12.0D : horizontalDistTo(target);
            this.dashLen = Mth.clamp(dist + 2.0D, 8.0D, 18.0D);
        }
        if (t == 34) {
            this.dashPhase = 1;
            this.dashStart = position();
            this.lastPos = position();
            playSound(SoundEvents.BLAZE_SHOOT, 2.0F, 0.5F);
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.5F);
        }
        if (this.dashPhase == 1) {
            sweepHit(12.0F, 1.4F);
            double travelled = position().subtract(this.dashStart).horizontalDistance();
            if (travelled >= this.dashLen || (t > 35 && this.horizontalCollision) || t >= 52) {
                this.dashPhase = 2;
                setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
                Vec3 impact = position().add(this.dashDir.scale(1.5D));
                slashFx(-20.0D);
                slashFx(20.0D);
                areaFx(impact, 6.0D);
                areaHit(impact, 6.0D, 18.0F, 1.8F);
                playSound(SoundEvents.GENERIC_EXPLODE, 1.8F, 0.7F);
            } else {
                this.lastPos = position();
                setDeltaMovement(this.dashDir.x * 2.3D, getDeltaMovement().y, this.dashDir.z * 2.3D);
                this.hasImpulse = true;
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.8D, getZ(), 14, 0.5D, 0.6D, 0.5D, 0.05D);
                    sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.3D, getZ(), 3, 0.3D, 0.1D, 0.3D, 0.02D);
                    sl.sendParticles(DUST_ORANGE, getX(), getY() + 1.0D, getZ(), 8, 0.6D, 0.8D, 0.6D, 0.0D);
                }
            }
        }
    }

    private void roarFx() {
        playSound(SoundEvents.BLAZE_SHOOT, 2.0F, 0.5F);
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        arc(position().add(0.0D, 0.5D, 0.0D), look, 0.0D, 3.0D, 330.0D, 32, DUST_ORANGE);
        arc(position().add(0.0D, 0.5D, 0.0D), look, 0.0D, 5.0D, 330.0D, 40, DUST_RED);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.0D, getZ(), 80, 1.5D, 1.2D, 1.5D, 0.15D);
            sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + 1.0D, getZ(), 20, 1.5D, 0.8D, 1.5D, 0.0D);
        }
        for (Player p : this.level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(7.0D), this::isValidVictim)) {
            double dx = p.getX() - getX();
            double dz = p.getZ() - getZ();
            double len = Math.max(Math.sqrt(dx * dx + dz * dz), 0.001D);
            p.knockback(1.2D, -dx / len, -dz / len);
            p.hurtMarked = true;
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

    private void sweepHit(float dmg, float knock) {
        AABB now = getBoundingBox();
        AABB box = now.minmax(now.move(this.lastPos.subtract(position()))).inflate(0.8D, 0.3D, 0.8D);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box, this::isValidVictim)) {
            if (this.dashHit.add(e.getUUID())) {
                impactFx(e);
                boolean blocking = e instanceof Player p && p.isBlocking();
                if (e.hurt(this.damageSources().mobAttack(this), scaled(dmg))) {
                    e.knockback(knock, -this.dashDir.x, -this.dashDir.z);
                    if (!blocking) {
                        e.setSecondsOnFire(4);
                    }
                }
            }
        }
    }

    private void strike(double thetaDeg, double reach, double minDot, float dmg, float knock) {
        slashFx(thetaDeg);
        meleeHit(reach, minDot, dmg, knock, false, false);
    }

    private void slashFx(double thetaDeg) {
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        Vec3 center = position().add(0.0D, 1.0D, 0.0D).add(look.scale(0.4D));
        arc(center, look, thetaDeg, 2.8D, 150.0D, 14, dust());
        if (this.level() instanceof ServerLevel sl) {
            Vec3 p = center.add(look.scale(2.3D));
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 14, 0.6D, 0.5D, 0.6D, 0.06D);
        }
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.8F + this.random.nextFloat() * 0.3F);
    }

    private void meleeHit(double reach, double minDot, float baseDamage, float knock, boolean launch, boolean radial) {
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
            hurtWithFire(e, baseDamage, knock, radial, dx, dz, len, launch);
        }
    }

    private void hurtWithFire(LivingEntity e, float baseDamage, float knock, boolean radial, double dx, double dz,
                              double len, boolean launch) {
        impactFx(e);
        boolean blocking = e instanceof Player p && p.isBlocking();
        if (e.hurt(this.damageSources().mobAttack(this), scaled(baseDamage))) {
            if (radial && len > 1.0E-4D) {
                e.knockback(knock, -dx / len, -dz / len);
            } else {
                e.knockback(knock, Mth.sin(getYRot() * Mth.DEG_TO_RAD), -Mth.cos(getYRot() * Mth.DEG_TO_RAD));
            }
            if (launch) {
                e.setDeltaMovement(e.getDeltaMovement().add(0.0D, 0.65D, 0.0D));
                e.hurtMarked = true;
            }
            if (!blocking) {
                e.setSecondsOnFire(4);
            }
        }
    }

    private void areaHit(Vec3 center, double radius, float dmg, float knock) {
        AABB box = new AABB(center.x - radius, center.y - 2.0D, center.z - radius, center.x + radius, center.y + 3.0D, center.z + radius);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box, this::isValidVictim)) {
            double dx = e.getX() - center.x;
            double dz = e.getZ() - center.z;
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len - e.getBbWidth() * 0.5D > radius) {
                continue;
            }
            double ex = e.getX() - getX();
            double ez = e.getZ() - getZ();
            double elen = Math.sqrt(ex * ex + ez * ez);
            hurtWithFire(e, dmg, knock, true, ex, ez, elen, false);
        }
    }

    private void areaFx(Vec3 c, double radius) {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        sl.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.5D, c.z, 3, radius * 0.3D, 0.3D, radius * 0.3D, 0.0D);
        sl.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.3D, c.z, (int) (radius * 14), radius * 0.4D, 0.4D, radius * 0.4D, 0.12D);
        sl.sendParticles(ParticleTypes.LAVA, c.x, c.y + 0.3D, c.z, (int) (radius * 4), radius * 0.4D, 0.3D, radius * 0.4D, 0.0D);
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 0.5D, c.z, (int) (radius * 3), radius * 0.4D, 0.4D, radius * 0.4D, 0.04D);
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        arc(c.add(0.0D, 0.15D, 0.0D), look, 0.0D, radius * 0.7D, 330.0D, 36, DUST_ORANGE);
        arc(c.add(0.0D, 0.15D, 0.0D), look, 0.0D, radius, 330.0D, 44, DUST_RED);
        playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 1.1F);
    }

    private void flameBurstFront(double dist, int count) {
        if (this.level() instanceof ServerLevel sl) {
            Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
            Vec3 p = position().add(look.scale(dist)).add(0.0D, 1.3D, 0.0D);
            sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, count, 0.7D, 0.9D, 0.7D, 0.08D);
        }
    }

    /** Corpo do tigre de chamas: um cone de fogo a frente dele. */
    private void tigerFx() {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        for (int i = 0; i < 14; i++) {
            double d = 1.0D + this.random.nextDouble() * 4.0D;
            double spread = d * 0.22D;
            Vec3 p = position().add(look.scale(d)).add((this.random.nextDouble() - 0.5D) * spread * 2.0D,
                    1.0D + (this.random.nextDouble() - 0.4D) * spread * 2.0D, (this.random.nextDouble() - 0.5D) * spread * 2.0D);
            sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.02D);
            if (i % 3 == 0) {
                sl.sendParticles(DUST_ORANGE, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        Vec3 head = position().add(look.scale(3.6D)).add(0.0D, 1.4D, 0.0D);
        sl.sendParticles(ParticleTypes.LAVA, head.x, head.y, head.z, 2, 0.3D, 0.3D, 0.3D, 0.0D);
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

    private ParticleOptions dust() {
        return isEnraged() ? DUST_RED : DUST_ORANGE;
    }

    private void flameTrail() {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        double bx = getX() + look.x * 1.1D;
        double bz = getZ() + look.z * 1.1D;
        sl.sendParticles(dust(), bx, getY() + 1.4D, bz, 4, 0.55D, 0.6D, 0.55D, 0.0D);
        sl.sendParticles(ParticleTypes.FLAME, bx, getY() + 1.3D, bz, 3, 0.5D, 0.5D, 0.5D, 0.03D);
        if (this.animTicks % 2 == 0) {
            sl.sendParticles(ParticleTypes.SMOKE, bx, getY() + 1.5D, bz, 1, 0.4D, 0.4D, 0.4D, 0.02D);
        }
    }

    private void feetFire() {
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.1D, getZ(), 10, 0.6D, 0.05D, 0.6D, 0.03D);
        }
    }

    private void impactFx(LivingEntity e) {
        if (this.level() instanceof ServerLevel sl) {
            double y = e.getY() + e.getBbHeight() * 0.6D;
            sl.sendParticles(ParticleTypes.CRIT, e.getX(), y, e.getZ(), 14, 0.35D, 0.4D, 0.35D, 0.35D);
            sl.sendParticles(ParticleTypes.FLAME, e.getX(), y, e.getZ(), 18, 0.4D, 0.5D, 0.4D, 0.1D);
            sl.sendParticles(DUST_ORANGE, e.getX(), y, e.getZ(), 10, 0.4D, 0.5D, 0.4D, 0.0D);
        }
    }

    private void ambientFx() {
        if (this.tickCount % 3 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.0D, getZ(), 2, 0.5D, 0.8D, 0.5D, 0.01D);
            if (isEnraged()) {
                sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + 1.4D, getZ(), 1, 0.5D, 0.6D, 0.5D, 0.0D);
            }
        }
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
        playSound(SoundEvents.FIRECHARGE_USE, 0.9F, 1.2F);
    }

    private double horizontalDistTo(LivingEntity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
}
