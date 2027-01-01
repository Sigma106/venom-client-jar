package dev.venom.mixin;

import dev.venom.Draw;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PressableWidget.class)
public class PressableWidgetMixin {
    @Inject(method = "renderButton", at = @At("HEAD"), cancellable = true)
    private void venom$button(DrawContext c, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Draw.button(c, (ClickableWidget) (Object) this);
        ci.cancel();
    }
}
