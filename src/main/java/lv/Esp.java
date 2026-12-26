package lv;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class Esp {
    public static void render(WorldRenderContext ctx) {
        Predict.render(ctx); // PREDICT
        LivingEntity e = Main.target;
        if (e == null) { particles(ctx); return; }
        particles(ctx);
        float delta = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
        Vec3d p = e.getLerpedPos(delta).subtract(ctx.worldState().cameraRenderState.pos);
        float t = (System.currentTimeMillis() % 1_000_000) / 1000f;
        float h = e.getHeight(), w = e.getWidth();
        MatrixStack ms = ctx.matrices();

        ms.push();
        ms.translate(p.x, p.y, p.z);

        if (Module.SKULL.on) {
            VertexConsumer b = ctx.consumers().getBuffer(RenderLayers.debugQuads());
            billboard(ms, ctx, h / 2);
            Skull.skull(b, ms.peek().getPositionMatrix(), e.getHealth(), Module.SKULL);
            ms.pop();
        }

        // свечение: слой lightning складывает цвета
        VertexConsumer glow = ctx.consumers().getBuffer(RenderLayers.debugQuads());
        if (Module.SOULS.on) souls(glow, ms, ctx, t, h, w, Module.SOULS);
        if (Module.RING.on) ring(glow, ms.peek().getPositionMatrix(), t, h, w, Module.RING);
        if (Module.RHOMB.on) {
            billboard(ms, ctx, h / 2);
            frame(glow, ms, t, Module.RHOMB, false);
            ms.pop();
        }
        if (Module.ROUND.on) {
            billboard(ms, ctx, h / 2);
            frame(glow, ms, t, Module.ROUND, true);
            ms.pop();
        }
        ms.pop();
    }

    private static final java.util.List<double[]> HITS = new java.util.ArrayList<>(); // x,y,z,vx,vy,vz,время

    public static void burst(LivingEntity l) {
        var r = java.util.concurrent.ThreadLocalRandom.current();
        for (int i = 0; i < 24; i++)
            HITS.add(new double[]{l.getX(), l.getY() + l.getHeight() * 0.6, l.getZ(),
                    r.nextDouble(-2, 2), r.nextDouble(-0.5, 2.5), r.nextDouble(-2, 2), System.currentTimeMillis()});
    }

    private static void particles(WorldRenderContext ctx) {
        long now = System.currentTimeMillis();
        HITS.removeIf(q -> now - q[6] > 700);
        if (HITS.isEmpty()) return;
        VertexConsumer b = ctx.consumers().getBuffer(RenderLayers.debugQuads());
        Vec3d cam = ctx.worldState().cameraRenderState.pos;
        MatrixStack ms = ctx.matrices();
        int rgb = vivid(Module.PARTICLES.rgb());
        for (double[] q : HITS) {
            double a = (now - q[6]) / 1000.0;
            float fade = (float) (1 - a / 0.7), r = 0.07f * Module.PARTICLES.scale * fade;
            ms.push();
            ms.translate(q[0] + q[3] * a - cam.x, q[1] + q[4] * a - 3 * a * a - cam.y, q[2] + q[5] * a - cam.z);
            ms.multiply(ctx.worldState().cameraRenderState.orientation);
            Matrix4f m = ms.peek().getPositionMatrix();
            disc(b, m, r * 2.5f, Glass.argb((int) (110 * fade), rgb));
            disc(b, m, r, Glass.argb((int) (255 * fade), rgb));
            ms.pop();
        }
    }

    /** Делает цвет насыщеннее. */
    private static int vivid(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        float max = Math.max(r, Math.max(g, b)), cut = Math.min(r, Math.min(g, b)) * 0.55f;
        float k = max / Math.max(1, max - cut);
        return (int) ((r - cut) * k) << 16 | (int) ((g - cut) * k) << 8 | (int) ((b - cut) * k);
    }

    private static void billboard(MatrixStack ms, WorldRenderContext ctx, float y) {
        ms.push();
        ms.translate(0, y, 0);
        ms.multiply(ctx.worldState().cameraRenderState.orientation);
    }

    private static void v(VertexConsumer b, Matrix4f m, float x, float y, float z, int color) {
        b.vertex(m, x, y, z).color(color);
    }

    /** Четырёхугольник с двух сторон: слой lightning отсекает обратные грани. */
    private static void both(VertexConsumer b, Matrix4f m, float[] p, int c1, int c2) {
        int[] col = {c1, c1, c2, c2};
        for (int i = 0; i < 4; i++) v(b, m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2], col[i]);
        for (int i = 3; i >= 0; i--) v(b, m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2], col[i]);
    }

    private static void quad(VertexConsumer b, Matrix4f m, float x, float y, float s, int color) {
        v(b, m, x, y, 0, color);
        v(b, m, x + s, y, 0, color);
        v(b, m, x + s, y + s, 0, color);
        v(b, m, x, y + s, 0, color);
    }

    private static void souls(VertexConsumer b, MatrixStack ms, WorldRenderContext ctx, float t, float h, float w, Module mod) {
        for (int soul = 0; soul < 3; soul++) {
            for (int i = 0; i < 24; i++) {
                float a = t * 2.5f - i * 0.09f + soul * 2.094f;
                float r = w * 0.9f + 0.15f;
                float y = h * 0.5f + (float) Math.sin(a * 1.3f + soul) * h * 0.35f;
                float size = 0.14f * mod.scale * (1 - i / 28f);
                ms.push();
                ms.translate(Math.cos(a) * r, y, Math.sin(a) * r);
                ms.multiply(ctx.worldState().cameraRenderState.orientation);
                Matrix4f m = ms.peek().getPositionMatrix();
                int rgb = vivid(mod.rgb());
                disc(b, m, size * 2.2f, Glass.argb(80 - i * 3, rgb));
                disc(b, m, size, Glass.argb(220 - i * 7, rgb));
                disc(b, m, size * 0.6f, Glass.argb(220 - i * 8, rgb));
                ms.pop();
            }
        }
    }

    private static void disc(VertexConsumer b, Matrix4f m, float r, int color) {
        int clear = color & 0xFFFFFF;
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6, c = (i + 1) * Math.PI / 6;
            both(b, m, new float[]{0, 0, 0, 0, 0, 0,
                    (float) Math.cos(c) * r, (float) Math.sin(c) * r, 0,
                    (float) Math.cos(a) * r, (float) Math.sin(a) * r, 0}, color, clear);
        }
    }

    private static void ring(VertexConsumer b, Matrix4f m, float t, float h, float w, Module mod) {
        float r = (w * 0.85f + 0.1f) * mod.scale;
        float y = (float) (Math.sin(t * 2.2) * 0.5 + 0.5) * h;
        float trail = (float) -Math.cos(t * 2.2) * 0.35f;
        int bright = Glass.argb(220, mod.rgb()), clear = Glass.argb(0, mod.rgb());
        for (int i = 0; i < 64; i++) {
            double a = i * Math.PI / 32, c = (i + 1) * Math.PI / 32;
            float x1 = (float) Math.cos(a) * r, z1 = (float) Math.sin(a) * r;
            float x2 = (float) Math.cos(c) * r, z2 = (float) Math.sin(c) * r;
            both(b, m, new float[]{x1, y, z1, x2, y, z2, x2, y + trail, z2, x1, y + trail, z1}, bright, clear);
            int halo = Glass.argb(70, mod.rgb());
            both(b, m, new float[]{x1, y, z1, x2, y, z2, x2, y + 0.11f, z2, x1, y + 0.11f, z1}, halo, clear);
            both(b, m, new float[]{x1, y, z1, x2, y, z2, x2, y - 0.11f, z2, x1, y - 0.11f, z1}, halo, clear);
            both(b, m, new float[]{x1, y - 0.02f, z1, x2, y - 0.02f, z2, x2, y + 0.02f, z2, x1, y + 0.02f, z1}, bright, bright);
        }
    }

    /** Четыре уголка квадрата: прямые или закруглённые, со свечением. */
    private static void frame(VertexConsumer b, MatrixStack ms, float t, Module mod, boolean round) {
        ms.translate(0, 0, 0.7f);
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((t * 90 * mod.speed) % 360));
        Matrix4f m = ms.peek().getPositionMatrix();
        float size = 0.55f * mod.scale;
        int rgb = vivid(mod.rgb());
        float[][] layers = {{0.11f, 22}, {0.065f, 40}, {0.03f, 70}, {0, 250}};
        for (float[] layer : layers) {
            float e = layer[0];
            ms.translate(0, 0, 0.003f);
            m = ms.peek().getPositionMatrix();
            int color = Glass.argb((int) layer[1], rgb);
            for (int q = 0; q < 4; q++) {
                float sx = (q == 0 || q == 3 ? 1 : -1) * size, sy = (q < 2 ? 1 : -1) * size;
                if (round) {
                    float[][] out = bend(0.25f - e, 1 + e, 0.75f, 0.25f + e);
                    float[][] in = bend(0.25f - e, 0.75f - e, 0.625f, Math.max(0, 0.125f - e));
                    for (int i = 0; i < out.length - 1; i++)
                        face(b, m, sx, sy, color, out[i], out[i + 1], in[i + 1], in[i]);
                } else {
                    float lo = 0.22f - e, inner = 0.72f - e, hi = 1 + e;
                    rect(b, m, sx, sy, color, lo, inner, hi, hi);
                    rect(b, m, sx, sy, color, inner, lo, hi, inner);
                }
            }
        }
    }

    /** Контур угла: от верхнего конца по дуге до бокового. */
    private static float[][] bend(float end, float side, float c, float r) {
        float[][] p = new float[11][];
        p[0] = new float[]{end, side};
        for (int i = 0; i <= 8; i++) {
            double a = Math.PI / 2 * (1 - i / 8.0);
            p[i + 1] = new float[]{c + (float) Math.cos(a) * r, c + (float) Math.sin(a) * r};
        }
        p[10] = new float[]{side, end};
        return p;
    }

    private static void rect(VertexConsumer b, Matrix4f m, float sx, float sy, int color, float x1, float y1, float x2, float y2) {
        face(b, m, sx, sy, color, new float[]{x1, y1}, new float[]{x2, y1}, new float[]{x2, y2}, new float[]{x1, y2});
    }

    private static void face(VertexConsumer b, Matrix4f m, float sx, float sy, int color, float[]... p) {
        float[] q = new float[12];
        for (int i = 0; i < 4; i++) {
            q[i * 3] = p[i][0] * sx;
            q[i * 3 + 1] = p[i][1] * sy;
        }
        both(b, m, q, color, color & 0xFF000000 | Glass.mix(color, 0xFFFFFF, 0.4f));
    }
}
