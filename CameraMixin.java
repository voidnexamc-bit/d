package com.axclient.mixin;

import com.axclient.CameraControl;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Kamerayı oyuncudan bağımsız çevirir: oyuncu sabit kalır, ekran (kamera) döner. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Redirect(method = "update",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V", ordinal = 0))
    private void axclient$rotation(Camera instance, float yaw, float pitch) {
        float td = MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(true);
        float y = yaw + CameraControl.yawOffset(td);
        float p = MathHelper.clamp(pitch + CameraControl.pitchOffset(td), -90f, 90f);
        this.setRotation(y, p);
    }
}
