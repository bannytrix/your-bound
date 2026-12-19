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
 * Miyamoto Musashi - mini boss espadachim.
 * Todos os golpes tem uma preparacao visivel (animacao + som) e uma janela de recuperacao,
 * entao da para derrota-lo desviando e contra-atacando.
 */
public class MusashiEntity extends Monster {
    // ids dos ataques (o modelo no cliente usa os mesmos numeros)
    public static final int NONE = 0;
    public static final int SLASH = 1;
    public static final int COMBO = 2;
    public static final int SPIN = 3;
    public static final int WAVE = 4;
    public static final int WAVE_LOW = 5;
    public static final int CROSS = 6;
    public static final int FAN = 7;
    public static final int IAI = 8;
    public static final int ENRAGE = 9;
    public static final int INTRO = 10;
    /** Duracao total (em ticks) de cada ataque, incluindo a recuperacao. */
    public static final int[] DURATION = {0, 26, 58, 46, 40, 40, 56, 60, 82, 50, 60};

    private static final EntityDataAccessor<Integer> DATA_ATTACK =
            SynchedEntityData.defineId(MusashiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ENRAGED =
            SynchedEntityData.defineId(MusashiEntity.class, EntityDataSerializers.BOOLEAN);
    private static final UUID ENRAGE_SPEED_ID = UUID.fromString("c0a5e2a4-6a53-4c63-9a0e-0d2b1f5b7a11");

    private static final DustParticleOptions DUST_WHITE = new DustParticleOptions(new Vector3f(0.88F, 0.96F, 1.0F), 1.4F);
    private static final DustParticleOptions DUST_RED = new DustParticleOptions(new Vector3f(1.0F, 0.12F, 0.12F), 1.4F);
    private static final DustParticleOptions DUST_LINE = new DustParticleOptions(new Vector3f(1.0F, 0.1F, 0.1F), 1.0F);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.your_bound.musashi"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private final List<SlashWave> waves = new ArrayList<>();
    private final Set<UUID> dashHit = new HashSet<>();

    private int animTicks = 0;      // ticks desde o inicio do ataque atual (cliente e servidor)
    private int cooldown = 40;
    private int lastAttack = NONE;
    private int iaiPhase = 0;       // 0 = preparando, 1 = avancando, 2 = recuperando
    private double iaiLen = 10.0D;
    private Vec3 iaiDir = Vec3.ZERO;
    private Vec3 dashStart = Vec3.ZERO;
    private Vec3 lastPos = Vec3.ZERO;

    public MusashiEntity(EntityType<? extends MusashiEntity> type, Level level) {
        super(type, level);
        this.xpReward = 250;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 260.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.31D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.ARMOR, 6.0D);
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

    // ------------------------------------------------------------------ estado (usado pelo cliente)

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

    /** Giro extra do corpo inteiro durante o ataque giratorio. */
    public float getSpinDegrees(float partialTick) {
        if (getAttack() != SPIN) {
            return 0.0F;
        }
        float s = Mth.clamp((this.animTicks + partialTick - 16.0F) / 14.0F, 0.0F, 1.0F);
        return s * 720.0F;
    }

    private void setEnraged(boolean value) {
        this.entityData.set(DATA_ENRAGED, value);
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(ENRAGE_SPEED_ID);
            if (value) {
                speed.addPermanentModifier(new AttributeModifier(ENRAGE_SPEED_ID, "Musashi enraged",
                        0.15D, AttributeModifier.Operation.MULTIPLY_BASE));
            }
        }
    }

    // ------------------------------------------------------------------ ciclo de vida

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.animTicks++;
            if (isEnraged() && this.tickCount % 2 == 0) {
                this.level().addParticle(DUST_RED, getRandomX(0.6D), getY() + this.random.nextDouble() * 2.0D,
                        getRandomZ(0.6D), 0.0D, 0.03D, 0.0D);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        tickWaves();
        ambientFx();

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
            startAttack(ENRAGE);
            return;
        }

        double dist = horizontalDistTo(target);
        this.getLookControl().setLookAt(target, 40.0F, 40.0F);
        if (dist > 3.0D) {
            if (this.tickCount % 5 == 0 || this.getNavigation().isDone()) {
                this.getNavigation().moveTo(target, 1.1D);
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

    /** Chamado pelo ritual de invocacao: ele surge parado, fala e so entao luta. */
    public void startIntro() {
        this.cooldown = 30;
        startAttack(INTRO);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && getAttack() == INTRO && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        this.waves.clear();
        super.die(source);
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

    private void startAttack(int id) {
        this.lastAttack = id;
        this.dashHit.clear();
        this.iaiPhase = 0;
        this.animTicks = 0;
        setAttack(id);
    }

    private void endAttack() {
        this.iaiPhase = 0;
        this.cooldown = isEnraged() ? 6 + this.random.nextInt(12) : 20 + this.random.nextInt(16);
        setAttack(NONE);
    }

    private int chooseAttack(double dist) {
        boolean e = isEnraged();
        List<int[]> o = new ArrayList<>();
        if (dist <= 4.4D) {
            o.add(new int[]{SLASH, 4});
            o.add(new int[]{COMBO, e ? 5 : 3});
            if (dist <= 3.8D) {
                o.add(new int[]{SPIN, 2});
            }
        } else if (dist <= 9.0D) {
            if (!e && this.random.nextFloat() < 0.35F) {
                return NONE; // prefere chegar mais perto
            }
            o.add(new int[]{WAVE, 2});
            o.add(new int[]{WAVE_LOW, 2});
            o.add(new int[]{CROSS, 2});
            o.add(new int[]{IAI, 2});
            if (e) {
                o.add(new int[]{FAN, 3});
            }
        } else {
            o.add(new int[]{WAVE, 3});
            o.add(new int[]{WAVE_LOW, 2});
            o.add(new int[]{CROSS, 2});
            o.add(new int[]{IAI, 3});
            if (e) {
                o.add(new int[]{FAN, 3});
            }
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
            case SLASH -> {
                if (t == 0) windupSound();
                if (t <= 10) face(target, 25.0F);
                if (t == 11) lunge(0.5D);
                if (t == 12) strike(-35.0D, 3.8D, 0.2D, 8.0F, 0.9F);
            }
            case COMBO -> {
                if (t == 0) windupSound();
                if (t <= 10 || (t >= 16 && t <= 22) || (t >= 30 && t <= 40)) face(target, 25.0F);
                if (t == 11 || t == 25) lunge(0.5D);
                if (t == 45) lunge(0.6D);
                if (t == 12) strike(-35.0D, 3.8D, 0.2D, 7.0F, 0.8F);
                if (t == 26) strike(35.0D, 3.8D, 0.2D, 7.0F, 0.8F);
                if (t == 46) strike(90.0D, 4.4D, 0.1D, 11.0F, 1.5F);
            }
            case SPIN -> {
                if (t == 0) windupSound();
                if (t <= 14) face(target, 25.0F);
                if (t == 20 || t == 27) {
                    Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
                    arc(position().add(0.0D, 0.9D, 0.0D), look, 0.0D, 3.3D, 330.0D, 30, dust());
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F, 0.7F);
                    meleeHit(4.0D, -2.0D, 7.0F, 1.0F, true);
                }
            }
            case WAVE -> {
                if (t == 0) windupSound();
                if (t <= 16) face(target, 25.0F);
                if (t == 18) fireWave(90.0D, 0.0F, 1.7D, 0.45D, 1.3D, 9.0F, 0.75D);
            }
            case WAVE_LOW -> {
                if (t == 0) windupSound();
                if (t <= 16) face(target, 25.0F);
                if (t == 18) fireWave(0.0D, 0.0F, 2.2D, 0.35D, 0.3D, 8.0F, 0.8D);
            }
            case CROSS -> {
                if (t == 0) windupSound();
                if (t <= 18 || (t >= 22 && t <= 28)) face(target, 25.0F);
                if (t == 20) fireWave(45.0D, 0.0F, 1.9D, 0.4D, 1.1D, 7.0F, 0.8D);
                if (t == 30) fireWave(-45.0D, 0.0F, 1.9D, 0.4D, 1.1D, 7.0F, 0.8D);
            }
            case FAN -> {
                if (t == 0) windupSound();
                if (t <= 22) face(target, 25.0F);
                if (t == 24) {
                    fireWave(90.0D, -20.0F, 1.7D, 0.45D, 1.3D, 8.0F, 0.75D);
                    fireWave(90.0D, 0.0F, 1.7D, 0.45D, 1.3D, 8.0F, 0.75D);
                    fireWave(90.0D, 20.0F, 1.7D, 0.45D, 1.3D, 8.0F, 0.75D);
                }
                if (t == 38) fireWave(0.0D, 0.0F, 2.2D, 0.35D, 0.3D, 8.0F, 0.8D);
            }
            case IAI -> runIai(t, target);
            case ENRAGE -> {
                if (t == 0) {
                    setEnraged(true);
                    playSound(SoundEvents.ENDER_DRAGON_GROWL, 2.0F, 1.2F);
                }
                if (t <= 20) face(target, 20.0F);
                if (t == 18) roar();
            }
            case INTRO -> {
                if (t == 0) playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 0.6F);
                if (t <= 24) face(target, 8.0F);
                if (t == 14) BossDialogue.say(this, "dialogue.your_bound.musashi.intro" + (1 + this.random.nextInt(3)));
                if (t == 40) {
                    Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
                    arc(position().add(0.0D, 1.0D, 0.0D), look, -35.0D, 2.6D, 150.0D, 13, dust());
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.6F);
                }
            }
            default -> { }
        }
        if (atk != IAI || this.iaiPhase != 1) {
            this.getNavigation().stop();
        }
        this.animTicks++;
        if (this.animTicks >= DURATION[atk]) {
            endAttack();
        }
    }

    private void runIai(int t, @Nullable LivingEntity target) {
        if (t == 0) {
            playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.2F, 0.6F);
        }
        if (t <= 22) face(target, 25.0F);
        if (t == 22) {
            this.iaiDir = Vec3.directionFromRotation(0.0F, getYRot());
            double dist = target == null ? 10.0D : horizontalDistTo(target);
            this.iaiLen = Mth.clamp(dist + 3.5D, 8.0D, 18.0D);
        }
        if (t >= 8 && t < 40 && t % 2 == 0 && this.level() instanceof ServerLevel sl) {
            Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
            sl.sendParticles(ParticleTypes.CRIT, getX() + look.x * 0.6D, getY() + 1.0D, getZ() + look.z * 0.6D,
                    3, 0.3D, 0.3D, 0.3D, 0.1D);
        }
        if (t >= 22 && t < 40 && t % 2 == 0 && this.level() instanceof ServerLevel sl) {
            for (double s = 1.5D; s <= this.iaiLen; s += 1.5D) {
                Vec3 p = position().add(this.iaiDir.scale(s));
                sl.sendParticles(DUST_LINE, p.x, getY() + 0.15D, p.z, 1, 0.05D, 0.0D, 0.05D, 0.0D);
            }
        }
        if (t == 40) {
            this.iaiPhase = 1;
            this.dashStart = position();
            this.lastPos = position();
            playSound(SoundEvents.ENDERMAN_TELEPORT, 1.5F, 1.6F);
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.6F);
        }
        if (this.iaiPhase == 1) {
            dashTick(t);
        }
    }

    private void dashTick(int t) {
        AABB now = getBoundingBox();
        AABB box = now.minmax(now.move(this.lastPos.subtract(position()))).inflate(0.7D, 0.2D, 0.7D);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box, this::isValidVictim)) {
            if (this.dashHit.add(e.getUUID())) {
                impactFx(e);
                if (e.hurt(this.damageSources().mobAttack(this), scaled(12.0F))) {
                    e.knockback(1.3D, -this.iaiDir.x, -this.iaiDir.z);
                }
            }
        }
        double travelled = position().subtract(this.dashStart).horizontalDistance();
        if (travelled >= this.iaiLen || (t > 41 && this.horizontalCollision) || t >= 54) {
            this.iaiPhase = 2;
            Vec3 mv = getDeltaMovement();
            setDeltaMovement(0.0D, mv.y, 0.0D);
            slashFx(-20.0D);
            slashFx(20.0D);
            meleeHit(3.6D, -0.2D, 8.0F, 1.0F, false);
            return;
        }
        this.lastPos = position();
        Vec3 mv = getDeltaMovement();
        setDeltaMovement(this.iaiDir.x * 1.7D, mv.y, this.iaiDir.z * 1.7D);
        this.hasImpulse = true;
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.3D, getZ(), 3, 0.2D, 0.1D, 0.2D, 0.02D);
            sl.sendParticles(dust(), getX(), getY() + 1.0D, getZ(), 4, 0.3D, 0.6D, 0.3D, 0.0D);
        }
    }

    private void roar() {
        playSound(SoundEvents.RAVAGER_ROAR, 2.0F, 0.8F);
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        arc(position().add(0.0D, 0.6D, 0.0D), look, 0.0D, 3.0D, 330.0D, 32, DUST_RED);
        arc(position().add(0.0D, 0.6D, 0.0D), look, 0.0D, 5.0D, 330.0D, 40, DUST_RED);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.0D, getZ(), 40, 1.0D, 1.0D, 1.0D, 0.15D);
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

    private void tickWaves() {
        if (!this.waves.isEmpty() && this.level() instanceof ServerLevel sl) {
            this.waves.removeIf(w -> !w.tick(sl, this));
        }
    }

    private void fireWave(double thetaDeg, float yawOffset, double halfLong, double halfThick,
                          double yCenter, float dmg, double speed) {
        Vec3 d = Vec3.directionFromRotation(0.0F, getYRot() + yawOffset);
        Vec3 start = position().add(d.scale(1.4D));
        this.waves.add(new SlashWave(start, d, thetaDeg, halfLong, halfThick, yCenter, scaled(dmg), speed, isEnraged()));
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, 0.7F);
        arc(position().add(0.0D, 1.1D, 0.0D).add(d.scale(0.6D)), d, thetaDeg, 1.8D, 120.0D, 10, dust());
    }

    private void strike(double thetaDeg, double reach, double minDot, float dmg, float knock) {
        slashFx(thetaDeg);
        meleeHit(reach, minDot, dmg, knock, false);
    }

    private void slashFx(double thetaDeg) {
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        Vec3 center = position().add(0.0D, 1.0D, 0.0D).add(look.scale(0.4D));
        arc(center, look, thetaDeg, 2.7D, 150.0D, 13, dust());
        if (this.level() instanceof ServerLevel sl) {
            Vec3 p = center.add(look.scale(2.2D));
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.8F + this.random.nextFloat() * 0.3F);
    }

    /** Desenha um arco de particulas; thetaDeg = inclinacao do plano do corte (0 horizontal, 90 vertical). */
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
        return isEnraged() ? DUST_RED : DUST_WHITE;
    }

    private void meleeHit(double reach, double minDot, float baseDamage, float knock, boolean radial) {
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
            impactFx(e);
            if (e.hurt(this.damageSources().mobAttack(this), scaled(baseDamage))) {
                if (radial && len > 1.0E-4D) {
                    e.knockback(knock, -dx / len, -dz / len);
                } else {
                    e.knockback(knock, Mth.sin(getYRot() * Mth.DEG_TO_RAD), -Mth.cos(getYRot() * Mth.DEG_TO_RAD));
                }
            }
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
            sl.sendParticles(isEnraged() ? ParticleTypes.FLAME : ParticleTypes.CRIT, bx, getY() + 1.2D, bz, 2, 0.5D, 0.5D, 0.5D, 0.05D);
        }
        sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.1D, getZ(), 1, 0.3D, 0.02D, 0.3D, 0.01D);
    }

    private void impactFx(LivingEntity e) {
        if (this.level() instanceof ServerLevel sl) {
            double y = e.getY() + e.getBbHeight() * 0.6D;
            sl.sendParticles(ParticleTypes.CRIT, e.getX(), y, e.getZ(), 18, 0.35D, 0.4D, 0.35D, 0.4D);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), y, e.getZ(), 10, 0.4D, 0.4D, 0.4D, 0.25D);
            sl.sendParticles(dust(), e.getX(), y, e.getZ(), 12, 0.4D, 0.5D, 0.4D, 0.0D);
        }
    }

    private void ambientFx() {
        if (this.tickCount % 3 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(isEnraged() ? ParticleTypes.FLAME : ParticleTypes.ASH, getX(), getY() + 1.5D, getZ(), 2, 0.5D, 0.7D, 0.5D, 0.01D);
            if (getDeltaMovement().horizontalDistanceSqr() > 0.02D) {
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.1D, getZ(), 1, 0.2D, 0.02D, 0.2D, 0.01D);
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
        playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 1.2F);
    }

    private double horizontalDistTo(LivingEntity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
}
