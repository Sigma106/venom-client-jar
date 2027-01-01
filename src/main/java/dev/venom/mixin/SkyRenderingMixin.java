package dev.venom.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.venom.Cfg;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;

@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void venom$sky(ClientWorld world, float delta, Camera camera, SkyRenderState state, CallbackInfo ci) {
        if (Cfg.on("custom_sky")) state.skyColor = 0xFF000000 | Cfg.color("sky");
    }
}
