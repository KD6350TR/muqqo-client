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

    static void info(GuiGraphicsExtractor g) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        Cps.poll(mc);
        if (!c.hud || mc.player == null) return;

        List<String> lines = new ArrayList<>();
        if (c.showFps) lines.add("FPS: " + mc.getFps());
        if (c.showCoords) lines.add(String.format("XYZ: %.0f %.0f %.0f",
                mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        if (c.showDirection) {
            float bearing = Compass.bearing(mc.player.getYRot());
            lines.add(String.format("Yön: %s %.0f°", Compass.fullName(bearing), bearing));
        }
        if (c.showAngles) {
            lines.add(String.format("Yaw: %.1f  Pitch: %.1f",
                    Compass.wrap(mc.player.getYRot()), mc.player.getXRot()));
        }
        if (c.showRealTime) {
            int mode = Math.floorMod(c.realTimeMode, TIME_FORMATS.length);
            lines.add("Saat: " + TIME_FORMATS[mode].format(LocalTime.now()));
        }
        if (c.showGameTime && mc.level != null) {
            // Clock ticks: 0 is 06:00 in the morning, 24000 ticks make one day
            long clock = mc.level.getDefaultClockTime();
            long t = Math.floorMod(clock + 6000L, 24000L);
            String time = String.format("%02d:%02d", t / 1000, (t % 1000) * 60 / 1000);
            if (c.gameTimeMode == 1) time += "  Gün " + (Math.floorDiv(clock, 24000L) + 1);
            lines.add("Oyun: " + time);
        }
        if (c.showCps) {
            lines.add(switch (c.cpsMode) {
                case 1 -> "CPS: " + (Cps.left() + Cps.right());
                case 2 -> "CPS: " + Cps.left();
                default -> "CPS: " + Cps.left() + " | " + Cps.right();
            });
        }
        if (lines.isEmpty()) return;

        int width = 0;
        for (String line : lines) width = Math.max(width, mc.font.width(line));
        g.fill(c.hudX, c.hudY, c.hudX + width + 8, c.hudY + lines.size() * 10 + 6, c.backgroundColor);
        g.fill(c.hudX, c.hudY, c.hudX + 2, c.hudY + lines.size() * 10 + 6, c.accentColor);
        for (int i = 0; i < lines.size(); i++) {
            g.text(mc.font, lines.get(i), c.hudX + 5, c.hudY + 4 + i * 10, c.textColor, true);
        }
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
