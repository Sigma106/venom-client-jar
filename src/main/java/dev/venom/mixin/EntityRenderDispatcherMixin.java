package dev.venom.mixin;

import dev.venom.Cfg;
import dev.venom.Dummies;
import dev.venom.VenomClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @Redirect(method = "renderShadow", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/VertexConsumerProvider;getBuffer(Lnet/minecraft/client/render/RenderLayer;)Lnet/minecraft/client/render/VertexConsumer;"))
    private static VertexConsumer venom$shadow(VertexConsumerProvider provider, RenderLayer layer) {
        return provider.getBuffer(Cfg.on("custom_shadow") ? VenomClient.shadowLayer() : layer);
    }

    // draw the chosen mob instead of your own body (only you see it)
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void venom$disguise(E entity, double x, double y, double z, float yaw, float delta,
            MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        LivingEntity d = Dummies.disguise;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (d == null || mc.player == null || entity != mc.player) return;
        d.setPosition(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        d.prevX = d.lastRenderX = mc.player.prevX;
        d.prevY = d.lastRenderY = mc.player.prevY;
        d.prevZ = d.lastRenderZ = mc.player.prevZ;
        d.setYaw(mc.player.getYaw());
        d.setPitch(mc.player.getPitch());
        d.prevPitch = mc.player.prevPitch;
        d.bodyYaw = mc.player.bodyYaw;
        d.prevBodyYaw = mc.player.prevBodyYaw;
        d.headYaw = mc.player.headYaw;
        d.prevHeadYaw = mc.player.prevHeadYaw;
        ((EntityRenderDispatcher) (Object) this).render(d, x, y, z, yaw, delta, matrices, consumers, light);
        ci.cancel();
    }
}
