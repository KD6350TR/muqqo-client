package com.muqqo.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

// Settings menu. Everything is drawn by hand (neon glass look) and clicks are handled in this class.
public class SettingsScreen extends Screen {
    private enum Tab {
        GENEL("Genel"), DUZENLE("HUD düzenle"), BILGI("Saat ve yön"), TAKIP("Eşya sayacı"), SAYAC("Pot sayacı"),
        TOTEM("Totem sayacı"), PVP("PvP HUD"), TUSLAR("Tuşlar"), KONUM("Hassas konum"), RENKLER("HUD renkleri"), MENU("Menü renkleri"),
        ONIZLEME("Önizlemeler"), PERFORMANS("Performans"), PAKETLER("Kaynak paketi");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private record Label(String text, int x, int y, int color) {
        Label {
            text = L.t(text);
        }
    }
    private record Theme(String name, int text, int background, int accent, int saturation, int gui, int preview) {}
    private record MenuTheme(String name, int accent, int accent2, int bg) {}
    private record Target(String name, IntSupplier get, IntConsumer set, int original) {}

    private static final Theme[] THEMES = {
            new Theme("Koyu", 0xFFFFFFFF, 0x90000000, 0xFF55FFAA, 0xFFFFCC00, 0xE0101018, 0xC0202030),
            new Theme("Okyanus", 0xFFE6F4FF, 0x90081828, 0xFF38BDF8, 0xFF7DD3FC, 0xE00B1E33, 0xC0102A44),
            new Theme("Neon", 0xFFFFFFFF, 0xA0000000, 0xFFFF2BD6, 0xFF39FF14, 0xE01A0524, 0xC02A0A3A),
            new Theme("Gül", 0xFFFFF1F5, 0x90301020, 0xFFFB7185, 0xFFFDBA74, 0xE02A1020, 0xC03A1A2E)
    };
    private static final int[] PALETTE = {
            0xFFFF2BD6, 0xFF8B5CF6, 0xFF38BDF8, 0xFF22D3EE,
            0xFF39FF14, 0xFF55FFAA, 0xFFFFCC00, 0xFFFB7185
    };
    private static final MenuTheme[] MENU_THEMES = {
            new MenuTheme("Mor", 0xFF8B5CF6, 0xFF22D3EE, 0xE0101018),
            new MenuTheme("Okyanus", 0xFF38BDF8, 0xFF22D3EE, 0xE00B1E33),
            new MenuTheme("Neon", 0xFFFF2BD6, 0xFF39FF14, 0xE01A0524),
            new MenuTheme("Gül", 0xFFFB7185, 0xFFFDBA74, 0xE02A1020)
    };
    private static final String[] EFFECT_MODES = {"Simge + isim", "Sadece simge", "Sadece isim"};
    private static final String[] CPS_MODES = {"Sol | Sağ", "Toplam", "Sadece sol"};
    private static final String[] REAL_TIME_MODES = {"24 saat", "24 saat + sn", "12 saat"};
    private static final String[] GAME_TIME_MODES = {"Saat", "Saat + gün"};
    private static final String[] POT_KINDS = {"Sadece fırlatılabilir", "Tüm iksirler"};
    private static final String[] TRACK_MODES = {"Toplam", "Stack + artan", "İkisi de"};
    private static final String[] COUNT_MODES = {"Slot slot", "Toplam", "Stack + artan"};

    private static final int SIDE = 104;
    private static final int ROW = 22;
    private static final int WHEEL_CELLS = 22;   // wheel radius in 2px cells
    private static final int WHEEL_R = WHEEL_CELLS * 2;
    private static final int MW = 260;
    private static final int MH = 164;
    private static final int MUTED = 0xFF9AA0A6;

    private static Tab current = Tab.GENEL;
    private static int[][] wheelColors;

    private final Screen parent;
    private final List<Label> labels = new ArrayList<>();
    private final List<Ctl> ctls = new ArrayList<>();
    private Ctl dragging;
    private int mouseXs, mouseYs;
    private int px, py, pw, ph;        // panel
    private int cardX, cardY, cardW, cardH;
    private int cx, cy, cw;            // content inside the card
    private int row, noteLines, tabStep = 19;
    private String status = "";
    private String trackInput = "";
    private int capIndex = -1;
    private final List<Integer> capKeys = new ArrayList<>();
    private EditBox trackBox;

    // color picker state
    private Target editing;
    private float hue, sat, val, alp = 1f;
    private int pickDrag;              // 0 none, 1 wheel, 2 brightness, 3 alpha
    private EditBox hexBox;
    private boolean updatingHex;
    private int mx0, my0;

    public SettingsScreen(Screen parent) {
        super(Component.literal("Muqqo Client"));
        this.parent = parent;
    }

    // ---------------------------------------------------------------- layout

    @Override
    protected void init() {
        labels.clear();
        ctls.clear();
        dragging = null;
        pickDrag = 0;
        row = 0;
        noteLines = 0;
        hexBox = null;
        trackBox = null;

        // full screen
        pw = width;
        ph = height;
        px = 0;
        py = 0;
        cardX = px + SIDE + 16;
        cardY = py + 38;
        cardW = pw - SIDE - 24;
        cardH = ph - 38 - 36;
        cx = cardX + 10;
        cw = Math.min(cardW - 20, 420);
        cy = cardY + 8;
        mx0 = px + (pw - MW) / 2;
        my0 = py + (ph - MH) / 2;

        Config c = Config.INSTANCE;
        HudLayout.editStamp = 0;
        if (current == Tab.DUZENLE) current = Tab.GENEL;
        int ty = py + 40;
        tabStep = Math.max(14, Math.min(19, (ph - 48) / Tab.values().length));
        for (Tab tab : Tab.values()) {
            ctls.add(new TabCtl(px + 8, ty, SIDE, tabStep - 1, tab));
            ty += tabStep;
        }

        switch (current) {
            case GENEL -> {
                int langRow = nextRow();
                label("Dil", langRow);
                ctls.add(new NeonButton(cx + cw - 190, langRow, 190, 18, SettingsScreen::languageLabel, () -> {
                    cycleLanguage();
                    rebuildWidgets();
                }, false, 0));
                toggle("HUD", () -> c.hud, v -> c.hud = v);
                togglePair("FPS göstergesi", () -> c.showFps, v -> c.showFps = v, "fps");
                togglePair("Koordinatlar", () -> c.showCoords, v -> c.showCoords = v, "coords");
                togglePair("CPS göstergesi", () -> c.showCps, v -> c.showCps = v, "cps");
                int editRow = nextRow();
                ctls.add(new NeonButton(cx, editRow, cw, 18, () -> "HUD'u sürükleyerek düzenle",
                        () -> minecraft.gui.setScreen(new HudEditScreen(this)), true, 0));
            }
            case BILGI -> {
                togglePair("Gerçek saat", () -> c.showRealTime, v -> c.showRealTime = v, "time");
                cycle("Saat biçimi", REAL_TIME_MODES, () -> c.realTimeMode, v -> c.realTimeMode = v);
                togglePair("Oyun saati", () -> c.showGameTime, v -> c.showGameTime = v, "game");
                cycle("Oyun saati biçimi", GAME_TIME_MODES, () -> c.gameTimeMode, v -> c.gameTimeMode = v);
                togglePair("Yön yazısı", () -> c.showDirection, v -> c.showDirection = v, "dir");
                togglePair("Bakış açısı", () -> c.showAngles, v -> c.showAngles = v, "angles");
                toggle("Pusula çubuğu", () -> c.compassBar, v -> c.compassBar = v);
            }
            case TUSLAR -> {
                for (int i = 0; i < Keys.ACTIONS.length; i++) {
                    final int index = i;
                    int y = nextRow();
                    label(Keys.LABELS[i], y);
                    ctls.add(new NeonButton(cx + cw - 190, y, 164, 18, () -> capIndex == index
                            ? (capKeys.isEmpty() ? L.t("Tuşa bas...") : Keys.comboName(capKeys) + " ...")
                            : Keys.describe(index), () -> {
                        capIndex = index;
                        capKeys.clear();
                        rebuildWidgets();
                    }, capIndex == index, 0));
                    ctls.add(new NeonButton(cx + cw - 22, y, 22, 18, () -> "×", () -> {
                        Keys.setCombo(index, new ArrayList<>());
                        capIndex = -1;
                        rebuildWidgets();
                    }, false, 0));
                }
                note("En fazla 3 tuş birleştirilebilir (örn. Ctrl + Shift + 0).");
                note("Tuşlara birlikte basılı tut, sonra bırak. Esc: iptal.");
                note("× atamayı siler, oyunun kendi tuşuna döner.");
            }
            case SAYAC -> {
                toggle("Eşya sayacı: shulker içindekiler dahil", () -> c.trackShulker, v -> c.trackShulker = v);
                toggle("Pot sayacı", () -> c.potHud, v -> c.potHud = v);
                cycle("Pot türü", POT_KINDS, () -> c.potKind, v -> c.potKind = v);
                toggle("Pot sayacı: shulker içindekiler dahil", () -> c.potShulker, v -> c.potShulker = v);
                toggle("Her iksiri ayrı say", () -> c.potSplit, v -> c.potSplit = v);
                toggle("Süre/seviye farklıysa ayrı say", () -> c.potVariants, v -> c.potVariants = v);
                int pickRow = nextRow();
                ctls.add(new NeonButton(cx, pickRow, cw, 18, () -> L.t("Sayılacak iksirleri seç...") + "  ("
                        + c.potFilter.size() + ")", () -> minecraft.gui.setScreen(new PotPickerScreen(this)), true, 0));
                slider("Pot konum X", 0, 500, () -> c.potX, v -> c.potX = v, "pots");
                slider("Pot konum Y", 0, 300, () -> c.potY, v -> c.potY = v, "pots");
            }
            case TOTEM -> {
                toggle("Totem sayacı", () -> c.totemHud, v -> c.totemHud = v);
                toggle("Totem görseli (kapalıysa sadece yazı)", () -> c.totemTexture, v -> c.totemTexture = v);
                toggle("Totem sayacı: shulker içindekiler dahil", () -> c.totemShulker, v -> c.totemShulker = v);
                slider("Totem kaydırma X", -60, 60, () -> c.totemX, v -> c.totemX = v, "totem");
                slider("Totem kaydırma Y", -20, 20, () -> c.totemY, v -> c.totemY = v, "totem");
            }
            case TAKIP -> {
                toggle("Takip HUD", () -> c.trackerHud, v -> c.trackerHud = v);
                cycle("Sayı biçimi", TRACK_MODES, () -> c.trackMode, v -> c.trackMode = v);
                slider("Konum X", 0, 500, () -> c.trackX, v -> c.trackX = v, "tracker");
                slider("Konum Y", 0, 300, () -> c.trackY, v -> c.trackY = v, "tracker");
                trackRow();
                int y = nextRow();
                ctls.add(new NeonButton(cx, y, cw / 2 - 2, 18, () -> "Elindeki eşya", () -> {
                    Tracker.toggleHeld(minecraft);
                    status = L.t("Liste güncellendi");
                    rebuildWidgets();
                }, false, 0));
                ctls.add(new NeonButton(cx + cw / 2 + 2, y, cw / 2 - 2, 18, () -> "Tüm eşyalar...",
                        () -> minecraft.gui.setScreen(new ItemPickerScreen(this)), true, 0));
                trackList();
            }
            case KONUM -> {
                slider("Bilgi kutusu X", 0, 400, () -> c.hudX, v -> c.hudX = v, "info");
                slider("Bilgi kutusu Y", 0, 300, () -> c.hudY, v -> c.hudY = v, "info");
                slider("Doygunluk X", -60, 60, () -> c.satX, v -> c.satX = v);
                slider("Doygunluk Y", -60, 60, () -> c.satY, v -> c.satY = v);
                slider("PvP HUD X", 0, 400, () -> c.pvpX, v -> c.pvpX = v, "pvp");
                slider("PvP HUD Y", 0, 300, () -> c.pvpY, v -> c.pvpY = v, "pvp");
                slider("Pusula X (ortadan)", -300, 300, () -> c.compassX, v -> c.compassX = v, "compass");
                slider("Pusula Y", 0, 200, () -> c.compassY, v -> c.compassY = v, "compass");
            }
            case RENKLER -> {
                themes();
                colorRow("Yazı", () -> c.textColor, v -> c.textColor = v);
                colorRow("Arka plan", () -> c.backgroundColor, v -> c.backgroundColor = v);
                colorRow("Vurgu", () -> c.accentColor, v -> c.accentColor = v);
                colorRow("Doygunluk", () -> c.saturationColor, v -> c.saturationColor = v);
                colorRow("Önizleme kutusu", () -> c.previewColor, v -> c.previewColor = v);
            }
            case MENU -> {
                menuThemes();
                colorRow("Arka plan", () -> c.guiColor, v -> c.guiColor = v);
                colorRow("Vurgu 1", () -> c.menuAccent, v -> c.menuAccent = v);
                colorRow("Vurgu 2", () -> c.menuAccent2, v -> c.menuAccent2 = v);
                colorRow("Yazı", () -> c.menuText, v -> c.menuText = v);
                int libraryRow = nextRow();
                ctls.add(new NeonButton(cx, libraryRow, cw, 18, () -> "Tema kütüphanesi: 100+ hazır tema ve kayıtlar",
                        () -> minecraft.gui.setScreen(new ThemeScreen(this)), true, 0));
            }
            case ONIZLEME -> {
                toggle("Shulker önizleme", () -> c.shulkerPreview, v -> c.shulkerPreview = v);
                toggle("Harita önizleme", () -> c.mapPreview, v -> c.mapPreview = v);
                int y = nextRow();
                label("Shulker sayısı", y);
                ctls.add(new NeonButton(cx + cw - 110, y, 110, 18,
                        () -> COUNT_MODES[Math.floorMod(c.shulkerCountMode, COUNT_MODES.length)],
                        () -> c.shulkerCountMode = Math.floorMod(c.shulkerCountMode + 1, COUNT_MODES.length),
                        false, 0));
                slider("Harita boyu", 32, 256, () -> c.mapSize, v -> c.mapSize = v);
                toggle("Doygunluk çubuğu", () -> c.saturationBar, v -> c.saturationBar = v);
                toggle("Yemek bilgisi", () -> c.foodTooltip, v -> c.foodTooltip = v);
                toggle("Yemek önizleme", () -> c.foodPreview, v -> c.foodPreview = v);
            }
            case PVP -> {
                toggle("PvP HUD", () -> c.pvpHud, v -> c.pvpHud = v);
                toggle("Zırhlar", () -> c.pvpArmor, v -> c.pvpArmor = v);
                toggle("İkincil el", () -> c.pvpOffhand, v -> c.pvpOffhand = v);
                toggle("İksir süreleri", () -> c.pvpEffects, v -> c.pvpEffects = v);
                cycle("İksir görünümü", EFFECT_MODES, () -> c.effectMode, v -> c.effectMode = v);
                cycle("CPS gösterimi", CPS_MODES, () -> c.cpsMode, v -> c.cpsMode = v);
                note("Konumunu \"HUD düzenle\" sekmesinden sürükleyerek ayarla.");
            }
            case PERFORMANS -> {
                toggle("Arka planda FPS düşür", () -> c.limitUnfocused, v -> c.limitUnfocused = v);
                slider("Arka plan FPS", 10, 60, () -> c.unfocusedFps, v -> c.unfocusedFps = v);
                presets();
                int pvpRow = nextRow();
                label("PvP modu", pvpRow);
                ctls.add(new NeonButton(cx + cw - 150, pvpRow, 72, 18, () -> "Uygula", () -> {
                    Perf.applyPvp();
                    status = L.t("PvP modu açık");
                }, false, 0));
                ctls.add(new NeonButton(cx + cw - 74, pvpRow, 74, 18, () -> "Geri al", () -> {
                    Perf.restorePvp();
                    status = L.t("Eski ayarlara dönüldü");
                }, false, 0));
                note("Hazır ayarlar çizim, simülasyon ve varlık mesafesini,");
                note("biyom geçişini ve gölgeleri değiştirir.");
                note("PvP modu kamera sallanmasını, ekran bozulmasını ve FOV");
                note("efektini kapatır, VSync'i kapatıp FPS sınırını kaldırır.");
                note("Tuş Atamaları'ndan PvP modu için bir tuş atayabilirsin.");
            }
            case PAKETLER -> {
                int y = nextRow();
                label("Modrinth", y);
                ctls.add(new NeonButton(cx + cw - 150, y, 150, 18, () -> "Kaynak paketi ara",
                        () -> minecraft.gui.setScreen(new PackScreen(this)), false, 0));
                note("İndirilen paketi Ayarlar > Kaynak Paketleri'nden etkinleştir.");
            }
        }

        ctls.add(new NeonButton(px + pw - 96, py + ph - 28, 80, 20, () -> "Tamam", this::onClose, true, 0));

        if (editing != null) {
            int rx = mx0 + 154;
            hexBox = new EditBox(font, rx, my0 + 68, 92, 18, Component.literal("hex"));
            hexBox.setMaxLength(8);
            hexBox.setValue(String.format("%08X", currentArgb()));
            hexBox.setResponder(text -> {
                if (updatingHex || !text.matches("[0-9a-fA-F]{8}")) return;
                int argb = Integer.parseUnsignedInt(text, 16);
                loadHsv(argb);
                editing.set().accept(argb);
            });
            addRenderableWidget(hexBox);
        }
    }

    private static String languageLabel() {
        String chosen = Config.INSTANCE.language;
        if (chosen == null || chosen.equals("auto")) return L.t("Otomatik (oyun dili)");
        for (int i = 0; i < L.CODES.length; i++) if (L.CODES[i].equals(chosen)) return L.NAMES[i];
        return L.t("Otomatik (oyun dili)");
    }

    private static void cycleLanguage() {
        Config c = Config.INSTANCE;
        int idx = -1;   // -1 = auto
        for (int i = 0; i < L.CODES.length; i++) if (L.CODES[i].equals(c.language)) idx = i;
        idx++;
        c.language = idx >= L.CODES.length ? "auto" : L.CODES[idx];
        Config.save();
    }

    // While a key binding is being set: collect the keys held down (max 3), commit when all are released
    private void pollCapture() {
        if (capIndex < 0) return;
        long window = minecraft.getWindow().handle();
        boolean any = false;
        for (int k = 32; k <= 348; k++) {
            if (k == 256) continue;
            if (GLFW.glfwGetKey(window, k) != GLFW.GLFW_PRESS) continue;
            any = true;
            int n = Keys.norm(k);
            if (!capKeys.contains(n) && capKeys.size() < 3) capKeys.add(n);
        }
        if (!any && !capKeys.isEmpty()) {
            Keys.setCombo(capIndex, new ArrayList<>(capKeys));
            capIndex = -1;
            capKeys.clear();
            rebuildWidgets();
        }
    }

    private int nextRow() {
        return cy + row++ * ROW;
    }

    private void label(String text, int y) {
        labels.add(new Label(text, cx, y + 5, text()));
    }

    private void note(String text) {
        labels.add(new Label(text, cx, cy + row * ROW + 2 + noteLines++ * 11, MUTED));
    }

    private void toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
        int y = nextRow();
        label(name, y);
        ctls.add(new ToggleCtl(cx, y, cw, get, set));
    }

    // Position slider that does nothing while the element is locked in the HUD editor
    private void slider(String name, int min, int max, IntSupplier get, IntConsumer set, String lockId) {
        String shown = HudLayout.isLocked(lockId) ? L.t(name) + " " + L.t("(kilitli)") : name;
        slider(shown, min, max, get, v -> {
            if (!HudLayout.isLocked(lockId)) set.accept(v);
        });
    }

    // A show/hide switch with a second switch "Ayrı dursun" (separate box) next to it
    private void togglePair(String name, BooleanSupplier get, Consumer<Boolean> set, String lineId) {
        Config c = Config.INSTANCE;
        int y = nextRow();
        label(name, y);
        ctls.add(new ToggleCtl(cx, y, cw - 130, get, set));
        labels.add(new Label("Ayrı dursun", cx + cw - 120, y + 5, MUTED));
        ctls.add(new ToggleCtl(cx + cw - 120, y, 120, () -> c.separateLines.contains(lineId),
                v -> HudLayout.setSeparate(lineId, v)));
    }

    private void slider(String name, int min, int max, IntSupplier get, IntConsumer set) {
        int y = nextRow();
        label(name, y);
        ctls.add(new SliderCtl(cx + cw, y, min, max, get, set));
    }

    private void colorRow(String name, IntSupplier get, IntConsumer set) {
        int y = nextRow();
        label(name, y);
        ctls.add(new ColorCtl(cx + cw, y, name, get, set));
    }

    private void trackRow() {
        int y = nextRow();
        label("Kimlik", y);
        trackBox = new EditBox(font, cx + 44, y, cw - 44 - 108, 18, Component.literal("Kimlik"));
        trackBox.setMaxLength(64);
        trackBox.setValue(trackInput);
        trackBox.setResponder(text -> trackInput = text);
        addRenderableWidget(trackBox);
        ctls.add(new NeonButton(cx + cw - 104, y, 50, 18, () -> "Ekle", () -> {
            status = L.t(Tracker.add(trackInput) ? "Eklendi" : "Geçersiz eşya kimliği");
            rebuildWidgets();
        }, false, 0));
        ctls.add(new NeonButton(cx + cw - 52, y, 52, 18, () -> "Çıkar", () -> {
            status = L.t(Tracker.remove(trackInput) ? "Çıkarıldı" : "Listede yok");
            rebuildWidgets();
        }, false, 0));
    }

    private void trackList() {
        List<String> ids = Config.INSTANCE.trackedItems;
        int base = cy + row * ROW + 2;
        String header = ids.isEmpty() ? "Takip listesi boş." : L.f("Takip edilenler (%d)", ids.size());
        labels.add(new Label(header, cx, base, MUTED));
        for (int i = 0; i < Math.min(2, ids.size()); i++) {
            String id = ids.get(i);
            Item item = Tracker.resolve(id);
            String name = item == null ? id : item.getDefaultInstance().getHoverName().getString();
            int y = base + 11 + i * 11;
            labels.add(new Label(name + "  (" + id + ")", cx + 14, y, text()));
            ctls.add(new NeonButton(cx, y - 1, 10, 10, () -> "×", () -> {
                Tracker.remove(id);
                rebuildWidgets();
            }, false, 0));
        }
        if (ids.size() > 2) labels.add(new Label(L.f("+%d daha", ids.size() - 2), cx + 200, base, MUTED));
    }

    private void cycle(String name, String[] options, IntSupplier get, IntConsumer set) {
        int y = nextRow();
        label(name, y);
        ctls.add(new NeonButton(cx + cw - 110, y, 110, 18,
                () -> L.t(options[Math.floorMod(get.getAsInt(), options.length)]),
                () -> set.accept(Math.floorMod(get.getAsInt() + 1, options.length)), false, 0));
    }

    private void menuThemes() {
        int y = nextRow();
        int w = (cw - 12) / MENU_THEMES.length;
        for (int i = 0; i < MENU_THEMES.length; i++) {
            MenuTheme t = MENU_THEMES[i];
            ctls.add(new NeonButton(cx + i * (w + 4), y, w, 18, t::name, () -> {
                Config c = Config.INSTANCE;
                c.menuAccent = t.accent();
                c.menuAccent2 = t.accent2();
                c.guiColor = t.bg();
                rebuildWidgets();
            }, false, t.accent()));
        }
    }

    private void themes() {
        int y = nextRow();
        int w = (cw - 12) / THEMES.length;
        for (int i = 0; i < THEMES.length; i++) {
            Theme t = THEMES[i];
            ctls.add(new NeonButton(cx + i * (w + 4), y, w, 18, t::name, () -> {
                applyTheme(t);
                rebuildWidgets();
            }, false, t.accent()));
        }
    }

    private void presets() {
        int y = nextRow();
        Perf.Preset[] all = Perf.Preset.values();
        int w = (cw - 8) / all.length;
        for (int i = 0; i < all.length; i++) {
            Perf.Preset p = all[i];
            ctls.add(new NeonButton(cx + i * (w + 4), y, w, 18, () -> p.label, () -> {
                Perf.apply(p);
                status = L.t("Uygulandı") + ": " + L.t(p.label);
            }, false, 0));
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

    // ---------------------------------------------------------------- controls

    private abstract class Ctl {
        final int x, y, w, h;

        Ctl(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        boolean hit(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }

        boolean hovered() {
            return editing == null && hit(mouseXs, mouseYs);
        }

        abstract void draw(GuiGraphicsExtractor g);

        void click(double mx, double my) {}

        void drag(double mx, double my) {}
    }

    private final class TabCtl extends Ctl {
        private final Tab tab;

        TabCtl(int x, int y, int w, int h, Tab tab) {
            super(x, y, w, h);
            this.tab = tab;
        }

        @Override
        void draw(GuiGraphicsExtractor g) {
            boolean active = tab == current;
            if (active) {
                gradientRrect(g, x, y, w, h, 5, alpha(accent(), 0x58), alpha(second(), 0x30));
                rrectLine(g, x, y, w, h, 5, alpha(accent(), 0xC0));
                rrect(g, x + 4, y + 5, 2, h - 10, 1, accent());
            } else if (hovered()) {
                rrect(g, x, y, w, h, 5, 0x18FFFFFF);
            }
            g.text(font, L.t(tab.label), x + 14, y + (h - 8) / 2, active ? 0xFFFFFFFF : 0xFFB8BCC8, true);
        }

        @Override
        void click(double mx, double my) {
            if (tab == Tab.DUZENLE) {
                minecraft.gui.setScreen(new HudEditScreen(SettingsScreen.this));
                return;
            }
            current = tab;
            rebuildWidgets();
        }
    }

    private final class NeonButton extends Ctl {
        private final Supplier<String> label;
        private final Runnable action;
        private final boolean primary;
        private final int dot;

        NeonButton(int x, int y, int w, int h, Supplier<String> label, Runnable action, boolean primary, int dot) {
            super(x, y, w, h);
            this.label = label;
            this.action = action;
            this.primary = primary;
            this.dot = dot;
        }

        @Override
        void draw(GuiGraphicsExtractor g) {
            drawButton(g, x, y, w, h, label.get(), primary, hovered(), dot);
        }

        @Override
        void click(double mx, double my) {
            action.run();
        }
    }

    private final class ToggleCtl extends Ctl {
        private final BooleanSupplier get;
        private final Consumer<Boolean> set;

        ToggleCtl(int x, int y, int w, BooleanSupplier get, Consumer<Boolean> set) {
            super(x, y, w, 18);
            this.get = get;
            this.set = set;
        }

        @Override
        void draw(GuiGraphicsExtractor g) {
            if (hovered()) rrect(g, x - 4, y - 2, w + 8, h + 4, 5, 0x0EFFFFFF);
            boolean on = get.getAsBoolean();
            int tx = x + w - 34;
            int ty = y + 2;
            if (on) {
                glow(g, tx, ty, 34, 14, 7, accent());
                gradientRrect(g, tx, ty, 34, 14, 7, accent(), second());
            } else {
                rrect(g, tx, ty, 34, 14, 7, 0xFF262838);
                rrectLine(g, tx, ty, 34, 14, 7, 0x40FFFFFF);
            }
            rrect(g, on ? tx + 22 : tx + 2, ty + 2, 10, 10, 5, 0xFFFFFFFF);
        }

        @Override
        void click(double mx, double my) {
            set.accept(!get.getAsBoolean());
        }
    }

    private final class SliderCtl extends Ctl {
        private final int min, max, trackX;
        private final IntSupplier get;
        private final IntConsumer set;
        private static final int TRACK = 100;

        SliderCtl(int right, int y, int min, int max, IntSupplier get, IntConsumer set) {
            super(right - 150, y, 150, 18);
            this.min = min;
            this.max = max;
            this.get = get;
            this.set = set;
            this.trackX = x + 4;
        }

        @Override
        void draw(GuiGraphicsExtractor g) {
            int v = Math.max(min, Math.min(max, get.getAsInt()));
            float t = (v - min) / (float) (max - min);
            int ty = y + 7;
            rrect(g, trackX, ty, TRACK, 4, 2, 0xFF262838);
            gradientRrect(g, trackX, ty, Math.max(4, Math.round(TRACK * t)), 4, 2, accent(), second());
            int kx = trackX + Math.round(TRACK * t);
            if (hovered() || dragging == this) glow(g, kx - 5, y + 4, 10, 10, 5, accent());
            rrect(g, kx - 5, y + 4, 10, 10, 5, 0xFFFFFFFF);
            rrect(g, kx - 3, y + 6, 6, 6, 3, accent());
            String text = Integer.toString(v);
            g.text(font, text, x + w - font.width(text), y + 5, text(), true);
        }

        private void update(double mx) {
            double t = Math.max(0, Math.min(1, (mx - trackX) / TRACK));
            set.accept(min + (int) Math.round(t * (max - min)));
        }

        @Override
        void click(double mx, double my) {
            update(mx);
        }

        @Override
        void drag(double mx, double my) {
            update(mx);
        }
    }

    private final class ColorCtl extends Ctl {
        private final String name;
        private final IntSupplier get;
        private final IntConsumer set;

        ColorCtl(int right, int y, String name, IntSupplier get, IntConsumer set) {
            super(right - 84, y, 84, 18);
            this.name = name;
            this.get = get;
            this.set = set;
        }

        @Override
        void draw(GuiGraphicsExtractor g) {
            boolean hov = hovered();
            if (hov) glow(g, x, y, w, h, 5, accent());
            int color = get.getAsInt();
            rrect(g, x, y, w, h, 5, 0xFF0E0F18);
            rrect(g, x + 2, y + 2, w - 4, h - 4, 4, color);
            rrectLine(g, x, y, w, h, 5, alpha(accent(), hov ? 0xFF : 0x70));
            String hex = String.format("#%06X", color & 0xFFFFFF);
            int textColor = (color >>> 24) < 0x80 ? 0xFFFFFFFF : contrast(color);
            g.text(font, hex, x + (w - font.width(hex)) / 2, y + 5, textColor, false);
        }

        @Override
        void click(double mx, double my) {
            editing = new Target(name, get, set, get.getAsInt());
            loadHsv(editing.original());
            rebuildWidgets();
        }
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (editing != null) {
            if (pickerClick(mx, my)) return true;
            return super.mouseClicked(event, doubleClick);
        }
        for (int i = 0; i < ctls.size(); i++) {
            Ctl ctl = ctls.get(i);
            if (ctl.hit(mx, my)) {
                dragging = ctl;
                ctl.click(mx, my);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (editing != null && pickDrag != 0) {
            pickerDrag(event.x(), event.y());
            return true;
        }
        if (dragging != null) {
            dragging.drag(event.x(), event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        pickDrag = 0;
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        if (capIndex >= 0) {
            // Esc cancels a key capture
            capIndex = -1;
            capKeys.clear();
            rebuildWidgets();
            return;
        }
        if (editing != null) {
            // Esc closes the picker first
            editing = null;
            rebuildWidgets();
            return;
        }
        Config.save();
        minecraft.gui.setScreen(parent);
    }

    // ---------------------------------------------------------------- picker logic

    private int currentArgb() {
        return hsvToArgb(hue, sat, val, Math.round(alp * 255));
    }

    private void loadHsv(int argb) {
        float[] hsv = rgbToHsv(argb);
        if (hsv[1] > 0 && hsv[2] > 0) hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
        alp = (argb >>> 24) / 255f;
    }

    private void push() {
        int argb = currentArgb();
        editing.set().accept(argb);
        if (hexBox != null) {
            updatingHex = true;
            hexBox.setValue(String.format("%08X", argb));
            updatingHex = false;
        }
    }

    private int wheelX() { return mx0 + 14; }
    private int wheelY() { return my0 + 38; }
    private int barX(int index) { return mx0 + 112 + index * 18; }
    private int barY() { return my0 + 38; }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean pickerClick(double mx, double my) {
        double dx = mx - (wheelX() + WHEEL_R);
        double dy = my - (wheelY() + WHEEL_R);
        if (dx * dx + dy * dy <= (WHEEL_R + 3) * (WHEEL_R + 3)) {
            pickDrag = 1;
            pickerDrag(mx, my);
            return true;
        }
        if (in(mx, my, barX(0) - 3, barY(), 18, WHEEL_R * 2)) {
            pickDrag = 2;
            pickerDrag(mx, my);
            return true;
        }
        if (in(mx, my, barX(1) - 3, barY(), 18, WHEEL_R * 2)) {
            pickDrag = 3;
            pickerDrag(mx, my);
            return true;
        }
        int rx = mx0 + 154;
        for (int i = 0; i < PALETTE.length; i++) {
            if (in(mx, my, rx + i % 4 * 24, my0 + 92 + i / 4 * 18, 20, 14)) {
                loadHsv(alpha(PALETTE[i], Math.round(alp * 255)));
                push();
                return true;
            }
        }
        if (in(mx, my, mx0 + 14, my0 + MH - 28, 70, 20)) {
            editing.set().accept(editing.original());
            editing = null;
            rebuildWidgets();
            return true;
        }
        if (in(mx, my, mx0 + MW - 84, my0 + MH - 28, 70, 20)) {
            editing = null;
            Config.save();
            rebuildWidgets();
            return true;
        }
        return false;
    }

    private void pickerDrag(double mx, double my) {
        if (pickDrag == 1) {
            double dx = mx - (wheelX() + WHEEL_R);
            double dy = my - (wheelY() + WHEEL_R);
            hue = (float) ((Math.atan2(dy, dx) / (2 * Math.PI) + 1) % 1);
            sat = (float) Math.min(1, Math.sqrt(dx * dx + dy * dy) / WHEEL_R);
        } else {
            float t = (float) Math.max(0, Math.min(1, 1 - (my - barY()) / (WHEEL_R * 2 - 1)));
            if (pickDrag == 2) val = t;
            else alp = t;
        }
        push();
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        pollCapture();
        Config c = Config.INSTANCE;
        int mouseX = (int) g.mouseX();
        int mouseY = (int) g.mouseY();
        mouseXs = mouseX;
        mouseYs = mouseY;
        int a = accent();
        int b = second();

        // panel with glow, shadow and a faint gradient body
        int bgAlpha = Math.max(0xB0, c.guiColor >>> 24);
        int bg = alpha(c.guiColor, bgAlpha);
        g.fill(px + 4, py + 5, px + pw + 4, py + ph + 5, 0x50000000);
        glow(g, px, py, pw, ph, 8, a);
        gradientRrect(g, px, py, pw, ph, 8, bg, lerp(bg, alpha(b, bgAlpha), 0.16f));
        rrectLine(g, px, py, pw, ph, 8, alpha(a, 0x70));

        // header
        g.fill(px + 8, py + 30, px + pw - 8, py + 31, 0x22FFFFFF);
        hline(g, px + 8, py + 30, pw - 16, alpha(a, 0xFF), alpha(b, 0xFF));
        for (int k = 0; k < 6; k++) g.fill(px + 9, py + 32 + k, px + pw - 9, py + 33 + k, alpha(a, 0x18 - k * 3));
        String title = "MUQQO CLIENT";
        int tx = px + 14;
        for (int i = 0; i < title.length(); i++) {
            String ch = title.substring(i, i + 1);
            g.text(font, ch, tx, py + 10, lerp(a, b, i / (float) (title.length() - 1)), true);
            tx += font.width(ch);
        }
        String version = FabricLoader.getInstance().getModContainer("muqqo")
                .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
        int bw = font.width(version) + 12;
        rrect(g, px + pw - 14 - bw, py + 7, bw, 14, 7, 0x20FFFFFF);
        rrectLine(g, px + pw - 14 - bw, py + 7, bw, 14, 7, alpha(a, 0x80));
        g.text(font, version, px + pw - 8 - bw, py + 10, 0xFFE6E8F0, true);

        // content card
        rrect(g, cardX, cardY, cardW, cardH, 7, 0x0DFFFFFF);
        rrectLine(g, cardX, cardY, cardW, cardH, 7, 0x22FFFFFF);

        for (Ctl ctl : ctls) ctl.draw(g);
        for (Label label : labels) g.text(font, label.text(), label.x(), label.y(), label.color(), true);
        if (!status.isEmpty()) g.text(font, L.t(status), cardX + 4, py + ph - 22, a, true);

        // live sample of the HUD colors under the tab list
        int sy = py + 40 + Tab.values().length * tabStep + 4;
        if (sy + 32 <= py + ph - 8) {
            rrect(g, px + 8, sy, SIDE, 32, 5, c.backgroundColor);
            rrect(g, px + 8, sy + 4, 2, 24, 1, c.accentColor);
            g.text(font, "FPS: 144", px + 15, sy + 4, c.textColor, true);
            g.text(font, "XYZ: 12 64 -7", px + 15, sy + 14, c.textColor, true);
            g.fill(px + 15, sy + 25, px + SIDE - 2, sy + 27, c.saturationColor);
        }

        if (editing != null) drawPicker(g);
        super.extractRenderState(g);
    }

    private void drawPicker(GuiGraphicsExtractor g) {
        int a = accent();
        int b = second();
        rrect(g, px, py, pw, ph, 8, 0xAA000000);
        glow(g, mx0, my0, MW, MH, 8, a);
        rrect(g, mx0, my0, MW, MH, 8, 0xF2111120);
        rrectLine(g, mx0, my0, MW, MH, 8, alpha(a, 0xB0));
        g.text(font, editing.name(), mx0 + 14, my0 + 12, 0xFFFFFFFF, true);
        hline(g, mx0 + 14, my0 + 26, MW - 28, alpha(a, 0x90), alpha(b, 0x90));

        // wheel at full saturation range; brightness only dims it
        int[][] wheel = wheel();
        float k = 0.35f + 0.65f * val;
        int wx = wheelX();
        int wy = wheelY();
        for (int i = 0; i < wheel.length; i++) {
            for (int j = 0; j < wheel[i].length; j++) {
                int color = wheel[i][j];
                if (color == 0) continue;
                g.fill(wx + i * 2, wy + j * 2, wx + i * 2 + 2, wy + j * 2 + 2, scaleRgb(color, k));
            }
        }
        double angle = hue * 2 * Math.PI;
        int mkx = (int) Math.round(wx + WHEEL_R + Math.cos(angle) * sat * WHEEL_R);
        int mky = (int) Math.round(wy + WHEEL_R + Math.sin(angle) * sat * WHEEL_R);
        rrect(g, mkx - 5, mky - 5, 10, 10, 5, 0xFF000000);
        rrect(g, mkx - 4, mky - 4, 8, 8, 4, 0xFFFFFFFF);
        rrect(g, mkx - 3, mky - 3, 6, 6, 3, opaque(currentArgb()));

        // brightness bar
        int bx = barX(0);
        int by = barY();
        int bh = WHEEL_R * 2;
        for (int r = 0; r < bh; r++) {
            g.fill(bx, by + r, bx + 12, by + r + 1, hsvToArgb(hue, sat, 1f - r / (float) (bh - 1), 255));
        }
        marker(g, bx, by + Math.round((1f - val) * (bh - 1)));

        // alpha bar
        int ax = barX(1);
        checker(g, ax, by, 12, bh);
        int rgb = opaque(hsvToArgb(hue, sat, val, 255));
        for (int r = 0; r < bh; r++) {
            g.fill(ax, by + r, ax + 12, by + r + 1, alpha(rgb, Math.round(255 * (1f - r / (float) (bh - 1)))));
        }
        marker(g, ax, by + Math.round((1f - alp) * (bh - 1)));

        // old / new preview
        int rx = mx0 + 154;
        checker(g, rx, my0 + 38, 44, 24);
        g.fill(rx, my0 + 38, rx + 44, my0 + 62, currentArgb());
        checker(g, rx + 48, my0 + 38, 44, 24);
        g.fill(rx + 48, my0 + 38, rx + 92, my0 + 62, editing.original());
        g.text(font, L.t("Yeni"), rx + 2, my0 + 52, contrast(opaque(currentArgb())), false);
        g.text(font, L.t("Eski"), rx + 50, my0 + 52, contrast(opaque(editing.original())), false);

        // quick palette
        for (int i = 0; i < PALETTE.length; i++) {
            int x = rx + i % 4 * 24;
            int y = my0 + 92 + i / 4 * 18;
            boolean hov = in(mouseXs, mouseYs, x, y, 20, 14);
            if (hov) glow(g, x, y, 20, 14, 4, PALETTE[i]);
            rrect(g, x, y, 20, 14, 4, PALETTE[i]);
        }

        drawButton(g, mx0 + 14, my0 + MH - 28, 70, 20, "İptal", false,
                in(mouseXs, mouseYs, mx0 + 14, my0 + MH - 28, 70, 20), 0);
        drawButton(g, mx0 + MW - 84, my0 + MH - 28, 70, 20, "Uygula", true,
                in(mouseXs, mouseYs, mx0 + MW - 84, my0 + MH - 28, 70, 20), 0);
    }

    private static void marker(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x - 3, y - 1, x + 15, y + 2, 0xFF000000);
        g.fill(x - 2, y, x + 14, y + 1, 0xFFFFFFFF);
    }

    private static void checker(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        for (int j = 0; j * 4 < h; j++) {
            for (int i = 0; i * 4 < w; i++) {
                g.fill(x + i * 4, y + j * 4, Math.min(x + w, x + i * 4 + 4), Math.min(y + h, y + j * 4 + 4),
                        (i + j) % 2 == 0 ? 0xFF8A8A92 : 0xFFB8B8C0);
            }
        }
    }

    private static int[][] wheel() {
        if (wheelColors == null) {
            int n = WHEEL_CELLS * 2;
            wheelColors = new int[n][n];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    double dx = i - WHEEL_CELLS + 0.5;
                    double dy = j - WHEEL_CELLS + 0.5;
                    double d = Math.sqrt(dx * dx + dy * dy);
                    if (d > WHEEL_CELLS) continue;
                    float h = (float) ((Math.atan2(dy, dx) / (2 * Math.PI) + 1) % 1);
                    wheelColors[i][j] = hsvToArgb(h, (float) Math.min(1, d / WHEEL_CELLS), 1f, 255);
                }
            }
        }
        return wheelColors;
    }

    private void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String text,
                            boolean primary, boolean hover, int dot) {
        int a = accent();
        int b = second();
        if (hover) glow(g, x, y, w, h, 5, a);
        int textColor;
        if (primary) {
            int top = hover ? lerp(a, 0xFFFFFFFF, 0.18f) : a;
            int bottom = hover ? lerp(b, 0xFFFFFFFF, 0.18f) : b;
            gradientRrect(g, x, y, w, h, 5, top, bottom);
            textColor = contrast(lerp(a, b, 0.5f));
        } else {
            rrect(g, x, y, w, h, 5, hover ? 0x30FFFFFF : 0x14FFFFFF);
            rrectLine(g, x, y, w, h, 5, alpha(a, hover ? 0xFF : 0x90));
            textColor = text();
        }
        int offset = 0;
        if (dot != 0) {
            rrect(g, x + 6, y + h / 2 - 3, 6, 6, 3, opaque(dot));
            offset = 5;
        }
        String shown = L.t(text);
        g.text(font, shown, x + (w - font.width(shown)) / 2 + offset, y + (h - 8) / 2, textColor, false);
    }

    // ---------------------------------------------------------------- drawing helpers

    // The menu has its own theme colors, independent of the HUD
    static int accent() {
        return opaque(Config.INSTANCE.menuAccent);
    }

    static int second() {
        return opaque(Config.INSTANCE.menuAccent2);
    }

    static int text() {
        return opaque(Config.INSTANCE.menuText);
    }

    static int opaque(int argb) {
        return argb | 0xFF000000;
    }

    static int alpha(int argb, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (argb & 0xFFFFFF);
    }

    static int lerp(int c1, int c2, float t) {
        int a = Math.round(((c1 >>> 24) & 255) * (1 - t) + ((c2 >>> 24) & 255) * t);
        int r = Math.round(((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
        int gr = Math.round(((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
        int bl = Math.round((c1 & 255) * (1 - t) + (c2 & 255) * t);
        return a << 24 | r << 16 | gr << 8 | bl;
    }

    static int scaleRgb(int argb, float k) {
        int r = Math.round(((argb >> 16) & 255) * k);
        int gr = Math.round(((argb >> 8) & 255) * k);
        int bl = Math.round((argb & 255) * k);
        return 0xFF000000 | r << 16 | gr << 8 | bl;
    }

    // Dark text on bright colors, white text on dark ones
    static int contrast(int argb) {
        double lum = (0.299 * ((argb >> 16) & 255) + 0.587 * ((argb >> 8) & 255) + 0.114 * (argb & 255)) / 255.0;
        return lum > 0.62 ? 0xFF101018 : 0xFFFFFFFF;
    }

    static float[] rgbToHsv(int argb) {
        float r = ((argb >> 16) & 255) / 255f;
        float gr = ((argb >> 8) & 255) / 255f;
        float bl = (argb & 255) / 255f;
        float max = Math.max(r, Math.max(gr, bl));
        float min = Math.min(r, Math.min(gr, bl));
        float d = max - min;
        float h;
        if (d == 0) h = 0;
        else if (max == r) h = ((gr - bl) / d) % 6;
        else if (max == gr) h = (bl - r) / d + 2;
        else h = (r - gr) / d + 4;
        h /= 6f;
        if (h < 0) h += 1f;
        return new float[]{h, max == 0 ? 0 : d / max, max};
    }

    static int hsvToArgb(float h, float s, float v, int alpha) {
        h = h - (float) Math.floor(h);
        float h6 = h * 6f;
        int i = (int) h6;
        float f = h6 - i;
        float p = v * (1 - s);
        float q = v * (1 - s * f);
        float t = v * (1 - s * (1 - f));
        float r, gr, bl;
        switch (i) {
            case 0 -> { r = v; gr = t; bl = p; }
            case 1 -> { r = q; gr = v; bl = p; }
            case 2 -> { r = p; gr = v; bl = t; }
            case 3 -> { r = p; gr = q; bl = v; }
            case 4 -> { r = t; gr = p; bl = v; }
            default -> { r = v; gr = p; bl = q; }
        }
        return (alpha & 255) << 24 | Math.round(r * 255) << 16 | Math.round(gr * 255) << 8 | Math.round(bl * 255);
    }

    // How far a rounded corner is cut in on a given row (row 0 = outermost)
    static int inset(int i, int r) {
        double dy = r - i - 0.5;
        return r - (int) Math.round(Math.sqrt(r * r - dy * dy));
    }

    static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int in = inset(i, r);
            g.fill(x + in, y + i, x + w - in, y + i + 1, color);
            g.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, color);
        }
    }

    static void gradientRrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int top, int bottom) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < h; i++) {
            int in = 0;
            if (r > 0 && i < r) in = inset(i, r);
            else if (r > 0 && i >= h - r) in = inset(h - 1 - i, r);
            float t = h <= 1 ? 0 : i / (float) (h - 1);
            g.fill(x + in, y + i, x + w - in, y + i + 1, lerp(top, bottom, t));
        }
    }

    static void rrectLine(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            g.fill(x, y, x + w, y + 1, color);
            g.fill(x, y + h - 1, x + w, y + h, color);
            g.fill(x, y, x + 1, y + h, color);
            g.fill(x + w - 1, y, x + w, y + h, color);
            return;
        }
        int in0 = inset(0, r);
        g.fill(x + in0, y, x + w - in0, y + 1, color);
        g.fill(x + in0, y + h - 1, x + w - in0, y + h, color);
        for (int i = 1; i < r; i++) {
            int in = inset(i, r);
            int seg = Math.max(1, inset(i - 1, r) - in);
            g.fill(x + in, y + i, x + in + seg, y + i + 1, color);
            g.fill(x + w - in - seg, y + i, x + w - in, y + i + 1, color);
            g.fill(x + in, y + h - 1 - i, x + in + seg, y + h - i, color);
            g.fill(x + w - in - seg, y + h - 1 - i, x + w - in, y + h - i, color);
        }
        g.fill(x, y + r, x + 1, y + h - r, color);
        g.fill(x + w - 1, y + r, x + w, y + h - r, color);
    }

    // Soft halo around a shape
    static void glow(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        for (int k = 3; k >= 1; k--) {
            rrect(g, x - k, y - k, w + 2 * k, h + 2 * k, r + k, alpha(color, 0x30 - k * 0x0E));
        }
    }

    static void hline(GuiGraphicsExtractor g, int x, int y, int w, int from, int to) {
        for (int i = 0; i < w; i += 2) {
            g.fill(x + i, y, Math.min(x + w, x + i + 2), y + 1, lerp(from, to, i / (float) Math.max(1, w - 1)));
        }
    }
}
