package dev.venom.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.venom.Cfg;
import dev.venom.Draw;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;

@Mixin(PressableWidget.class)
public class PressableWidgetMixin {
    // only the button background; vanilla still draws the label or icon on top
    @Inject(method = "drawButton", at = @At("HEAD"), cancellable = true)
    private void venom$button(DrawContext c, CallbackInfo ci) {
        ClickableWidget w = (ClickableWidget) (Object) this;
        boolean hot = w.active && (w.isHovered() || w.isFocused());
        Draw.box(c, w.getX(), w.getY(), w.getWidth(), w.getHeight(),
                hot ? 0xFF000000 | Cfg.color("accent") : 0xFF3A3D49);
        ci.cancel();
    }
}
