package dev.venom;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Cfg {
    public enum Tab { VISUALS, PLAYER, UI, WORLD, SETTINGS }

    /** solo = only works in your own singleplayer world (not on servers or LAN). */
    public record Module(String id, String name, Tab tab, boolean solo) {}

    public static final List<Module> MODULES = List.of(
            new Module("outline_player", "Outline Player", Tab.VISUALS, true),
            new Module("outline_mob", "Outline Mob", Tab.VISUALS, true),
            new Module("block_highlight", "Block Highlight", Tab.VISUALS, false),
            new Module("custom_sky", "Sky Color", Tab.VISUALS, false),
            new Module("custom_shadow", "Shadow Color", Tab.VISUALS, false),

            new Module("auto_run", "Auto Run", Tab.PLAYER, true),
            new Module("auto_jump", "Edge Jump", Tab.PLAYER, true),
            new Module("anti_afk", "Anti AFK", Tab.PLAYER, true),
            new Module("no_jump_delay", "No Jump Delay", Tab.PLAYER, true),
            new Module("auto_eat", "Auto Eat", Tab.PLAYER, true),
            new Module("auto_armor", "Auto Armor", Tab.PLAYER, true),
            new Module("auto_totem", "Auto Totem", Tab.PLAYER, true),
            new Module("auto_respawn", "Auto Respawn", Tab.PLAYER, true),
            new Module("lock_target", "Target Lock (hold)", Tab.PLAYER, true),

            new Module("custom_hud", "Custom HUD", Tab.UI, false),
            new Module("array_list", "Array List", Tab.UI, false),
            new Module("watermark", "Watermark", Tab.UI, false),
            new Module("fps", "FPS Counter", Tab.UI, false),
            new Module("ping", "Ping Counter", Tab.UI, false),
            new Module("cps", "CPS Counter", Tab.UI, false),
            new Module("coords", "Coordinates", Tab.UI, false),
            new Module("keystrokes", "Keystrokes", Tab.UI, false),
            new Module("armor_hud", "Armor HUD", Tab.UI, false),
            new Module("potion_hud", "Potion HUD", Tab.UI, false),
            new Module("target_hud", "Target HUD", Tab.UI, true));

    public static final String[] COLOR_IDS = {"accent", "outline_player", "outline_mob", "block", "sky", "shadow"};
    public static final String[] COLOR_NAMES = {"Menu accent", "Player outline", "Mob outline", "Block highlight", "Sky", "Shadow"};

    public static class Data {
        Set<String> on = new HashSet<>(Set.of("watermark", "array_list", "fps", "keystrokes", "block_highlight"));
        Map<String, Integer> binds = new HashMap<>();
        Map<String, Integer> colors = new HashMap<>();
        public int menuKey = 344; // Right Shift
        public int lockKey = 82;  // R
        public String spawnType = "zombie";
        /** element id -> {x, y} as a share of the free screen space, so it survives resizing */
        Map<String, float[]> hud = new HashMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("venomclient.json");
    public static Data data = new Data();

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = GSON.fromJson(Files.readString(FILE), Data.class);
                if (d != null) data = d;
            }
        } catch (Exception e) {
            System.err.println("[VenomClient] config not loaded: " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(data));
        } catch (Exception e) {
            System.err.println("[VenomClient] config not saved: " + e);
        }
    }

    public static Module module(String id) {
        for (Module m : MODULES) if (m.id().equals(id)) return m;
        return null;
    }

    /** True if the module is switched on AND allowed where you are playing. */
    public static boolean on(String id) {
        Module m = module(id);
        return m != null && data.on.contains(id) && (!m.solo() || VenomClient.solo());
    }

    public static boolean enabled(String id) {
        return data.on.contains(id);
    }

    public static void toggle(String id) {
        if (!data.on.remove(id)) data.on.add(id);
        save();
    }

    public static int color(String id) {
        int def = switch (id) {
            case "outline_mob" -> 0xB23BFF;
            case "sky" -> 0x14101F;
            case "shadow" -> 0x6A00FF;
            default -> 0xFFFFFF;
        };
        return data.colors.getOrDefault(id, def);
    }

    public static void setColor(String id, int rgb) {
        data.colors.put(id, rgb & 0xFFFFFF);
    }
}
