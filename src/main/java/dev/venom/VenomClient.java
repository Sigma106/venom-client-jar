package dev.venom;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;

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
        return code > 0 && InputUtil.isKeyPressed(MinecraftClient.getInstance().getWindow().getHandle(), code);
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
    private static final Identifier SHADOW = new Identifier("venomclient", "dynamic/shadow");
    private static int shadowColor = -1;

    public static RenderLayer shadowLayer() {
        int rgb = Cfg.color("shadow");
        if (rgb != shadowColor) {
            shadowColor = rgb;
            NativeImage img = new NativeImage(64, 64, false);
            int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
            for (int x = 0; x < 64; x++) {
                for (int y = 0; y < 64; y++) {
                    double d = Math.hypot(x - 31.5, y - 31.5) / 31.5;
                    int a = (int) (255 * Math.max(0, Math.min(1, (1 - d) * 2.5)));
                    img.setColor(x, y, a << 24 | b << 16 | g << 8 | r); // ABGR
                }
            }
            MinecraftClient.getInstance().getTextureManager().registerTexture(SHADOW, new NativeImageBackedTexture(img));
        }
        return RenderLayer.getEntityShadow(SHADOW);
    }

    @Override
    public void onInitializeClient() {
        Cfg.load();

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register((context, tickDelta) -> Hud.render(context));

        WorldRenderEvents.BLOCK_OUTLINE.register((ctx, outline) -> {
            if (!Cfg.on("block_highlight")) return true;
            BlockPos p = outline.blockPos();
            VoxelShape shape = outline.blockState().getOutlineShape(ctx.world(), p, ShapeContext.of(outline.entity()));
            if (shape.isEmpty()) return true;
            Box box = shape.getBoundingBox()
                    .offset(p.getX() - outline.cameraX(), p.getY() - outline.cameraY(), p.getZ() - outline.cameraZ())
                    .expand(0.003);
            int rgb = Cfg.color("block");
            VertexConsumer vc = ctx.consumers().getBuffer(RenderLayer.getLines());
            WorldRenderer.drawBox(ctx.matrixStack(), vc, box,
                    (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1f);
            return false;
        });

        // Dummies exist only on your screen, so clicks on them are never sent anywhere.
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && Dummies.attack(entity)) return ActionResult.FAIL;
            return ActionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                world.isClient && Dummies.isDummy(entity) ? ActionResult.FAIL : ActionResult.PASS);

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> restyle(screen, width, height));
    }

    private void restyle(Screen screen, int width, int height) {
        for (Element e : screen.children()) {
            if (e instanceof EntryListWidget<?> list) {
                list.setRenderBackground(false);
                list.setRenderHorizontalShadows(false);
            }
        }
        if (screen instanceof MultiplayerScreen && width >= 430) {
            // server list on the left, buttons in a column on the right
            for (Element e : screen.children()) {
                if (e instanceof EntryListWidget<?> list) {
                    list.updateSize(width - 108, height, 32, height - 8);
                    list.setLeftPos(0);
                }
            }
            int y = 40;
            for (ClickableWidget b : Screens.getButtons(screen)) {
                b.setX(width - 104);
                b.setY(y);
                b.setWidth(98);
                y += 24;
            }
        } else if (screen instanceof OptionsScreen && width >= 460) {
            int dx = -(width / 2 - 170);
            for (ClickableWidget b : Screens.getButtons(screen)) b.setX(b.getX() + dx);
        } else if (screen instanceof CreateWorldScreen) {
            String create = Text.translatable("selectWorld.create").getString();
            String cancel = ScreenTexts.CANCEL.getString();
            for (ClickableWidget b : Screens.getButtons(screen)) {
                String s = b.getMessage().getString();
                if (s.equals(create) || s.equals(cancel)) {
                    b.setWidth(100);
                    b.setX(s.equals(create) ? width - 212 : width - 106);
                    b.setY(height - 28);
                }
            }
        }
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
