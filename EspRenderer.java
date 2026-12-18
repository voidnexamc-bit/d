package com.axclient;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class EspRenderer {
    public static void render(WorldRenderContext ctx) {
        if (!Settings.killAura || !Settings.target || !Settings.targetEsp) return;
        PlayerEntity t = KillAura.currentTarget;
        if (t == null) return;

        MatrixStack m = ctx.matrixStack();
        VertexConsumerProvider vcp = ctx.consumers();
        if (m == null || vcp == null) return;

        float td = ctx.tickCounter().getTickDelta(true);
        double x = MathHelper.lerp(td, t.prevX, t.getX());
        double y = MathHelper.lerp(td, t.prevY, t.getY());
        double z = MathHelper.lerp(td, t.prevZ, t.getZ());
        Box box = t.getBoundingBox().offset(x - t.getX(), y - t.getY(), z - t.getZ());

        Vec3d cam = ctx.camera().getPos();
        Vec3d look = Vec3d.fromPolar(ctx.camera().getPitch(), ctx.camera().getYaw());
        Vec3d start = cam.add(look.multiply(0.6));   // crosshair'den başlar
        Vec3d end = box.getCenter();
        Vec3d dir = end.subtract(start).normalize();

        m.push();
        m.translate(-cam.x, -cam.y, -cam.z);
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getLines());

        // hitbox
        VertexRendering.drawBox(m, vc, box, 1.0f, 0.1f, 0.1f, 1.0f);

        // crosshair'den hedefe çizgi
        MatrixStack.Entry e = m.peek();
        vc.vertex(e, (float) start.x, (float) start.y, (float) start.z)
                .color(1.0f, 0.1f, 0.1f, 1.0f).normal(e, (float) dir.x, (float) dir.y, (float) dir.z);
        vc.vertex(e, (float) end.x, (float) end.y, (float) end.z)
                .color(1.0f, 0.1f, 0.1f, 1.0f).normal(e, (float) dir.x, (float) dir.y, (float) dir.z);

        if (vcp instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(RenderLayer.getLines());
        }
        m.pop();
    }
}
