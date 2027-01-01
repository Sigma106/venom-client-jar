package dev.venom.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.venom.Dummies;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderManager.class)
public class EntityRenderManagerMixin {
    // draw the chosen mob instead of your own body (only you see it)
    @Inject(method = "getAndUpdateRenderState", at = @At("HEAD"), cancellable = true)
    private void venom$disguise(Entity entity, float delta, CallbackInfoReturnable<EntityRenderState> cir) {
        LivingEntity d = Dummies.disguise;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (d == null || mc.player == null || entity != mc.player) return;
        d.setPosition(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        d.lastX = d.lastRenderX = mc.player.lastX;
        d.lastY = d.lastRenderY = mc.player.lastY;
        d.lastZ = d.lastRenderZ = mc.player.lastZ;
        d.setYaw(mc.player.getYaw());
        d.setPitch(mc.player.getPitch());
        d.lastPitch = mc.player.lastPitch;
        d.bodyYaw = mc.player.bodyYaw;
        d.lastBodyYaw = mc.player.lastBodyYaw;
        d.headYaw = mc.player.headYaw;
        d.lastHeadYaw = mc.player.lastHeadYaw;
        cir.setReturnValue(((EntityRenderManager) (Object) this).getAndUpdateRenderState(d, delta));
    }
}
