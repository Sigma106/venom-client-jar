package dev.venom;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/**
 * Drag = move, snapping to screen edges, the centre, thirds (sections) and other elements.
 * Ctrl + drag = no snapping, quarter speed. Arrows = 1 px (Shift = 10). Right click = reset one.
 */
public class HudEditorScreen extends Screen {
    private static final int SNAP = 5;

    private final Screen parent;
    private String selected;
    private boolean dragging;
    private double rawX, rawY, lastX, lastY;
    private int guideX = -1, guideY = -1;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("Edit HUD"));
        this.parent = parent;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        Cfg.save();
        client.setScreen(parent);
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x60000000);
    }

    /** {x, y, w, h} of an element, or null if it is switched off. */
    private int[] bounds(String id) {
        if (!Cfg.enabled(id)) return null;
        int[] s = Hud.size(id, true);
        int[] p = Hud.position(id, width, height, s[0], s[1]);
        return new int[]{p[0], p[1], s[0], s[1]};
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        if (guideX >= 0) c.fill(guideX, 0, guideX + 1, height, 0x80FFD166);
        if (guideY >= 0) c.fill(0, guideY, width, guideY + 1, 0x80FFD166);
        for (String id : Hud.ELEMENTS) {
            int[] b = bounds(id);
            if (b == null) continue;
            Hud.draw(c, id, b[0], b[1], true);
            int color = id.equals(selected) ? 0xFF000000 | Cfg.color("accent") : 0x60FFFFFF;
            c.fill(b[0], b[1], b[0] + b[2], b[1] + 1, color);
            c.fill(b[0], b[1] + b[3] - 1, b[0] + b[2], b[1] + b[3], color);
            c.fill(b[0], b[1], b[0] + 1, b[1] + b[3], color);
            c.fill(b[0] + b[2] - 1, b[1], b[0] + b[2], b[1] + b[3], color);
        }
        c.drawCenteredTextWithShadow(textRenderer, "Drag to move (snaps). Hold Ctrl = precise.",
                width / 2, height / 2 - 20, 0xFFFFFFFF);
        c.drawCenteredTextWithShadow(textRenderer, "Arrows 1px, Shift+Arrows 10px. Right click = reset, R = reset all, Esc = save",
                width / 2, height / 2 - 8, 0xFFB8BAC4);
        if (selected != null && bounds(selected) != null) {
            int[] b = bounds(selected);
            c.drawCenteredTextWithShadow(textRenderer, selected + "  x " + b[0] + "  y " + b[1],
                    width / 2, height / 2 + 6, 0xFFFFD166);
        }
    }

    private void place(String id, int x, int y, int w, int h) {
        float fx = width > w ? Math.max(0, Math.min(1, x / (float) (width - w))) : 0;
        float fy = height > h ? Math.max(0, Math.min(1, y / (float) (height - h))) : 0;
        Cfg.data.hud.put(id, new float[]{fx, fy});
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        // last drawn is on top, so search backwards
        for (int i = Hud.ELEMENTS.length - 1; i >= 0; i--) {
            String id = Hud.ELEMENTS[i];
            int[] b = bounds(id);
            if (b == null || click.x() < b[0] || click.x() >= b[0] + b[2]
                    || click.y() < b[1] || click.y() >= b[1] + b[3]) continue;
            selected = id;
            if (click.button() == 1) {
                Cfg.data.hud.remove(id);
            } else if (click.button() == 0) {
                dragging = true;
                rawX = b[0];
                rawY = b[1];
                lastX = click.x();
                lastY = click.y();
            }
            return true;
        }
        selected = null;
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (!dragging || selected == null) return false;
        int[] b = bounds(selected);
        if (b == null) return false;
        boolean precise = VenomClient.keyDown(341) || VenomClient.keyDown(345); // either Ctrl
        double speed = precise ? 0.25 : 1;
        rawX = Math.max(0, Math.min(width - b[2], rawX + (click.x() - lastX) * speed));
        rawY = Math.max(0, Math.min(height - b[3], rawY + (click.y() - lastY) * speed));
        lastX = click.x();
        lastY = click.y();
        int x = (int) Math.round(rawX), y = (int) Math.round(rawY);
        guideX = guideY = -1;
        if (!precise) {
            int[] sx = snap(x, b[2], width, 0);
            int[] sy = snap(y, b[3], height, 1);
            x = sx[0];
            guideX = sx[1];
            y = sy[0];
            guideY = sy[1];
        }
        place(selected, x, y, b[2], b[3]);
        return true;
    }

    /** Returns {new position, guide line or -1}. axis 0 = horizontal, 1 = vertical. */
    private int[] snap(int pos, int len, int screen, int axis) {
        java.util.List<Integer> lines = new java.util.ArrayList<>(java.util.List.of(
                0, 4, screen / 3, screen / 2, screen * 2 / 3, screen - 4, screen));
        for (String id : Hud.ELEMENTS) {
            int[] o = id.equals(selected) ? null : bounds(id);
            if (o != null) {
                lines.add(o[axis]);
                lines.add(o[axis] + o[axis + 2]);
            }
        }
        int best = SNAP, result = pos, guide = -1;
        for (int line : lines) {
            for (int offset : new int[]{0, len / 2, len}) {
                int distance = Math.abs(pos + offset - line);
                int moved = line - offset;
                if (distance < best && moved >= 0 && moved <= screen - len) {
                    best = distance;
                    result = moved;
                    guide = Math.min(line, screen - 1);
                }
            }
        }
        return new int[]{result, guide};
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = false;
        guideX = guideY = -1;
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (key == 82) { // R
            Cfg.data.hud.clear();
            return true;
        }
        if (key >= 262 && key <= 265 && selected != null && bounds(selected) != null) { // arrows
            int[] b = bounds(selected);
            int step = VenomClient.keyDown(340) || VenomClient.keyDown(344) ? 10 : 1;
            int x = b[0] + (key == 262 ? step : key == 263 ? -step : 0);
            int y = b[1] + (key == 264 ? step : key == 265 ? -step : 0);
            place(selected, x, y, b[2], b[3]);
            return true;
        }
        return super.keyPressed(input);
    }
}
