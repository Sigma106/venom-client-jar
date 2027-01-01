package dev.venom.mixin;

import dev.venom.Cfg;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void venom$hotbar(CallbackInfo ci) {
        if (Cfg.on("custom_hud")) ci.cancel();
    }

    @Inject(method = "renderStatusBars", at = @At("HEAD"), cancellable = true)
    private void venom$bars(CallbackInfo ci) {
        if (Cfg.on("custom_hud")) ci.cancel();
    }

    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
    private void venom$xp(CallbackInfo ci) {
        if (Cfg.on("custom_hud")) ci.cancel();
    }
}
