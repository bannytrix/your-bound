package com.yourbound.client;

import com.yourbound.entity.GutsEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Modelo de jogador (skin 64x64, bracos classicos) com poses por ataque.
 * Cada ataque tem uma linha do tempo de poses (keyframes) que acompanha os mesmos ticks do servidor.
 * A katana e orientada separadamente (bladeX/Y/Z) pela KatanaLayer.
 */
public class GutsModel extends PlayerModel<GutsEntity> {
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

    // angulos em GRAUS (mesma convencao do MusashiModel) - poses pesadas e lentas
    private static final Pose READY  = p(-45, -20, 0,   -50, 20, 0,    40, 0, 0,      0, -10, 10);
    private static final Pose LIFT   = p(-170, -8, 12,  -160, 10, -8,  100, 15, 0,   12, -20, 18);   // espada sobre a cabeca
    private static final Pose SMASHE = p(-60, -10, 0,   -60, 10, 0,    -50, 0, 0,     0, -34, 24);   // golpe no chao
    private static final Pose SWW    = p(-70, 60, 10,   -60, 20, 0,    -5, 80, -90,  40, -30, 25);   // varredura: preparo
    private static final Pose SWE    = p(-90, -60, 0,   -80, 0, 0,     0, -80, -90, -45, -40, 30);   // varredura: fim
    private static final Pose GUARD  = p(-80, -5, 0,    -90, 5, 0,     80, 0, 0,      0, -20, 15);   // guarda (parry): lamina na vertical
    private static final Pose CNT    = p(-100, -40, 0,  -95, -10, 0,   0, -50, -90, -30, -45, 32);   // contra-ataque
    private static final Pose CHW    = p(-30, 50, 0,    -30, 20, 0,    -35, 90, -90,  35, -40, 32);  // investida: preparo
    private static final Pose CHR    = p(-80, -10, 0,   -80, 10, 0,    0, 0, 90,     -8, -55, 42);   // investida: correndo
    private static final Pose QUP    = p(-175, -5, 5,   -170, 5, -5,   90, 0, 0,      0, -10, 10);   // terremoto: salto
    private static final Pose QSL    = p(-55, -8, 0,    -55, 8, 0,     -60, 0, 0,     0, -40, 30);   // terremoto: pancada
    private static final Pose CAN    = p(-50, -15, 0,   -92, 5, 0,     20, 0, 0,    -10, -20, 15);   // canhao: braco esquerdo esticado
    private static final Pose DOWN   = p(-15, -10, 0,   -15, 10, 0,    -70, -10, 0,   0, -8, 8);     // espada abaixada
    private static final Pose ARM    = p(-120, 40, 25,  -120, -40, -25, 50, 0, 0,     0, -24, 24);   // armadura: bracos abertos

    private static final Pose STAG   = p(-20, -8, 0,   -20, 8, 0,    -60, 0, 0,     0, -12, 12);   // atordoado: espada caida

    private static final Key[][] TIMELINES = new Key[12][];

    static {
        TIMELINES[GutsEntity.SMASH] = new Key[]{k(0, READY), k(14, LIFT), k(23, LIFT), k(25, SMASHE), k(34, SMASHE), k(54, READY)};
        TIMELINES[GutsEntity.SWEEP] = new Key[]{k(0, READY), k(14, SWW), k(21, SWW), k(24, SWE), k(34, SWE), k(56, READY)};
        TIMELINES[GutsEntity.CHARGE] = new Key[]{k(0, READY), k(16, CHW), k(21, CHW), k(24, CHR), k(40, CHR), k(44, SMASHE), k(54, SMASHE), k(60, READY)};
        TIMELINES[GutsEntity.GUARD] = new Key[]{k(0, READY), k(6, GUARD), k(23, GUARD), k(30, READY), k(44, READY)};
        TIMELINES[GutsEntity.COUNTER] = new Key[]{k(0, GUARD), k(3, CNT), k(14, CNT), k(24, READY)};
        TIMELINES[GutsEntity.QUAKE] = new Key[]{k(0, READY), k(16, QUP), k(27, QUP), k(29, QSL), k(44, QSL), k(62, READY)};
        TIMELINES[GutsEntity.CANNON] = new Key[]{k(0, READY), k(8, CAN), k(28, CAN), k(36, READY), k(50, READY)};
        TIMELINES[GutsEntity.COMBO3] = new Key[]{k(0, READY), k(8, LIFT), k(16, LIFT), k(19, SMASHE), k(24, SMASHE),
                k(28, SWW), k(32, SWW), k(35, SWE), k(40, SWE), k(46, LIFT), k(53, LIFT), k(56, SMASHE), k(66, SMASHE), k(78, READY)};
        TIMELINES[GutsEntity.INTRO] = new Key[]{k(0, DOWN), k(36, DOWN), k(44, SMASHE), k(52, READY), k(70, READY)};
        TIMELINES[GutsEntity.STAGGER] = new Key[]{k(0, READY), k(4, STAG), k(34, STAG), k(40, READY)};
        TIMELINES[GutsEntity.ARMOR_UP] = new Key[]{k(0, READY), k(10, ARM), k(40, ARM), k(54, READY), k(60, READY)};
    }

    public GutsModel(ModelPart root, boolean slim) {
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
    public void setupAnim(GutsEntity e, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        int atk = e.isDeadOrDying() ? GutsEntity.NONE : e.getAttack();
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
