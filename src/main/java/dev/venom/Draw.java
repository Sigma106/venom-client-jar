package dev.venom;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public final class Draw {
    public static final Identifier BACKGROUND = Identifier.of("venomclient", "textures/background.png");

    public static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    /** Black glossy box with a thin border. */
    public static void box(DrawContext c, int x, int y, int w, int h, int border) {
        round(c, x, y, w, h, 5, border);
        round(c, x + 1, y + 1, w - 2, h - 2, 4, 0xE8090A0E);
    }

    public static void background(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        float scale = Math.max(sw / 1920f, sh / 1080f);
        int w = (int) Math.ceil(1920 * scale);
        int h = (int) Math.ceil(1080 * scale);
        c.drawTexture(RenderPipelines.GUI_TEXTURED, BACKGROUND, (sw - w) / 2, (sh - h) / 2, 0f, 0f, w, h, 1920, 1080, 1920, 1080);
        c.fill(0, 0, sw, sh, 0x50000000);
    }
}
