package com.yourbound.client;

import com.yourbound.entity.RengokuEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Modelo de jogador (skin 64x64, bracos classicos) com poses por ataque.
 * Cada ataque tem uma linha do tempo de poses (keyframes) que acompanha os mesmos ticks do servidor.
 * A katana e orientada separadamente (bladeX/Y/Z) pela KatanaLayer.
 */
public class RengokuModel extends PlayerModel<RengokuEntity> {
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
    private static final Pose READY  = p(-50, -22, 0,   -50, 22, 0,    28, 0, 0,      0, -14, 14);
    private static final Pose HIGH   = p(-165, -10, 12, -150, 14, -8,  95, 10, 0,    10, -22, 20);   // guarda alta
    private static final Pose TAIL   = p(-10, -18, 0,   -15, 18, 0,    -45, 160, 0,  12, -26, 22);   // guarda da cauda (lamina baixa, atras)
    private static final Pose UPEND  = p(-140, -20, 0,  -130, 20, 0,   70, -10, 0,  -14, -34, 24);   // fim do corte ascendente
    private static final Pose UFW    = p(-50, 30, 0,    -45, -10, 0,   5, 70, -90,   30, -38, 32);   // 1a forma: preparo
    private static final Pose UFS    = p(-92, -40, 0,   -80, 10, 0,    0, -60, -90, -30, -50, 38);   // 1a forma: corte horizontal
    private static final Pose CHOP   = p(-70, -12, 0,   -65, 12, 0,    -40, 0, 0,     0, -34, 24);   // 3a forma: corte para baixo
    private static final Pose SPW    = p(-20, 50, 55,   -20, -30, -20, 0, 90, 90,    40, 0, 0);      // 4a forma: preparo
    private static final Pose SPO    = p(-90, 90, 0,    -90, -90, 0,   0, 90, 90,     0, 0, 0);      // 4a forma: circular
    private static final Pose CUT    = p(-75, -30, -5,  -70, 28, 0,    -20, -25, 0,  -22, -35, 25);
    private static final Pose CUTR   = p(-75, 5, 20,    -70, 28, 0,    -20, 30, 0,    20, -22, 25);
    private static final Pose WUHL   = p(-165, -40, -10, -140, -10, -20, 100, -20, 0, -18, -22, 25);
    private static final Pose RLW    = p(-60, -20, 0,   -55, 20, 0,    -20, 150, 0,   25, -40, 34);  // 9a forma: preparo agachado
    private static final Pose RLG    = p(-92, -8, 0,    -85, 10, 0,    0, 0, 0,      -14, -60, 42);   // 9a forma: avanco
    private static final Pose EXU    = p(-110, 45, 30,  -110, -45, -30, 60, 0, 0,     0, -25, 25);   // bracos abertos

    private static final Key[][] TIMELINES = new Key[9][];

    static {
        TIMELINES[RengokuEntity.UNKNOWING_FIRE] = new Key[]{k(0, READY), k(8, UFW), k(15, UFW), k(18, UFS), k(30, UFS), k(44, READY)};
        TIMELINES[RengokuEntity.RISING_SUN] = new Key[]{k(0, READY), k(8, TAIL), k(11, TAIL), k(13, UPEND), k(20, UPEND), k(36, READY)};
        TIMELINES[RengokuEntity.BLAZING_UNIVERSE] = new Key[]{k(0, READY), k(10, HIGH), k(19, HIGH), k(21, CHOP), k(30, CHOP), k(44, READY)};
        TIMELINES[RengokuEntity.BLOOMING] = new Key[]{k(0, READY), k(8, SPW), k(14, SPW), k(16, SPO), k(34, SPO), k(40, READY), k(50, READY)};
        TIMELINES[RengokuEntity.FLAME_TIGER] = new Key[]{k(0, READY), k(10, HIGH), k(17, HIGH), k(20, CUT), k(22, WUHL),
                k(23, CUTR), k(25, WUHL), k(26, CUT), k(28, WUHL), k(29, CUTR), k(34, CUTR), k(56, READY)};
        TIMELINES[RengokuEntity.RENGOKU] = new Key[]{k(0, READY), k(14, RLW), k(33, RLW), k(36, RLG), k(50, RLG),
                k(54, CHOP), k(66, CHOP), k(84, READY)};
        TIMELINES[RengokuEntity.INTRO] = new Key[]{k(0, READY), k(10, EXU), k(40, EXU), k(52, READY), k(60, READY)};
        TIMELINES[RengokuEntity.POWERUP] = new Key[]{k(0, READY), k(10, EXU), k(28, EXU), k(44, READY)};
    }

    public RengokuModel(ModelPart root, boolean slim) {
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
    public void setupAnim(RengokuEntity e, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        int atk = e.isDeadOrDying() ? RengokuEntity.NONE : e.getAttack();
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
