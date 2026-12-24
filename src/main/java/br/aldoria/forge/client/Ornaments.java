package br.aldoria.forge.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Marca visual de cada raça desperta: asas, chifres, auréola, coroa ou pedras. */
final class Ornaments {
    private static final int[] COLORS = {0xE3A857, 0xB5459E, 0x7FD4F5, 0x7EDB85, 0xC97B4A, 0xE0475B};

    static void draw(VertexConsumer out, Matrix4f m, Vec3 at, float bodyYaw, int color, long now) {
        double yaw = Math.toRadians(bodyYaw);
        Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
        Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 shoulders = at.add(back.scale(0.28)).add(0, 1.3, 0);
        Vec3 head = at.add(0, 2.2 + Math.sin(now / 400.0) * 0.03, 0);
        float flap = (float) Math.sin(now / 260.0) * 0.18f;
        int race = 0;
        for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == color) race = i;

        switch (race) {
            case 0 -> {   // humano: coroa de luz
                Effects.ring(out, m, head, 0.34f, 0.27f, 0, 0xFFD870, 0.9f);
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3 + now / 900.0;
                    Effects.crystal(out, m, head.add(Math.cos(a) * 0.3, 0.1, Math.sin(a) * 0.3), 0.04, 0.12, 0xFFD870, 0.9f);
                }
            }
            case 1 -> {   // demônio: chifres e asas rasgadas
                for (int s = -1; s <= 1; s += 2) {
                    Vec3 root = at.add(side.scale(0.2 * s)).add(0, 1.95, 0);
                    Effects.ribbon(out, m, root, root.add(side.scale(0.2 * s)).add(0, 0.35, 0), 0.05f, color, 1);
                    blade(out, m, shoulders, side, back, s, new double[][] {{1.3, 0.7}, {1.6, 0.1}, {1.2, -0.45}},
                            flap, 0x8A2BA8, 0.75f);
                }
            }
            case 2 -> {   // celestial: auréola e penas em leque
                Effects.ring(out, m, head.add(0, 0.12, 0), 0.4f, 0.32f, 0, 0xFFF4C0, 1);
                for (int s = -1; s <= 1; s += 2) {
                    for (int f = 0; f < 6; f++) {
                        double angle = 1.0 - f * 0.36 + flap;
                        double length = 2.3 - f * 0.18;
                        Vec3 tip = shoulders.add(side.scale(s * Math.cos(angle) * length))
                                .add(back.scale(0.25)).add(0, Math.sin(angle) * length, 0);
                        Effects.ribbon(out, m, shoulders.add(side.scale(s * 0.12)), tip, 0.11f, f % 2 == 0 ? 0xFFFFFF : color,
                                0.75f);
                    }
                }
            }
            case 3 -> {   // fada: asas de borboleta
                for (int s = -1; s <= 1; s += 2) {
                    blade(out, m, shoulders, side, back, s, new double[][] {{0.6, 1.0}, {1.35, 0.75}, {1.0, 0.1}},
                            flap * 2, color, 0.65f);
                    blade(out, m, shoulders.add(0, -0.15, 0), side, back, s,
                            new double[][] {{0.95, -0.15}, {0.75, -0.75}, {0.25, -0.55}}, flap * 2, 0xE8FF9A, 0.65f);
                }
            }
            case 4 -> {   // gigante: rochas em órbita
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.PI * 0.4 - now / 700.0;
                    Effects.crystal(out, m, at.add(Math.cos(a) * 1.1, 0.5 + (i % 3) * 0.55, Math.sin(a) * 1.1),
                            0.2, 0.2, color, 1);
                }
                Effects.ring(out, m, at, 1.5f, 1.3f, 0.04f, color, 0.8f);
            }
            default -> {  // vampiro: asas de morcego
                for (int s = -1; s <= 1; s += 2) {
                    blade(out, m, shoulders, side, back, s, new double[][] {{0.8, 0.8}, {1.7, 0.45}, {1.35, -0.1}},
                            flap, color, 0.7f);
                    blade(out, m, shoulders, side, back, s, new double[][] {{1.35, -0.1}, {0.9, -0.55}, {0.35, -0.35}},
                            flap, 0x7A1028, 0.8f);
                }
            }
        }
    }

    /** Membrana de asa: um quadrilátero do ombro por três pontos (lado, altura). */
    private static void blade(VertexConsumer out, Matrix4f m, Vec3 root, Vec3 side, Vec3 back, int s,
                              double[][] points, float flap, int color, float alpha) {
        Vec3[] v = new Vec3[3];
        for (int i = 0; i < 3; i++) {
            v[i] = root.add(side.scale(s * points[i][0] * 1.4)).add(back.scale(points[i][0] * (0.3 + flap)))
                    .add(0, points[i][1] * 1.35, 0);
        }
        Effects.quad(out, m, root, v[0], v[1], v[2], color, alpha);
        for (Vec3 tip : v) Effects.ribbon(out, m, root, tip, 0.025f, 0xFFFFFF, alpha * 0.6f);
    }
}
