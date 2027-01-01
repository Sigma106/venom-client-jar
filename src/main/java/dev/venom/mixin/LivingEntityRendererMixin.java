package dev.venom.mixin;

import dev.venom.Dummies;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    private static final String RENDER = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V";

    @Inject(method = RENDER, at = @At("HEAD"))
    private void venom$grow(LivingEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider v,
            int light, CallbackInfo ci) {
        float s = Dummies.scaleOf(e);
        if (s != 1f) {
            m.push();
            m.scale(s, s, s);
        }
    }

    @Inject(method = RENDER, at = @At("RETURN"))
    private void venom$restore(LivingEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider v,
            int light, CallbackInfo ci) {
        if (Dummies.scaleOf(e) != 1f) m.pop();
    }
}
