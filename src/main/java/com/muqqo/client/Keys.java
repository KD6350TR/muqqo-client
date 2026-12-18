package com.muqqo.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

// Key bindings that can be set from the mod menu, up to three keys at once (e.g. Ctrl + Shift + 0).
// A combo set here wins; with no combo the key from the game's own Controls screen is used.
final class Keys {
    static final String[] ACTIONS = {"settings", "hud", "pvpmode", "track", "recipes"};
    static final String[] LABELS = {"Ayarları aç", "HUD aç/kapat", "PvP modu", "Eşya takibi (eldeki)", "Tarif menüsü"};
    static final int RECIPES = 4;

    static KeyMapping[] mappings = new KeyMapping[ACTIONS.length];
    static Screen screen;                 // the screen that is open right now (null = in game)
    static ItemStack hovered = ItemStack.EMPTY;
    static long hoveredAt;
    private static final boolean[] WAS = new boolean[ACTIONS.length];

    // Left and right modifier keys count as the same key
    static int norm(int key) {
        return switch (key) {
            case 344 -> 340;
            case 345 -> 341;
            case 346 -> 342;
            case 347 -> 343;
            default -> key;
        };
    }

    private static int[] alts(int key) {
        return switch (key) {
            case 340, 344 -> new int[]{340, 344};
            case 341, 345 -> new int[]{341, 345};
            case 342, 346 -> new int[]{342, 346};
            case 343, 347 -> new int[]{343, 347};
            default -> new int[]{key};
        };
    }

    static boolean down(long window, int key) {
        for (int k : alts(key)) if (Glfw.keyDown(window, k)) return true;
        return false;
    }

    static List<Integer> combo(int index) {
        List<Integer> list = new ArrayList<>();
        int[] saved = Config.INSTANCE.keyCombos.get(ACTIONS[index]);
        if (saved != null) for (int k : saved) list.add(k);
        return list;
    }

    static void setCombo(int index, List<Integer> keys) {
        int[] arr = new int[keys.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = keys.get(i);
        if (arr.length == 0) Config.INSTANCE.keyCombos.remove(ACTIONS[index]);
        else Config.INSTANCE.keyCombos.put(ACTIONS[index], arr);
        Config.save();
    }

    // The keys that trigger an action: the menu combo, or the game's key
    private static List<Integer> effective(int index) {
        List<Integer> keys = combo(index);
        if (!keys.isEmpty()) return keys;
        KeyMapping m = mappings[index];
        if (m != null && !m.isUnbound()) {
            int value = -1;
            try {
                InputConstants.Key key = InputConstants.getKey(m.saveString());
                if (key.getType() == InputConstants.Type.KEYBOARD) value = key.getValue();
            } catch (Throwable ignored) {
            }
            if (value > 0) keys.add(value);
        }
        return keys;
    }

    static String keyName(int key) {
        switch (key) {
            case 32: return "Space";
            case 256: return "Esc";
            case 257: return "Enter";
            case 258: return "Tab";
            case 259: return "Backspace";
            case 260: return "Insert";
            case 261: return "Delete";
            case 262: return "→";
            case 263: return "←";
            case 264: return "↓";
            case 265: return "↑";
            case 266: return "PageUp";
            case 267: return "PageDown";
            case 268: return "Home";
            case 269: return "End";
            case 280: return "CapsLock";
            case 340: case 344: return "Shift";
            case 341: case 345: return "Ctrl";
            case 342: case 346: return "Alt";
            case 343: case 347: return "Super";
            default:
        }
        if (key >= 290 && key <= 314) return "F" + (key - 289);
        if (key >= 320 && key <= 329) return "Num " + (key - 320);
        String name = Glfw.keyName(key);
        if (name != null && !name.isEmpty()) return name.toUpperCase();
        return "Key " + key;
    }

    static String comboName(List<Integer> keys) {
        StringBuilder sb = new StringBuilder();
        for (int k : keys) {
            if (sb.length() > 0) sb.append(" + ");
            sb.append(keyName(k));
        }
        return sb.toString();
    }

    // What the menu shows for an action
    static String describe(int index) {
        List<Integer> keys = combo(index);
        if (!keys.isEmpty()) return comboName(keys);
        KeyMapping m = mappings[index];
        if (m == null || m.isUnbound()) return L.t("Atanmamış");
        return m.getTranslatedKeyMessage().getString();
    }

    private static boolean allDown(long window, List<Integer> keys) {
        if (keys.isEmpty()) return false;
        for (int k : keys) if (!down(window, k)) return false;
        return true;
    }

    static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        long window = mc.getWindow().handle();
        // The mouse is locked to the game view exactly when no screen is open
        boolean inGame = mc.mouseHandler.isMouseGrabbed();
        if (inGame) screen = null;

        for (int i = 0; i < ACTIONS.length; i++) {
            boolean clicked = false;
            if (mappings[i] != null) {
                while (mappings[i].consumeClick()) clicked = true;
            }
            boolean now = allDown(window, effective(i));
            boolean edge = now && !WAS[i];
            WAS[i] = now;

            // A combo from the menu is polled; otherwise the game's own key works as usual.
            // Inside inventories the game does not deliver key clicks, so the recipe key is polled there too.
            boolean hasCombo = !combo(i).isEmpty();
            boolean fire;
            if (hasCombo) fire = edge;
            else if (i == RECIPES && !inGame) fire = edge;
            else fire = clicked;
            if (!fire) continue;

            if (i == RECIPES) {
                if (inGame || screen instanceof AbstractContainerScreen<?>) {
                    ItemStack item = System.currentTimeMillis() - hoveredAt < 200 ? hovered : ItemStack.EMPTY;
                    mc.gui.setScreen(new RecipeScreen(inGame ? null : screen, item));
                }
                continue;
            }
            if (!inGame) continue;
            switch (i) {
                case 0 -> mc.gui.setScreen(new SettingsScreen(null));
                case 1 -> {
                    Config.INSTANCE.hud = !Config.INSTANCE.hud;
                    Config.save();
                }
                case 2 -> Perf.togglePvp();
                case 3 -> Tracker.toggleHeld(mc);
                default -> {
                }
            }
        }
    }
}
