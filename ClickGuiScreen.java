package com.axclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class ClickGuiScreen extends Screen {
    private static final int RED = 0xFFE01B24;
    private static final int DARK_RED = 0xFF6E0A10;
    private static final int PANEL = 0xF0170709;
    private static final int ROW_OFF = 0xFF2A1013;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int DIM = 0xFF9C8A8C;
    private static final int WARN = 0xFFFFAA33;

    private static final int PW = 176, HEADER_H = 18, MOD_H = 20;

    private final long openTime;
    private long lastMs;
    private float expand = 0f, enabledAnim = Settings.killAura ? 1f : 0f;
    private float expandTb = 0f, tbAnim = Settings.triggerBot ? 1f : 0f;
    private boolean expandedTb = false;
    private int rowKaY, rowTbY;
    private static final int TB_H = 29;
    private float expandAa = 0f, aaAnim = Settings.aimAssist ? 1f : 0f;
    private boolean expandedAa = false;
    private int rowAaY, aaSliderY;
    private static final int AA_H = 50;
    private float aa3dAnim = Settings.aimAssist3d ? 1f : 0f;
    private int aaCheckY;
    private final float[] checkAnim = {
            Settings.jump ? 1f : 0f, Settings.target ? 1f : 0f, Settings.targetEsp ? 1f : 0f};
    private boolean expanded = false;
    private int dragging = -1;

    private int px, py, sliderX;
    private final int sliderW = 58;
    private final int[] rowY = new int[5];
    private final int[] rowH = new int[5];

    public ClickGuiScreen() {
        super(Text.literal("AxClient"));
        openTime = Util.getMeasuringTimeMs();
        lastMs = openTime;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static float ease(float t) {
        float k = 1f - t;
        return 1f - k * k * k;
    }

    private static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    private static void roundRect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        for (int row = 0; row < h; row++) {
            int inset = 0;
            int d = Math.min(row, h - 1 - row);
            if (d < r) {
                double dy = r - d - 0.5;
                inset = r - (int) Math.sqrt(Math.max(0, r * r - dy * dy));
            }
            c.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
        }
    }

    // ------------------------------------------------------------ render
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = Util.getMeasuringTimeMs();
        float dt = Math.min((now - lastMs) / 1000f, 0.1f);
        lastMs = now;
        float open = ease(Math.min(1f, (now - openTime) / 380f));

        int alpha = (int) (open * 205);
        ctx.fillGradient(0, 0, width, height, (alpha << 24) | 0x140204, (alpha << 24) | 0x3A070B);

        drawLogo(ctx, now, open);

        expand += ((expanded ? 1f : 0f) - expand) * (1f - (float) Math.exp(-dt * 14f));
        enabledAnim += ((Settings.killAura ? 1f : 0f) - enabledAnim) * (1f - (float) Math.exp(-dt * 16f));
        boolean[] vals = {Settings.jump, Settings.target, Settings.targetEsp};
        for (int i = 0; i < 3; i++) {
            checkAnim[i] += ((vals[i] ? 1f : 0f) - checkAnim[i]) * (1f - (float) Math.exp(-dt * 18f));
        }

        boolean chunk = Settings.distance >= 20;
        rowH[0] = 18; rowH[1] = 18; rowH[2] = 18;
        rowH[3] = 29 + (chunk ? 11 : 0);
        rowH[4] = 29;
        int total = 8;
        for (int h : rowH) total += h;

        expandTb += ((expandedTb ? 1f : 0f) - expandTb) * (1f - (float) Math.exp(-dt * 14f));
        tbAnim += ((Settings.triggerBot ? 1f : 0f) - tbAnim) * (1f - (float) Math.exp(-dt * 16f));
        expandAa += ((expandedAa ? 1f : 0f) - expandAa) * (1f - (float) Math.exp(-dt * 14f));
        aaAnim += ((Settings.aimAssist ? 1f : 0f) - aaAnim) * (1f - (float) Math.exp(-dt * 16f));
        aa3dAnim += ((Settings.aimAssist3d ? 1f : 0f) - aa3dAnim) * (1f - (float) Math.exp(-dt * 18f));

        px = 14 - (int) ((1f - open) * (PW + 30));
        sliderX = px + 72;
        int contentH = (int) (total * expand);
        int contentTb = (int) (TB_H * expandTb);
        int contentAa = (int) (AA_H * expandAa);
        int fullH = HEADER_H + MOD_H * 3 + contentH + contentTb + contentAa;
        int basePy = Math.max(62, height - 202);
        py = Math.max(40, Math.min(basePy, height - fullH - 4));

        // panel
        ctx.fill(px - 1, py - 1, px + PW + 1, py + fullH + 1, 0x66E01B24);
        ctx.fill(px, py, px + PW, py + fullH, PANEL);
        ctx.fill(px, py, px + PW, py + HEADER_H, DARK_RED);
        ctx.fill(px, py, px + 3, py + HEADER_H, RED);
        ctx.drawText(textRenderer, "Combat", px + 9, py + 5, WHITE, true);

        // KillAura satırı
        rowKaY = py + HEADER_H;
        drawModuleRow(ctx, rowKaY, "KillAura", enabledAnim, expanded, mx, my);

        // KillAura ayarları (açılır menü)
        int y0 = rowKaY + MOD_H;
        for (int i = 0, y = y0 + 4; i < 5; i++) { rowY[i] = y; y += rowH[i]; }
        if (contentH > 1) {
            ctx.enableScissor(px, y0, px + PW, y0 + contentH);
            drawSlider(ctx, rowY[0], "Reach", (float) ((Settings.reach - 3.0) / 3.0),
                    String.format("%.1f", Settings.reach));
            drawCheck(ctx, rowY[1], "Jump:", checkAnim[0]);
            drawCheck(ctx, rowY[2], "Target:", checkAnim[1]);
            drawSlider(ctx, rowY[3], "Distance", (Settings.distance - 10) / 10f,
                    chunk ? "Chunk" : String.valueOf(Settings.distance));
            int wc = Settings.target ? DIM : WARN;
            ctx.drawText(textRenderer, "(Target açık olmalı)", px + 9, rowY[3] + 19, wc, false);
            if (chunk) {
                ctx.drawText(textRenderer, "Oyuncunun chunk mesafesine göre", px + 9, rowY[3] + 30, DIM, false);
            }
            drawCheck(ctx, rowY[4], "Target Esp:", checkAnim[2]);
            ctx.drawText(textRenderer, "Target açık olması gerek", px + 9, rowY[4] + 19, wc, false);
            ctx.disableScissor();
        }

        // TriggerBot satırı
        rowTbY = y0 + contentH;
        drawModuleRow(ctx, rowTbY, "TriggerBot", tbAnim, expandedTb, mx, my);
        int y0Tb = rowTbY + MOD_H;
        if (contentTb > 1) {
            ctx.enableScissor(px, y0Tb, px + PW, y0Tb + contentTb);
            ctx.drawText(textRenderer, "Silahın bekleme süresine göre", px + 9, y0Tb + 5, DIM, false);
            ctx.drawText(textRenderer, "(değişecek bir şey yok)", px + 9, y0Tb + 17, DIM, false);
            ctx.disableScissor();
        }

        // AimAssist satırı
        rowAaY = y0Tb + contentTb;
        drawModuleRow(ctx, rowAaY, "AimAssist", aaAnim, expandedAa, mx, my);
        int y0Aa = rowAaY + MOD_H;
        aaSliderY = y0Aa + 2;
        if (contentAa > 1) {
            ctx.enableScissor(px, y0Aa, px + PW, y0Aa + contentAa);
            drawSlider(ctx, aaSliderY, "Speed", (Settings.aimSpeed - 1) / 99f, String.valueOf(Settings.aimSpeed));
            aaCheckY = y0Aa + 20;
            drawCheck(ctx, aaCheckY, "3D:", aa3dAnim);
            ctx.drawText(textRenderer, "3. görüş, ben sabit kalırım", px + 9, aaCheckY + 19, DIM, false);
            ctx.disableScissor();
        }
    }

    private void drawModuleRow(DrawContext c, int y, String name, float anim, boolean open, int mx, int my) {
        boolean hover = mx >= px && mx < px + PW && my >= y && my < y + MOD_H;
        int col = mix(ROW_OFF, RED, anim);
        if (hover) col = mix(col, WHITE, 0.08f);
        c.fill(px, y, px + PW, y + MOD_H, col);
        c.drawText(textRenderer, name, px + 9, y + 6, WHITE, true);
        c.drawText(textRenderer, open ? "^" : "v", px + PW - 12, y + 6, 0xFFDDCCCC, false);
    }

    private void drawSlider(DrawContext c, int ry, String label, float t, String value) {
        t = MathHelper.clamp(t, 0f, 1f);
        c.drawText(textRenderer, label, px + 9, ry + 5, WHITE, false);
        int ty = ry + 8;
        c.fill(sliderX, ty, sliderX + sliderW, ty + 2, 0xFF3A2024);
        int kx = sliderX + (int) (t * sliderW);
        c.fill(sliderX, ty, kx, ty + 2, RED);
        roundRect(c, kx - 3, ry + 4, 7, 10, 3, WHITE);
        c.drawText(textRenderer, value, sliderX + sliderW + 8, ry + 5, 0xFFFFC9C9, false);
    }

    private void drawCheck(DrawContext c, int ry, String label, float anim) {
        c.drawText(textRenderer, label, px + 9, ry + 5, WHITE, false);
        int bx = sliderX, by = ry + 4;
        c.fill(bx, by, bx + 10, by + 10, RED);                      // kenarlık
        c.fill(bx + 1, by + 1, bx + 9, by + 9, 0xFF170709);         // iç (kapalıyken şeffaf/boş)
        int a = (int) (anim * 255);
        if (a > 0) c.fill(bx + 1, by + 1, bx + 9, by + 9, (a << 24) | 0xE01B24); // açık = kırmızı
    }

    private void drawLogo(DrawContext c, long now, float open) {
        int cx = width / 2;
        float bob = (float) Math.sin(now / 600.0) * 2f;
        int y = (int) (10 + bob - (1f - open) * 60);
        float pulse = 0.5f + 0.5f * (float) Math.sin(now / 350.0);

        int lw = 36, lh = 22, gap = 8;
        int lx = cx - gap / 2 - lw, rx = cx + gap / 2;

        // parıltı
        int ga = (int) ((0x18 + 0x18 * pulse) * open);
        roundRect(c, lx - 16, y - 8, lw * 2 + gap + 32, lh + 16, 14, (ga << 24) | 0xE01B24);

        int frame = mix(0xFFB01018, 0xFFFF4A52, pulse);
        // saplar
        c.fill(lx - 10, y + 3, lx + 2, y + 6, frame);
        c.fill(rx + lw - 2, y + 3, rx + lw + 10, y + 6, frame);
        // köprü
        c.fill(cx - gap / 2 - 1, y + 6, cx + gap / 2 + 1, y + 9, frame);
        // camlar
        for (int i = 0; i < 2; i++) {
            int x = i == 0 ? lx : rx;
            roundRect(c, x, y, lw, lh, 8, frame);
            roundRect(c, x + 2, y + 2, lw - 4, lh - 4, 6, 0xFF0B0204);
            c.fill(x + 7, y + 5, x + 14, y + 7, 0x66FFFFFF);
            c.fill(x + 7, y + 8, x + 10, y + 10, 0x44FFFFFF);
        }

        // yazı
        c.getMatrices().push();
        c.getMatrices().translate(cx, y + lh + 8, 0);
        c.getMatrices().scale(1.6f, 1.6f, 1f);
        c.drawCenteredTextWithShadow(textRenderer, "AxClient", 0, 0, mix(0xFFB01018, 0xFFFF5A62, pulse));
        c.getMatrices().pop();
    }

    // ------------------------------------------------------------ input
    private void updateSlider(double mx) {
        float t = MathHelper.clamp((float) ((mx - sliderX) / sliderW), 0f, 1f);
        if (dragging == 0) Settings.reach = 3.0 + t * 3.0;
        else if (dragging == 1) Settings.distance = Math.round(10 + t * 10);
        else if (dragging == 2) Settings.aimSpeed = Math.round(1 + t * 99);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        boolean inX = mx >= px && mx < px + PW;
        if (inX && my >= rowKaY && my < rowKaY + MOD_H) {
            if (button == 0) Settings.killAura = !Settings.killAura;   // sol tık: aç/kapat
            else if (button == 1) expanded = !expanded;                // sağ tık: menü
            return true;
        }
        if (inX && my >= rowTbY && my < rowTbY + MOD_H) {
            if (button == 0) Settings.triggerBot = !Settings.triggerBot;
            else if (button == 1) expandedTb = !expandedTb;
            return true;
        }
        if (inX && my >= rowAaY && my < rowAaY + MOD_H) {
            if (button == 0) Settings.aimAssist = !Settings.aimAssist;
            else if (button == 1) expandedAa = !expandedAa;
            return true;
        }
        if (button == 0 && expandAa > 0.95f && inX && my >= aaCheckY && my < aaCheckY + 18) {
            Settings.aimAssist3d = !Settings.aimAssist3d;
            return true;
        }
        if (button == 0 && expandAa > 0.95f && inX && my >= aaSliderY && my < aaSliderY + 18) {
            dragging = 2; updateSlider(mx); return true;
        }
        if (button == 0 && expand > 0.95f) {
            for (int i = 0; i < 5; i++) {
                if (inX && my >= rowY[i] && my < rowY[i] + 18) {
                    switch (i) {
                        case 0 -> { dragging = 0; updateSlider(mx); }
                        case 1 -> Settings.jump = !Settings.jump;
                        case 2 -> Settings.target = !Settings.target;
                        case 3 -> { dragging = 1; updateSlider(mx); }
                        case 4 -> Settings.targetEsp = !Settings.targetEsp;
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging >= 0) { updateSlider(mx); return true; }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = -1;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
