package dev.venom;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

public final class Hud {
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>(), FRAMES = new ArrayDeque<>();

    public static void click(int button) {
        if (button == 0) LEFT.add(System.currentTimeMillis());
        if (button == 1) RIGHT.add(System.currentTimeMillis());
    }

    private static int lastSecond(Deque<Long> q) {
        long limit = System.currentTimeMillis() - 1000;
        while (!q.isEmpty() && q.peek() < limit) q.poll();
        return q.size();
    }

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        FRAMES.add(System.currentTimeMillis());
        int fps = lastSecond(FRAMES);
        if (p == null || mc.options.hudHidden || mc.options.debugEnabled) return;

        TextRenderer font = mc.textRenderer;
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        int accent = 0xFF000000 | Cfg.color("accent");
        int y = 6;

        if (Cfg.on("watermark")) {
            Draw.box(c, 5, y - 2, font.getWidth("VENOM CLIENT") + 16, 15, 0xFF3A3D49);
            c.fill(8, y + 1, 10, y + 10, accent);
            c.drawTextWithShadow(font, "VENOM CLIENT", 14, y + 2, accent);
            y += 18;
        }
        if (Cfg.on("fps")) y = line(c, font, "FPS " + fps, y);
        if (Cfg.on("ping") && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
            y = line(c, font, "Ping " + (entry == null ? 0 : entry.getLatency()) + " ms", y);
        }
        if (Cfg.on("cps")) y = line(c, font, "CPS " + lastSecond(LEFT) + " | " + lastSecond(RIGHT), y);
        if (Cfg.on("coords")) {
            line(c, font, "XYZ " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ(), y);
        }

        if (Cfg.on("array_list")) {
            List<String> names = new ArrayList<>();
            for (Cfg.Module m : Cfg.MODULES) {
                if (m.tab() != Cfg.Tab.UI && Cfg.on(m.id())) names.add(m.name());
            }
            names.sort(Comparator.comparingInt((String s) -> font.getWidth(s)).reversed());
            int ay = 4;
            for (String s : names) {
                int w = font.getWidth(s);
                c.fill(sw - w - 10, ay, sw, ay + 11, 0xB0000000);
                c.fill(sw - 2, ay, sw, ay + 11, accent);
                c.drawTextWithShadow(font, s, sw - w - 6, ay + 2, 0xFFFFFFFF);
                ay += 11;
            }
        }

        if (Cfg.on("keystrokes")) {
            int x = 6, ky = sh - 88;
            key(c, font, mc.options.forwardKey, "W", x + 22, ky, 20);
            key(c, font, mc.options.leftKey, "A", x, ky + 22, 20);
            key(c, font, mc.options.backKey, "S", x + 22, ky + 22, 20);
            key(c, font, mc.options.rightKey, "D", x + 44, ky + 22, 20);
            key(c, font, mc.options.attackKey, "LMB", x, ky + 44, 31);
            key(c, font, mc.options.useKey, "RMB", x + 33, ky + 44, 31);
            key(c, font, mc.options.jumpKey, "SPACE", x, ky + 66, 64);
        }

        if (Cfg.on("armor_hud")) {
            int x = sw / 2 + 96;
            for (ItemStack stack : p.getArmorItems()) {
                if (stack.isEmpty()) continue;
                c.drawItem(stack, x, sh - 20);
                c.drawItemInSlot(font, stack, x, sh - 20);
                x += 18;
            }
        }

        if (Cfg.on("potion_hud")) {
            int py = sh / 2 - 20;
            for (StatusEffectInstance effect : p.getStatusEffects()) {
                int seconds = effect.getDuration() / 20;
                String time = effect.isInfinite() ? "inf" : seconds / 60 + ":" + String.format("%02d", seconds % 60);
                String s = effect.getEffectType().getName().getString() + " " + (effect.getAmplifier() + 1) + "  " + time;
                int w = font.getWidth(s);
                Draw.box(c, sw - w - 14, py, w + 10, 14, 0xFF3A3D49);
                c.drawTextWithShadow(font, s, sw - w - 9, py + 3, 0xFFFFFFFF);
                py += 16;
            }
        }

        if (Cfg.on("target_hud") && mc.targetedEntity instanceof LivingEntity target) {
            int x = sw / 2 + 14, ty = sh / 2 + 10;
            Draw.box(c, x, ty, 130, 34, accent);
            c.drawTextWithShadow(font, target.getName(), x + 6, ty + 5, 0xFFFFFFFF);
            float part = Math.max(0, Math.min(1, target.getHealth() / target.getMaxHealth()));
            c.fill(x + 6, ty + 17, x + 124, ty + 21, 0xFF33353F);
            c.fill(x + 6, ty + 17, x + 6 + (int) (118 * part), ty + 21, accent);
            String info = String.format("%.1f HP   %.1f m", target.getHealth(), p.distanceTo(target));
            c.drawTextWithShadow(font, info, x + 6, ty + 23, 0xFFB8BAC4);
        }

        if (Cfg.on("custom_hud") && !p.isSpectator()) hotbar(c, mc, p, sw, sh, accent);
    }

    private static void hotbar(DrawContext c, MinecraftClient mc, ClientPlayerEntity p, int sw, int sh, int accent) {
        TextRenderer font = mc.textRenderer;
        int x = sw / 2 - 91, y = sh - 23;
        Draw.box(c, x - 2, y - 2, 186, 24, 0xFF3A3D49);
        for (int i = 0; i < 9; i++) {
            int sx = x + 1 + i * 20;
            if (i == p.getInventory().selectedSlot) {
                Draw.round(c, sx - 1, y, 20, 20, 4, accent);
                Draw.round(c, sx, y + 1, 18, 18, 3, 0xFF15161C);
            }
            ItemStack stack = p.getInventory().getStack(i);
            c.drawItem(stack, sx + 1, y + 2);
            c.drawItemInSlot(font, stack, sx + 1, y + 2);
        }
        ItemStack off = p.getOffHandStack();
        if (!off.isEmpty()) {
            Draw.box(c, x - 28, y - 2, 24, 24, 0xFF3A3D49);
            c.drawItem(off, x - 24, y + 2);
            c.drawItemInSlot(font, off, x - 24, y + 2);
        }
        if (mc.interactionManager == null || !mc.interactionManager.hasStatusBars()) return;
        bar(c, x - 2, sh - 36, 90, p.getHealth() / p.getMaxHealth(), 0xFFE23B4E);
        c.drawTextWithShadow(font, "HP " + (int) Math.ceil(p.getHealth()), x - 2, sh - 46, 0xFFFFFFFF);
        bar(c, x + 94, sh - 36, 90, p.getHungerManager().getFoodLevel() / 20f, 0xFFD99A3D);
        String food = "Food " + p.getHungerManager().getFoodLevel();
        c.drawTextWithShadow(font, food, x + 184 - font.getWidth(food), sh - 46, 0xFFFFFFFF);
        if (p.getArmor() > 0) bar(c, x - 2, sh - 52, 90, p.getArmor() / 20f, 0xFFC9CCD6);
        if (p.getAir() < p.getMaxAir()) bar(c, x + 94, sh - 52, 90, p.getAir() / (float) p.getMaxAir(), 0xFF4AA8FF);
        bar(c, x - 2, sh - 29, 186, p.experienceProgress, 0xFF7CE65A);
        if (p.experienceLevel > 0) {
            c.drawCenteredTextWithShadow(font, String.valueOf(p.experienceLevel), sw / 2, sh - 40, 0xFF7CE65A);
        }
    }

    private static void bar(DrawContext c, int x, int y, int w, float part, int color) {
        part = Math.max(0, Math.min(1, part));
        Draw.round(c, x, y, w, 4, 2, 0xC0000000);
        if (part > 0) Draw.round(c, x, y, Math.max(2, (int) (w * part)), 4, 2, color);
    }

    private static int line(DrawContext c, TextRenderer font, String s, int y) {
        c.fill(5, y - 2, 11 + font.getWidth(s), y + 10, 0xA0000000);
        c.drawTextWithShadow(font, s, 8, y, 0xFFFFFFFF);
        return y + 13;
    }

    private static void key(DrawContext c, TextRenderer font, KeyBinding key, String name, int x, int y, int w) {
        boolean down = key.isPressed();
        Draw.round(c, x, y, w, 20, 4, down ? 0xFF000000 | Cfg.color("accent") : 0xC0090A0E);
        c.drawText(font, name, x + (w - font.getWidth(name)) / 2, y + 6, down ? 0xFF000000 : 0xFFFFFFFF, false);
    }
}
