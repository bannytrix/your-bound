package com.yourbound.client;

import com.yourbound.entity.MusashiEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Modelo de jogador (skin 64x64, bracos classicos) com poses por ataque.
 * Cada ataque tem uma linha do tempo de poses (keyframes) que acompanha os mesmos ticks do servidor.
 * A katana e orientada separadamente (bladeX/Y/Z) pela KatanaLayer.
 */
public class MusashiModel extends PlayerModel<MusashiEntity> {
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

    // angulos em GRAUS. rax/lax = braco (frente = negativo), ray/lay = lado, raz/laz = abrir
    // bel = elevacao da ponta da katana, baz = lado da ponta (+ = direita), bro = giro da lamina
    // by = giro do tronco, rlx/llx = pernas
    private static final Pose READY  = p(-55, -25, 0,   -55, 25, 0,    30, 0, 0,      0, -12, 12);
    private static final Pose WUH    = p(-165, -8, 20,  -140, 18, -10, 100, 20, 0,    18, -25, 22);  // katana no alto (direita)
    private static final Pose WUHL   = p(-165, -40, -10, -140, -10, -20, 100, -20, 0, -18, -22, 25); // katana no alto (esquerda)
    private static final Pose CUT    = p(-75, -30, -5,  -70, 28, 0,    -20, -25, 0,   -22, -35, 25); // corte diagonal
    private static final Pose CUTR   = p(-75, 5, 20,    -70, 28, 0,    -20, 30, 0,     20, -22, 25);
    private static final Pose FOLLOW = p(-40, -20, 0,   -40, 20, 0,    -50, -35, 0,   -28, -35, 25);
    private static final Pose CHOP   = p(-60, -15, 0,   -55, 15, 0,    -25, 0, 0,       0, -30, 25); // corte vertical
    private static final Pose WRL    = p(-70, 40, 10,   -60, 10, 0,    -5, 65, -90,    30, -20, 20); // varredura: preparo a direita
    private static final Pose SEL    = p(-80, -45, 0,   -70, 10, 0,    0, -60, -90,  -30, -30, 28);  // varredura: fim a esquerda
    private static final Pose WLF    = p(-80, -55, 0,   -70, 10, 0,    5, -60, 90,   -30, -20, 20);  // varredura: preparo a esquerda
    private static final Pose SER    = p(-80, 30, 10,   -60, 15, 0,    5, 70, 90,     25, -30, 28);  // varredura: fim a direita
    private static final Pose SPW    = p(-20, 50, 55,   -20, -30, -20, 0, 90, 90,     40, 0, 0);     // giro: preparo
    private static final Pose SPO    = p(-90, 90, 0,    -90, -90, 0,   0, 90, 90,      0, 0, 0);     // giro: bracos abertos
    private static final Pose IST    = p(-40, -55, 0,   -30, 25, 0,    -60, -20, 0,  -20, -35, 30);  // iai: posicao de saque
    private static final Pose IDR    = p(-95, 10, 0,    -20, 30, 0,    0, 0, 0,       15, -35, 30);  // iai: saque
    private static final Pose ISL    = p(-90, -35, 0,   -40, 30, 0,    0, -60, -90,  -30, -30, 28);  // iai: corte
    private static final Pose IRC    = p(-30, -10, 0,   -30, 10, 0,    -25, -10, 0,    0, -20, 20);  // iai: recuperando
    private static final Pose ENU    = p(-150, 20, 0,   -150, -20, 0,  80, 0, 0,       0, -10, 10);  // furia: bracos para cima
    private static final Pose ENR    = p(-100, 40, 30,  -100, -40, -30, 60, 0, 0,      0, -25, 25);  // furia: rugido

    private static final Pose SHEATH = p(-12, -12, 0, -12, 12, 0, -75, -18, 0, 0, -6, 6);   // calmo, katana abaixada

    private static final Key[][] TIMELINES = new Key[11][];

    static {
        TIMELINES[MusashiEntity.SLASH] = new Key[]{k(0, READY), k(6, WUH), k(11, WUH), k(14, CUT), k(18, FOLLOW), k(26, READY)};
        TIMELINES[MusashiEntity.COMBO] = new Key[]{k(0, READY), k(5, WUH), k(10, WUH), k(13, CUT), k(16, CUT),
                k(19, WLF), k(24, WLF), k(27, SER), k(31, SER), k(34, WUH), k(44, WUH), k(47, CHOP), k(53, CHOP), k(58, READY)};
        TIMELINES[MusashiEntity.SPIN] = new Key[]{k(0, READY), k(8, SPW), k(15, SPW), k(17, SPO), k(30, SPO), k(36, READY), k(46, READY)};
        TIMELINES[MusashiEntity.WAVE] = new Key[]{k(0, READY), k(8, WUH), k(17, WUH), k(20, CHOP), k(26, CHOP), k(40, READY)};
        TIMELINES[MusashiEntity.WAVE_LOW] = new Key[]{k(0, READY), k(8, WRL), k(17, WRL), k(20, SEL), k(26, SEL), k(40, READY)};
        TIMELINES[MusashiEntity.CROSS] = new Key[]{k(0, READY), k(8, WUH), k(17, WUH), k(20, CUT), k(23, FOLLOW),
                k(26, WUHL), k(29, WUHL), k(31, CUTR), k(36, CUTR), k(56, READY)};
        TIMELINES[MusashiEntity.FAN] = new Key[]{k(0, READY), k(12, WUH), k(23, WUH), k(26, CHOP), k(32, CHOP),
                k(35, WRL), k(37, WRL), k(40, SEL), k(46, SEL), k(60, READY)};
        TIMELINES[MusashiEntity.IAI] = new Key[]{k(0, READY), k(8, IST), k(38, IST), k(40, IDR), k(46, ISL),
                k(54, ISL), k(62, IRC), k(82, READY)};
        TIMELINES[MusashiEntity.INTRO] = new Key[]{k(0, SHEATH), k(28, SHEATH), k(42, READY), k(60, READY)};
        TIMELINES[MusashiEntity.ENRAGE] = new Key[]{k(0, READY), k(10, ENU), k(16, ENR), k(40, ENR), k(50, READY)};
    }

    public MusashiModel(ModelPart root, boolean slim) {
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
    public void setupAnim(MusashiEntity e, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        int atk = e.isDeadOrDying() ? MusashiEntity.NONE : e.getAttack();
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
