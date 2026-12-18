package com.axclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;

public class TriggerBot {
    /** Crosshair'in üstündeki oyuncuya bu menzil içindeyse anında vurur. */
    private static final double RANGE = 3.001;

    public static void tick(MinecraftClient mc) {
        if (!Settings.triggerBot || mc.player == null || mc.world == null
                || mc.interactionManager == null || mc.currentScreen != null) return;

        ClientPlayerEntity p = mc.player;
        // Elindeki eşyanın saldırı hızına göre dolan bekleme süresi (kılıç, balta, yumruk... hepsi kendi hızında).
        // Eşya değişince Minecraft süreyi zaten sıfırlar. Tam dolunca vurur.
        if (p.getAttackCooldownProgress(0.5f) < 1.0f) return;

        PlayerEntity t = KillAura.crosshairPlayer(mc, RANGE);
        if (t == null) return;

        mc.interactionManager.attackEntity(p, t);
        p.swingHand(Hand.MAIN_HAND);
    }
}
