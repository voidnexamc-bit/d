package com.axclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.MathHelper;

/** 3. kişi kamera kilidi ve oyuncudan bağımsız kamera dönüşü (AimAssist 3D). */
public class CameraControl {
    public static float yawOff = 0f, pitchOff = 0f;
    private static float prevYawOff = 0f, prevPitchOff = 0f;

    private static boolean locked = false;
    private static Perspective saved = Perspective.FIRST_PERSON;

    public static float yawOffset(float td) { return MathHelper.lerp(td, prevYawOff, yawOff); }
    public static float pitchOffset(float td) { return MathHelper.lerp(td, prevPitchOff, pitchOff); }

    /** Her tick başında çağrılır, kare arası yumuşatma için önceki değeri saklar. */
    public static void beginTick() {
        prevYawOff = yawOff;
        prevPitchOff = pitchOff;
    }

    /** Kamera ofsetini yavaşça sıfıra (oyuncunun arkasına) döndürür. */
    public static void decay() {
        yawOff *= 0.85f;
        pitchOff *= 0.85f;
        if (Math.abs(yawOff) < 0.05f) yawOff = 0f;
        if (Math.abs(pitchOff) < 0.05f) pitchOff = 0f;
    }

    /** KillAura veya AimAssist 3D açıkken 3. kişi (arka) kamerada sabit tutar, kapanınca eski kameraya döner. */
    public static void updatePerspective(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) { locked = false; return; }
        boolean want = Settings.killAura || (Settings.aimAssist && Settings.aimAssist3d);
        if (want) {
            if (!locked) { saved = mc.options.getPerspective(); locked = true; }
            if (mc.options.getPerspective() != Perspective.THIRD_PERSON_BACK) {
                mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            }
        } else if (locked) {
            mc.options.setPerspective(saved);
            locked = false;
        }
    }
}
