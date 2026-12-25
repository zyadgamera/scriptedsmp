package com.scriptedsmp.client;

import com.scriptedsmp.Net;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.sound.SoundEvents;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A small menu kit: everything is drawn on a 420 x 260 canvas that shrinks to fit any window or GUI
 * scale, over a slowly moving gradient, with buttons that ease in and out on hover.
 */
abstract class GradientScreen extends Screen {
    static final int W = 420, H = 260;

    private record Zone(int x, int y, int w, int h, Runnable action) {}

    private final List<Zone> zones = new ArrayList<>();
    private final Map<String, Float> glow = new HashMap<>();
    private final long opened = Util.getMeasuringTimeMs();
    private long last = opened, pageStart = opened;
    private float scale = 1, left, top, frame;
    protected int mx, my;

    GradientScreen(String title) { super(Text.literal(title)); }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}

    protected void newPage() { pageStart = Util.getMeasuringTimeMs(); }

    protected abstract void draw(DrawContext g);

    /** pages that use the whole window instead of the small canvas */
    protected boolean fullScreen() { return false; }
    protected void drawFull(DrawContext g) {}

    /** how far the hover animations move this frame, 0..1 */
    protected float frame() { return frame; }
    protected long sincePage() { return Util.getMeasuringTimeMs() - pageStart; }
    protected void zone(int x, int y, int w, int h, Runnable action) { zones.add(new Zone(x, y, w, h, action)); }

    static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int x = a >>> shift & 255, y = b >>> shift & 255;
            out |= (int) (x + (y - x) * t) << shift;
        }
        return out;
    }

    /** a colour that drifts around blue, purple and pink */
    static int hue(double phase) {
        int[] stops = {0xFF5B6CFF, 0xFF9B5CFF, 0xFFE0559A, 0xFF34B6D8};
        double p = phase % stops.length;
        if (p < 0) p += stops.length;
        int i = (int) p;
        return mix(stops[i], stops[(i + 1) % stops.length], (float) (p - i));
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        frame = Math.min(1, (now - last) / 90f);
        last = now;
        double t = (now - opened) / 2500.0;
        if (fullScreen()) {
            scale = 1;
            left = top = 0;
            mx = mouseX;
            my = mouseY;
            zones.clear();
            drawFull(g);
            return;
        }

        float appear = ease((now - opened) / 250f);
        int alpha = (int) (appear * 215) << 24;
        g.fillGradient(0, 0, width, height, mix(0xFF07070F, hue(t), 0.28f) & 0xFFFFFF | alpha,
            mix(0xFF07070F, hue(t + 1.7), 0.42f) & 0xFFFFFF | alpha);

        scale = Math.min(1f, Math.min((width - 8f) / W, (height - 8f) / H));
        left = (width - W * scale) / 2;
        float slide = (1 - ease((now - pageStart) / 280f)) * 22;
        top = (height - H * scale) / 2 + slide;
        mx = (int) ((mouseX - left) / scale);
        my = (int) ((mouseY - top) / scale);

        zones.clear();
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(left, top);
        g.getMatrices().scale(scale, scale);
        draw(g);
        g.getMatrices().popMatrix();
    }

    /** A gradient box that lights up and lifts when hovered. Returns how lit it is, 0..1. */
    protected float tile(DrawContext g, String key, int x, int y, int w, int h, boolean selected, Runnable action) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + h;
        float v = glow.getOrDefault(key, 0f);
        v += ((over ? 1 : 0) - v) * frame;
        glow.put(key, v);
        zones.add(new Zone(x, y, w, h, action));
        int lift = Math.round(v * 2);
        double phase = (Util.getMeasuringTimeMs() - opened) / 1800.0 + x / 260.0 + y / 400.0;
        float strength = selected ? 1f : v * 0.75f;
        int topColor = mix(0xF0191A2A, hue(phase), strength * 0.85f);
        int bottomColor = mix(0xF00F1019, hue(phase + 0.9), strength * 0.6f);
        if (selected || v > 0.05f) g.fill(x - 1, y - 1 - lift, x + w + 1, y + h + 1 - lift, mix(0x00FFFFFF, 0xB0FFFFFF, selected ? 1 : v));
        g.fillGradient(x, y - lift, x + w, y + h - lift, topColor, bottomColor);
        g.fill(x, y - lift, x + w, y - lift + 1, 0x30FFFFFF);
        return v;
    }

    protected void button(DrawContext g, String key, String label, int x, int y, int w, int h, boolean selected, Runnable action) {
        int lift = Math.round(tile(g, key, x, y, w, h, selected, action) * 2);
        g.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + (h - 8) / 2 - lift, 0xFFFFFFFF);
    }

    protected void title(DrawContext g, String big, String small) {
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(W / 2f, 4);
        g.getMatrices().scale(1.8f, 1.8f);
        g.drawCenteredTextWithShadow(textRenderer, big, 0, 0, 0xFFFFFFFF);
        g.getMatrices().popMatrix();
        g.drawCenteredTextWithShadow(textRenderer, small, W / 2, 23, 0xFFB9BCD6);
    }

    protected void send(String data) {
        ClientPlayNetworking.send(new Net.Pick(data));
        close();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double x = (click.x() - left) / scale, y = (click.y() - top) / scale;
        for (Zone z : zones) {
            if (x >= z.x && x < z.x + z.w && y >= z.y && y < z.y + z.h) {
                client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                z.action.run();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }
}
