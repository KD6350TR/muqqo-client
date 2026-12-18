package com.muqqo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class Hud {
    private static final DateTimeFormatter[] TIME_FORMATS = {
            DateTimeFormatter.ofPattern("HH:mm"),
            DateTimeFormatter.ofPattern("HH:mm:ss"),
            DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    };

    // Text of one info line, or null when that line is switched off
    static String line(String id) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        switch (id) {
            case "fps":
                return c.showFps ? "FPS: " + mc.getFps() : null;
            case "coords":
                return c.showCoords ? String.format("XYZ: %.0f %.0f %.0f",
                        mc.player.getX(), mc.player.getY(), mc.player.getZ()) : null;
            case "dir": {
                if (!c.showDirection) return null;
                float bearing = Compass.bearing(mc.player.getYRot());
                return String.format(Locale.ROOT, "%s: %s %.0f°", L.t("Yön"), Compass.fullName(bearing), bearing);
            }
            case "angles":
                return c.showAngles ? String.format("Yaw: %.1f  Pitch: %.1f",
                        Compass.wrap(mc.player.getYRot()), mc.player.getXRot()) : null;
            case "time": {
                if (!c.showRealTime) return null;
                int mode = Math.floorMod(c.realTimeMode, TIME_FORMATS.length);
                return L.t("Saat") + ": " + TIME_FORMATS[mode].format(LocalTime.now());
            }
            case "game": {
                if (!c.showGameTime || mc.level == null) return null;
                // Clock ticks: 0 is 06:00 in the morning, 24000 ticks make one day
                long clock = mc.level.getDefaultClockTime();
                long t = Math.floorMod(clock + 6000L, 24000L);
                String time = String.format("%02d:%02d", t / 1000, (t % 1000) * 60 / 1000);
                if (c.gameTimeMode == 1) time += "  " + L.t("Gün") + " " + (Math.floorDiv(clock, 24000L) + 1);
                return L.t("Oyun") + ": " + time;
            }
            case "cps":
                if (!c.showCps) return null;
                return switch (c.cpsMode) {
                    case 1 -> "CPS: " + (Cps.left() + Cps.right());
                    case 2 -> "CPS: " + Cps.left();
                    default -> "CPS: " + Cps.left() + " | " + Cps.right();
                };
            default:
                return null;
        }
    }

    // The shared box: every line that is not set to stand alone
    static HudLayout.Size drawInfo(GuiGraphicsExtractor g, int x, int y) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        List<String> lines = new ArrayList<>();
        for (String id : HudLayout.LINES) {
            if (c.separateLines.contains(id)) continue;
            String text = line(id);
            if (text != null) lines.add(text);
        }
        if (lines.isEmpty()) return null;

        int width = 0;
        for (String line : lines) width = Math.max(width, mc.font.width(line));
        int h = lines.size() * 10 + 6;
        g.fill(x, y, x + width + 8, y + h, c.backgroundColor);
        g.fill(x, y, x + 2, y + h, c.accentColor);
        for (int i = 0; i < lines.size(); i++) {
            g.text(mc.font, lines.get(i), x + 5, y + 4 + i * 10, c.textColor, true);
        }
        return new HudLayout.Size(width + 8, h);
    }

    // One line in its own small box
    static HudLayout.Size drawLine(GuiGraphicsExtractor g, String id, int x, int y) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        String text = line(id);
        if (text == null) return null;
        int w = mc.font.width(text) + 8;
        g.fill(x, y, x + w, y + 14, c.backgroundColor);
        g.fill(x, y, x + 2, y + 14, c.accentColor);
        g.text(mc.font, text, x + 5, y + 3, c.textColor, true);
        return new HudLayout.Size(w, 14);
    }

    static void saturation(GuiGraphicsExtractor g) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (!c.hud || !c.saturationBar || mc.player == null) return;
        if (mc.player.isCreative() || mc.player.isSpectator()) return;

        float value = Math.min(20f, mc.player.getFoodData().getSaturationLevel());
        // Thin bar just under the vanilla hunger icons
        int x = g.guiWidth() / 2 + 10 + c.satX;
        int y = g.guiHeight() - 30 + c.satY;
        g.fill(x, y, x + 81, y + 1, c.backgroundColor);
        g.fill(x + 81 - Math.round(81 * value / 20f), y, x + 81, y + 1, c.saturationColor);
    }
}
