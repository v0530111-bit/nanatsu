package br.aldoria.forge.client;

import br.aldoria.forge.AldoriaMod;
import br.aldoria.forge.net.EffectPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** Efeitos próprios, desenhados como geometria luminosa no mundo. */
@Mod.EventBusSubscriber(modid = AldoriaMod.MODID, value = Dist.CLIENT)
public final class Effects {
    private record Active(EffectPacket e, long start) {}
    private static final List<Active> ACTIVE = new ArrayList<>();

    public static void add(EffectPacket packet) {
        if (packet.shape() == EffectPacket.ANIM) {
            Animations.start(packet.follow(), packet.text(), packet.ticks());
            return;
        }
        if (packet.shape() == EffectPacket.AURA) {
            ACTIVE.removeIf(a -> a.e.shape() == EffectPacket.AURA && a.e.follow() == packet.follow());
        }
        if (ACTIVE.size() < 200) ACTIVE.add(new Active(packet, Util.getMillis()));
    }

    static void clear() {
        ACTIVE.clear();
        Animations.clear();
    }

    static int count() {
        return ACTIVE.size();
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = Util.getMillis();
        ACTIVE.removeIf(a -> now - a.start >= a.e.ticks() * 50L);
        Camera camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        Matrix4f m = pose.last().pose();
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        for (Active a : ACTIVE) {
            EffectPacket e = a.e;
            float t = (now - a.start) / (e.ticks() * 50f);
            Vec3 at = e.at();
            boolean own = false;
            Entity followed = null;
            if (e.follow() >= 0) {
                Entity entity = mc.level.getEntity(e.follow());
                if (entity == null) continue;
                followed = entity;
                at = entity.getPosition(event.getPartialTick());
                own = entity == mc.player && mc.options.getCameraType().isFirstPerson();
            }
            int c = e.color();
            switch (e.shape()) {
                case EffectPacket.RING -> {
                    float r = e.size() * (1 - (1 - t) * (1 - t));
                    ring(out, m, at, r, r * 0.75f, 0.02f, c, 1 - t);
                    ring(out, m, at, r * 0.6f, r * 0.5f, 0.02f, 0xFFFFFF, (1 - t) * 0.6f);
                }
                case EffectPacket.DOME -> {
                    float r = e.size() * (0.3f + 0.7f * t);
                    for (int i = 0; i < 5; i++) {
                        double lat = i / 5.0 * Math.PI / 2;
                        float rr = (float) (r * Math.cos(lat));
                        ring(out, m, at.add(0, r * Math.sin(lat), 0), rr, rr * 0.93f, 0.01f, c, (1 - t) * 0.8f);
                    }
                }
                case EffectPacket.BEAM -> {
                    float width = e.size() * (float) Math.sin(Math.PI * Math.min(1, t * 1.2f + 0.1f));
                    Vec3 end = at.add(e.dir());
                    ribbon(out, m, at, end, width, c, 1 - t);
                    ribbon(out, m, at, end, width * 0.35f, 0xFFFFFF, 1 - t);
                }
                case EffectPacket.PILLAR -> {
                    for (int i = 0; i < 8; i++) {
                        double angle = i * Math.PI / 4 + t * 4;
                        Vec3 base = at.add(Math.cos(angle) * e.size(), 0, Math.sin(angle) * e.size());
                        ribbon(out, m, base, base.add(0, 1 + 3 * t, 0), 0.09f, c, 1 - t);
                    }
                }
                case EffectPacket.AURA -> {
                    ring(out, m, at.add(0, 0.05, 0), e.size() * 0.8f, e.size() * 0.55f, 0.01f, c, 0.6f);
                    if (own) break;   // não cobre a visão em primeira pessoa
                    if (followed instanceof Player player) {
                        Ornaments.draw(out, m, at, player.yBodyRot, c, now);
                    }
                    for (int i = 0; i < 12; i++) {
                        double angle = i * Math.PI / 6 + now / 500.0;
                        float rise = ((now / 700f + i * 0.37f) % 1);
                        Vec3 base = at.add(Math.cos(angle) * 0.6, rise * 1.6, Math.sin(angle) * 0.6);
                        ribbon(out, m, base, base.add(0, 0.6, 0), 0.06f, c, (1 - rise) * 0.8f);
                    }
                }
                case EffectPacket.ORBIT -> {
                    for (int i = 0; i < 6; i++) {
                        double angle = i * Math.PI / 3 + now / 220.0;
                        Vec3 shard = at.add(Math.cos(angle) * e.size(), 1 + Math.sin(now / 300.0 + i) * 0.25,
                                Math.sin(angle) * e.size());
                        crystal(out, m, shard, 0.2, 0.5, 0x4A5CFF, 0.85f);
                        crystal(out, m, shard, 0.08, 0.28, c, 0.9f);
                    }
                    ring(out, m, at.add(0, 0.05, 0), e.size() + 0.1f, e.size() - 0.1f, 0.01f, c, 0.5f);
                }
                case EffectPacket.METEOR -> {
                    Vec3 head = at.add(e.dir().scale(1 - t));
                    Vec3 tail = head.add(e.dir().scale(0.25));
                    spike(out, m, head, tail.add(e.dir().scale(0.15)), e.size() * 0.5f, c, 0.9f);
                    crystal(out, m, head, e.size() * 0.45, e.size() * 0.6, c, 1);
                }
                case EffectPacket.SLASH -> {
                    Vec3 look = e.dir().normalize();
                    Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();
                    Vec3 center = at.add(e.dir().scale(Math.min(1, t * 1.15)));
                    float alpha = 1 - t * t;
                    int n = 18;
                    for (int i = 0; i < n; i++) {
                        double a0 = -1.3 + 2.6 * i / n, a1 = -1.3 + 2.6 * (i + 1) / n;
                        double w0 = 0.34 * e.size() * Math.cos(a0 * 1.15), w1 = 0.34 * e.size() * Math.cos(a1 * 1.15);
                        Vec3 o0 = arc(center, side, look, a0, e.size()), o1 = arc(center, side, look, a1, e.size());
                        quad(out, m, o0, o1, o1.subtract(look.scale(w1)), o0.subtract(look.scale(w0)), c, alpha * 0.8f);
                        quad(out, m, o0, o1, o1.subtract(look.scale(w1 * 0.3)), o0.subtract(look.scale(w0 * 0.3)),
                                0xFFFFFF, alpha * 0.7f);
                    }
                }
                default -> { }
            }
        }
        buffers.endBatch(RenderType.lightning());

        for (Active a : ACTIVE) {
            if (a.e.shape() != EffectPacket.TEXT) continue;
            float t = (now - a.start) / (a.e.ticks() * 50f);
            Vec3 at = a.e.at().add(0, t * 0.8, 0);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(camera.rotation());
            pose.scale(-0.035f, -0.035f, 0.035f);
            Font font = mc.font;
            font.drawInBatch(a.e.text(), -font.width(a.e.text()) / 2f, 0, 0xFF000000 | a.e.color(), true,
                    pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
            pose.popPose();
        }
        buffers.endBatch();
        pose.popPose();
    }

    /** Ponto de um crescente aberto para a frente. */
    private static Vec3 arc(Vec3 center, Vec3 side, Vec3 look, double angle, float radius) {
        return center.add(side.scale(Math.sin(angle) * radius)).add(look.scale((Math.cos(angle) - 0.6) * radius * 0.6))
                .add(0, Math.sin(angle) * radius * 0.15, 0);
    }

    static void vertex(VertexConsumer out, Matrix4f m, double x, double y, double z, int c, float a) {
        out.vertex(m, (float) x, (float) y, (float) z)
                .color(c >> 16 & 255, c >> 8 & 255, c & 255, (int) (255 * Math.max(0, Math.min(1, a))))
                .endVertex();
    }

    static void quad(VertexConsumer out, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, float alpha) {
        Vec3[] q = {a, b, c, d};
        for (Vec3 v : q) vertex(out, m, v.x, v.y, v.z, color, alpha);
        for (int i = 3; i >= 0; i--) vertex(out, m, q[i].x, q[i].y, q[i].z, color, alpha);   // verso
    }

    static void ring(VertexConsumer out, Matrix4f m, Vec3 at, float outer, float inner, float y,
                             int color, float alpha) {
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24, b = (i + 1) * Math.PI / 24;
            quad(out, m, at.add(Math.cos(a) * outer, y, Math.sin(a) * outer),
                    at.add(Math.cos(b) * outer, y, Math.sin(b) * outer),
                    at.add(Math.cos(b) * inner, y, Math.sin(b) * inner),
                    at.add(Math.cos(a) * inner, y, Math.sin(a) * inner), color, alpha);
        }
    }

    /** Losango em dois planos cruzados. */
    static void crystal(VertexConsumer out, Matrix4f m, Vec3 at, double width, double height,
                                int color, float alpha) {
        Vec3 top = at.add(0, height, 0), bottom = at.add(0, -height, 0);
        quad(out, m, top, at.add(width, 0, 0), bottom, at.add(-width, 0, 0), color, alpha);
        quad(out, m, top, at.add(0, 0, width), bottom, at.add(0, 0, -width), color, alpha);
    }

    /** Cauda que afina até um ponto. */
    static void spike(VertexConsumer out, Matrix4f m, Vec3 head, Vec3 tip, float width,
                              int color, float alpha) {
        quad(out, m, head.add(width, 0, 0), tip, tip, head.add(-width, 0, 0), color, alpha);
        quad(out, m, head.add(0, 0, width), tip, tip, head.add(0, 0, -width), color, alpha);
    }

    /** Duas fitas cruzadas entre dois pontos. */
    static void ribbon(VertexConsumer out, Matrix4f m, Vec3 from, Vec3 to, float width,
                               int color, float alpha) {
        Vec3 dir = to.subtract(from).normalize();
        Vec3 side = dir.cross(Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        for (Vec3 offset : new Vec3[] {side.scale(width), dir.cross(side).scale(width)}) {
            quad(out, m, from.add(offset), to.add(offset), to.subtract(offset), from.subtract(offset), color, alpha);
        }
    }
}
