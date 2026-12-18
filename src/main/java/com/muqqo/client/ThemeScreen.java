package com.muqqo.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.muqqo.client.SettingsScreen.accent;
import static com.muqqo.client.SettingsScreen.alpha;
import static com.muqqo.client.SettingsScreen.glow;
import static com.muqqo.client.SettingsScreen.opaque;
import static com.muqqo.client.SettingsScreen.rrect;
import static com.muqqo.client.SettingsScreen.rrectLine;
import static com.muqqo.client.SettingsScreen.text;

// Theme library: search the ready-made themes, apply one with a click, save the current colors under a name
final class ThemeScreen extends NeonScreen {
    private static final int COLS = 3;
    private static final int ROWS = 4;
    private static final int CARD_H = 30;
    private static final int GAP = 4;

    private record Scored(Presets.Preset preset, int score) {}

    private List<Presets.Preset> shown = new ArrayList<>();
    private int page;
    private String query = "";
    private String saveName = "";
    private int cardW;

    ThemeScreen(Screen parent) {
        super("Tema kütüphanesi", parent);
        refilter();
    }

    @Override
    protected void build() {
        cardW = (pw - 40 - (COLS - 1) * GAP) / COLS;

        EditBox search = new EditBox(font, px + 20, py + 36, pw - 40, 18, Component.literal("Ara"));
        search.setMaxLength(40);
        search.setValue(query);
        search.setResponder(t -> {
            query = t;
            page = 0;
            refilter();
        });
        addRenderableWidget(search);

        EditBox name = new EditBox(font, px + 20, py + 206, 190, 18, Component.literal("Ad"));
        name.setMaxLength(24);
        name.setValue(saveName);
        name.setResponder(t -> saveName = t);
        addRenderableWidget(name);
        button(px + 216, py + 205, 130, 20, "Mevcut ayarı kaydet", () -> {
            String n = saveName.trim().isEmpty() ? L.t("Kayıt") + " " + (Config.INSTANCE.savedPresets.size() + 1) : saveName.trim();
            Presets.saveCurrent(n);
            status = L.t("Kaydedildi") + ": " + n;
            refilter();
        }, true);

        button(px + 20, py + ph - 30, 24, 20, "‹", () -> page = Math.max(0, page - 1), false);
        button(px + 48, py + ph - 30, 24, 20, "›", () -> page = Math.min(pageCount() - 1, page + 1), false);
        button(px + pw - 100, py + ph - 30, 80, 20, "Tamam", this::onClose, true);
    }

    private int pageCount() {
        return Math.max(1, (shown.size() + COLS * ROWS - 1) / (COLS * ROWS));
    }

    private void refilter() {
        List<Presets.Preset> all = Presets.all();
        String q = Fuzzy.normalize(query);
        if (q.isEmpty()) {
            shown = all;
            return;
        }
        List<Scored> matches = new ArrayList<>();
        for (Presets.Preset p : all) {
            int score = Fuzzy.score(q, p.name());
            if (score >= 0) matches.add(new Scored(p, score));
        }
        matches.sort(Comparator.comparingInt(Scored::score));
        shown = new ArrayList<>();
        for (Scored s : matches) shown.add(s.preset());
        page = Math.min(page, pageCount() - 1);
    }

    private int cardX(int slot) {
        return px + 20 + slot % COLS * (cardW + GAP);
    }

    private int cardY(int slot) {
        return py + 62 + slot / COLS * (CARD_H + GAP);
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor g) {
        int start = page * COLS * ROWS;
        for (int i = 0; i < COLS * ROWS; i++) {
            int index = start + i;
            if (index >= shown.size()) break;
            Presets.Preset p = shown.get(index);
            int x = cardX(i);
            int y = cardY(i);
            boolean hov = hover(x, y, cardW, CARD_H);
            if (hov) glow(g, x, y, cardW, CARD_H, 5, p.menuAccent());
            rrect(g, x, y, cardW, CARD_H, 5, opaque(p.gui()));
            rrectLine(g, x, y, cardW, CARD_H, 5, alpha(p.menuAccent(), hov ? 0xFF : 0x90));
            g.text(font, p.name(), x + 8, y + 6, opaque(p.menuText()), false);
            // small color samples: both accents, HUD background, preview box
            rrect(g, x + 8, y + 18, 10, 7, 2, opaque(p.menuAccent()));
            rrect(g, x + 20, y + 18, 10, 7, 2, opaque(p.menuAccent2()));
            rrect(g, x + 32, y + 18, 10, 7, 2, opaque(p.background()));
            rrect(g, x + 44, y + 18, 10, 7, 2, opaque(p.preview()));
            if (p.saved()) {
                rrect(g, x + cardW - 34, y + 7, 6, 6, 3, 0xFFFACC15);
                g.text(font, "×", x + cardW - 14, y + 5, 0xFFFF6666, false);
            }
        }
        if (shown.isEmpty()) g.text(font, L.t("Sonuç yok"), px + 22, py + 70, 0xFF9AA0A6, true);

        String info = L.f("Sayfa %d/%d  ·  %d tema", page + 1, pageCount(), shown.size());
        g.text(font, info, px + 80, py + ph - 24, text(), true);
        if (!status.isEmpty()) g.text(font, status, px + 80, py + ph - 14, accent(), true);
        g.text(font, L.t("Kayıt adı"), px + 22, py + 196, 0xFF9AA0A6, true);
    }

    @Override
    protected boolean contentClick(double mx, double my) {
        int start = page * COLS * ROWS;
        for (int i = 0; i < COLS * ROWS; i++) {
            int index = start + i;
            if (index >= shown.size()) break;
            int x = cardX(i);
            int y = cardY(i);
            if (mx < x || mx >= x + cardW || my < y || my >= y + CARD_H) continue;
            Presets.Preset p = shown.get(index);
            if (p.saved() && mx >= x + cardW - 18) {
                Presets.delete(p.name());
                status = L.t("Silindi") + ": " + p.name();
                refilter();
            } else {
                Presets.apply(p);
                status = L.t("Uygulandı") + ": " + p.name();
            }
            return true;
        }
        return false;
    }
}
