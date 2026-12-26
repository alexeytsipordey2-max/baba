package lv;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Matrix4f;

/** Траектория снарядов и крестик в месте попадания в блок. */
public class Predict {
    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Module.PREDICT.on || mc.player == null || mc.world == null) return;
        float delta = mc.getRenderTickCounter().getTickProgress(false);
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof ProjectileEntity) || e.getVelocity().lengthSquared() < 0.05) continue;
            double gravity = e instanceof PersistentProjectileEntity ? 0.05 : 0.03;
            path(ctx, mc, e, e.getLerpedPos(delta), e.getVelocity(), gravity);
        }
        Item item = mc.player.getMainHandStack().getItem();
        double speed = 0, gravity = 0.05;
        if (item == Items.BOW) speed = BowItem.getPullProgress(mc.player.getItemUseTime()) * 3;
        else if (item == Items.CROSSBOW) speed = 3.15;
        else if (item == Items.TRIDENT) speed = 2.5;
        else if (item == Items.ENDER_PEARL || item == Items.SNOWBALL || item == Items.EGG) { speed = 1.5; gravity = 0.03; }
        if (speed < 0.3) return;
        Vec3d from = mc.player.getCameraPosVec(delta).subtract(0, 0.1, 0);
        path(ctx, mc, mc.player, from, mc.player.getRotationVec(delta).multiply(speed), gravity);
    }

    private static void path(WorldRenderContext ctx, MinecraftClient mc, Entity owner, Vec3d pos, Vec3d vel, double gravity) {
        Vec3d cam = ctx.worldState().cameraRenderState.pos;
        MatrixStack ms = ctx.matrices();
        VertexConsumer b = ctx.consumers().getBuffer(RenderLayers.debugQuads());
        int color = Glass.argb(235, Module.PREDICT.rgb());
        float s = Module.PREDICT.scale;
        for (int i = 0; i < 100; i++) {
            Vec3d next = pos.add(vel);
            HitResult hit = mc.world.raycast(new RaycastContext(pos, next,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, owner));
            boolean done = hit.getType() != HitResult.Type.MISS;
            if (done) next = hit.getPos();
            if (i > 0) {
                Vec3d a = pos.subtract(cam), z = next.subtract(cam);
                Vec3d side = z.subtract(a).crossProduct(a).normalize().multiply(0.012 * s);
                quad(b, ms.peek().getPositionMatrix(), color, a.add(side), z.add(side), z.subtract(side), a.subtract(side));
            }
            if (done) {
                Vec3d o = next.subtract(cam);
                Vec3d n = o.normalize().multiply(-0.06); // чуть над поверхностью
                o = o.add(n);
                for (int k = -1; k <= 1; k += 2) { // крестик лицом к камере
                    Vec3d right = o.crossProduct(new Vec3d(0, 1, 0)).normalize().multiply(0.25 * s);
                    Vec3d up = right.crossProduct(o).normalize().multiply(0.25 * s);
                    Vec3d dir = right.add(up.multiply(k));
                    Vec3d wide = right.multiply(-k).add(up).multiply(0.14);
                    quad(b, ms.peek().getPositionMatrix(), color, o.add(dir).add(wide), o.subtract(dir).add(wide),
                            o.subtract(dir).subtract(wide), o.add(dir).subtract(wide));
                }
                return;
            }
            pos = next;
            vel = vel.multiply(0.99).add(0, -gravity, 0);
        }
    }

    private static void quad(VertexConsumer b, Matrix4f m, int color, Vec3d... p) {
        for (int i = 0; i < 4; i++) b.vertex(m, (float) p[i].x, (float) p[i].y, (float) p[i].z).color(color);
        for (int i = 3; i >= 0; i--) b.vertex(m, (float) p[i].x, (float) p[i].y, (float) p[i].z).color(color);
    }
}
