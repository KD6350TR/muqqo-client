package com.muqqo.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// Translations. The Turkish text is the key; Turkish itself needs no file, other languages live in assets/muqqo/i18n/<code>.json
final class L {
    static final String[] CODES = {"tr", "en", "de", "fr", "es", "pt", "ru", "it", "ja", "zh"};
    static final String[] NAMES = {"Türkçe", "English", "Deutsch", "Français", "Español", "Português", "Русский", "Italiano", "日本語", "中文"};

    private static String loadedFor = "";
    private static Map<String, String> table = new HashMap<>();

    // Active language code: the chosen one, or the game's language when set to auto
    static String current() {
        String chosen = Config.INSTANCE.language;
        if (chosen != null && !chosen.equals("auto")) return known(chosen) ? chosen : "en";
        String game = "en";
        try {
            game = Minecraft.getInstance().getLanguageManager().getSelected();
        } catch (Throwable ignored) {
        }
        String code = game == null || game.length() < 2 ? "en" : game.substring(0, 2).toLowerCase(Locale.ROOT);
        return known(code) ? code : "en";
    }

    private static boolean known(String code) {
        for (String c : CODES) if (c.equals(code)) return true;
        return false;
    }

    static String t(String key) {
        if (key == null || key.isEmpty()) return key;
        String lang = current();
        if (lang.equals("tr")) return key;
        if (!lang.equals(loadedFor)) load(lang);
        return table.getOrDefault(key, key);
    }

    static String f(String key, Object... args) {
        return String.format(Locale.ROOT, t(key), args);
    }

    private static void load(String lang) {
        loadedFor = lang;
        table = new HashMap<>();
        try (InputStream in = L.class.getResourceAsStream("/assets/muqqo/i18n/" + lang + ".json")) {
            if (in == null) return;
            Map<String, String> loaded = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8),
                    new TypeToken<Map<String, String>>() {}.getType());
            if (loaded != null) table = loaded;
        } catch (Exception e) {
            System.err.println("[Muqqo] Language file could not be read: " + e.getMessage());
        }
    }
}
