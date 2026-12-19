package com.yourbound.entity;

import com.yourbound.registry.ModEntities;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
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
 * Haruta Shigemo - lutador covarde. Tem 6 MILAGRES: ao morrer, volta com 15 de vida (a 7a morte e definitiva).
 * Luta com a katana de vida propria (LivingSwordEntity): golpes no corpo a corpo, arremesso, soco sem espada
 * e o Quebra-Queixo (ultimate feito pela espada ja arremessada). Todos os golpes sao bloqueaveis,
 * mas gastam o DOBRO de durabilidade do escudo.
 */
public class HarutaEntity extends Monster {
    public static final int NONE = 0;
    public static final int STAB = 1;
    public static final int SLASH2 = 2;
    public static final int THROW = 3;
    public static final int PUNCH = 4;
    public static final int CALL = 5;
    public static final int ULT = 6;
    public static final int MIRACLE = 7;
    public static final int INTRO = 8;
    public static final int[] DURATION = {0, 34, 44, 30, 40, 24, 52, 56, 50};
    public static final int MAX_MIRACLES = 6;

    private static final EntityDataAccessor<Integer> DATA_ATTACK =
            SynchedEntityData.defineId(HarutaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SWORD =
            SynchedEntityData.defineId(HarutaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_MIRACLES =
            SynchedEntityData.defineId(HarutaEntity.class, EntityDataSerializers.INT);

    private static final DustParticleOptions DUST_PURPLE = new DustParticleOptions(new Vector3f(0.72F, 0.35F, 1.0F), 1.3F);
    private static final DustParticleOptions DUST_GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.3F), 1.4F);

    private final ServerBossEvent bossEvent = new ServerBossEvent(nameWithMiracles(MAX_MIRACLES),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    private int animTicks = 0;
    private int cooldown = 30;
    private int ultCooldown = 500;
    private int lastAttack = NONE;
    private int miraclesUsed = 0;
    private int swordOutTicks = 0;
    private int missingSwordTicks = 0;
    private UUID swordId = null;
    private boolean backstab = false;

    public HarutaEntity(EntityType<? extends HarutaEntity> type, Level level) {
        super(type, level);
        this.xpReward = 300;
        this.setPersistenceRequired();
    }

    private static Component nameWithMiracles(int left) {
        return Component.translatable("entity.your_bound.haruta_shigemo", left);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 90.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2D)
                .add(Attributes.ARMOR, 2.0D);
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
        this.entityData.define(DATA_SWORD, true);
        this.entityData.define(DATA_MIRACLES, 0);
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

    public boolean hasSword() {
        return this.entityData.get(DATA_SWORD);
    }

    private void setHasSword(boolean v) {
        this.entityData.set(DATA_SWORD, v);
    }

    public int getMiraclesUsed() {
        return this.entityData.get(DATA_MIRACLES);
    }

    public int getAnimTicks() {
        return this.animTicks;
    }

    /** A espada so ataca sozinha enquanto o Haruta nao esta no meio de um milagre. */
    public boolean isSwordAggressive() {
        return getAttack() != MIRACLE;
    }

    // ------------------------------------------------------------------ ciclo de vida

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.animTicks++;
            if (this.tickCount % 3 == 0) {
                this.level().addParticle(DUST_PURPLE, getRandomX(0.6D), getY() + this.random.nextDouble() * 2.0D,
                        getRandomZ(0.6D), 0.0D, 0.02D, 0.0D);
            }
            if (getAttack() == MIRACLE && this.tickCount % 2 == 0) {
                this.level().addParticle(ParticleTypes.ENCHANT, getRandomX(1.0D), getY() + this.random.nextDouble() * 2.5D,
                        getRandomZ(1.0D), 0.0D, 0.1D, 0.0D);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) {
            return super.hurt(source, amount);
        }
        if (getAttack() == MIRACLE || getAttack() == INTRO) {
            return false;
        }
        if (isAlive() && amount > 0.0F && getHealth() - amount <= 0.0F && this.miraclesUsed < MAX_MIRACLES
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            miracle();
            return false;
        }
        return super.hurt(source, amount);
    }

    private void miracle() {
        this.miraclesUsed++;
        this.entityData.set(DATA_MIRACLES, this.miraclesUsed);
        setHealth(15.0F);
        this.bossEvent.setName(nameWithMiracles(MAX_MIRACLES - this.miraclesUsed));
        this.cooldown = 30;
        startAttack(MIRACLE);
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.0D, getZ(), 40, 0.6D, 1.0D, 0.6D, 0.08D);
            sl.sendParticles(DUST_PURPLE, getX(), getY() + 1.0D, getZ(), 40, 0.8D, 1.0D, 0.8D, 0.0D);
            LivingSwordEntity s = findSword();
            if (s != null) {
                s.discard();
            }
        }
        super.die(source);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        swordUpkeep();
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

        boolean sword = hasSword();
        double dist = horizontalDistTo(target);
        this.getLookControl().setLookAt(target, 40.0F, 40.0F);

        if (this.cooldown > 0 && dist < 4.0D) {
            retreat(target);       // covarde: se afasta quando o jogador chega perto
        } else if (this.cooldown > 0 && dist > (sword ? 9.0D : 8.0D)) {
            if (this.tickCount % 5 == 0 || this.getNavigation().isDone()) {
                this.getNavigation().moveTo(target, 1.1D);
            }
        } else if (this.cooldown <= 0 && sword && dist > 4.0D && dist < 7.0D) {
            this.getNavigation().stop();
        } else if (this.cooldown <= 0 && dist > 4.0D && dist <= 9.0D && sword) {
            if (this.tickCount % 5 == 0) {
                this.getNavigation().moveTo(target, 1.2D);
            }
        } else if (this.cooldown > 0) {
            this.getNavigation().stop();
        }

        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }
        Vec3 view = target.getViewVector(1.0F);
        Vec3 toMe = position().subtract(target.position()).normalize();
        this.backstab = view.dot(toMe) < 0.0D;
        int next = chooseAttack(dist);
        if (next != NONE) {
            startAttack(next);
        } else {
            this.cooldown = 6;
        }
    }

    private void retreat(LivingEntity target) {
        if (this.tickCount % 8 == 0 || this.getNavigation().isDone()) {
            Vec3 away = LandRandomPos.getPosAway(this, 10, 5, target.position());
            if (away != null) {
                this.getNavigation().moveTo(away.x, away.y, away.z, 1.35D);
            }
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
        this.bossEvent.setName(name != null ? this.getDisplayName() : nameWithMiracles(MAX_MIRACLES - this.miraclesUsed));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MiraclesUsed", this.miraclesUsed);
        tag.putBoolean("HasSword", hasSword());
        if (this.swordId != null) {
            tag.putUUID("SwordId", this.swordId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.miraclesUsed = tag.getInt("MiraclesUsed");
        this.entityData.set(DATA_MIRACLES, this.miraclesUsed);
        setHasSword(!tag.contains("HasSword") || tag.getBoolean("HasSword"));
        if (tag.hasUUID("SwordId")) {
            this.swordId = tag.getUUID("SwordId");
        }
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        } else {
            this.bossEvent.setName(nameWithMiracles(MAX_MIRACLES - this.miraclesUsed));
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
        return SoundEvents.EVOKER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.EVOKER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.EVOKER_DEATH;
    }

    // ------------------------------------------------------------------ espada

    @Nullable
    private LivingSwordEntity findSword() {
        if (this.swordId != null && this.level() instanceof ServerLevel sl) {
            Entity e = sl.getEntity(this.swordId);
            if (e instanceof LivingSwordEntity s && !s.isRemoved()) {
                return s;
            }
        }
        return null;
    }

    private void swordUpkeep() {
        if (hasSword()) {
            this.swordOutTicks = 0;
            this.missingSwordTicks = 0;
            return;
        }
        LivingSwordEntity s = findSword();
        if (s == null) {
            if (++this.missingSwordTicks > 60) {
                setHasSword(true);
                this.swordId = null;
            }
        } else {
            this.missingSwordTicks = 0;
            this.swordOutTicks++;
        }
    }

    /** Chamado pela espada quando ela volta para a mao dele. */
    public void catchSword(LivingSwordEntity sword) {
        sword.discard();
        this.swordId = null;
        setHasSword(true);
        playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.2F, 1.0F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(DUST_PURPLE, getX(), getY() + 1.3D, getZ(), 14, 0.5D, 0.5D, 0.5D, 0.0D);
        }
    }

    // ------------------------------------------------------------------ IA de combate

    /** Chamado pelo ritual de invocacao. */
    public void startIntro() {
        this.cooldown = 20;
        startAttack(INTRO);
    }

    private void startAttack(int id) {
        this.lastAttack = id;
        this.animTicks = 0;
        setAttack(id);
    }

    private void endAttack() {
        int base = 16 + this.random.nextInt(12);
        this.cooldown = Math.max(6, base - 2 * this.miraclesUsed);
        setAttack(NONE);
    }

    private int chooseAttack(double dist) {
        boolean sword = hasSword();
        List<int[]> o = new ArrayList<>();
        if (sword) {
            if (dist <= 4.6D) {
                o.add(new int[]{STAB, this.backstab ? 8 : 4});
                o.add(new int[]{SLASH2, 3});
            } else if (dist <= 8.0D) {
                o.add(new int[]{STAB, this.backstab ? 6 : 3});
                o.add(new int[]{THROW, 3});
            } else if (dist <= 24.0D) {
                o.add(new int[]{THROW, 4});
            }
        } else {
            LivingSwordEntity s = findSword();
            if (this.ultCooldown <= 0 && s != null && s.canJaw() && dist <= 24.0D && this.random.nextFloat() < 0.7F) {
                return ULT;
            }
            if (dist <= 3.4D) {
                o.add(new int[]{PUNCH, 5});
            }
            if (s != null && this.swordOutTicks > 300) {
                o.add(new int[]{CALL, 4});
            }
        }
        if (o.isEmpty()) {
            return NONE;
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
        if (atk != MIRACLE && atk != INTRO) {
            attackFx();
        }
        switch (atk) {
            case STAB -> {
                if (t == 0) windupSound();
                if (t <= 10 || t == 15) face(target, 35.0F);
                if (t == 9 || t == 15) lunge(0.8D);
                if (t == 12 || t == 18) {
                    Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
                    lineFx(position().add(0.0D, 1.3D, 0.0D), look, 4.4D);
                    playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.2F, 1.3F);
                    meleeHit(4.2D, 0.75D, 6.0F, 0.5F);
                }
            }
            case SLASH2 -> {
                if (t == 0) windupSound();
                if (t <= 10 || (t >= 16 && t <= 22)) face(target, 30.0F);
                if (t == 11 || t == 25) lunge(0.5D);
                if (t == 12) slash(-35.0D, 7.0F);
                if (t == 26) slash(35.0D, 7.0F);
            }
            case THROW -> {
                if (t == 0) windupSound();
                if (t <= 15) face(target, 35.0F);
                if (t == 16) throwSword(target);
            }
            case PUNCH -> {
                if (t == 0) playSound(SoundEvents.PLAYER_ATTACK_WEAK, 1.0F, 1.0F);
                if (t <= 7 || (t >= 10 && t <= 15) || (t >= 20 && t <= 27)) face(target, 35.0F);
                if (t == 7 || t == 15) lunge(0.35D);
                if (t == 27) lunge(0.5D);
                if (t == 8 || t == 16) punch(4.0F, 0.4F);
                if (t == 28) punch(6.5F, 1.1F);
            }
            case CALL -> {
                if (t <= 6) face(target, 30.0F);
                if (t == 4) {
                    LivingSwordEntity s = findSword();
                    if (s != null) {
                        s.recall();
                        playSound(SoundEvents.ENDER_EYE_LAUNCH, 1.2F, 1.4F);
                    }
                }
            }
            case ULT -> ultimate(t, target);
            case MIRACLE -> miracleTick(t);
            case INTRO -> {
                if (t == 0) playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 1.4F);
                if (t <= 30) face(target, 20.0F);
                if (t == 10) BossDialogue.say(this, "dialogue.your_bound.haruta_shigemo.intro" + (1 + this.random.nextInt(3)));
                if (t == 14 && this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY() + 1.2D, getZ(), 25, 0.6D, 1.0D, 0.6D, 0.3D);
                }
            }
            default -> { }
        }
        this.getNavigation().stop();
        this.animTicks++;
        if (this.animTicks >= DURATION[atk]) {
            endAttack();
        }
    }

    private void ultimate(int t, @Nullable LivingEntity target) {
        LivingSwordEntity s = findSword();
        if (t == 0) {
            if (s == null || !s.canJaw()) {
                this.animTicks = DURATION[ULT];
                return;
            }
            this.ultCooldown = 800;
            playSound(SoundEvents.BEACON_ACTIVATE, 1.5F, 1.8F);
        }
        if (t <= 10) face(target, 25.0F);
        if (t == 10 && s != null && s.canJaw()) {
            s.beginJaw();
        }
        if (t % 2 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(DUST_PURPLE, getX(), getY() + 2.2D, getZ(), 6, 0.3D, 0.8D, 0.3D, 0.0D);
            sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.5D, getZ(), 10, 0.5D, 1.0D, 0.5D, 0.5D);
        }
    }

    private void miracleTick(int t) {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        this.getNavigation().stop();
        if (t == 0) {
            playSound(SoundEvents.TOTEM_USE, 1.5F, 1.0F);
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY() + 1.0D, getZ(), 80, 0.6D, 1.0D, 0.6D, 0.5D);
        }
        if (t % 3 == 0) {
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + (t / 56.0D) * 3.0D, getZ(), 3, 0.4D, 0.1D, 0.4D, 0.02D);
            sl.sendParticles(DUST_GOLD, getX(), getY() + 1.0D, getZ(), 6, 0.6D, 1.0D, 0.6D, 0.0D);
        }
        if (t == 20) {
            Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
            arc(position().add(0.0D, 0.2D, 0.0D), look, 0.0D, 2.5D, 330.0D, 32, DUST_GOLD);
            arc(position().add(0.0D, 1.0D, 0.0D), look, 90.0D, 2.2D, 330.0D, 32, DUST_PURPLE);
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY() + 1.2D, getZ(), 60, 0.8D, 1.2D, 0.8D, 0.4D);
            sl.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 1.5D, getZ(), 50, 1.2D, 1.2D, 1.2D, 1.0D);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.8F);
        }
        if (t == 40) {
            sl.sendParticles(ParticleTypes.FLASH, getX(), getY() + 1.5D, getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            playSound(SoundEvents.PLAYER_LEVELUP, 1.5F, 0.7F);
        }
    }

    private void throwSword(@Nullable LivingEntity target) {
        if (target == null || !(this.level() instanceof ServerLevel sl)) {
            return;
        }
        LivingSwordEntity s = new LivingSwordEntity(ModEntities.SWORD.get(), sl);
        s.setOwner(this);
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        s.setPos(getX() + look.x * 0.9D, getY() + 1.4D, getZ() + look.z * 0.9D);
        s.throwAt(target.getEyePosition());
        sl.addFreshEntity(s);
        this.swordId = s.getUUID();
        setHasSword(false);
        this.swordOutTicks = 0;
        playSound(SoundEvents.TRIDENT_THROW, 1.5F, 0.8F);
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

    /** Dano escalado pela dificuldade. */
    public float scaled(float base) {
        float diff = switch (this.level().getDifficulty()) {
            case PEACEFUL, EASY -> 0.7F;
            case NORMAL -> 1.0F;
            case HARD -> 1.3F;
        };
        return base * diff;
    }

    private void slash(double thetaDeg, float dmg) {
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        Vec3 center = position().add(0.0D, 1.0D, 0.0D).add(look.scale(0.4D));
        arc(center, look, thetaDeg, 2.6D, 150.0D, 13, DUST_PURPLE);
        if (this.level() instanceof ServerLevel sl) {
            Vec3 p = center.add(look.scale(2.2D));
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.9F);
        meleeHit(3.8D, 0.2D, dmg, 0.8F);
    }

    private void punch(float dmg, float knock) {
        playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.1F, 1.0F + this.random.nextFloat() * 0.3F);
        meleeHit(2.9D, 0.3D, dmg, knock);
    }

    private void meleeHit(double reach, double minDot, float baseDamage, float knock) {
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        AABB area = getBoundingBox().inflate(reach, 1.5D, reach);
        float mult = this.backstab ? 1.3F : 1.0F;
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
            if (CombatUtil.hit(e, this.damageSources().mobAttack(this), scaled(baseDamage * mult))) {
                e.knockback(knock, Mth.sin(getYRot() * Mth.DEG_TO_RAD), -Mth.cos(getYRot() * Mth.DEG_TO_RAD));
            }
            impactFx(e);
        }
    }

    private void impactFx(LivingEntity e) {
        if (this.level() instanceof ServerLevel sl) {
            double y = e.getY() + e.getBbHeight() * 0.6D;
            sl.sendParticles(ParticleTypes.CRIT, e.getX(), y, e.getZ(), 16, 0.35D, 0.4D, 0.35D, 0.35D);
            sl.sendParticles(DUST_PURPLE, e.getX(), y, e.getZ(), 10, 0.4D, 0.4D, 0.4D, 0.0D);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), y, e.getZ(), 8, 0.4D, 0.4D, 0.4D, 0.2D);
        }
    }

    private void attackFx() {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        Vec3 look = Vec3.directionFromRotation(0.0F, getYRot());
        double bx = getX() + look.x * 1.0D;
        double bz = getZ() + look.z * 1.0D;
        sl.sendParticles(DUST_PURPLE, bx, getY() + 1.3D, bz, 3, 0.5D, 0.5D, 0.5D, 0.0D);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, bx, getY() + 1.3D, bz, 1, 0.5D, 0.5D, 0.5D, 0.05D);
    }

    private void ambientFx() {
        if (this.tickCount % 4 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 1.6D, getZ(), 2, 0.5D, 0.6D, 0.5D, 0.3D);
        }
    }

    private void lineFx(Vec3 from, Vec3 dir, double length) {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        for (double s = 0.8D; s <= length; s += 0.4D) {
            Vec3 p = from.add(dir.scale(s));
            sl.sendParticles(DUST_PURPLE, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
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
        playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 1.0F);
    }

    private double horizontalDistTo(LivingEntity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
}
