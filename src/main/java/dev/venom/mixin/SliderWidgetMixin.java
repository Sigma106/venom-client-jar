package dev.venom.mixin;

import dev.venom.Cfg;
import dev.venom.Draw;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SliderWidget.class)
public class SliderWidgetMixin {
    @Shadow protected double value;

    @Inject(method = "renderButton", at = @At("HEAD"), cancellable = true)
    private void venom$slider(DrawContext c, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        ClickableWidget w = (ClickableWidget) (Object) this;
        int x = w.getX(), y = w.getY(), width = w.getWidth(), height = w.getHeight();
        Draw.box(c, x, y, width, height, w.isHovered() ? 0xFF000000 | Cfg.color("accent") : 0xFF3A3D49);
        int knob = x + 2 + (int) (value * (width - 10));
        Draw.round(c, knob, y + 2, 6, height - 4, 2, 0xFF000000 | Cfg.color("accent"));
        Draw.label(c, w, x, y, width, height);
        ci.cancel();
    }
}
