package dev.venom;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {
    private static final int W = 370, H = 232;
    private static Cfg.Tab tab = Cfg.Tab.VISUALS;
    private static int colorIndex = 0;

    private record Hit(int x, int y, int w, int h, Runnable left, Runnable right) {}

    private final List<Hit> hits = new ArrayList<>();
    private TextFieldWidget field;
    private String waiting;   // "menu", "lock" or a module id while waiting for a key
    private String message = "";
    private int dragging = -1;
    private int px, py;

    public MenuScreen() {
        super(Text.literal("Venom Client"));
    }

    @Override
    protected void init() {
        px = (width - W) / 2;
        py = (height - H) / 2;
        field = new TextFieldWidget(textRenderer, px + 12, py + 40, 262, 16, Text.literal("mob"));
        field.setMaxLength(64);
        field.setText(Cfg.data.spawnType);
        field.setChangedListener(s -> Cfg.data.spawnType = s);
        addSelectableChild(field);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        // no blur: the dim layer is drawn in render()
    }

    @Override
    public void removed() {
        Cfg.save();
    }

    private void button(DrawContext c, int x, int y, int w, String text, boolean lit, int mx, int my,
                        Runnable left, Runnable right) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 20;
        int accent = 0xFF000000 | Cfg.color("accent");
        Draw.box(c, x, y, w, 20, lit ? accent : hover ? 0xFF8A8D99 : 0xFF2E303A);
        if (lit) c.fill(x + 4, y + 6, x + 7, y + 14, accent);
        c.drawCenteredTextWithShadow(textRenderer, text, x + w / 2, y + 6, lit ? 0xFFFFFFFF : 0xFFB8BAC4);
        hits.add(new Hit(x, y, w, 20, left, right));
    }

    private String keyName(int code) {
        return code <= 0 ? "none" : InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString();
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        hits.clear();
        int accent = 0xFF000000 | Cfg.color("accent");
        c.fill(0, 0, width, height, 0x70000000);
        Draw.box(c, px, py, W, H, accent);
        c.drawTextWithShadow(textRenderer, "VENOM CLIENT", px + 12, py + 10, accent);
        c.drawTextWithShadow(textRenderer, tab.name(), px + 100, py + 10, 0xFF777A85);
        c.fill(px + 284, py + 8, px + 285, py + H - 8, 0xFF2E303A);

        int ty = py + 12;
        for (Cfg.Tab t : Cfg.Tab.values()) {
            String name = t == Cfg.Tab.UI ? "UI" : t.name().charAt(0) + t.name().substring(1).toLowerCase();
            button(c, px + 290, ty, 72, name, t == tab, mx, my, () -> {
                tab = t;
                message = "";
                waiting = null;
                setFocused(null);
            }, null);
            ty += 24;
        }

        field.setVisible(tab == Cfg.Tab.WORLD);
        if (tab == Cfg.Tab.WORLD) world(c, mx, my, delta);
        else if (tab == Cfg.Tab.SETTINGS) settings(c, mx, my);
        else modules(c, mx, my);

        if (waiting != null) message = "Press a key (Esc = clear)";
        c.drawTextWithShadow(textRenderer, message, px + 12, py + H - 14, 0xFFFFD166);
    }

    private void modules(DrawContext c, int mx, int my) {
        int i = 0;
        for (Cfg.Module m : Cfg.MODULES) {
            if (m.tab() != tab) continue;
            int x = px + 10 + (i % 2) * 136, y = py + 26 + (i / 2) * 23;
            Integer bind = Cfg.data.binds.get(m.id());
            String text = m.name() + (bind == null ? "" : " [" + keyName(bind) + "]");
            button(c, x, y, 132, text, Cfg.enabled(m.id()), mx, my, () -> {
                Cfg.toggle(m.id());
                message = m.solo() && !VenomClient.solo() ? "Singleplayer only: inactive here" : "";
            }, () -> waiting = m.id());
            i++;
        }
        c.drawTextWithShadow(textRenderer, "Left click: on/off   Right click: set key", px + 12, py + H - 28, 0xFF777A85);
    }

    private void world(DrawContext c, int mx, int my, float delta) {
        c.drawTextWithShadow(textRenderer, "Mob name: zombie, cow, creeper, player...", px + 12, py + 28, 0xFF777A85);
        field.render(c, mx, my, delta);
        int a = px + 10, b = px + 146, y = py + 62;
        button(c, a, y, 132, "Spawn", false, mx, my,
                () -> message = Dummies.spawn(field.getText(), false) ? "" : "Unknown mob name", null);
        button(c, b, y, 132, "Clone me", false, mx, my, () -> Dummies.spawn("player", true), null);
        y += 23;
        button(c, a, y, 132, "Kill nearest", false, mx, my, Dummies::killNearest, null);
        button(c, b, y, 132, "Remove all (" + Dummies.count() + ")", false, mx, my, Dummies::removeAll, null);
        y += 23;
        button(c, a, y, 132, "Move: " + Dummies.MOVE[Dummies.move], Dummies.move != 0, mx, my, () -> {
            Dummies.move = (Dummies.move + 1) % Dummies.MOVE.length;
            if (Dummies.move == 2) Dummies.goHere();
        }, null);
        button(c, b, y, 132, "Freeze", Dummies.frozen, mx, my, () -> Dummies.frozen = !Dummies.frozen, null);
        y += 23;
        button(c, a, y, 132, "Rotate: " + Dummies.ROTATION[Dummies.rotation], Dummies.rotation != 0, mx, my, () -> {
            Dummies.rotation = (Dummies.rotation + 1) % Dummies.ROTATION.length;
        }, () -> {
            Dummies.rotation = 3;
            Dummies.turn += 45;
        });
        button(c, b, y, 132, "Anim: " + Dummies.ANIMATION[Dummies.animation], Dummies.animation != 0, mx, my,
                () -> Dummies.animation = (Dummies.animation + 1) % Dummies.ANIMATION.length, null);
        y += 23;
        button(c, a, y, 64, "Size -", false, mx, my, () -> Dummies.size = Math.max(0.25f, Dummies.size - 0.25f), null);
        button(c, a + 68, y, 64, "Size +", false, mx, my, () -> Dummies.size = Math.min(5f, Dummies.size + 0.25f), null);
        c.drawTextWithShadow(textRenderer, "x" + Dummies.size, b + 4, y + 6, 0xFFFFFFFF);
        y += 23;
        button(c, a, y, 132, "Disguise as mob", Dummies.disguise != null, mx, my,
                () -> message = Dummies.setDisguise(field.getText()) ? "Press F5 to see it" : "Unknown mob name", null);
        button(c, b, y, 132, "Remove disguise", false, mx, my, () -> Dummies.setDisguise(null), null);
    }

    private void settings(DrawContext c, int mx, int my) {
        int y = py + 26;
        for (int i = 0; i < Cfg.COLOR_IDS.length; i++) {
            int index = i;
            button(c, px + 10, y, 112, Cfg.COLOR_NAMES[i], i == colorIndex, mx, my, () -> colorIndex = index, null);
            Draw.round(c, px + 126, y + 3, 14, 14, 3, 0xFF000000 | Cfg.color(Cfg.COLOR_IDS[i]));
            y += 22;
        }
        int rgb = Cfg.color(Cfg.COLOR_IDS[colorIndex]);
        String[] names = {"R", "G", "B"};
        int[] colors = {0xFFE23B4E, 0xFF4CD964, 0xFF4AA8FF};
        for (int i = 0; i < 3; i++) {
            int value = rgb >> (16 - i * 8) & 255;
            int sy = py + 32 + i * 22;
            c.drawTextWithShadow(textRenderer, names[i], px + 148, sy, 0xFFFFFFFF);
            Draw.round(c, px + 160, sy + 2, 100, 5, 2, 0xFF2E303A);
            Draw.round(c, px + 160, sy + 2, Math.max(4, value * 100 / 255), 5, 2, colors[i]);
            c.drawTextWithShadow(textRenderer, String.valueOf(value), px + 263, sy, 0xFFB8BAC4);
        }
        button(c, px + 148, py + 104, 130, "Menu: " + keyName(Cfg.data.menuKey), "menu".equals(waiting), mx, my,
                () -> waiting = "menu", null);
        button(c, px + 148, py + 127, 130, "Lock: " + keyName(Cfg.data.lockKey), "lock".equals(waiting), mx, my,
                () -> waiting = "lock", null);
        button(c, px + 148, py + 150, 130, "Reset colors", false, mx, my, () -> Cfg.data.colors.clear(), null);
        button(c, px + 148, py + 173, 130, "Edit HUD positions", false, mx, my,
                () -> client.setScreen(new HudEditorScreen(this)), null);
    }

    private boolean slide(double mx) {
        String id = Cfg.COLOR_IDS[colorIndex];
        int value = (int) Math.max(0, Math.min(255, (mx - (px + 160)) * 255 / 100));
        int shift = 16 - dragging * 8;
        Cfg.setColor(id, Cfg.color(id) & ~(255 << shift) | value << shift);
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        if (waiting != null) return true;
        if (tab == Cfg.Tab.SETTINGS && mx >= px + 158 && mx <= px + 262) {
            for (int i = 0; i < 3; i++) {
                int sy = py + 32 + i * 22;
                if (my >= sy - 3 && my <= sy + 12) {
                    dragging = i;
                    return slide(mx);
                }
            }
        }
        for (Hit h : hits) {
            if (mx >= h.x && mx < h.x + h.w && my >= h.y && my < h.y + h.h) {
                Runnable action = button == 1 ? h.right : h.left;
                if (action != null) action.run();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        return dragging >= 0 ? slide(click.x()) : super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = -1;
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (waiting != null) {
            boolean clear = key == 256;
            if (waiting.equals("menu")) {
                if (!clear) Cfg.data.menuKey = key;
            } else if (waiting.equals("lock")) {
                if (!clear) Cfg.data.lockKey = key;
            } else if (clear) {
                Cfg.data.binds.remove(waiting);
            } else {
                Cfg.data.binds.put(waiting, key);
            }
            waiting = null;
            message = "";
            return true;
        }
        if (key == Cfg.data.menuKey && !field.isFocused()) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }
}
