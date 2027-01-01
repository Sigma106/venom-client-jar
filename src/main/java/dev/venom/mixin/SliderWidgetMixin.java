package dev.venom.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.venom.Cfg;
import dev.venom.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(SliderWidget.class)
public class SliderWidgetMixin {
    @Shadow protected double value;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void venom$slider(DrawContext c, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        ClickableWidget w = (ClickableWidget) (Object) this;
        int x = w.getX(), y = w.getY(), width = w.getWidth(), height = w.getHeight();
        int accent = 0xFF000000 | Cfg.color("accent");
        Draw.box(c, x, y, width, height, w.isHovered() ? accent : 0xFF3A3D49);
        Draw.round(c, x + 2 + (int) (value * (width - 10)), y + 2, 6, height - 4, 2, accent);
        c.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, w.getMessage(),
                x + width / 2, y + (height - 8) / 2, 0xFFFFFFFF);
        ci.cancel();
    }
}
