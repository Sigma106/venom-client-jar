package dev.venom;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.util.Identifier;

public final class Draw {
    public static final Identifier BACKGROUND = new Identifier("venomclient", "textures/background.png");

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
        c.drawTexture(BACKGROUND, (sw - w) / 2, (sh - h) / 2, w, h, 0f, 0f, 1920, 1080, 1920, 1080);
        c.fill(0, 0, sw, sh, 0x50000000);
    }

    public static void button(DrawContext c, ClickableWidget b) {
        int x = b.getX(), y = b.getY(), w = b.getWidth(), h = b.getHeight();
        boolean hot = b.active && (b.isHovered() || b.isFocused());
        int accent = 0xFF000000 | Cfg.color("accent");
        box(c, x, y, w, h, hot ? accent : 0xFF3A3D49);
        if (hot) c.fill(x + 3, y + 5, x + 5, y + h - 5, accent);
        label(c, b, x, y, w, h);
    }

    public static void label(DrawContext c, ClickableWidget b, int x, int y, int w, int h) {
        MinecraftClient mc = MinecraftClient.getInstance();
        c.enableScissor(x + 2, y, x + w - 2, y + h);
        c.drawCenteredTextWithShadow(mc.textRenderer, b.getMessage(), x + w / 2, y + (h - 8) / 2,
                b.active ? 0xFFFFFFFF : 0xFF777A85);
        c.disableScissor();
    }
}
