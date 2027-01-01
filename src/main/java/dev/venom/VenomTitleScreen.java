package dev.venom;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class VenomTitleScreen extends Screen {
    public VenomTitleScreen() {
        super(Text.literal("Venom Client"));
    }

    @Override
    protected void init() {
        int x = 24, y = height / 2 - 48, w = Math.min(150, width / 3);
        add("SINGLEPLAYER", x, y, w, () -> client.setScreen(new SelectWorldScreen(this)));
        add("MULTIPLAYER", x + 8, y + 26, w, () -> client.setScreen(new MultiplayerScreen(this)));
        add("SETTINGS", x + 16, y + 52, w, () -> client.setScreen(new OptionsScreen(this, client.options)));
        add("QUIT", x + 24, y + 78, w, () -> client.scheduleStop());
    }

    private void add(String text, int x, int y, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> action.run())
                .dimensions(x, y, w, 22).build());
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        Draw.background(c);
        c.getMatrices().push();
        c.getMatrices().translate(24, height / 2f - 84, 0);
        c.getMatrices().scale(2.2f, 2.2f, 1);
        c.drawTextWithShadow(textRenderer, "VENOM CLIENT", 0, 0, 0xFFFFFFFF);
        c.getMatrices().pop();
        super.render(c, mouseX, mouseY, delta);
    }
}
