package com.axclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Optional;

public class KillAura {
    /** Target açıkken, Distance içindeki en yakın oyuncu (ESP de bunu kullanır). */
    public static PlayerEntity currentTarget = null;

    private static final float AIM_SPEED = 0.45f; // yüksek = hızlı, ama her tick yumuşak ilerler

    public static double aimRange(MinecraftClient mc) {
        if (Settings.distance >= 20) {
            return mc.options.getViewDistance().getValue() * 16.0; // oyuncunun chunk mesafesi
        }
        return Settings.distance;
    }

    private static double distToBox(Vec3d p, Box b) {
        double dx = Math.max(Math.max(b.minX - p.x, 0), p.x - b.maxX);
        double dy = Math.max(Math.max(b.minY - p.y, 0), p.y - b.maxY);
        double dz = Math.max(Math.max(b.minZ - p.z, 0), p.z - b.maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static PlayerEntity nearest(MinecraftClient mc, double range, boolean needCrosshair) {
        PlayerEntity best = null;
        double bestDist = range;
        Vec3d eye = mc.player.getEyePos();
        for (PlayerEntity other : mc.world.getPlayers()) {
            if (other == mc.player || other.isSpectator() || !other.isAlive()) continue;
            double d = distToBox(eye, other.getBoundingBox());
            if (d > bestDist) continue;
            if (needCrosshair && !crosshairOn(mc.player, other, range)) continue;
            bestDist = d;
            best = other;
        }
        return best;
    }

    /** Crosshair'in üstündeki, verilen menzildeki en yakın oyuncu (yoksa null). */
    public static PlayerEntity crosshairPlayer(MinecraftClient mc, double reach) {
        return nearest(mc, reach, true);
    }

    /** Crosshair (bakış ışını) hedefin hitbox'ının üstünde mi? */
    private static boolean crosshairOn(ClientPlayerEntity p, PlayerEntity t, double reach) {
        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVec(1.0f);
        Vec3d end = eye.add(look.multiply(reach + 0.5));
        Box box = t.getBoundingBox().expand(t.getTargetingMargin());
        Optional<Vec3d> hit = box.raycast(eye, end);
        return hit.isPresent() && eye.distanceTo(hit.get()) <= reach;
    }

    private static boolean cameraLocked = false;
    private static Perspective savedPerspective = Perspective.FIRST_PERSON;

    /** KillAura açıkken 3. kişi (arka) kamerada sabit tutar, kapanınca eski kameraya döner. */
    private static void updateCamera(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) { cameraLocked = false; return; }
        if (Settings.killAura) {
            if (!cameraLocked) { savedPerspective = mc.options.getPerspective(); cameraLocked = true; }
            if (mc.options.getPerspective() != Perspective.THIRD_PERSON_BACK) {
                mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            }
        } else if (cameraLocked) {
            mc.options.setPerspective(savedPerspective);
            cameraLocked = false;
        }
    }

    public static void tick(MinecraftClient mc) {
        CameraControl.updatePerspective(mc);
        currentTarget = null;
        if (!Settings.killAura || mc.player == null || mc.world == null
                || mc.interactionManager == null || mc.currentScreen != null) return;

        ClientPlayerEntity p = mc.player;

        // 1) Target: en yakın oyuncuyu takip et (yumuşak ve hızlı)
        if (Settings.target) {
            PlayerEntity t = nearest(mc, aimRange(mc), false);
            currentTarget = t;
            if (t != null) aimAt(p, t, AIM_SPEED);
        }

        // 2) Vurulacak kişi: Target açıkken hedef (Reach içindeyse), yoksa Reach içindeki en yakın
        PlayerEntity victim = null;
        if (Settings.target && currentTarget != null
                && distToBox(p.getEyePos(), currentTarget.getBoundingBox()) <= Settings.reach) {
            victim = currentTarget;
        } else {
            victim = nearest(mc, Settings.reach, !Settings.target);
        }
        if (victim == null) return;

        float cooldown = p.getAttackCooldownProgress(0.5f);

        if (Settings.jump) {
            if (p.isOnGround()) {
                if (cooldown >= 0.85f) {
                    Vec3d v = p.getVelocity();
                    p.setVelocity(v.x, 0.42, v.z); // zıpla
                }
                return;
            }
            // kritik şartları: havada, düşüyor, merdiven/su yok, kör değil
            boolean crit = p.fallDistance > 0.0f && p.getVelocity().y < 0
                    && !p.isClimbing() && !p.isTouchingWater()
                    && !p.hasStatusEffect(StatusEffects.BLINDNESS);
            if (!crit || cooldown < 0.95f) return;
        } else if (cooldown < 0.95f) {
            return;
        }

        // 3) Vuruştan hemen önce crosshair'i tam hedefe oturt (zıplarken de)
        if (Settings.target && victim == currentTarget) {
            aimAt(p, victim, 1.0f);
        }
        // crosshair hedefin üstünde değilse vurma
        if (!crosshairOn(p, victim, Settings.reach)) return;

        mc.interactionManager.attackEntity(p, victim);
        p.swingHand(Hand.MAIN_HAND);
    }

    private static void aimAt(ClientPlayerEntity p, PlayerEntity t, float speed) {
        Vec3d eye = p.getEyePos();
        Vec3d to = t.getBoundingBox().getCenter();
        double dx = to.x - eye.x, dy = to.y - eye.y, dz = to.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));

        float dYaw = MathHelper.wrapDegrees(targetYaw - p.getYaw());
        float dPitch = targetPitch - p.getPitch();

        float newYaw = (speed >= 1f || Math.abs(dYaw) < 0.3f) ? p.getYaw() + dYaw : p.getYaw() + dYaw * speed;
        float newPitch = (speed >= 1f || Math.abs(dPitch) < 0.3f) ? targetPitch : p.getPitch() + dPitch * speed;
        p.setYaw(newYaw);
        p.setPitch(MathHelper.clamp(newPitch, -90f, 90f));
    }
}
