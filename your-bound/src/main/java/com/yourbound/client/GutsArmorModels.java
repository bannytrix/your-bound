package com.yourbound.client;

import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Geometria da armadura do Guts (do mod Berserk enviado pelo usuario), reescrita como layer definitions. */
public final class GutsArmorModels {
    private GutsArmorModels() {}

    public static LayerDefinition helm() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition Head = partdefinition.addOrReplaceChild("Head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5f, -8.5f, -4.5f, 9.0f, 9.0f, 9.0f, new CubeDeformation(0.0f)).texOffs(0, 22).addBox(4.0f, -5.8f, -4.0f, 1.0f, 3.0f, 4.0f, new CubeDeformation(0.0f)).texOffs(18, 18).addBox(-5.0f, -5.8f, -4.0f, 1.0f, 3.0f, 4.0f, new CubeDeformation(0.0f)).texOffs(0, 18).addBox(-5.0f, -5.8f, -5.0f, 10.0f, 3.0f, 1.0f, new CubeDeformation(0.0f)).texOffs(0, 22).addBox(-0.5f, -5.8f, -5.4f, 1.0f, 3.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offset(0.0f, 0.0f, 0.0f));
        PartDefinition Head_r1 = Head.addOrReplaceChild("Head_r1", CubeListBuilder.create().texOffs(0, 0).addBox(-4.9f, 1.8063f, -0.1985f, 1.0f, 3.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(10, 22).addBox(3.9f, 1.8063f, -0.1985f, 1.0f, 3.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, -3.2567f, -0.9202f, -0.5847f, 0.0f, 0.0f));
        PartDefinition Head_r2 = Head.addOrReplaceChild("Head_r2", CubeListBuilder.create().texOffs(14, 25).addBox(-4.9f, 1.4913f, -1.4512f, 1.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(20, 25).addBox(3.9f, 1.4913f, -1.4512f, 1.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, -3.2567f, -0.9202f, -0.0175f, 0.0f, 0.0f));
        PartDefinition Head_r3 = Head.addOrReplaceChild("Head_r3", CubeListBuilder.create().texOffs(0, 5).addBox(-4.9f, -0.3f, -1.2f, 1.0f, 2.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(24, 18).addBox(3.9f, -0.3f, -1.2f, 1.0f, 2.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, -3.2567f, -0.9202f, -0.1745f, 0.0f, 0.0f));
        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    public static LayerDefinition chest() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition Body = partdefinition.addOrReplaceChild("Body", CubeListBuilder.create().texOffs(18, 0).addBox(-4.0f, 0.0f, -2.0f, 8.0f, 12.0f, 4.0f, new CubeDeformation(0.0f)).texOffs(18, 16).addBox(-4.5f, -0.5f, -3.5f, 9.0f, 3.0f, 6.0f, new CubeDeformation(0.0f)), PartPose.offset(0.0f, 0.0f, 0.0f));
        PartDefinition Body_r1 = Body.addOrReplaceChild("Body_r1", CubeListBuilder.create().texOffs(18, 41).addBox(-2.0059f, 0.268f, -2.8f, 1.0f, 3.0f, 5.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-1.9822f, 8.9369f, 0.0f, 0.0f, 0.0f, 0.1745f));
        PartDefinition Body_r2 = Body.addOrReplaceChild("Body_r2", CubeListBuilder.create().texOffs(42, 8).addBox(1.0059f, 0.268f, -2.8f, 1.0f, 3.0f, 5.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(1.9822f, 8.9369f, 0.0f, 0.0f, 0.0f, -0.1745f));
        PartDefinition Body_r3 = Body.addOrReplaceChild("Body_r3", CubeListBuilder.create().texOffs(38, 0).addBox(-4.0f, -0.032f, -0.9941f, 8.0f, 3.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, 8.9369f, 1.9822f, 0.1745f, 0.0f, 0.0f));
        PartDefinition Body_r4 = Body.addOrReplaceChild("Body_r4", CubeListBuilder.create().texOffs(42, 4).addBox(-4.0f, 0.068f, -0.7059f, 8.0f, 3.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, 8.9369f, -1.9822f, -0.1745f, 0.0f, 0.0f));
        PartDefinition Body_r5 = Body.addOrReplaceChild("Body_r5", CubeListBuilder.create().texOffs(18, 16).addBox(5.4f, -1.8f, -2.7f, 2.0f, 4.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, 11.9369f, 0.0178f, 0.009f, 0.0337f, -1.3088f));
        PartDefinition Body_r6 = Body.addOrReplaceChild("Body_r6", CubeListBuilder.create().texOffs(44, 46).addBox(0.4f, -9.7f, -2.8f, 2.0f, 9.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, 11.9369f, 0.0178f, 0.0346f, 0.0043f, -0.1221f));
        PartDefinition Body_r7 = Body.addOrReplaceChild("Body_r7", CubeListBuilder.create().texOffs(18, 0).addBox(-3.0f, -3.8f, -3.5f, 1.0f, 3.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.4f, 11.9369f, 0.2178f, -0.0688f, -0.0121f, -0.2788f));
        PartDefinition Body_r8 = Body.addOrReplaceChild("Body_r8", CubeListBuilder.create().texOffs(0, 25).addBox(-3.1f, -2.9f, -3.5f, 1.0f, 3.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.4f, 11.9369f, 0.2178f, -0.0688f, 0.0121f, 0.0694f));
        PartDefinition Body_r9 = Body.addOrReplaceChild("Body_r9", CubeListBuilder.create().texOffs(28, 25).addBox(-3.0f, -6.0f, -3.5f, 1.0f, 2.0f, 1.0f, new CubeDeformation(0.0f)).texOffs(12, 25).addBox(-4.0f, -4.0f, -3.5f, 3.0f, 1.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.4f, 11.9369f, 0.1178f, -0.0698f, 0.0f, -0.1047f));
        PartDefinition Body_r10 = Body.addOrReplaceChild("Body_r10", CubeListBuilder.create().texOffs(0, 41).addBox(-4.0f, -12.0f, -2.6f, 8.0f, 9.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, 11.9369f, 0.0178f, 0.0349f, 0.0f, 0.0f));
        PartDefinition Body_r11 = Body.addOrReplaceChild("Body_r11", CubeListBuilder.create().texOffs(25, 41).addBox(-0.6f, -0.5f, -1.5f, 1.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(5.0f, 0.0f, 1.9f, 0.0f, 0.2269f, 0.0f));
        PartDefinition Body_r12 = Body.addOrReplaceChild("Body_r12", CubeListBuilder.create().texOffs(18, 52).addBox(-0.4f, -0.5f, -1.5f, 1.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-5.0f, 0.0f, 1.9f, 0.0f, -0.2269f, 0.0f));
        PartDefinition Body_r13 = Body.addOrReplaceChild("Body_r13", CubeListBuilder.create().texOffs(57, 61).addBox(-0.6f, -1.0f, -3.6f, 2.0f, 2.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-3.0f, 1.0f, 0.0f, 0.0f, 0.0f, -0.1222f));
        PartDefinition Body_r14 = Body.addOrReplaceChild("Body_r14", CubeListBuilder.create().texOffs(32, 25).addBox(-0.9f, 0.7184f, -1.0633f, 2.0f, 24.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-5.0f, -1.0f, 2.0f, 0.2074f, -0.3851f, -0.0789f));
        PartDefinition Body_r15 = Body.addOrReplaceChild("Body_r15", CubeListBuilder.create().texOffs(38, 25).addBox(-1.1f, 0.7184f, -1.0633f, 2.0f, 24.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(5.0f, -1.0f, 2.0f, 0.2074f, 0.3851f, 0.0789f));
        PartDefinition Body_r16 = Body.addOrReplaceChild("Body_r16", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, 1.1f, 1.3f, 8.0f, 24.0f, 1.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, -1.0f, 0.0f, 0.192f, 0.0f, 0.0f));
        PartDefinition RightArm = partdefinition.addOrReplaceChild("RightArm", CubeListBuilder.create().texOffs(16, 25).addBox(-3.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offset(-5.0f, 2.0f, 0.0f));
        PartDefinition RightArm_r1 = RightArm.addOrReplaceChild("RightArm_r1", CubeListBuilder.create().texOffs(49, 8).addBox(-7.9f, 3.9423f, -5.1311f, 3.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(16, 49).addBox(-7.9f, 4.4423f, -3.1311f, 3.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(50, 16).addBox(-7.9f, 4.9423f, -1.1311f, 3.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(5.0f, 1.3f, 7.5f, -1.2217f, 0.0f, 0.0f));
        PartDefinition RightArm_r2 = RightArm.addOrReplaceChild("RightArm_r2", CubeListBuilder.create().texOffs(24, 50).addBox(-7.9f, 3.9423f, 3.1311f, 3.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(50, 46).addBox(-7.9f, 4.9423f, -0.8689f, 3.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(34, 50).addBox(-7.9f, 4.4423f, 1.1311f, 3.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(5.0f, 1.3f, -7.5f, 1.2217f, 0.0f, 0.0f));
        PartDefinition RightArm_r3 = RightArm.addOrReplaceChild("RightArm_r3", CubeListBuilder.create().texOffs(44, 31).addBox(-5.5f, 0.3f, -2.0f, 2.0f, 1.0f, 4.0f, new CubeDeformation(0.0f)).texOffs(44, 36).addBox(-3.5f, -0.2f, -2.0f, 2.0f, 1.0f, 4.0f, new CubeDeformation(0.0f)).texOffs(44, 41).addBox(-1.5f, -0.7f, -2.0f, 2.0f, 1.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-2.5f, -1.5f, 0.0f, 0.0f, 0.0f, -1.2217f));
        PartDefinition RightArm_r4 = RightArm.addOrReplaceChild("RightArm_r4", CubeListBuilder.create().texOffs(20, 59).addBox(-1.2f, -0.7f, -2.0f, 4.0f, 1.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-2.0f, -2.0f, 0.0f, 0.0f, 0.0f, -0.0698f));
        PartDefinition LeftArm = partdefinition.addOrReplaceChild("LeftArm", CubeListBuilder.create().texOffs(0, 25).addBox(-1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offset(5.0f, 2.0f, 0.0f));
        PartDefinition RightArm_r5 = LeftArm.addOrReplaceChild("RightArm_r5", CubeListBuilder.create().texOffs(0, 59).mirror().addBox(-2.8f, -0.7f, -2.0f, 4.0f, 1.0f, 4.0f, new CubeDeformation(0.0f)).mirror(false), PartPose.offsetAndRotation(2.0f, -2.0f, 0.0f, 0.0f, 0.0f, 0.0698f));
        PartDefinition RightArm_r6 = LeftArm.addOrReplaceChild("RightArm_r6", CubeListBuilder.create().texOffs(8, 52).addBox(4.9f, 4.9423f, -1.1311f, 3.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(0, 51).addBox(4.9f, 4.4423f, -3.1311f, 3.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(50, 49).addBox(4.9f, 3.9423f, -5.1311f, 3.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-5.0f, 1.3f, 7.5f, -1.2217f, 0.0f, 0.0f));
        PartDefinition RightArm_r7 = LeftArm.addOrReplaceChild("RightArm_r7", CubeListBuilder.create().texOffs(52, 26).addBox(4.9f, 4.9423f, -0.8689f, 3.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(52, 22).addBox(4.9f, 4.4423f, 1.1311f, 3.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(52, 19).addBox(4.9f, 3.9423f, 3.1311f, 3.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-5.0f, 1.3f, -7.5f, 1.2217f, 0.0f, 0.0f));
        PartDefinition RightArm_r8 = LeftArm.addOrReplaceChild("RightArm_r8", CubeListBuilder.create().texOffs(44, 26).addBox(-0.5f, -0.7f, -2.0f, 2.0f, 1.0f, 4.0f, new CubeDeformation(0.0f)).texOffs(44, 21).addBox(1.5f, -0.2f, -2.0f, 2.0f, 1.0f, 4.0f, new CubeDeformation(0.0f)).texOffs(42, 16).addBox(3.5f, 0.3f, -2.0f, 2.0f, 1.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(2.5f, -1.5f, 0.0f, 0.0f, 0.0f, 1.2217f));
        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    public static LayerDefinition legs() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition RightLeg = partdefinition.addOrReplaceChild("RightLeg", CubeListBuilder.create().texOffs(0, 12).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 8.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offset(-1.9f, 12.0f, 0.0f));
        PartDefinition LeftLeg_r1 = RightLeg.addOrReplaceChild("LeftLeg_r1", CubeListBuilder.create().texOffs(21, 13).addBox(-2.4f, -0.4f, -1.0f, 1.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(21, 8).addBox(-1.4f, -1.0f, -1.0f, 1.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(21, 4).addBox(-0.4f, -1.6f, -1.0f, 1.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(16, 4).addBox(-0.4f, -1.6f, -3.4f, 1.0f, 1.0f, 3.0f, new CubeDeformation(0.0f)).texOffs(12, 12).addBox(-1.4f, -1.0f, -3.4f, 1.0f, 1.0f, 3.0f, new CubeDeformation(0.0f)).texOffs(12, 0).addBox(-2.4f, -0.4f, -3.4f, 1.0f, 1.0f, 3.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-1.1f, 1.2f, 1.2f, 0.0f, 0.0f, -1.0647f));
        PartDefinition LeftLeg = partdefinition.addOrReplaceChild("LeftLeg", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 8.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offset(1.9f, 12.0f, 0.0f));
        PartDefinition LeftLeg_r2 = LeftLeg.addOrReplaceChild("LeftLeg_r2", CubeListBuilder.create().texOffs(16, 20).addBox(1.4f, -0.4f, -1.0f, 1.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(17, 12).addBox(0.4f, -1.0f, -1.0f, 1.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(17, 0).addBox(-0.6f, -1.6f, -1.0f, 1.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)).texOffs(16, 8).addBox(1.4f, -0.4f, -3.4f, 1.0f, 1.0f, 3.0f, new CubeDeformation(0.0f)).texOffs(16, 16).addBox(0.4f, -1.0f, -3.4f, 1.0f, 1.0f, 3.0f, new CubeDeformation(0.0f)).texOffs(20, 0).addBox(-0.6f, -1.6f, -3.4f, 1.0f, 1.0f, 3.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(1.1f, 1.2f, 1.2f, 0.0f, 0.0f, 1.0647f));
        PartDefinition bb_main = partdefinition.addOrReplaceChild("bb_main", CubeListBuilder.create().texOffs(16, 26).addBox(-4.0f, -12.4f, -2.1f, 8.0f, 1.0f, 3.0f, new CubeDeformation(0.0f)).texOffs(16, 26).addBox(-4.0f, -12.4f, 0.1f, 8.0f, 1.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offset(0.0f, 24.0f, 0.0f));
        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    public static LayerDefinition boots() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition RightLeg = partdefinition.addOrReplaceChild("RightLeg", CubeListBuilder.create().texOffs(0, 8).addBox(-2.0f, 8.0f, -2.0f, 4.0f, 4.0f, 4.0f, new CubeDeformation(0.0f)).texOffs(12, 4).addBox(-2.3f, 7.9f, -2.3f, 3.0f, 1.0f, 4.0f, new CubeDeformation(0.0f)).texOffs(12, 0).addBox(-2.3f, 7.9f, 1.2f, 3.0f, 1.0f, 1.0f, new CubeDeformation(0.0f)).texOffs(12, 9).addBox(0.3f, 7.9f, 1.2f, 2.0f, 1.0f, 1.0f, new CubeDeformation(0.0f)).texOffs(0, 16).addBox(0.3f, 7.9f, -2.3f, 2.0f, 1.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offset(-1.9f, 12.0f, 0.0f));
        PartDefinition LeftLeg = partdefinition.addOrReplaceChild("LeftLeg", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0f, 8.0f, -2.0f, 4.0f, 4.0f, 4.0f, new CubeDeformation(0.0f)).texOffs(12, 12).addBox(-0.7f, 7.9f, -2.3f, 3.0f, 1.0f, 4.0f, new CubeDeformation(0.0f)).texOffs(12, 2).addBox(-0.7f, 7.9f, 1.2f, 3.0f, 1.0f, 1.0f, new CubeDeformation(0.0f)).texOffs(17, 10).addBox(-2.3f, 7.9f, 1.2f, 2.0f, 1.0f, 1.0f, new CubeDeformation(0.0f)).texOffs(8, 17).addBox(-2.3f, 7.9f, -2.3f, 2.0f, 1.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offset(1.9f, 12.0f, 0.0f));
        return LayerDefinition.create(meshdefinition, 32, 32);
    }

}
