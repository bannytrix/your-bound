package com.yourbound.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Guts, o Espadachim Negro. Lento e devastador: seus golpes derrubam arvores e folhas.
 * Mecanica principal: GUARDA CURTA - se voce o atingir durante a guarda, ele da PARRY e contra-ataca.
 * Com metade da vida veste a armadura (skin nova, muito mais defesa) e ganha o canhao e combos maiores.
 */
public class GutsEntity extends Monster {
    public static final int NONE = 0;
    public static final int SMASH = 1;
    public static final int SWEEP = 2;
    public static final int CHARGE = 3;
    public static final int GUARD = 4;
    public static final int COUNTER = 5;
    public static final int QUAKE = 6;
    public static final int CANNON = 7;
    public static final int COMBO3 = 8;
    public static final int INTRO = 9;
    public static final int ARMOR_UP = 10;
    public static final int STAGGER = 11;
    public static final int[] DURATION = {0, 54, 56, 60, 44, 24, 62, 50, 78, 70, 60, 40};

    private static final EntityDataAccessor<Integer> DATA_ATTACK =
            SynchedEntityData.defineId(GutsEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ARMORED =
            SynchedEntityData.defineId(GutsEntity.class, EntityDataSerializers.BOOLEAN);
    private static final UUID ARMOR_ID = UUID.fromString("3c7d2f50-1b4a-4a8e-9d1e-6f0a2b7c5d41");
    private static final UUID TOUGH_ID = UUID.fromString("3c7d2f50-1b4a-4a8e-9d1e-6f0a2b7c5d42");
    private static final UUID DMG_ID = UUID.fromString("3c7d2f50-1b4a-4a8e-9d1e-6f0a2b7c5d43");

    private static final DustParticleOptions DUST_RED = new DustParticleOptions(new Vector3f(0.65F, 0.05F, 0.05F), 1.5F);
    private static final DustParticleOptions DUST_GRAY = new DustParticleOptions(new Vector3f(0.75F, 0.75F, 0.8F), 1.4F);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.your_bound.guts"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private final Set<UUID> dashHit = new HashSet<>();
    private final Set<UUID> quakeHit = new HashSet<>();

    private int animTicks = 0;
    private int lastDamagedTick = -1000;
    private int perfectCooldown = 0;
    private int cooldown = 50;
    private int lastAttack = NONE;
    private int dashPhase = 0;
    private Vec3 dashDir = Vec3.ZERO;
    private Vec3 dashStart = Vec3.ZERO;
    private Vec3 lastPos = Vec3.ZERO;
    private Vec3 aimDir = Vec3.ZERO;

    public GutsEntity(EntityType<? extends GutsEntity> type, Level level) {
        super(type, level);
        this.xpReward = 350;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 320.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.26D)
                .add(Attributes.ATTACK_DAMAGE, 12.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 2.0D);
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
        this.entityData.define(DATA_ARMORED, false);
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

    public boolean isArmored() {
        return this.entityData.get(DATA_ARMORED);
    }

    public int getAnimTicks() {
        return this.animTicks;
    }

    /** Janela do parry: so entre os ticks 8 e 22 da guarda (~0,7 s), sempre anunciada por som e flash. */
    public boolean isParryWindow() {
        return getAttack() == GUARD && this.animTicks >= 8 && this.animTicks <= 22;
    }

    private void setArmored(boolean value) {
        this.entityData.set(DATA_ARMORED, value);
        mod(Attributes.ARMOR, ARMOR_ID, "Guts armor", 12.0D, AttributeModifier.Operation.ADDITION, value);
        mod(Attributes.ARMOR_TOUGHNESS, TOUGH_ID, "Guts toughness", 6.0D, AttributeModifier.Operation.ADDITION, value);
        mod(Attributes.ATTACK_DAMAGE, DMG_ID, "Guts fury", 0.15D, AttributeModifier.Operation.MULTIPLY_BASE, value);
    }

    private void mod(net.minecraft.world.entity.ai.attributes.Attribute attr, UUID id, String name, double amount,
                     AttributeModifier.Operation op, boolean add) {
        AttributeInstance inst = this.getAttribute(attr);
        if (inst != null) {
            inst.removeModifier(id);
            if (add) {
                inst.addPermanentModifier(new AttributeModifier(id, name, amount, op));
            }
        }
    }

    // ------------------------------------------------------------------ ciclo de vida

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.animTicks++;
            if (this.tickCount % 3 == 0) {
                this.level().addParticle(isArmored() ? DUST_RED : DUST_GRAY, getRandomX(0.7D),
                        getY() + this.random.nextDouble() * 2.2D, getRandomZ(0.7D), 0.0D, 0.02D, 0.0D);
            }
            if (isParryWindow()) {
                this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, getRandomX(0.8D), getY() + 1.2D + this.random.nextDouble(),
                        getRandomZ(0.8D), 0.0D, 0.0D, 0.0D);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            int atk = getAttack();
            if (atk == INTRO || atk == ARMOR_UP) {
                return false;
            }
            if (isParryWindow()) {
                Entity src = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
                if (src != null && inFront(src)) {
                    boolean projectile = source.getDirectEntity() != null && source.getDirectEntity() != source.getEntity();
                    if (projectile) {
                        deflect();          // flechas etc. so sao desviadas, sem contra-ataque
                    } else {
                        parry(src);
                    }
                    return false;
                }
            }
            if (atk == GUARD && this.animTicks > 22) {
                amount *= 1.25F;            // recuperacao da guarda: ele fica aberto
            }
            if (atk == STAGGER) {
                amount *= 1.5F;             // atordoado por um PARRY perfeito do jogador
            }
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt) {
            this.lastDamagedTick = this.tickCount;
        }
        return hurt;
    }

    private void deflect() {
        playSound(SoundEvents.SHIELD_BLOCK, 1.5F, 0.8F);
        if (this.level() instanceof ServerLevel sl) {
            Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX() + look.x * 1.2D, getY() + 1.4D, getZ() + look.z * 1.2D, 12, 0.4D, 0.4D, 0.4D, 0.3D);
        }
    }

    private boolean inFront(Entity e) {
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        return (e.getX() - getX()) * look.x + (e.getZ() - getZ()) * look.z > 0.0D;
    }

    /** PARRY: anula o golpe, empurra o atacante e responde com um contra-ataque pesado. */
    private void parry(Entity attacker) {
        playSound(SoundEvents.SHIELD_BLOCK, 2.0F, 0.6F);
        playSound(SoundEvents.ANVIL_LAND, 1.2F, 1.3F);
        if (this.level() instanceof ServerLevel sl) {
            Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
            double x = getX() + look.x * 1.3D;
            double z = getZ() + look.z * 1.3D;
            sl.sendParticles(ParticleTypes.FLASH, x, getY() + 1.4D, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            sl.sendParticles(ParticleTypes.CRIT, x, getY() + 1.4D, z, 30, 0.5D, 0.5D, 0.5D, 0.5D);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, getY() + 1.4D, z, 24, 0.5D, 0.5D, 0.5D, 0.4D);
        }
        if (attacker instanceof LivingEntity le) {
            double dx = le.getX() - getX();
            double dz = le.getZ() - getZ();
            double len = Math.max(Math.sqrt(dx * dx + dz * dz), 0.001D);
            le.knockback(1.8D, -dx / len, -dz / len);
            le.hurtMarked = true;
            le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        }
        if (this.random.nextInt(3) == 0) {
            BossDialogue.say(this, "dialogue.your_bound.guts.parry");
        }
        startAttack(COUNTER);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        ambientFx();
        if (this.perfectCooldown > 0) {
            this.perfectCooldown--;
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
        if (!isArmored() && this.getHealth() <= this.getMaxHealth() * 0.5F) {
            startAttack(ARMOR_UP);
            return;
        }

        double dist = horizontalDistTo(target);
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (dist > 3.2D) {
            if (this.tickCount % 6 == 0 || this.getNavigation().isDone()) {
                this.getNavigation().moveTo(target, 1.0D);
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
        tag.putBoolean("Armored", isArmored());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
        if (tag.getBoolean("Armored")) {
            setArmored(true);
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
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    // ------------------------------------------------------------------ IA de combate

    /** Chamado pelo ritual de invocacao. */
    public void startIntro() {
        this.cooldown = 40;
        startAttack(INTRO);
    }

    private void startAttack(int id) {
        this.lastAttack = id;
        this.dashHit.clear();
        this.quakeHit.clear();
        this.dashPhase = 0;
        this.animTicks = 0;
        setAttack(id);
    }

    private void endAttack() {
        this.dashPhase = 0;
        this.cooldown = isArmored() ? 14 + this.random.nextInt(12) : 24 + this.random.nextInt(14);
        setAttack(NONE);
    }

    private int chooseAttack(double dist) {
        boolean a = isArmored();
        List<int[]> o = new ArrayList<>();
        if (dist <= 5.5D) {
            o.add(new int[]{SMASH, 4});
            o.add(new int[]{SWEEP, 4});
            o.add(new int[]{GUARD, this.tickCount - this.lastDamagedTick <= 80 ? 4 : 1});
            o.add(new int[]{QUAKE, 2});
            if (a) {
                o.add(new int[]{COMBO3, 4});
            }
        } else if (dist <= 12.0D) {
            o.add(new int[]{CHARGE, 4});
            o.add(new int[]{QUAKE, 2});
            if (a) {
                o.add(new int[]{CANNON, 4});
            }
        } else {
            o.add(new int[]{CHARGE, 3});
            if (a) {
                o.add(new int[]{CANNON, 5});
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
        bladeFx();
        switch (atk) {
            case SMASH -> {
                if (t == 0) windupSound();
                if (t <= 20) face(target, 14.0F);
                if (t == 22) lunge(0.35D);
                if (t == 24) smashImpact(3.4D, 4.3D, 16.0F, 1.8F, 5.0D);
            }
            case SWEEP -> {
                if (t == 0) windupSound();
                if (t <= 18) face(target, 14.0F);
                if (t == 22) sweepHit(5.5D, 14.0F, 1.4F);
            }
            case CHARGE -> chargeAttack(t, target);
            case GUARD -> {
                if (t == 0) playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.2F, 0.5F);
                if (t <= 8) face(target, 25.0F);
                if (t == 7) {
                    playSound(SoundEvents.ANVIL_PLACE, 1.5F, 1.8F);   // "tink": a guarda comecou, NAO ataque!
                    if (this.level() instanceof ServerLevel sl) {
                        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
                        sl.sendParticles(ParticleTypes.FLASH, getX() + look.x * 1.2D, getY() + 1.5D, getZ() + look.z * 1.2D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    }
                }
                if (isParryWindow() && this.level() instanceof ServerLevel sl) {
                    Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX() + look.x * 1.2D, getY() + 1.4D, getZ() + look.z * 1.2D, 5, 0.5D, 0.7D, 0.5D, 0.15D);
                    sl.sendParticles(DUST_RED, getX() + look.x * 1.0D, getY() + 1.4D, getZ() + look.z * 1.0D, 3, 0.4D, 0.7D, 0.4D, 0.0D);
                }
            }
            case STAGGER -> {
                if (t == 0) {
                    playSound(SoundEvents.ANVIL_LAND, 1.4F, 0.6F);
                    playSound(SoundEvents.IRON_GOLEM_HURT, 1.4F, 0.5F);
                }
                if (t % 4 == 0 && this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2.2D, getZ(), 5, 0.4D, 0.1D, 0.4D, 0.1D);
                }
            }
            case COUNTER -> {
                if (t <= 3) face(target, 60.0F);
                if (t == 4) {
                    Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
                    arc(position().add(0.0D, 1.1D, 0.0D), look, -30.0D, 3.0D, 160.0D, 14, DUST_GRAY);
                    playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.8F, 0.5F);
                    meleeHit(4.8D, 0.0D, 12.0F, 1.5F);
                }
            }
            case QUAKE -> {
                if (t == 0) windupSound();
                if (t <= 24) face(target, 14.0F);
                if (t == 26) lunge(0.2D);
                if (t >= 28 && t <= 37) quakeRing(t);
            }
            case CANNON -> {
                if (t == 0) playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.2F, 0.6F);
                if (t <= 16) face(target, 25.0F);
                if (t == 16) {
                    Vec3 eye = getEyePosition();
                    this.aimDir = target == null ? Vec3.directionFromRotation(0.0F, getYRot())
                            : target.getEyePosition().subtract(eye).normalize();
                }
                if (t >= 8 && t < 18 && this.level() instanceof ServerLevel sl) {
                    Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
                    sl.sendParticles(ParticleTypes.FLAME, getX() + look.x * 1.2D, getY() + 1.3D, getZ() + look.z * 1.2D, 3, 0.15D, 0.15D, 0.15D, 0.02D);
                }
                if (t == 18) fireCannon();
            }
            case COMBO3 -> {
                if (t == 0) windupSound();
                if (t <= 14 || (t >= 24 && t <= 30) || (t >= 40 && t <= 50)) face(target, 16.0F);
                if (t == 17 || t == 54) lunge(0.4D);
                if (t == 18) smashImpact(3.2D, 4.0D, 14.0F, 1.5F, 4.5D);
                if (t == 34) sweepHit(5.5D, 14.0F, 1.3F);
                if (t == 56) smashImpact(3.6D, 5.0D, 20.0F, 2.0F, 6.0D);
            }
            case INTRO -> {
                if (t <= 40) face(target, 6.0F);
                if (t == 16) BossDialogue.say(this, "dialogue.your_bound.guts.intro" + (1 + this.random.nextInt(3)));
                if (t == 40) {
                    playSound(SoundEvents.ANVIL_LAND, 1.6F, 0.5F);
                    debrisFx(position().add(0.0D, 0.0D, 0.0D), 3.0D);
                }
            }
            case ARMOR_UP -> {
                if (t == 0) {
                    setArmored(true);
                    playSound(SoundEvents.ARMOR_EQUIP_NETHERITE, 2.0F, 0.6F);
                }
                if (t <= 40) face(target, 10.0F);
                if (t == 10) BossDialogue.say(this, "dialogue.your_bound.guts.armor");
                if (t % 6 == 0 && this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.2D, getZ(), 14, 0.6D, 0.9D, 0.6D, 0.3D);
                    sl.sendParticles(DUST_RED, getX(), getY() + 1.2D, getZ(), 14, 0.7D, 1.0D, 0.7D, 0.0D);
                }
                if (t == 30) {
                    playSound(SoundEvents.ENDER_DRAGON_GROWL, 1.6F, 0.6F);
                    playSound(SoundEvents.ANVIL_USE, 1.4F, 0.5F);
                }
            }
            default -> { }
        }
        if (!(this.dashPhase == 1 && atk == CHARGE)) {
            this.getNavigation().stop();
        }
        this.animTicks++;
        if (this.animTicks >= DURATION[atk]) {
            endAttack();
        }
    }

    /** Investida do Mata-Dragao: avanca derrubando tudo e termina com um golpe no chao. */
    private void chargeAttack(int t, @Nullable LivingEntity target) {
        if (t == 0) {
            windupSound();
        }
        if (t <= 18) {
            face(target, 14.0F);
        }
        if (t == 18) {
            this.dashDir = Vec3.directionFromRotation(0.0F, getYRot());
        }
        if (t == 22) {
            this.dashPhase = 1;
            this.dashStart = position();
            this.lastPos = position();
            playSound(SoundEvents.RAVAGER_ROAR, 1.6F, 0.7F);
        }
        if (this.dashPhase == 1) {
            AABB now = getBoundingBox();
            AABB box = now.minmax(now.move(this.lastPos.subtract(position()))).inflate(1.0D, 0.3D, 1.0D);
            for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box, this::isValidVictim)) {
                if (this.dashHit.add(e.getUUID())) {
                    impactFx(e);
                    if (hitVictim(e, 14.0F)) {
                        e.knockback(1.6D, -this.dashDir.x, -this.dashDir.z);
                    }
                }
            }
            fellFoliage(position().add(this.dashDir.scale(1.5D)), 2.8D, 40);
            double travelled = position().subtract(this.dashStart).horizontalDistance();
            if (travelled >= 11.0D || (t > 24 && this.horizontalCollision) || t >= 36) {
                this.dashPhase = 2;
                setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
                smashImpact(2.6D, 4.2D, 14.0F, 1.6F, 5.0D);
            } else {
                this.lastPos = position();
                setDeltaMovement(this.dashDir.x * 1.05D, getDeltaMovement().y, this.dashDir.z * 1.05D);
                this.hasImpulse = true;
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.3D, getZ(), 3, 0.3D, 0.1D, 0.3D, 0.02D);
                }
            }
        }
    }

    private void quakeRing(int t) {
        if (t == 28) {
            playSound(SoundEvents.GENERIC_EXPLODE, 1.4F, 0.6F);
            fellFoliage(position(), 5.0D, 40);
        }
        double r = (t - 27) * 0.95D;
        if (this.level() instanceof ServerLevel sl) {
            BlockState bs = sl.getBlockState(blockPosition().below());
            if (bs.isAir()) {
                bs = net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
            }
            for (int i = 0; i < 20; i++) {
                double ang = Math.PI * 2.0D * i / 20.0D;
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, bs), getX() + Math.cos(ang) * r,
                        getY() + 0.2D, getZ() + Math.sin(ang) * r, 3, 0.1D, 0.1D, 0.1D, 0.2D);
            }
        }
        AABB box = getBoundingBox().inflate(r + 1.5D, 1.0D, r + 1.5D);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box, this::isValidVictim)) {
            double dx = e.getX() - getX();
            double dz = e.getZ() - getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d >= r - 1.1D && d <= r + 0.5D && this.quakeHit.add(e.getUUID())) {
                impactFx(e);
                if (hitVictim(e, 12.0F)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0.0D, 0.7D, 0.0D));
                    e.hurtMarked = true;
                }
            }
        }
    }

    private void fireCannon() {
        playSound(SoundEvents.GENERIC_EXPLODE, 1.2F, 1.6F);
        Vec3 start = getEyePosition().add(this.aimDir.scale(1.0D));
        Vec3 end = start.add(this.aimDir.scale(26.0D));
        BlockHitResult br = this.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 impact = br.getType() == HitResult.Type.MISS ? end : br.getLocation();
        double best = start.distanceToSqr(impact);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, new AABB(start, impact).inflate(1.5D), this::isValidVictim)) {
            Optional<Vec3> hit = e.getBoundingBox().inflate(0.4D).clip(start, impact);
            if (hit.isPresent() && start.distanceToSqr(hit.get()) < best) {
                best = start.distanceToSqr(hit.get());
                impact = hit.get();
            }
        }
        if (this.level() instanceof ServerLevel sl) {
            double len = Math.sqrt(best);
            for (double s = 0.5D; s < len; s += 0.6D) {
                Vec3 p = start.add(this.aimDir.scale(s));
                sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
                sl.sendParticles(ParticleTypes.SMOKE, p.x, p.y, p.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
            }
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, impact.x, impact.y, impact.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, impact.x, impact.y, impact.z, 20, 1.2D, 0.8D, 1.2D, 0.05D);
        }
        areaHit(impact, 3.5D, 15.0F, 1.4F);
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

    /** Golpe pesado a frente: dano em area, detritos e derruba arvores/folhas. */
    /** Golpe do Guts. Se o jogador acabou de levantar o escudo (PARRY perfeito), o golpe falha e o Guts ATORDOA. */
    private boolean hitVictim(LivingEntity e, float baseDamage) {
        if (e instanceof Player p && this.perfectCooldown <= 0 && getAttack() != STAGGER && p.isBlocking()
                && p.getTicksUsingItem() <= 12) {
            Vec3 view = p.getViewVector(1.0F);
            double dx = getX() - p.getX();
            double dz = getZ() - p.getZ();
            if (view.x * dx + view.z * dz > 0.0D) {
                perfectBlock(p);
                return false;
            }
        }
        return e.hurt(this.damageSources().mobAttack(this), scaled(baseDamage));
    }

    private void perfectBlock(Player p) {
        this.perfectCooldown = 100;
        p.displayClientMessage(Component.translatable("power.your_bound.parry"), true);
        playSound(SoundEvents.SHIELD_BLOCK, 2.0F, 0.6F);
        playSound(SoundEvents.ANVIL_PLACE, 1.4F, 1.2F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLASH, p.getX(), p.getY() + 1.4D, p.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            sl.sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.4D, p.getZ(), 30, 0.6D, 0.6D, 0.6D, 0.5D);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.4D, p.getZ(), 20, 0.6D, 0.6D, 0.6D, 0.4D);
        }
        setDeltaMovement(getDeltaMovement().add(0.0D, 0.0D, 0.0D));
        startAttack(STAGGER);
    }

    private void smashImpact(double forward, double radius, float dmg, float knock, double foliageRadius) {
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        Vec3 impact = position().add(look.scale(forward));
        arc(position().add(0.0D, 1.1D, 0.0D), look, 90.0D, 3.0D, 150.0D, 14, isArmored() ? DUST_RED : DUST_GRAY);
        debrisFx(impact, radius);
        playSound(SoundEvents.GENERIC_EXPLODE, 1.3F, 0.7F);
        areaHit(impact, radius, dmg, knock);
        fellFoliage(impact, foliageRadius, 90);
    }

    private void sweepHit(double reach, float dmg, float knock) {
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        arc(position().add(0.0D, 1.0D, 0.0D), look, 0.0D, reach * 0.8D, 180.0D, 24, isArmored() ? DUST_RED : DUST_GRAY);
        arc(position().add(0.0D, 1.6D, 0.0D), look, 0.0D, reach * 0.55D, 180.0D, 18, DUST_GRAY);
        if (this.level() instanceof ServerLevel sl) {
            Vec3 p = position().add(0.0D, 1.1D, 0.0D).add(look.scale(reach * 0.7D));
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 2, 0.8D, 0.2D, 0.8D, 0.0D);
        }
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.8F, 0.5F);
        meleeHit(reach, 0.0D, dmg, knock);
        fellFoliage(position().add(look.scale(3.0D)), 6.0D, 90);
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
            impactFx(e);
            if (hitVictim(e, baseDamage)) {
                e.knockback(knock, Mth.sin(getYRot() * Mth.DEG_TO_RAD), -Mth.cos(getYRot() * Mth.DEG_TO_RAD));
            }
        }
    }

    private void areaHit(Vec3 center, double radius, float dmg, float knock) {
        AABB box = new AABB(center.x - radius, center.y - 2.0D, center.z - radius, center.x + radius, center.y + 3.0D, center.z + radius);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box, this::isValidVictim)) {
            double dx = e.getX() - center.x;
            double dz = e.getZ() - center.z;
            if (Math.sqrt(dx * dx + dz * dz) - e.getBbWidth() * 0.5D > radius) {
                continue;
            }
            impactFx(e);
            if (hitVictim(e, dmg)) {
                double ex = e.getX() - getX();
                double ez = e.getZ() - getZ();
                double len = Math.max(Math.sqrt(ex * ex + ez * ez), 0.001D);
                e.knockback(knock, -ex / len, -ez / len);
            }
        }
    }

    /** Derruba troncos e folhas ao redor (respeita a regra mobGriefing). Retorna quantos blocos quebrou. */
    private int fellFoliage(Vec3 center, double radius, int maxBlocks) {
        if (!(this.level() instanceof ServerLevel sl) || !sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return 0;
        }
        int r = (int) Math.ceil(radius);
        BlockPos c = BlockPos.containing(center);
        int n = 0;
        for (int pass = 0; pass < 2; pass++) {
            for (int dy = -1; dy <= r + 2 && n < maxBlocks; dy++) {
                for (int dx = -r; dx <= r && n < maxBlocks; dx++) {
                    for (int dz = -r; dz <= r && n < maxBlocks; dz++) {
                        BlockPos p = c.offset(dx, dy, dz);
                        double ddx = p.getX() + 0.5D - center.x;
                        double ddz = p.getZ() + 0.5D - center.z;
                        if (ddx * ddx + ddz * ddz > radius * radius) {
                            continue;
                        }
                        BlockState s = sl.getBlockState(p);
                        if (pass == 0 && s.is(BlockTags.LOGS)) {
                            sl.destroyBlock(p, true);
                            n++;
                        } else if (pass == 1 && s.is(BlockTags.LEAVES)) {
                            sl.destroyBlock(p, false);
                            n++;
                        }
                    }
                }
            }
        }
        return n;
    }

    private void debrisFx(Vec3 c, double radius) {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        BlockState bs = sl.getBlockState(BlockPos.containing(c).below());
        if (bs.isAir()) {
            bs = net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
        }
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, bs), c.x, c.y + 0.4D, c.z, (int) (radius * 14),
                radius * 0.5D, 0.3D, radius * 0.5D, 0.3D);
        sl.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.6D, c.z, 2, radius * 0.3D, 0.2D, radius * 0.3D, 0.0D);
        sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 0.5D, c.z, (int) (radius * 3), radius * 0.4D, 0.3D, radius * 0.4D, 0.02D);
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        arc(c.add(0.0D, 0.15D, 0.0D), look, 0.0D, radius, 330.0D, 36, DUST_GRAY);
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

    private void bladeFx() {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        double bx = getX() + look.x * 1.3D;
        double bz = getZ() + look.z * 1.3D;
        sl.sendParticles(isArmored() ? DUST_RED : DUST_GRAY, bx, getY() + 1.5D, bz, 4, 0.7D, 0.8D, 0.7D, 0.0D);
        sl.sendParticles(ParticleTypes.SMOKE, bx, getY() + 1.6D, bz, 2, 0.6D, 0.6D, 0.6D, 0.02D);
        if (this.animTicks % 3 == 0) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, bx, getY() + 1.4D, bz, 2, 0.6D, 0.6D, 0.6D, 0.1D);
        }
    }

    private void impactFx(LivingEntity e) {
        if (this.level() instanceof ServerLevel sl) {
            double y = e.getY() + e.getBbHeight() * 0.6D;
            sl.sendParticles(ParticleTypes.CRIT, e.getX(), y, e.getZ(), 18, 0.4D, 0.4D, 0.4D, 0.4D);
            sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, e.getX(), y, e.getZ(), 6, 0.3D, 0.3D, 0.3D, 0.1D);
            sl.sendParticles(DUST_RED, e.getX(), y, e.getZ(), 10, 0.4D, 0.5D, 0.4D, 0.0D);
        }
    }

    private void ambientFx() {
        if (this.tickCount % 4 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(isArmored() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.ASH, getX(), getY() + 1.3D, getZ(), 2, 0.6D, 0.9D, 0.6D, 0.01D);
        }
    }

    private float scaled(float base) {
        float diff = switch (this.level().getDifficulty()) {
            case PEACEFUL, EASY -> 0.7F;
            case NORMAL -> 1.0F;
            case HARD -> 1.3F;
        };
        return base * diff * (isArmored() ? 1.15F : 1.0F);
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
        playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.2F, 0.5F);
    }

    private double horizontalDistTo(LivingEntity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
}
