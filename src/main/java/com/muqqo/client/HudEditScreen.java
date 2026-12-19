package com.muqqo.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import static com.muqqo.client.SettingsScreen.accent;
import static com.muqqo.client.SettingsScreen.alpha;
import static com.muqqo.client.SettingsScreen.glow;
import static com.muqqo.client.SettingsScreen.rrect;
import static com.muqqo.client.SettingsScreen.rrectLine;
import static com.muqqo.client.SettingsScreen.text;

// Drag every HUD element where you want it. Right click: select, lock, merge, split.
final class HudEditScreen extends Screen {
    private record MenuItem(String label, Runnable action) {}

    private final Screen parent;
    private final LinkedHashSet<String> selected = new LinkedHashSet<>();
    private final List<MenuItem> menu = new ArrayList<>();
    private String dragUnit;
    private int grabX, grabY;
    private int menuX, menuY, menuW;
    private int mouseXs, mouseYs;
    private String note = "";

    HudEditScreen(Screen parent) {
        super(Component.literal("HUD düzenle"));
        this.parent = parent;
    }

    private int swapX() {
        return width - 124;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private String unitAt(double mx, double my) {
        List<Map.Entry<String, HudLayout.Rect>> entries = new ArrayList<>(HudLayout.bounds.entrySet());
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (entries.get(i).getValue().has(mx, my)) return entries.get(i).getKey();
        }
        return null;
    }

    private void openMenu(String unit, int x, int y) {
        menu.clear();
        boolean isSelected = selected.contains(unit);
        List<String> targets = isSelected && selected.size() > 1 ? new ArrayList<>(selected) : List.of(unit);

        menu.add(new MenuItem(L.t(isSelected ? "Seçimi kaldır" : "Seç"), () -> {
            if (!selected.remove(unit)) selected.add(unit);
        }));

        boolean allLocked = true;
        for (String u : targets) if (!HudLayout.unitLocked(u)) allLocked = false;
        final boolean unlock = allLocked;
        menu.add(new MenuItem(L.t(unlock ? "Kilidi aç" : "Kilitle"), () -> {
            for (String u : targets) HudLayout.setUnitLocked(u, !unlock);
            note = L.t(unlock ? "Kilit açıldı" : "Kilitlendi");
        }));

        if (selected.size() >= 2) {
            menu.add(new MenuItem(L.f("Birleştir (%d öğe)", selected.size()), () -> {
                HudLayout.merge(new ArrayList<>(selected));
                selected.clear();
                note = L.t("Birleştirildi");
            }));
        }
        if (HudLayout.isGroup(unit)) {
            menu.add(new MenuItem(L.t("Ayır"), () -> {
                HudLayout.split(unit);
                selected.clear();
                note = L.t("Ayrıldı");
            }));
        }

        int w = 0;
        for (MenuItem item : menu) w = Math.max(w, font.width(item.label()));
        menuW = w + 20;
        menuX = Math.min(x, width - menuW - 4);
        menuY = Math.min(y, height - menu.size() * 16 - 8);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        // "primary" drags, "secondary" opens the menu; the swap switch exists in case the mouse reports them the other way round
        int raw = event.button();
        boolean swap = Config.INSTANCE.swapMouse;
        int button = (raw == 0) != swap ? 0 : 1;

        if (in(mx, my, swapX(), 4, 120, 16)) {
            Config.INSTANCE.swapMouse = !swap;
            Config.save();
            menu.clear();
            note = L.t("Fare tuşları değiştirildi");
            return true;
        }

        if (!menu.isEmpty()) {
            for (int i = 0; i < menu.size(); i++) {
                int iy = menuY + 4 + i * 16;
                if (mx >= menuX && mx < menuX + menuW && my >= iy && my < iy + 16) {
                    MenuItem item = menu.get(i);
                    menu.clear();
                    item.action().run();
                    Config.save();
                    return true;
                }
            }
            menu.clear();
            if (button == 0) return true;
        }

        String hit = unitAt(mx, my);
        if (button == 1) {
            if (hit != null) openMenu(hit, (int) mx, (int) my);
            return true;
        }
        if (button == 0) {
            if (hit == null) {
                selected.clear();
                return true;
            }
            if (HudLayout.unitLocked(hit)) {
                note = L.t("Kilitli: önce sağ tıkla, kilidi aç");
                return true;
            }
            HudLayout.Rect r = HudLayout.bounds.get(hit);
            dragUnit = hit;
            grabX = (int) mx - r.x();
            grabY = (int) my - r.y();
            note = "";
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragUnit != null) {
            HudLayout.Rect r = HudLayout.bounds.get(dragUnit);
            if (r != null) {
                int nx = Math.max(0, Math.min(width - r.w(), (int) event.x() - grabX));
                int ny = Math.max(0, Math.min(height - r.h(), (int) event.y() - grabY));
                HudLayout.moveUnit(dragUnit, nx, ny);
            }
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragUnit != null) {
            dragUnit = null;
            Config.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        HudLayout.editStamp = 0;
        Config.save();
        minecraft.gui.setScreen(parent);
    }

    private static void outline(GuiGraphicsExtractor g, HudLayout.Rect r, int color) {
        g.fill(r.x() - 2, r.y() - 2, r.x() + r.w() + 2, r.y() - 1, color);
        g.fill(r.x() - 2, r.y() + r.h() + 1, r.x() + r.w() + 2, r.y() + r.h() + 2, color);
        g.fill(r.x() - 2, r.y() - 1, r.x() - 1, r.y() + r.h() + 1, color);
        g.fill(r.x() + r.w() + 1, r.y() - 1, r.x() + r.w() + 2, r.y() + r.h() + 1, color);
    }

    // Small padlock drawn with rectangles
    private static void lock(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x + 2, y, x + 5, y + 1, 0xFFFACC15);
        g.fill(x + 1, y + 1, x + 2, y + 3, 0xFFFACC15);
        g.fill(x + 5, y + 1, x + 6, y + 3, 0xFFFACC15);
        g.fill(x, y + 3, x + 7, y + 8, 0xFFFACC15);
        g.fill(x + 3, y + 5, x + 4, y + 6, 0xFF000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        mouseXs = (int) g.mouseX();
        mouseYs = (int) g.mouseY();
        HudLayout.editStamp = System.currentTimeMillis();
        HudLayout.sw = g.guiWidth();
        HudLayout.sh = g.guiHeight();

        g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0x38000000);
        HudLayout.drawAll(g, true);

        String hover = menu.isEmpty() ? unitAt(mouseXs, mouseYs) : null;
        for (Map.Entry<String, HudLayout.Rect> e : HudLayout.bounds.entrySet()) {
            String unit = e.getKey();
            HudLayout.Rect r = e.getValue();
            boolean sel = selected.contains(unit);
            boolean hov = unit.equals(hover) || unit.equals(dragUnit);
            outline(g, r, sel ? accent() : hov ? 0xFFFFFFFF : alpha(accent(), 0x70));
            if (HudLayout.unitLocked(unit)) lock(g, r.x() + r.w() - 7, r.y() - 11);
            if (sel || hov) {
                String label = HudLayout.label(unit) + "  (" + r.x() + ", " + r.y() + ")";
                int ly = r.y() >= 12 ? r.y() - 12 : r.y() + r.h() + 3;
                g.text(font, label, r.x(), ly, sel ? accent() : 0xFFFFFFFF, true);
            }
        }

        String hint = L.t("Sürükle: taşı   ·   Sağ tık: menü (seç, kilitle, birleştir)   ·   Esc: geri dön");
        int hw = font.width(hint) + 16;
        int hx = (g.guiWidth() - hw) / 2;
        rrect(g, hx, 4, hw, 16, 6, 0xD0101018);
        rrectLine(g, hx, 4, hw, 16, 6, alpha(accent(), 0x90));
        g.text(font, hint, hx + 8, 8, 0xFFE6E8F0, false);
        boolean swapHover = in(mouseXs, mouseYs, swapX(), 4, 120, 16);
        rrect(g, swapX(), 4, 120, 16, 6, swapHover ? 0xD0242838 : 0xD0101018);
        rrectLine(g, swapX(), 4, 120, 16, 6, alpha(accent(), swapHover ? 0xFF : 0x90));
        String swapLabel = L.t("Fare tuşlarını değiştir");
        g.text(font, swapLabel, swapX() + 60 - font.width(swapLabel) / 2, 8, 0xFFE6E8F0, false);
        if (!note.isEmpty()) {
            g.text(font, note, (g.guiWidth() - font.width(note)) / 2, 24, accent(), true);
        }

        if (!menu.isEmpty()) {
            int mh = menu.size() * 16 + 8;
            glow(g, menuX, menuY, menuW, mh, 5, accent());
            rrect(g, menuX, menuY, menuW, mh, 5, 0xF0141622);
            rrectLine(g, menuX, menuY, menuW, mh, 5, alpha(accent(), 0xB0));
            for (int i = 0; i < menu.size(); i++) {
                int iy = menuY + 4 + i * 16;
                boolean hov = mouseXs >= menuX && mouseXs < menuX + menuW && mouseYs >= iy && mouseYs < iy + 16;
                if (hov) rrect(g, menuX + 3, iy, menuW - 6, 16, 3, alpha(accent(), 0x55));
                g.text(font, menu.get(i).label(), menuX + 10, iy + 4, hov ? 0xFFFFFFFF : text(), false);
            }
        }
    }
}
