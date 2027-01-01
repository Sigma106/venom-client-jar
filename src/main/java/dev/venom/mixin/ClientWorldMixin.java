package dev.venom.mixin;

import dev.venom.Cfg;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public class ClientWorldMixin {
    @Inject(method = "getSkyColor", at = @At("HEAD"), cancellable = true)
    private void venom$sky(Vec3d camera, float delta, CallbackInfoReturnable<Vec3d> cir) {
        if (!Cfg.on("custom_sky")) return;
        int c = Cfg.color("sky");
        cir.setReturnValue(new Vec3d((c >> 16 & 255) / 255.0, (c >> 8 & 255) / 255.0, (c & 255) / 255.0));
    }
}
