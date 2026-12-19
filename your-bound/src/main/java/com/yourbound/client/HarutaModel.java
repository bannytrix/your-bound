package com.yourbound.client;

import com.yourbound.entity.HarutaEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Modelo de jogador da Okita (skin 64x64) com poses por ataque.
 * Cada ataque tem uma linha do tempo de poses (keyframes) que acompanha os mesmos ticks do servidor.
 * A katana e orientada separadamente (bladeX/Y/Z) pela KatanaLayer.
 */
public class HarutaModel extends PlayerModel<HarutaEntity> {
    private static final float D = (float) (Math.PI / 180.0);

    /** Rotacao da katana (radianos): X = inclinacao (negativo = ponta para cima), Y = lado, Z = giro da lamina. */
    public float bladeX, bladeY, bladeZ;
    public final boolean slimArms;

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
    private static final Pose RS     = p(-40, -18, 0,   -30, 22, 0,    -15, 0, 0,     0, -12, 12);    // parado, com espada
    private static final Pose RN     = p(-60, -14, 0,   -60, 14, 0,    0, 0, 0,       0, -14, 14);    // parado, punhos
    private static final Pose PULL   = p(-30, 38, 0,    -35, -10, 0,   5, 0, 90,     30, -30, 25);    // estocada: preparo
    private static final Pose THR    = p(-92, -8, 0,    -85, 10, 0,    0, 0, 90,    -16, -45, 35);    // estocada
    private static final Pose WUH    = p(-165, -8, 20,  -140, 18, -10, 100, 20, 0,   18, -25, 22);
    private static final Pose WUHL   = p(-165, -40, -10, -140, -10, -20, 100, -20, 0, -18, -22, 25);
    private static final Pose CUT    = p(-75, -30, -5,  -70, 28, 0,    -20, -25, 0,  -22, -35, 25);
    private static final Pose CUTR   = p(-75, 5, 20,    -70, 28, 0,    -20, 30, 0,    20, -22, 25);
    private static final Pose TB     = p(-165, 15, 15,  -40, 25, 0,    85, 10, 0,     25, -30, 25);   // arremesso: preparo
    private static final Pose TR     = p(-95, -5, 0,    -30, 25, 0,    5, 0, 0,      -20, -40, 30);   // arremesso: solta
    private static final Pose GUARD  = p(-60, -14, 0,   -60, 14, 0,    0, 0, 0,       0, -16, 16);
    private static final Pose JAB    = p(-60, -14, 0,   -92, 2, 0,     0, 0, 0,     -12, -30, 28);
    private static final Pose CROSS  = p(-92, -6, 0,    -60, 14, 0,    0, 0, 0,      18, -28, 30);
    private static final Pose HOOKW  = p(-40, -70, 0,   -60, 14, 0,    0, 0, 0,     -35, -34, 30);   // gancho: preparo
    private static final Pose HOOK   = p(-85, 80, 0,    -70, 20, 0,    0, 0, 0,      40, -32, 32);   // gancho
    private static final Pose CALLR  = p(-30, 10, 0,    -100, 0, 0,    0, 0, 0,       0, -12, 12);   // chama a espada
    private static final Pose ULTP   = p(-20, 20, 0,    -175, 0, 10,   0, 0, 0,       0, -16, 16);   // ultimate: braco para cima
    private static final Pose MIRD   = p(-5, 10, 0,     -5, -10, 0,    0, 0, 0,       0, -28, -28);  // milagre: caido
    private static final Pose MIRU   = p(-170, 15, 15,  -170, -15, -15, 0, 0, 0,      0, -10, 10);   // milagre: braços para o alto

    private static final Pose SHRUG = p(-25, 55, 25, -25, -55, -25, 0, 0, 0, 0, -14, 14);    // debochado: bracos abertos

    private static final Key[][] TIMELINES = new Key[9][];

    static {
        TIMELINES[HarutaEntity.STAB] = new Key[]{k(0, RS), k(6, PULL), k(11, PULL), k(12, THR), k(15, PULL), k(17, PULL),
                k(18, THR), k(24, THR), k(34, RS)};
        TIMELINES[HarutaEntity.SLASH2] = new Key[]{k(0, RS), k(5, WUH), k(10, WUH), k(13, CUT), k(16, CUT),
                k(19, WUHL), k(24, WUHL), k(27, CUTR), k(32, CUTR), k(44, RS)};
        TIMELINES[HarutaEntity.THROW] = new Key[]{k(0, RS), k(8, TB), k(15, TB), k(17, TR), k(24, TR), k(30, RN)};
        TIMELINES[HarutaEntity.PUNCH] = new Key[]{k(0, RN), k(5, GUARD), k(8, JAB), k(11, GUARD), k(13, GUARD),
                k(16, CROSS), k(20, CROSS), k(23, GUARD), k(26, HOOKW), k(29, HOOK), k(33, HOOK), k(40, RN)};
        TIMELINES[HarutaEntity.CALL] = new Key[]{k(0, RN), k(5, CALLR), k(18, CALLR), k(24, RS)};
        TIMELINES[HarutaEntity.ULT] = new Key[]{k(0, RN), k(8, ULTP), k(44, ULTP), k(52, RN)};
        TIMELINES[HarutaEntity.INTRO] = new Key[]{k(0, RS), k(10, SHRUG), k(34, SHRUG), k(44, RS), k(50, RS)};
        TIMELINES[HarutaEntity.MIRACLE] = new Key[]{k(0, RN), k(6, MIRD), k(20, MIRD), k(30, MIRU), k(46, MIRU), k(56, RN)};
    }

    public HarutaModel(ModelPart root, boolean slim) {
        super(root, slim);
        this.slimArms = slim;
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
    public void setupAnim(HarutaEntity e, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        int atk = e.isDeadOrDying() ? HarutaEntity.NONE : e.getAttack();
        Key[] keys = atk > 0 && atk < TIMELINES.length ? TIMELINES[atk] : null;
        Pose pose;
        boolean legs;
        if (keys == null) {
            pose = e.hasSword() ? RS : RN;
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
