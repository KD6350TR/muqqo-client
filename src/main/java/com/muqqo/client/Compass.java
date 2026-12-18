package com.muqqo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

// Direction helpers and a scrolling compass bar. Bearing 0 = north, 90 = east, 180 = south, 270 = west.
final class Compass {
    private static final String[] FULL = {"Kuzey", "Kuzeydoğu", "Doğu", "Güneydoğu", "Güney", "Güneybatı", "Batı", "Kuzeybatı"};
    private static final String[] SHORT = {"K", "KD", "D", "GD", "G", "GB", "B", "KB"};
    private static final int WIDTH = 200;
    private static final int HEIGHT = 16;

    // Yaw in the -180..180 range, as shown in the F3 screen
    static float wrap(float yaw) {
        float a = yaw % 360f;
        if (a >= 180f) a -= 360f;
        if (a < -180f) a += 360f;
        return a;
    }

    // Minecraft yaw 0 faces south, so shift by 180 degrees to get a compass bearing
    static float bearing(float yaw) {
        float b = (yaw + 180f) % 360f;
        if (b < 0) b += 360f;
        return b;
    }

    static String fullName(float bearing) {
        return L.t(FULL[Math.round(bearing / 45f) % 8]);
    }

    static HudLayout.Size draw(GuiGraphicsExtractor g, int x, int y) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (!c.compassBar || mc.player == null) return null;

        int x0 = x;
        int center = x + WIDTH / 2;
        int y0 = y;
        float bearing = bearing(mc.player.getYRot());
        float pixelsPerDegree = WIDTH / 180f;

        g.fill(x0, y0, x0 + WIDTH, y0 + HEIGHT, c.backgroundColor);
        g.fill(x0, y0 + HEIGHT - 1, x0 + WIDTH, y0 + HEIGHT, c.accentColor);

        int tick = (c.textColor & 0xFFFFFF) | 0x90000000;
        int start = (int) Math.floor((bearing - 90f) / 15f) * 15;
        for (int deg = start; deg <= bearing + 90f; deg += 15) {
            int x = Math.round(center + (deg - bearing) * pixelsPerDegree);
            if (x < x0 + 1 || x > x0 + WIDTH - 2) continue;
            int norm = Math.floorMod(deg, 360);
            if (norm % 45 == 0) {
                String label = L.t(SHORT[norm / 45]);
                int half = mc.font.width(label) / 2;
                if (x - half >= x0 + 1 && x + half <= x0 + WIDTH - 1) {
                    g.text(mc.font, label, x - half, y0 + 3, norm % 90 == 0 ? c.accentColor : c.textColor, true);
                }
            } else {
                g.fill(x, y0 + 6, x + 1, y0 + 10, tick);
            }
        }

        // Marker in the middle and the exact heading underneath
        g.fill(center - 1, y0 + HEIGHT - 4, center + 1, y0 + HEIGHT - 1, c.accentColor);
        String degrees = Math.round(bearing) % 360 + "°";
        g.text(mc.font, degrees, center - mc.font.width(degrees) / 2, y0 + HEIGHT + 2, c.textColor, true);
        return new HudLayout.Size(WIDTH, HEIGHT + 12);
    }
}
