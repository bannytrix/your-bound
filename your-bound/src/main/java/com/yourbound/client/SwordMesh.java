package com.yourbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yourbound.YourBound;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.InputStream;

/**
 * Malha de katana convertida dos modelos do mod JujutsuCraft (arquivo .bin em assets/your_bound/mesh).
 * Formato: int quantidade de quads; depois, por vertice (4 por quad): x y z nx ny nz u v.
 * Origem = ponto de empunhadura, ponta da lamina = -Z, fio = +Y.
 */
public final class SwordMesh {
    public static final SwordMesh MUSASHI = new SwordMesh("katana");
    public static final SwordMesh OKITA = new SwordMesh("katana_okita");
    public static final SwordMesh HARUTA = new SwordMesh("katana_haruta");
    public static final SwordMesh GUTS = new SwordMesh("katana_guts");
    public static final SwordMesh RENGOKU = new SwordMesh("katana", "katana_rengoku");

    private static final float[] EMPTY = new float[0];

    private final ResourceLocation file;
    private final ResourceLocation texture;
    private float[] data;
    private boolean loaded;

    private SwordMesh(String name) {
        this(name, name);
    }

    private SwordMesh(String meshName, String textureName) {
        this.file = new ResourceLocation(YourBound.MODID, "mesh/" + meshName + ".bin");
        this.texture = new ResourceLocation(YourBound.MODID, "textures/entity/" + textureName + ".png");
    }

    public ResourceLocation texture() {
        return this.texture;
    }

    private float[] data() {
        if (!this.loaded) {
            this.loaded = true;
            try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(this.file).open();
                 DataInputStream din = new DataInputStream(new BufferedInputStream(in))) {
                int quads = din.readInt();
                float[] d = new float[quads * 32];
                for (int i = 0; i < d.length; i++) {
                    d[i] = din.readFloat();
                }
                this.data = d;
            } catch (Exception e) {
                this.data = EMPTY;
            }
        }
        return this.data == null ? EMPTY : this.data;
    }

    public void render(VertexConsumer vc, PoseStack.Pose pose, int overlay, int light) {
        float[] d = data();
        Matrix4f mat = pose.pose();
        Matrix3f nm = pose.normal();
        for (int o = 0; o + 8 <= d.length; o += 8) {
            vc.vertex(mat, d[o], d[o + 1], d[o + 2])
                    .color(255, 255, 255, 255)
                    .uv(d[o + 6], d[o + 7])
                    .overlayCoords(overlay)
                    .uv2(light)
                    .normal(nm, d[o + 3], d[o + 4], d[o + 5])
                    .endVertex();
        }
    }
}
