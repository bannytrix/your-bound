package com.yourbound.client;

import com.yourbound.entity.OkitaEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Modelo de jogador da Okita (skin 64x64) com poses por ataque.
 * Cada ataque tem uma linha do tempo de poses (keyframes) que acompanha os mesmos ticks do servidor.
 * A katana e orientada separadamente (bladeX/Y/Z) pela KatanaLayer.
 */
public class OkitaModel extends PlayerModel<OkitaEntity> {
    private static final float D = (float) (Math.PI / 180.0);

    /** Rotacao da katana (radianos): X = inclinacao (negativo = ponta para cima), Y = lado, Z = giro da lamina. */
    public float bladeX, bladeY, bladeZ;

    private record Pose(float rax, float ray, float raz, float lax, float lay, float laz,
                        float bel, float baz, float bro, float by, float rlx, float llx) {
        Pose mix(Pose o, float s) {
            return new Pose(l(rax, o.rax, s), l(ray, o.ray, s), l(raz, o.raz, s),
                    l(lax, o.lax, s), l(lay, o.lay, s), l(laz, o.laz, s),
                    l(bel, o.bel, s), l(baz, o.baz, s), l(bro, o.bro, s),
                    l(by, o.by, s), l(rlx, o.rlx, s), l(llx, o.llx, s));
        }

        private static float l(float a, float b, float s) {
            return a + (b - a) * s;
        }
    }

    private record Key(int t, Pose pose) {}

    private static Pose p(float rax, float ray, float raz, float lax, float lay, float laz,
                          float bel, float baz, float bro, float by, float rlx, float llx) {
        return new Pose(rax, ray, raz, lax, lay, laz, bel, baz, bro, by, rlx, llx);
    }

    private static Key k(int t, Pose pose) {
        return new Key(t, pose);
    }

    // angulos em GRAUS (mesma convencao do MusashiModel)
    private static final Pose READY  = p(-45, -20, 0,   -45, 20, 0,    25, 0, 0,      0, -14, 14);
    private static final Pose PULL   = p(-30, 35, 0,    -35, -10, 0,   5, 0, 90,     28, -30, 25);   // espada no quadril, ponta a frente
    private static final Pose PULL2  = p(-55, 15, 0,    -50, 0, 0,     5, 0, 90,     14, -34, 28);
    private static final Pose THR    = p(-92, -8, 0,    -85, 10, 0,    0, 0, 90,    -14, -45, 35);   // estocada
    private static final Pose WUH    = p(-165, -8, 20,  -140, 18, -10, 100, 20, 0,   18, -25, 22);
    private static final Pose WUHL   = p(-165, -40, -10, -140, -10, -20, 100, -20, 0, -18, -22, 25);
    private static final Pose CUT    = p(-75, -30, -5,  -70, 28, 0,    -20, -25, 0,  -22, -35, 25);
    private static final Pose CUTR   = p(-75, 5, 20,    -70, 28, 0,    -20, 30, 0,    20, -22, 25);
    private static final Pose FOLLOW = p(-40, -20, 0,   -40, 20, 0,    -50, -35, 0,  -28, -35, 25);
    private static final Pose CROUCH = p(-25, 45, 10,   -20, -30, 0,   -10, 70, -90,  40, -40, 40);  // shukuchi: preparo
    private static final Pose LUNGE  = p(-88, -10, 0,   -80, 10, 0,    0, 0, 90,     -18, -55, 40);  // shukuchi: avanco
    private static final Pose DDG    = p(-10, 40, 25,   -10, -40, -25, 0, 60, -90,     0, -35, 35);  // desvio
    private static final Pose STG    = p(-15, -5, 0,    -15, 5, 0,     -70, 0, 0,      0, -8, 8);     // tonta
    private static final Pose EU     = p(-150, 20, 0,   -150, -20, 0,  80, 0, 0,       0, -10, 10);  // poder

    private static final Key[][] TIMELINES = new Key[9][];

    static {
        TIMELINES[OkitaEntity.THRUST] = new Key[]{k(0, READY), k(6, PULL), k(11, PULL), k(12, THR), k(14, PULL2),
                k(15, THR), k(17, PULL2), k(18, THR), k(24, THR), k(40, READY)};
        TIMELINES[OkitaEntity.RUSH] = new Key[]{k(0, READY), k(4, WUH), k(7, WUH), k(8, CUT), k(10, WUHL), k(11, WUHL),
                k(12, CUTR), k(14, WUH), k(15, WUH), k(16, CUT), k(18, WUHL), k(19, WUHL), k(20, CUTR),
                k(22, WUH), k(23, WUH), k(24, CUT), k(30, CUT), k(44, READY)};
        TIMELINES[OkitaEntity.SHUKUCHI] = new Key[]{k(0, READY), k(8, CROUCH), k(10, CROUCH), k(12, LUNGE),
                k(20, LUNGE), k(22, CUT), k(26, FOLLOW), k(36, READY)};
        TIMELINES[OkitaEntity.SANDAN2] = new Key[]{k(0, READY), k(6, PULL), k(11, PULL), k(12, THR), k(14, PULL2),
                k(15, THR), k(17, PULL2), k(18, THR), k(21, PULL2), k(27, PULL), k(33, PULL), k(34, THR), k(36, PULL2),
                k(37, THR), k(39, PULL2), k(40, THR), k(48, THR), k(64, READY)};
        TIMELINES[OkitaEntity.DODGE] = new Key[]{k(0, READY), k(3, DDG), k(7, DDG), k(10, READY)};
        TIMELINES[OkitaEntity.STAGGER] = new Key[]{k(0, READY), k(5, STG), k(30, STG), k(36, READY)};
        TIMELINES[OkitaEntity.INTRO] = new Key[]{k(0, READY), k(8, EU), k(26, EU), k(34, CROUCH), k(40, CROUCH), k(48, READY), k(50, READY)};
        TIMELINES[OkitaEntity.POWERUP] = new Key[]{k(0, READY), k(10, EU), k(22, EU), k(40, READY)};
    }

    public OkitaModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    private static Pose sample(Key[] keys, float t) {
        if (t <= keys[0].t()) {
            return keys[0].pose();
        }
        for (int i = 0; i < keys.length - 1; i++) {
            Key a = keys[i];
            Key b = keys[i + 1];
            if (t < b.t()) {
                float s = (t - a.t()) / (float) (b.t() - a.t());
                s = s * s * (3.0F - 2.0F * s);
                return a.pose().mix(b.pose(), s);
            }
        }
        return keys[keys.length - 1].pose();
    }

    @Override
    public void setupAnim(OkitaEntity e, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        int atk = e.isDeadOrDying() ? OkitaEntity.NONE : e.getAttack();
        Key[] keys = atk > 0 && atk < TIMELINES.length ? TIMELINES[atk] : null;
        Pose pose;
        boolean legs;
        if (keys == null) {
            pose = READY;
            legs = false;
        } else {
            float partial = ageInTicks - e.tickCount;
            pose = sample(keys, e.getAnimTicks() + partial);
            legs = true;
        }

        float sway = Mth.sin(ageInTicks * 0.09F) * 0.03F;
        float by = pose.by() * D;
        this.body.yRot = by;
        this.rightArm.z = Mth.sin(by) * 5.0F;
        this.rightArm.x = -Mth.cos(by) * 5.0F;
        this.leftArm.z = -Mth.sin(by) * 5.0F;
        this.leftArm.x = Mth.cos(by) * 5.0F;
        this.rightArm.xRot = pose.rax() * D + sway;
        this.rightArm.yRot = pose.ray() * D + by;
        this.rightArm.zRot = pose.raz() * D;
        this.leftArm.xRot = pose.lax() * D + sway;
        this.leftArm.yRot = pose.lay() * D + by;
        this.leftArm.zRot = pose.laz() * D;
        if (legs) {
            this.rightLeg.xRot = pose.rlx() * D;
            this.leftLeg.xRot = pose.llx() * D;
            this.rightLeg.yRot = 0.0F;
            this.leftLeg.yRot = 0.0F;
        }

        this.bladeX = -pose.bel() * D;
        this.bladeY = pose.baz() * D;
        this.bladeZ = pose.bro() * D;

        // as camadas externas da skin copiam as partes principais
        this.leftPants.copyFrom(this.leftLeg);
        this.rightPants.copyFrom(this.rightLeg);
        this.leftSleeve.copyFrom(this.leftArm);
        this.rightSleeve.copyFrom(this.rightArm);
        this.jacket.copyFrom(this.body);
        this.hat.copyFrom(this.head);
    }
}
