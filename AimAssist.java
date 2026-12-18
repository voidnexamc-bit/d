package com.axclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Çok yumuşak nişan yardımı. Normal modda oyuncunun bakışını küçük adımlarla hedefe kaydırır.
 * 3D modda oyuncu sabit kalır, sadece 3. kişi kamera hedefe doğru döner.
 */
public class AimAssist {
    private static final double RANGE = 8.0;   // blok
    private static final double FOV = 70.0;    // derece, bu açının dışındakilere yardım etmez

    public static void tick(MinecraftClient mc) {
        CameraControl.beginTick();
        if (!Settings.aimAssist || mc.player == null || mc.world == null || mc.currentScreen != null
                || (Settings.killAura && Settings.target)) { // kamerayı KillAura yönetiyorsa karışma
            CameraControl.decay();
            return;
        }

        ClientPlayerEntity p = mc.player;
        boolean cam = Settings.aimAssist3d;
        Vec3d eye = p.getEyePos();
        float baseYaw = p.getYaw() + (cam ? CameraControl.yawOff : 0f);
        float basePitch = p.getPitch() + (cam ? CameraControl.pitchOff : 0f);

        double bestAng = FOV;
        float bestDYaw = 0, bestDPitch = 0;
        boolean found = false;

        for (PlayerEntity o : mc.world.getPlayers()) {
            if (o == p || o.isSpectator() || !o.isAlive()) continue;
            Vec3d c = o.getBoundingBox().getCenter();
            double dx = c.x - eye.x, dy = c.y - eye.y, dz = c.z - eye.z;
            double horiz = Math.sqrt(dx * dx + dz * dz);
            if (Math.sqrt(horiz * horiz + dy * dy) > RANGE) continue;
            float ty = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            float tp = (float) -Math.toDegrees(Math.atan2(dy, horiz));
            float dYaw = MathHelper.wrapDegrees(ty - baseYaw);
            float dPitch = tp - basePitch;
            double ang = Math.sqrt(dYaw * dYaw + dPitch * dPitch);
            if (ang < bestAng) { bestAng = ang; bestDYaw = dYaw; bestDPitch = dPitch; found = true; }
        }
        if (!found || bestAng < 0.4) {
            if (cam) CameraControl.decay();
            return;
        }

        float s = (Settings.aimSpeed - 1) / 99f;      // 0..1
        float f = 0.03f + 0.25f * s;                  // her tick kapatılan oran
        float maxStep = 0.4f + 5.6f * s;              // tick başına en fazla derece
        float stepYaw = MathHelper.clamp(bestDYaw * f, -maxStep, maxStep);
        float stepPitch = MathHelper.clamp(bestDPitch * f * 0.8f, -maxStep, maxStep);

        if (cam) {
            // oyuncu sabit, sadece kamera döner
            CameraControl.yawOff += stepYaw;
            CameraControl.pitchOff = MathHelper.clamp(CameraControl.pitchOff + stepPitch, -90f - p.getPitch(), 90f - p.getPitch());
        } else {
            CameraControl.decay();
            p.setYaw(p.getYaw() + stepYaw);
            p.setPitch(MathHelper.clamp(p.getPitch() + stepPitch, -90f, 90f));
        }
    }
}
