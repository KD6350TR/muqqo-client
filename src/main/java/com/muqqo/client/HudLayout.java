package com.muqqo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

// Every movable HUD element in one place: where it is, how it is drawn, lock state and merged groups.
final class HudLayout {
    record Size(int w, int h) {}

    record Rect(int x, int y, int w, int h) {
        boolean has(double mx, double my) {
            return mx >= x - 2 && mx < x + w + 2 && my >= y - 2 && my < y + h + 2;
        }
    }

    interface Drawer {
        Size draw(GuiGraphicsExtractor g, int x, int y);
    }

    interface Mover {
        void move(int x, int y);
    }

    private static final class Elem {
        final String id, label;
        final Drawer drawer;
        final IntSupplier x, y;
        final Mover mover;
        final BooleanSupplier active;

        Elem(String id, String label, Drawer drawer, IntSupplier x, IntSupplier y, Mover mover, BooleanSupplier active) {
            this.id = id;
            this.label = label;
            this.drawer = drawer;
            this.x = x;
            this.y = y;
            this.mover = mover;
            this.active = active;
        }
    }

    // Info lines that can stand alone
    static final String[] LINES = {"fps", "coords", "dir", "angles", "time", "game", "cps"};
    private static final String[] LINE_LABELS = {"FPS", "Koordinat", "Yön", "Açı", "Saat", "Oyun saati", "CPS"};

    static int sw = 427;
    static int sh = 240;
    static long editStamp;

    // What was drawn last frame (used by the editor for clicking and dragging)
    static final Map<String, Rect> bounds = new LinkedHashMap<>();
    static final Map<String, int[]> shownAt = new LinkedHashMap<>();
    static final Map<String, List<String>> units = new LinkedHashMap<>();

    private static final List<Elem> ELEMS = build();

    private static Config cfg() {
        return Config.INSTANCE;
    }

    private static List<Elem> build() {
        List<Elem> l = new ArrayList<>();
        l.add(new Elem("info", "Bilgi kutusu", Hud::drawInfo, () -> cfg().hudX, () -> cfg().hudY,
                (x, y) -> {
                    cfg().hudX = x;
                    cfg().hudY = y;
                }, () -> true));
        for (int i = 0; i < LINES.length; i++) {
            final String id = LINES[i];
            l.add(new Elem(id, LINE_LABELS[i], (g, x, y) -> Hud.drawLine(g, id, x, y),
                    () -> linePos(id)[0], () -> linePos(id)[1],
                    (x, y) -> cfg().linePos.put(id, new int[]{x, y}),
                    () -> cfg().separateLines.contains(id)));
        }
        l.add(new Elem("pvp", "PvP HUD", PvpHud::draw, () -> cfg().pvpX, () -> cfg().pvpY,
                (x, y) -> {
                    cfg().pvpX = x;
                    cfg().pvpY = y;
                }, () -> true));
        l.add(new Elem("tracker", "Eşya sayacı", Tracker::drawTracker, () -> cfg().trackX, () -> cfg().trackY,
                (x, y) -> {
                    cfg().trackX = x;
                    cfg().trackY = y;
                }, () -> true));
        l.add(new Elem("pots", "Pot sayacı", Tracker::drawPots, () -> cfg().potX, () -> cfg().potY,
                (x, y) -> {
                    cfg().potX = x;
                    cfg().potY = y;
                }, () -> true));
        l.add(new Elem("compass", "Pusula", Compass::draw, () -> sw / 2 - 100 + cfg().compassX, () -> cfg().compassY,
                (x, y) -> {
                    cfg().compassX = x - (sw / 2 - 100);
                    cfg().compassY = y;
                }, () -> true));
        l.add(new Elem("totem", "Totem sayacı", Tracker::drawTotem, () -> sw / 2 - 10 + cfg().totemX, () -> sh - 51 + cfg().totemY,
                (x, y) -> {
                    cfg().totemX = x - (sw / 2 - 10);
                    cfg().totemY = y - (sh - 51);
                }, () -> true));
        return l;
    }

    // A line that stands alone gets a spot next to the info box until the player moves it
    static int[] linePos(String id) {
        Config c = cfg();
        int[] p = c.linePos.get(id);
        if (p == null || p.length < 2) {
            int idx = Arrays.asList(LINES).indexOf(id);
            p = new int[]{c.hudX + 110, c.hudY + Math.max(0, idx) * 16};
            c.linePos.put(id, p);
        }
        return p;
    }

    private static Elem find(String id) {
        for (Elem e : ELEMS) if (e.id.equals(id)) return e;
        return null;
    }

    static boolean editing() {
        return System.currentTimeMillis() - editStamp < 300;
    }

    // The normal in-game entry point
    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        sw = g.guiWidth();
        sh = g.guiHeight();
        Cps.poll(mc);
        if (editing() || !cfg().hud || mc.player == null) return;
        drawAll(g, false);
    }

    private static Size placeholder(GuiGraphicsExtractor g, String label, int x, int y) {
        var font = Minecraft.getInstance().font;
        label = L.t(label);
        int w = font.width(label) + 10;
        g.fill(x, y, x + w, y + 14, 0x50000000);
        g.text(font, label, x + 5, y + 3, 0xFF9AA0A6, true);
        return new Size(w, 14);
    }

    // Draws everything. In edit mode, elements with nothing to show get a labelled placeholder so they can still be moved.
    static void drawAll(GuiGraphicsExtractor g, boolean edit) {
        Config c = cfg();
        bounds.clear();
        shownAt.clear();
        units.clear();
        Set<String> used = new HashSet<>();

        for (List<String> group : c.mergedGroups) {
            List<Elem> members = new ArrayList<>();
            for (String id : group) {
                Elem e = find(id);
                if (e != null && e.active.getAsBoolean()) members.add(e);
            }
            if (members.size() < 2) continue;
            Elem lead = members.get(0);
            int x0 = lead.x.getAsInt();
            int y0 = lead.y.getAsInt();
            int cy = y0;
            int w = 0;
            List<String> ids = new ArrayList<>();
            for (Elem m : members) {
                used.add(m.id);
                ids.add(m.id);
                Size s = m.drawer.draw(g, x0, cy);
                shownAt.put(m.id, new int[]{x0, cy});
                if (s != null && s.h() > 0) {
                    cy += s.h() + 2;
                    w = Math.max(w, s.w());
                }
            }
            int h = cy - y0 - 2;
            if (h <= 0) {
                if (!edit) continue;
                Size p = placeholder(g, lead.label, x0, y0);
                w = p.w();
                h = p.h();
            }
            bounds.put(lead.id, new Rect(x0, y0, w, h));
            units.put(lead.id, ids);
        }

        for (Elem e : ELEMS) {
            if (used.contains(e.id) || !e.active.getAsBoolean()) continue;
            int x = e.x.getAsInt();
            int y = e.y.getAsInt();
            Size s = e.drawer.draw(g, x, y);
            shownAt.put(e.id, new int[]{x, y});
            if (s == null || s.h() <= 0) {
                if (!edit) continue;
                s = placeholder(g, e.label, x, y);
            }
            bounds.put(e.id, new Rect(x, y, s.w(), s.h()));
        }
    }

    // ---- units (a single element, or a merged group named by its first member)

    static List<String> members(String unit) {
        return units.getOrDefault(unit, List.of(unit));
    }

    static boolean isGroup(String unit) {
        return units.containsKey(unit);
    }

    static String label(String unit) {
        StringBuilder sb = new StringBuilder();
        for (String id : members(unit)) {
            Elem e = find(id);
            if (e == null) continue;
            if (sb.length() > 0) sb.append(" + ");
            sb.append(L.t(e.label));
        }
        return sb.toString();
    }

    static boolean isLocked(String id) {
        return cfg().lockedElements.contains(id);
    }

    static boolean unitLocked(String unit) {
        for (String id : members(unit)) if (isLocked(id)) return true;
        return false;
    }

    static void setUnitLocked(String unit, boolean locked) {
        List<String> list = cfg().lockedElements;
        for (String id : members(unit)) {
            list.remove(id);
            if (locked) list.add(id);
        }
        Config.save();
    }

    static void moveUnit(String unit, int x, int y) {
        Elem e = find(unit);
        if (e != null) e.mover.move(x, y);
    }

    // Puts the given units into one stack; the first one keeps its place and the rest line up under it
    static void merge(List<String> unitIds) {
        List<String> all = new ArrayList<>();
        for (String u : unitIds) {
            for (String id : members(u)) if (!all.contains(id)) all.add(id);
        }
        if (all.size() < 2) return;
        cfg().mergedGroups.removeIf(group -> group.stream().anyMatch(all::contains));
        cfg().mergedGroups.add(all);
        Config.save();
    }

    // Takes a merged group apart; each member stays where it was drawn
    static void split(String unit) {
        List<String> ids = new ArrayList<>(members(unit));
        cfg().mergedGroups.removeIf(group -> group.stream().anyMatch(ids::contains));
        for (String id : ids) {
            int[] at = shownAt.get(id);
            Elem e = find(id);
            if (at != null && e != null) e.mover.move(at[0], at[1]);
        }
        Config.save();
    }

    // "Ayrı dursun" for an info line
    static void setSeparate(String lineId, boolean on) {
        Config c = cfg();
        c.separateLines.remove(lineId);
        if (on) {
            c.separateLines.add(lineId);
            linePos(lineId);
        }
        Config.save();
    }
}
