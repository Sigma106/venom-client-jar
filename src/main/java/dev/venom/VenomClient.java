package dev.venom;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.Set;

public class VenomClient implements ClientModInitializer {
    private static final Set<Integer> held = new HashSet<>();

    /** Your own world, not opened to LAN. */
    public static boolean solo() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.getServer() != null && !mc.getServer().isRemote();
    }

    public static boolean keyDown(int code) {
        return code > 0 && InputUtil.isKeyPressed(MinecraftClient.getInstance().getWindow(), code);
    }

    private static boolean pressed(int code) {
        if (!keyDown(code)) {
            held.remove(code);
            return false;
        }
        return held.add(code);
    }

    public static Integer outlineColor(Entity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (e == mc.player) return null;
        if (e instanceof PlayerEntity && Cfg.on("outline_player")) return Cfg.color("outline_player");
        if (e instanceof MobEntity && Cfg.on("outline_mob")) return Cfg.color("outline_mob");
        return null;
    }

    // ---- coloured shadow: a soft round texture in the chosen colour ----
    private static final Identifier SHADOW = Identifier.of("venomclient", "dynamic/shadow");
    private static int shadowColor = -1;

    public static RenderLayer shadowLayer() {
        int rgb = Cfg.color("shadow");
        if (rgb != shadowColor) {
            shadowColor = rgb;
            NativeImage img = new NativeImage(64, 64, false);
            for (int x = 0; x < 64; x++) {
                for (int y = 0; y < 64; y++) {
                    double d = Math.hypot(x - 31.5, y - 31.5) / 31.5;
                    int a = (int) (255 * Math.max(0, Math.min(1, (1 - d) * 2.5)));
                    img.setColorArgb(x, y, a << 24 | rgb);
                }
            }
            MinecraftClient.getInstance().getTextureManager().registerTexture(SHADOW, new NativeImageBackedTexture(() -> "venom shadow", img));
        }
        return RenderLayers.entityShadow(SHADOW);
    }

    @Override
    public void onInitializeClient() {
        Cfg.load();

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        Hud.register();

        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((ctx, outline) -> {
            if (!Cfg.on("block_highlight")) return true;
            Vec3d cam = ctx.worldState().cameraRenderState.pos;
            BlockPos p = outline.pos();
            VertexRendering.drawOutline(ctx.matrices(), ctx.consumers().getBuffer(RenderLayers.lines()),
                    outline.shape(), p.getX() - cam.x, p.getY() - cam.y, p.getZ() - cam.z,
                    0xFF000000 | Cfg.color("block"), 2.5f);
            return false;
        });

        // Dummies exist only on your screen, so clicks on them are never sent anywhere.
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                world.isClient() && Dummies.attack(entity) ? ActionResult.FAIL : ActionResult.PASS);
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                world.isClient() && Dummies.isDummy(entity) ? ActionResult.FAIL : ActionResult.PASS);
    }

    private void tick(MinecraftClient mc) {
        if (mc.currentScreen instanceof TitleScreen) mc.setScreen(new VenomTitleScreen());

        if (mc.player != null && mc.currentScreen == null) {
            if (pressed(Cfg.data.menuKey)) mc.setScreen(new MenuScreen());
            for (Cfg.Module m : Cfg.MODULES) {
                Integer key = Cfg.data.binds.get(m.id());
                if (key != null && pressed(key)) Cfg.toggle(m.id());
            }
        } else {
            // remember keys held while a screen is open, so closing it does not re-trigger them
            if (keyDown(Cfg.data.menuKey)) held.add(Cfg.data.menuKey);
        }

        Features.tick(mc);
        Dummies.tick(mc);
    }
}
