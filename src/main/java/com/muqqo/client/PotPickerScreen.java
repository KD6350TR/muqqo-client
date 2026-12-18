package com.muqqo.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.muqqo.client.SettingsScreen.accent;
import static com.muqqo.client.SettingsScreen.alpha;
import static com.muqqo.client.SettingsScreen.rrect;
import static com.muqqo.client.SettingsScreen.rrectLine;
import static com.muqqo.client.SettingsScreen.text;

// Choose which potion types the potion counter should count (nothing chosen = all of them)
final class PotPickerScreen extends NeonScreen {
    private static final int COLS = 12;
    private static final int ROWS = 6;
    private static final int CELL = 20;

    private record Entry(ItemStack stack, String name, String key) {}

    private final List<Entry> all = new ArrayList<>();
    private List<Entry> shown = new ArrayList<>();
    private int page;
    private String query = "";
    private int gx, gy;

    PotPickerScreen(Screen parent) {
        super("İksir seç", parent);
        Set<String> seen = new HashSet<>();
        for (Potion potion : BuiltInRegistries.POTION) {
            List<MobEffectInstance> effects = potion.getEffects();
            if (effects.isEmpty()) continue;
            String key = Pots.typeKey(effects);
            if (!seen.add(key)) continue;
            StringBuilder name = new StringBuilder();
            for (MobEffectInstance e : effects) {
                if (name.length() > 0) name.append(" + ");
                name.append(e.getEffect().value().getDisplayName().getString());
            }
            ItemStack stack = PotionContents.createItemStack(Items.SPLASH_POTION, BuiltInRegistries.POTION.wrapAsHolder(potion));
            all.add(new Entry(stack, name.toString(), key));
        }
        refilter();
    }

    @Override
    protected void build() {
        gx = px + (pw - COLS * CELL) / 2;
        gy = py + 64;
        EditBox search = new EditBox(font, px + 20, py + 36, pw - 40, 18, Component.literal("Ara"));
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
        shown = new ArrayList<>();
        for (Entry e : all) {
            if (q.isEmpty() || Fuzzy.score(q, e.name()) >= 0) shown.add(e);
        }
        page = Math.min(page, pageCount() - 1);
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor g) {
        List<String> chosen = Config.INSTANCE.potFilter;
        int start = page * COLS * ROWS;
        Entry hovered = null;
        for (int i = 0; i < COLS * ROWS; i++) {
            int index = start + i;
            if (index >= shown.size()) break;
            Entry e = shown.get(index);
            int x = gx + i % COLS * CELL;
            int y = gy + i / COLS * CELL;
            boolean selected = chosen.contains(e.key());
            boolean hov = hover(x, y, CELL, CELL);
            if (hov) hovered = e;
            rrect(g, x + 1, y + 1, CELL - 2, CELL - 2, 3, selected ? alpha(accent(), 0x50) : hov ? 0x30FFFFFF : 0x12FFFFFF);
            if (selected) rrectLine(g, x + 1, y + 1, CELL - 2, CELL - 2, 3, accent());
            g.item(e.stack(), x + 2, y + 2);
        }
        if (shown.isEmpty()) g.text(font, L.t("Sonuç yok"), gx + 4, gy + 6, 0xFF9AA0A6, true);
        if (hovered != null) g.text(font, hovered.name(), gx, py + 190, accent(), true);
        g.text(font, L.f("Seçili: %d (boşsa hepsi)", chosen.size()), px + 80, py + ph - 24, text(), true);
    }

    @Override
    protected boolean contentClick(double mx, double my) {
        int col = (int) Math.floor((mx - gx) / CELL);
        int row = (int) Math.floor((my - gy) / CELL);
        if (mx < gx || my < gy || col >= COLS || row >= ROWS) return false;
        int index = page * COLS * ROWS + row * COLS + col;
        if (index >= shown.size()) return false;
        String key = shown.get(index).key();
        if (!Config.INSTANCE.potFilter.remove(key)) Config.INSTANCE.potFilter.add(key);
        Config.save();
        return true;
    }
}
