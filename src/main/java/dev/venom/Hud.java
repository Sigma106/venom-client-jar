package dev.venom;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/** Every HUD element has a size and can be drawn anywhere, so the editor can move it. */
public final class Hud {
    public static final String[] ELEMENTS = {"watermark", "fps", "ping", "cps", "coords", "array_list",
            "keystrokes", "armor_hud", "potion_hud", "target_hud", "custom_hud"};

    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();

    public static void click(int button) {
        if (button == 0) LEFT.add(System.currentTimeMillis());
        if (button == 1) RIGHT.add(System.currentTimeMillis());
    }

    private static int lastSecond(Deque<Long> q) {
        long limit = System.currentTimeMillis() - 1000;
        while (!q.isEmpty() && q.peek() < limit) q.poll();
        return q.size();
    }

    public static void register() {
        HudElementRegistry.addLast(Identifier.of("venomclient", "hud"), (c, ticks) -> render(c));
        // hide the vanilla pieces while the custom hotbar is on
        for (Identifier id : new Identifier[]{VanillaHudElements.HOTBAR, VanillaHudElements.ARMOR_BAR,
                VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.AIR_BAR,
                VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL}) {
            HudElementRegistry.replaceElement(id, vanilla -> hideable(vanilla));
        }
    }

    private static HudElement hideable(HudElement vanilla) {
        return (c, ticks) -> {
            ClientPlayerEntity p = MinecraftClient.getInstance().player;
            if (!Cfg.on("custom_hud") || p == null || p.isSpectator()) vanilla.render(c, ticks);
        };
    }

    private static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()
                || mc.currentScreen instanceof HudEditorScreen) return;
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        for (String id : ELEMENTS) {
            if (!Cfg.on(id) || id.equals("custom_hud") && mc.player.isSpectator()) continue;
            int[] s = size(id, false);
            if (s[0] == 0) continue;
            int[] at = position(id, sw, sh, s[0], s[1]);
            draw(c, id, at[0], at[1], false);
        }
    }

    public static int[] position(String id, int sw, int sh, int w, int h) {
        float[] saved = Cfg.data.hud.get(id);
        int x, y;
        if (saved != null) {
            x = Math.round(saved[0] * (sw - w));
            y = Math.round(saved[1] * (sh - h));
        } else {
            x = 5;
            switch (id) {
                case "watermark" -> y = 4;
                case "fps" -> y = 22;
                case "ping" -> y = 36;
                case "cps" -> y = 50;
                case "coords" -> y = 64;
                case "array_list" -> { x = sw - w; y = 4; }
                case "keystrokes" -> y = sh - h - 4;
                case "armor_hud" -> { x = sw / 2 + 96; y = sh - h - 4; }
                case "potion_hud" -> { x = sw - w - 4; y = sh / 2 - 20; }
                case "target_hud" -> { x = sw / 2 + 14; y = sh / 2 + 10; }
                default -> { x = (sw - w) / 2; y = sh - h - 1; }
            }
        }
        return new int[]{Math.max(0, Math.min(x, sw - w)), Math.max(0, Math.min(y, sh - h))};
    }

    private static String text(String id) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        return switch (id) {
            case "watermark" -> "VENOM CLIENT";
            case "fps" -> "FPS " + mc.getCurrentFps();
            case "ping" -> {
                PlayerListEntry e = mc.getNetworkHandler() == null ? null
                        : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                yield "Ping " + (e == null ? 0 : e.getLatency()) + " ms";
            }
            case "cps" -> "CPS " + lastSecond(LEFT) + " | " + lastSecond(RIGHT);
            default -> "XYZ " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ();
        };
    }

    private static List<String> modules(boolean preview) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        List<String> names = new ArrayList<>();
        for (Cfg.Module m : Cfg.MODULES) {
            if (m.tab() != Cfg.Tab.UI && Cfg.on(m.id())) names.add(m.name());
        }
        if (names.isEmpty() && preview) names.add("Array List");
        names.sort(Comparator.comparingInt((String s) -> font.getWidth(s)).reversed());
        return names;
    }

    private static List<String> potions(boolean preview) {
        List<String> out = new ArrayList<>();
        for (StatusEffectInstance e : MinecraftClient.getInstance().player.getStatusEffects()) {
            int sec = e.getDuration() / 20;
            String time = e.isInfinite() ? "inf" : sec / 60 + ":" + String.format("%02d", sec % 60);
            out.add(e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + "  " + time);
        }
        if (out.isEmpty() && preview) out.add("Speed 1  1:30");
        return out;
    }

    private static List<ItemStack> armor() {
        List<ItemStack> out = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = MinecraftClient.getInstance().player.getEquippedStack(slot);
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    private static int widest(List<String> list) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        return list.stream().mapToInt(font::getWidth).max().orElse(0);
    }

    /** {width, height}; width 0 means there is nothing to show. */
    public static int[] size(String id, boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return switch (id) {
            case "array_list" -> {
                List<String> l = modules(preview);
                yield new int[]{l.isEmpty() ? 0 : widest(l) + 10, l.size() * 11};
            }
            case "potion_hud" -> {
                List<String> l = potions(preview);
                yield new int[]{l.isEmpty() ? 0 : widest(l) + 10, l.size() * 16};
            }
            case "armor_hud" -> {
                int n = armor().size();
                yield new int[]{n == 0 && !preview ? 0 : Math.max(1, n) * 18, 16};
            }
            case "keystrokes" -> new int[]{64, 86};
            case "target_hud" -> new int[]{preview || mc.targetedEntity instanceof LivingEntity ? 130 : 0, 34};
            case "custom_hud" -> new int[]{212, 53};
            case "watermark" -> new int[]{mc.textRenderer.getWidth(text(id)) + 16, 15};
            default -> new int[]{mc.textRenderer.getWidth(text(id)) + 6, 12};
        };
    }

    public static void draw(DrawContext c, String id, int x, int y, boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        TextRenderer font = mc.textRenderer;
        int accent = 0xFF000000 | Cfg.color("accent");
        int[] size = size(id, preview);
        switch (id) {
            case "watermark" -> {
                Draw.box(c, x, y, size[0], 15, 0xFF3A3D49);
                c.fill(x + 3, y + 3, x + 5, y + 12, accent);
                c.drawTextWithShadow(font, text(id), x + 9, y + 4, accent);
            }
            case "array_list" -> {
                int ay = y;
                for (String s : modules(preview)) {
                    int left = x + size[0] - font.getWidth(s) - 10;
                    c.fill(left, ay, x + size[0], ay + 11, 0xB0000000);
                    c.fill(x + size[0] - 2, ay, x + size[0], ay + 11, accent);
                    c.drawTextWithShadow(font, s, left + 4, ay + 2, 0xFFFFFFFF);
                    ay += 11;
                }
            }
            case "keystrokes" -> {
                key(c, mc.options.forwardKey, "W", x + 22, y, 20);
                key(c, mc.options.leftKey, "A", x, y + 22, 20);
                key(c, mc.options.backKey, "S", x + 22, y + 22, 20);
                key(c, mc.options.rightKey, "D", x + 44, y + 22, 20);
                key(c, mc.options.attackKey, "LMB", x, y + 44, 31);
                key(c, mc.options.useKey, "RMB", x + 33, y + 44, 31);
                key(c, mc.options.jumpKey, "SPACE", x, y + 66, 64);
            }
            case "armor_hud" -> {
                List<ItemStack> list = armor();
                if (list.isEmpty()) c.drawTextWithShadow(font, "A", x + 6, y + 4, 0xFFFFFFFF);
                int ax = x;
                for (ItemStack stack : list) {
                    item(c, stack, ax, y);
                    ax += 18;
                }
            }
            case "potion_hud" -> {
                int py = y;
                for (String s : potions(preview)) {
                    Draw.box(c, x, py, size[0], 14, 0xFF3A3D49);
                    c.drawTextWithShadow(font, s, x + 5, py + 3, 0xFFFFFFFF);
                    py += 16;
                }
            }
            case "target_hud" -> {
                LivingEntity t = mc.targetedEntity instanceof LivingEntity l ? l : p;
                Draw.box(c, x, y, 130, 34, accent);
                c.drawTextWithShadow(font, t.getName(), x + 6, y + 5, 0xFFFFFFFF);
                float part = Math.max(0, Math.min(1, t.getHealth() / t.getMaxHealth()));
                c.fill(x + 6, y + 17, x + 124, y + 21, 0xFF33353F);
                c.fill(x + 6, y + 17, x + 6 + (int) (118 * part), y + 21, accent);
                String info = String.format("%.1f HP   %.1f m", t.getHealth(), p.distanceTo(t));
                c.drawTextWithShadow(font, info, x + 6, y + 23, 0xFFB8BAC4);
            }
            case "custom_hud" -> hotbar(c, x + 28, y + 31, accent);
            default -> {
                c.fill(x, y, x + size[0], y + 12, 0xA0000000);
                c.drawTextWithShadow(font, text(id), x + 3, y + 2, 0xFFFFFFFF);
            }
        }
    }

    private static void item(DrawContext c, ItemStack stack, int x, int y) {
        c.drawItem(stack, x, y);
        c.drawStackOverlay(MinecraftClient.getInstance().textRenderer, stack, x, y);
    }

    /** x, y = top left of the nine slots; bars sit above, offhand to the left. */
    private static void hotbar(DrawContext c, int x, int y, int accent) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        TextRenderer font = mc.textRenderer;
        Draw.box(c, x - 2, y - 2, 186, 24, 0xFF3A3D49);
        for (int i = 0; i < 9; i++) {
            int sx = x + 1 + i * 20;
            if (i == p.getInventory().getSelectedSlot()) {
                Draw.round(c, sx - 1, y, 20, 20, 4, accent);
                Draw.round(c, sx, y + 1, 18, 18, 3, 0xFF15161C);
            }
            item(c, p.getInventory().getStack(i), sx + 1, y + 2);
        }
        ItemStack off = p.getOffHandStack();
        if (!off.isEmpty()) {
            Draw.box(c, x - 28, y - 2, 24, 24, 0xFF3A3D49);
            item(c, off, x - 24, y + 2);
        }
        if (mc.interactionManager == null || !mc.interactionManager.hasStatusBars()) return;
        bar(c, x - 2, y - 13, 90, p.getHealth() / p.getMaxHealth(), 0xFFE23B4E);
        c.drawTextWithShadow(font, "HP " + (int) Math.ceil(p.getHealth()), x - 2, y - 23, 0xFFFFFFFF);
        bar(c, x + 94, y - 13, 90, p.getHungerManager().getFoodLevel() / 20f, 0xFFD99A3D);
        String food = "Food " + p.getHungerManager().getFoodLevel();
        c.drawTextWithShadow(font, food, x + 184 - font.getWidth(food), y - 23, 0xFFFFFFFF);
        if (p.getArmor() > 0) bar(c, x - 2, y - 29, 90, p.getArmor() / 20f, 0xFFC9CCD6);
        if (p.getAir() < p.getMaxAir()) bar(c, x + 94, y - 29, 90, p.getAir() / (float) p.getMaxAir(), 0xFF4AA8FF);
        bar(c, x - 2, y - 6, 186, p.experienceProgress, 0xFF7CE65A);
        if (p.experienceLevel > 0) {
            c.drawCenteredTextWithShadow(font, String.valueOf(p.experienceLevel), x + 91, y - 17, 0xFF7CE65A);
        }
    }

    private static void bar(DrawContext c, int x, int y, int w, float part, int color) {
        part = Math.max(0, Math.min(1, part));
        Draw.round(c, x, y, w, 4, 2, 0xC0000000);
        if (part > 0) Draw.round(c, x, y, Math.max(2, (int) (w * part)), 4, 2, color);
    }

    private static void key(DrawContext c, KeyBinding key, String name, int x, int y, int w) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        boolean down = key.isPressed();
        Draw.round(c, x, y, w, 20, 4, down ? 0xFF000000 | Cfg.color("accent") : 0xC0090A0E);
        c.drawText(font, name, x + (w - font.getWidth(name)) / 2, y + 6, down ? 0xFF000000 : 0xFFFFFFFF, false);
    }
}
