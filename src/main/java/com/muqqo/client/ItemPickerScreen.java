package com.muqqo.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.muqqo.client.SettingsScreen.accent;
import static com.muqqo.client.SettingsScreen.alpha;
import static com.muqqo.client.SettingsScreen.rrect;
import static com.muqqo.client.SettingsScreen.rrectLine;
import static com.muqqo.client.SettingsScreen.text;

// Creative-inventory style list of every item in the game with a search box. Click an item to track it or untrack it.
final class ItemPickerScreen extends NeonScreen {
    private static final int COLS = 12;
    private static final int ROWS = 6;
    private static final int CELL = 20;

    private record Entry(Item item, ItemStack stack, String name, String id) {}
    private record Scored(Entry entry, int score) {}

    private final List<Entry> all = new ArrayList<>();
    private List<Entry> shown = new ArrayList<>();
    private int page;
    private String query = "";
    private EditBox search;
    private int gx, gy;

    ItemPickerScreen(Screen parent) {
        super("Eşya seç", parent);
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = item.getDefaultInstance();
            if (stack.isEmpty()) continue;
            all.add(new Entry(item, stack, stack.getHoverName().getString(), BuiltInRegistries.ITEM.getKey(item).toString()));
        }
        refilter();
    }

    @Override
    protected void build() {
        gx = px + (pw - COLS * CELL) / 2;
        gy = py + 64;
        search = new EditBox(font, px + 20, py + 36, pw - 40, 18, Component.literal("Ara"));
        search.setMaxLength(48);
        search.setValue(query);
        search.setResponder(t -> {
            query = t;
            page = 0;
            refilter();
        });
        addRenderableWidget(search);

        button(px + 20, py + ph - 30, 24, 20, "‹", () -> page = Math.max(0, page - 1), false);
        button(px + 48, py + ph - 30, 24, 20, "›", () -> page = Math.min(pageCount() - 1, page + 1), false);
        button(px + pw - 100, py + ph - 30, 80, 20, "Tamam", this::onClose, true);
    }

    private int pageCount() {
        return Math.max(1, (shown.size() + COLS * ROWS - 1) / (COLS * ROWS));
    }

    private void refilter() {
        String q = Fuzzy.normalize(query);
        if (q.isEmpty()) {
            shown = new ArrayList<>(all);
            return;
        }
        List<Scored> matches = new ArrayList<>();
        for (Entry e : all) {
            String path = e.id().substring(e.id().indexOf(':') + 1);
            int score = Fuzzy.score(q, e.name(), path);
            if (score >= 0) matches.add(new Scored(e, score));
        }
        matches.sort(Comparator.comparingInt(Scored::score).thenComparing(s -> s.entry().name()));
        shown = new ArrayList<>();
        for (Scored s : matches) shown.add(s.entry());
        page = Math.min(page, pageCount() - 1);
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor g) {
        List<String> tracked = Config.INSTANCE.trackedItems;
        int start = page * COLS * ROWS;
        Entry hovered = null;
        for (int i = 0; i < COLS * ROWS; i++) {
            int index = start + i;
            if (index >= shown.size()) break;
            Entry e = shown.get(index);
            int x = gx + i % COLS * CELL;
            int y = gy + i / COLS * CELL;
            boolean selected = tracked.contains(e.id());
            boolean hov = hover(x, y, CELL, CELL);
            if (hov) hovered = e;
            rrect(g, x + 1, y + 1, CELL - 2, CELL - 2, 3, selected ? alpha(accent(), 0x50) : hov ? 0x30FFFFFF : 0x12FFFFFF);
            if (selected) rrectLine(g, x + 1, y + 1, CELL - 2, CELL - 2, 3, accent());
            g.item(e.stack(), x + 2, y + 2);
        }

        if (shown.isEmpty()) {
            g.text(font, "Sonuç yok", gx + 4, gy + 6, 0xFF9AA0A6, true);
        }
        if (hovered != null) {
            g.text(font, hovered.name(), gx, py + 190, accent(), true);
            g.text(font, hovered.id(), gx, py + 201, 0xFF9AA0A6, true);
        }
        String info = "Sayfa " + (page + 1) + "/" + pageCount() + "  ·  " + shown.size() + " eşya  ·  Takipte: " + tracked.size();
        g.text(font, info, px + 80, py + ph - 24, text(), true);
    }

    @Override
    protected boolean contentClick(double mx, double my) {
        int col = (int) Math.floor((mx - gx) / CELL);
        int row = (int) Math.floor((my - gy) / CELL);
        if (mx < gx || my < gy || col >= COLS || row >= ROWS) return false;
        int index = page * COLS * ROWS + row * COLS + col;
        if (index >= shown.size()) return false;
        Entry e = shown.get(index);
        status = "";
        Tracker.toggleId(e.id());
        return true;
    }
}
