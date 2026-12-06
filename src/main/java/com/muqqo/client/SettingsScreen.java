package com.muqqo.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class SettingsScreen extends Screen {
    private enum Tab {
        GENEL("Genel"), KONUM("Konum"), RENKLER("Renkler"), ONIZLEME("Önizleme"),
        PVP("PvP"), PERFORMANS("Performans"), PAKETLER("Paketler");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private record Label(String text, int x, int y, int color) {}
    private record Swatch(int x, int y, IntSupplier color) {}
    private record Theme(String name, int text, int background, int accent, int saturation, int gui, int preview) {}

    private static final Theme[] THEMES = {
            new Theme("Koyu", 0xFFFFFFFF, 0x90000000, 0xFF55FFAA, 0xFFFFCC00, 0xE0101018, 0xC0202030),
            new Theme("Okyanus", 0xFFE6F4FF, 0x90081828, 0xFF38BDF8, 0xFF7DD3FC, 0xE00B1E33, 0xC0102A44),
            new Theme("Neon", 0xFFFFFFFF, 0xA0000000, 0xFFFF2BD6, 0xFF39FF14, 0xE01A0524, 0xC02A0A3A),
            new Theme("Gül", 0xFFFFF1F5, 0x90301020, 0xFFFB7185, 0xFFFDBA74, 0xE02A1020, 0xC03A1A2E)
    };
    private static final String[] COUNT_MODES = {"Slot slot", "Toplam", "Stack + artan"};
    private static final int SIDE = 92;
    private static final int ROW = 24;

    private static Tab current = Tab.GENEL;

    private final Screen parent;
    private final List<Label> labels = new ArrayList<>();
    private final List<Swatch> swatches = new ArrayList<>();
    private int px, py, pw, ph;   // panel
    private int cx, cy, cw;       // content area
    private int row;
    private int noteLines;
    private String status = "";

    public SettingsScreen(Screen parent) {
        super(Component.literal("Muqqo Client"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        labels.clear();
        swatches.clear();
        row = 0;
        noteLines = 0;

        pw = Math.min(width - 16, 430);
        ph = Math.min(height - 16, 252);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        cx = px + SIDE + 12;
        cw = pw - SIDE - 22;
        cy = py + 36;

        int ty = py + 34;
        for (Tab tab : Tab.values()) {
            Component text = tab == current
                    ? Component.literal("› " + tab.label).withColor(c.accentColor & 0xFFFFFF)
                    : Component.literal(tab.label);
            addRenderableWidget(Button.builder(text, b -> {
                current = tab;
                rebuildWidgets();
            }).bounds(px + 6, ty, SIDE - 6, 20).build());
            ty += 22;
        }

        switch (current) {
            case GENEL -> {
                toggle("HUD", () -> c.hud, v -> c.hud = v);
                toggle("FPS göstergesi", () -> c.showFps, v -> c.showFps = v);
                toggle("Koordinatlar", () -> c.showCoords, v -> c.showCoords = v);
                toggle("Doygunluk çubuğu", () -> c.saturationBar, v -> c.saturationBar = v);
                toggle("Yemek bilgisi", () -> c.foodTooltip, v -> c.foodTooltip = v);
                toggle("Yemek önizleme", () -> c.foodPreview, v -> c.foodPreview = v);
            }
            case KONUM -> {
                slider("Bilgi kutusu X", 0, 400, c.hudX, v -> c.hudX = v);
                slider("Bilgi kutusu Y", 0, 300, c.hudY, v -> c.hudY = v);
                slider("Doygunluk X", -60, 60, c.satX, v -> c.satX = v);
                slider("Doygunluk Y", -60, 60, c.satY, v -> c.satY = v);
                slider("PvP HUD X", 0, 400, c.pvpX, v -> c.pvpX = v);
                slider("PvP HUD Y", 0, 300, c.pvpY, v -> c.pvpY = v);
            }
            case RENKLER -> {
                themes();
                colorRow("Yazı", () -> c.textColor, v -> c.textColor = v);
                colorRow("Arka plan", () -> c.backgroundColor, v -> c.backgroundColor = v);
                colorRow("Vurgu", () -> c.accentColor, v -> c.accentColor = v);
                colorRow("Doygunluk", () -> c.saturationColor, v -> c.saturationColor = v);
                colorRow("Menü", () -> c.guiColor, v -> c.guiColor = v);
                colorRow("Önizleme kutusu", () -> c.previewColor, v -> c.previewColor = v);
            }
            case ONIZLEME -> {
                toggle("Shulker önizleme", () -> c.shulkerPreview, v -> c.shulkerPreview = v);
                toggle("Harita önizleme", () -> c.mapPreview, v -> c.mapPreview = v);
                int y = nextRow();
                label("Shulker sayısı", y);
                addRenderableWidget(Button.builder(countMode(), b -> {
                    c.shulkerCountMode = Math.floorMod(c.shulkerCountMode + 1, COUNT_MODES.length);
                    b.setMessage(countMode());
                }).bounds(cx + cw - 110, y, 110, 20).build());
                slider("Harita boyu", 32, 256, c.mapSize, v -> c.mapSize = v);
            }
            case PVP -> {
                toggle("PvP HUD", () -> c.pvpHud, v -> c.pvpHud = v);
                toggle("Zırhlar", () -> c.pvpArmor, v -> c.pvpArmor = v);
                toggle("İkincil el", () -> c.pvpOffhand, v -> c.pvpOffhand = v);
                toggle("İksir süreleri", () -> c.pvpEffects, v -> c.pvpEffects = v);
                note("Konumunu Konum sekmesinden ayarlayabilirsin.");
            }
            case PERFORMANS -> {
                toggle("Arka planda FPS düşür", () -> c.limitUnfocused, v -> c.limitUnfocused = v);
                slider("Arka plan FPS", 10, 60, c.unfocusedFps, v -> c.unfocusedFps = v);
                presets();
                note("Hazır ayarlar çizim ve simülasyon mesafesini,");
                note("varlık mesafesini, biyom geçişini ve gölgeleri değiştirir.");
                note("Sodium ve Lithium ile birlikte kullanırsan daha iyi sonuç alırsın.");
            }
            case PAKETLER -> {
                int y = nextRow();
                label("Modrinth", y);
                addRenderableWidget(Button.builder(Component.literal("Kaynak paketi ara"),
                        b -> minecraft.setScreen(new PackScreen(this))).bounds(cx + cw - 150, y, 150, 20).build());
                note("İndirilen paketi Ayarlar > Kaynak Paketleri'nden etkinleştir.");
            }
        }

        addRenderableWidget(Button.builder(Component.literal("Tamam"), b -> onClose())
                .bounds(px + pw - 86, py + ph - 26, 80, 20).build());
    }

    // ---- row helpers ----

    private int nextRow() {
        return cy + row++ * ROW;
    }

    private void label(String text, int y) {
        labels.add(new Label(text, cx, y + 6, Config.INSTANCE.textColor));
    }

    private void note(String text) {
        labels.add(new Label(text, cx, cy + row * ROW + 4 + noteLines++ * 11, 0xFF9AA0A6));
    }

    private void toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
        int y = nextRow();
        label(name, y);
        addRenderableWidget(Button.builder(state(get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(state(get.getAsBoolean()));
        }).bounds(cx + cw - 70, y, 70, 20).build());
    }

    private static Component state(boolean on) {
        return Component.literal(on ? "Açık" : "Kapalı").withColor(on ? 0x55FF77 : 0xFF6666);
    }

    private void slider(String name, int min, int max, int value, IntConsumer set) {
        int y = nextRow();
        label(name, y);
        addRenderableWidget(new IntSlider(cx + cw - 150, y, 150, 20, min, max, value, set));
    }

    private void colorRow(String name, IntSupplier get, IntConsumer set) {
        int y = nextRow();
        label(name, y);
        swatches.add(new Swatch(cx + cw - 100, y + 2, get));
        EditBox box = new EditBox(font, cx + cw - 78, y, 78, 20, Component.literal(name));
        box.setMaxLength(8);
        box.setValue(String.format("%08X", get.getAsInt()));
        // Colors are typed as AARRGGBB hex
        box.setResponder(text -> {
            if (text.matches("[0-9a-fA-F]{8}")) set.accept(Integer.parseUnsignedInt(text, 16));
        });
        addRenderableWidget(box);
    }

    private void themes() {
        int y = nextRow();
        int w = (cw - 12) / THEMES.length;
        for (int i = 0; i < THEMES.length; i++) {
            Theme theme = THEMES[i];
            addRenderableWidget(Button.builder(Component.literal(theme.name()), b -> {
                applyTheme(theme);
                rebuildWidgets();
            }).bounds(cx + i * (w + 4), y, w, 20).build());
        }
    }

    private void presets() {
        int y = nextRow();
        Perf.Preset[] all = Perf.Preset.values();
        int w = (cw - 8) / all.length;
        for (int i = 0; i < all.length; i++) {
            Perf.Preset preset = all[i];
            addRenderableWidget(Button.builder(Component.literal(preset.label), b -> {
                Perf.apply(preset);
                status = "Uygulandı: " + preset.label;
            }).bounds(cx + i * (w + 4), y, w, 20).build());
        }
    }

    private static void applyTheme(Theme t) {
        Config c = Config.INSTANCE;
        c.textColor = t.text();
        c.backgroundColor = t.background();
        c.accentColor = t.accent();
        c.saturationColor = t.saturation();
        c.guiColor = t.gui();
        c.previewColor = t.preview();
    }

    private static Component countMode() {
        return Component.literal(COUNT_MODES[Math.floorMod(Config.INSTANCE.shulkerCountMode, COUNT_MODES.length)]);
    }

    // ---- drawing ----

    private static void border(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y1 + 1, color);
        g.fill(x1, y2 - 1, x2, y2, color);
        g.fill(x1, y1, x1 + 1, y2, color);
        g.fill(x2 - 1, y1, x2, y2, color);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Config c = Config.INSTANCE;
        int accent = c.accentColor;

        g.fill(px + 3, py + 3, px + pw + 3, py + ph + 3, 0x60000000);
        g.fill(px, py, px + pw, py + ph, c.guiColor);
        g.fill(px, py, px + pw, py + 26, 0x50000000);
        g.fill(px, py + 26, px + pw, py + 27, accent);
        g.fill(px, py + 27, px + SIDE + 6, py + ph, 0x30000000);
        border(g, px, py, px + pw, py + ph, 0x80000000 | (accent & 0xFFFFFF));

        super.extractRenderState(g, mouseX, mouseY, delta);

        g.text(font, "MUQQO CLIENT", px + 10, py + 9, accent, true);
        String version = FabricLoader.getInstance().getModContainer("muqqo")
                .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
        g.text(font, version, px + pw - 8 - font.width(version), py + 9, 0xFF9AA0A6, true);

        for (Label label : labels) g.text(font, label.text(), label.x(), label.y(), label.color(), true);
        for (Swatch s : swatches) {
            g.fill(s.x() - 1, s.y() - 1, s.x() + 17, s.y() + 17, 0xFF000000);
            g.fill(s.x(), s.y(), s.x() + 16, s.y() + 16, 0xFF303030);
            g.fill(s.x(), s.y(), s.x() + 16, s.y() + 16, s.color().getAsInt());
        }
        if (!status.isEmpty()) g.text(font, status, cx, py + ph - 21, accent, true);

        // Live sample of the HUD colors under the tab list
        int sy = py + 34 + Tab.values().length * 22 + 6;
        if (sy + 32 < py + ph - 4) {
            g.fill(px + 6, sy, px + SIDE, sy + 32, c.backgroundColor);
            g.fill(px + 6, sy, px + 8, sy + 32, accent);
            g.text(font, "FPS: 144", px + 12, sy + 4, c.textColor, true);
            g.text(font, "XYZ: 12 64 -7", px + 12, sy + 14, c.textColor, true);
            g.fill(px + 12, sy + 26, px + SIDE - 6, sy + 28, c.saturationColor);
        }
    }

    @Override
    public void onClose() {
        Config.save();
        minecraft.setScreen(parent);
    }

    private static final class IntSlider extends AbstractSliderButton {
        private final int min;
        private final int max;
        private final IntConsumer set;

        IntSlider(int x, int y, int width, int height, int min, int max, int value, IntConsumer set) {
            super(x, y, width, height, Component.empty(),
                    (Math.max(min, Math.min(max, value)) - min) / (double) (max - min));
            this.min = min;
            this.max = max;
            this.set = set;
            updateMessage();
        }

        private int current() {
            return min + (int) Math.round(value * (max - min));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(Integer.toString(current())));
        }

        @Override
        protected void applyValue() {
            set.accept(current());
        }
    }
}
