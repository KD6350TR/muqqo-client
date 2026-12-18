package com.muqqo.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("muqqo.json");

    public static Config INSTANCE = new Config();

    public boolean hud = true;
    public boolean showFps = true;
    public boolean showCoords = true;
    public boolean saturationBar = true;
    public boolean foodTooltip = true;

    public boolean shulkerPreview = true;
    public boolean mapPreview = true;
    public int mapSize = 128;
    public int previewColor = 0xC0202030;

    public boolean foodPreview = true;
    public boolean pvpHud = true;
    public boolean pvpArmor = true;
    public boolean pvpOffhand = true;
    public boolean pvpEffects = true;
    public int pvpX = 4;
    public int pvpY = 40;
    // 0 = every slot, 1 = merged total, 2 = merged stacks + rest
    public int shulkerCountMode = 0;

    public boolean limitUnfocused = true;
    public int unfocusedFps = 15;

    public boolean showCps = true;
    // 0 = left | right, 1 = total, 2 = left only
    public int cpsMode = 0;
    // 0 = icon + name, 1 = icon only, 2 = name only
    public int effectMode = 0;

    // Counters: include items inside shulker boxes?
    public boolean trackShulker = false;

    public boolean potHud = true;
    // 0 = splash only, 1 = splash + lingering + drinkable
    public int potKind = 0;
    public boolean potShulker = false;
    // count every potion type on its own
    public boolean potSplit = false;
    // when splitting: also tell apart different levels / durations
    public boolean potVariants = false;
    // potion types to count (effect ids joined with +); empty means all
    public java.util.List<String> potFilter = new java.util.ArrayList<>();
    // "auto" follows the game language, otherwise a code from L.CODES
    public String language = "auto";
    public int potX = 4;
    public int potY = 160;

    public boolean totemHud = true;
    public boolean totemTexture = true;
    public boolean totemShulker = false;
    // offsets from the default spot (between hearts and hunger, above the XP bar)
    public int totemX = 0;
    public int totemY = 0;

    // HUD layout: lines that stand alone, their positions, merged groups, locked elements
    public java.util.List<String> separateLines = new java.util.ArrayList<>();
    public java.util.Map<String, int[]> linePos = new java.util.LinkedHashMap<>();
    public java.util.List<java.util.List<String>> mergedGroups = new java.util.ArrayList<>();
    public java.util.List<String> lockedElements = new java.util.ArrayList<>();
    public int compassX = 0;
    // key combos set in the mod menu: action -> up to 3 GLFW key codes
    public java.util.Map<String, int[]> keyCombos = new java.util.LinkedHashMap<>();

    public boolean trackerHud = true;
    // 0 = total, 1 = stacks + rest, 2 = both
    public int trackMode = 0;
    public int trackX = 4;
    public int trackY = 120;
    public java.util.List<String> trackedItems = new java.util.ArrayList<>();

    public java.util.List<SavedPreset> savedPresets = new java.util.ArrayList<>();

    // A color setup the player saved by name
    public static class SavedPreset {
        public String name = "";
        public int text, background, accent, saturation, gui, preview, menuAccent, menuAccent2, menuText;
    }

    public boolean showRealTime = true;
    // 0 = 24h, 1 = 24h with seconds, 2 = 12h
    public int realTimeMode = 0;
    public boolean showGameTime = true;
    // 0 = clock, 1 = clock + day number
    public int gameTimeMode = 0;
    public boolean showDirection = true;
    public boolean showAngles = true;
    public boolean compassBar = true;
    public int compassY = 6;

    // Menu theme, separate from the HUD colors (guiColor is the menu background)
    public int menuAccent = 0xFF8B5CF6;
    public int menuAccent2 = 0xFF22D3EE;
    public int menuText = 0xFFE6E8F0;

    public int hudX = 4;
    public int hudY = 4;
    // Offsets from the default spot above the hunger bar
    public int satX = 0;
    public int satY = 0;

    // ARGB
    public int textColor = 0xFFFFFFFF;
    public int backgroundColor = 0x90000000;
    public int accentColor = 0xFF55FFAA;
    public int saturationColor = 0xFFFFCC00;
    public int guiColor = 0xE0101018;

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            Config read = GSON.fromJson(Files.readString(FILE), Config.class);
            if (read != null) INSTANCE = read;
        } catch (IOException | RuntimeException e) {
            System.err.println("[Muqqo] Config could not be read: " + e.getMessage());
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(INSTANCE));
        } catch (IOException e) {
            System.err.println("[Muqqo] Config could not be saved: " + e.getMessage());
        }
    }
}
